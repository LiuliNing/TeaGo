<#
.SYNOPSIS
    TeaGo Android 本地一键增量编译、安装与冷启动冒烟脚本（Windows PowerShell 5.1 兼容）。
.DESCRIPTION
    自动检测已连接的 USB 或无线 ADB 设备，默认执行 Gradle Daemon 增量 Debug 构建、安装 APK、
    强停并冷启动 com.teago/.MainActivity，随后输出进程 PID 与崩溃检查结果。
    如遇跨文件修改函数签名导致的增量缓存异常，可附加 -FullRebuild 执行全量非增量重建兜底。
.EXAMPLE
    .\scripts\deploy-android.ps1
    .\scripts\deploy-android.ps1 -Offline
    .\scripts\deploy-android.ps1 -FullRebuild
    .\scripts\deploy-android.ps1 -SkipBuild
    .\scripts\deploy-android.ps1 -BuildOnly
    .\scripts\deploy-android.ps1 -Release
    .\scripts\deploy-android.ps1 -Serial c6490465
#>
param(
    [switch]$SkipBuild,
    [switch]$BuildOnly,
    [switch]$FullRebuild,
    [switch]$Offline,
    [switch]$Release,
    [string]$Serial = ""
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$appDir = if (Test-Path (Join-Path $repoRoot "gradlew.bat")) {
    $repoRoot
} else {
    Join-Path $repoRoot "teago-app"
}
$gradleBat = Join-Path $appDir "gradlew.bat"
$apkPath = if ($Release) {
    Join-Path $appDir "app\build\outputs\apk\release\app-release.apk"
} else {
    Join-Path $appDir "app\build\outputs\apk\debug\app-debug.apk"
}

if (-not $SkipBuild) {
    if (-not (Test-Path $gradleBat)) {
        Write-Host "[ERROR] 未找到 Gradle Wrapper: $gradleBat（请先完成 M1 阶段 Android 工程脚手架初始化）" -ForegroundColor Red
        exit 1
    }
    $buildSw = [System.Diagnostics.Stopwatch]::StartNew()
    Push-Location $appDir
    try {
        if ($Release) {
            Write-Host "==> [1/3] 正在执行 Release 签名 APK 构建..." -ForegroundColor Cyan
            $gradleArgs = @(":app:assembleRelease")
            if ($FullRebuild) {
                $gradleArgs += "--rerun"
            }
            if ($Offline) {
                $gradleArgs += "--offline"
            }
            & .\gradlew.bat @gradleArgs
        } elseif ($FullRebuild) {
            Write-Host "==> [1/3] 正在执行全量非增量 Debug APK 构建（兜底模式）..." -ForegroundColor Yellow
            & .\gradlew.bat :app:compileDebugKotlin --rerun :app:dexBuilderDebug --rerun :app:mergeProjectDexDebug --rerun :app:packageDebug --rerun --no-build-cache --no-daemon "-Pkotlin.incremental=false" "-Pkotlin.compiler.execution.strategy=in-process"
        } else {
            Write-Host "==> [1/3] 正在执行极速增量 Debug APK 构建..." -ForegroundColor Cyan
            $gradleArgs = @(":app:assembleDebug")
            if ($Offline) {
                $gradleArgs += "--offline"
            }
            & .\gradlew.bat @gradleArgs
        }
        $buildSw.Stop()
        if ($LASTEXITCODE -ne 0) {
            Write-Host "[ERROR] Gradle 构建失败 (退出码 $LASTEXITCODE，耗时 $($buildSw.Elapsed.TotalSeconds.ToString('F1'))s)" -ForegroundColor Red
            exit $LASTEXITCODE
        }
        Write-Host ("    编译耗时: {0:F1}s" -f $buildSw.Elapsed.TotalSeconds) -ForegroundColor DarkCyan
    }
    finally {
        Pop-Location
    }
}

if ($BuildOnly) {
    Write-Host "[OK] 仅编译完成：$apkPath" -ForegroundColor Green
    exit 0
}

if (-not (Test-Path $apkPath)) {
    if ($Release) {
        $unsignedPath = Join-Path $appDir "app\build\outputs\apk\release\app-release-unsigned.apk"
        if (Test-Path $unsignedPath) {
            Write-Host "[ERROR] 仅生成了未签名包 ($unsignedPath)，请在 teago-app/local.properties 配置 RELEASE_STORE_FILE 等签名参数。" -ForegroundColor Red
            exit 1
        }
    }
    Write-Host "[ERROR] 未找到 APK 文件: $apkPath，请先去掉 -SkipBuild 进行编译。" -ForegroundColor Red
    exit 1
}

if ([string]::IsNullOrWhiteSpace($Serial)) {
    Write-Host "==> [2/3] 正在检测已连接的 ADB 设备..." -ForegroundColor Cyan
    $deviceLines = & adb devices 2>&1
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ERROR] 调用 adb 失败，请确认 adb 已加入系统 PATH。" -ForegroundColor Red
        exit $LASTEXITCODE
    }
    foreach ($line in $deviceLines) {
        if ($line -match "^(\S+)\s+device\s*$") {
            $Serial = $Matches[1]
            break
        }
    }
    if ([string]::IsNullOrWhiteSpace($Serial)) {
        Write-Host "[ERROR] 未检测到状态为 device 的 Android 设备，请先连接 USB 或开启无线调试。" -ForegroundColor Red
        Write-Host "提示：无线调试可通过 adb pair <ip:配对端口> <配对码> 与 adb connect <ip:连接端口> 连接。" -ForegroundColor Yellow
        exit 1
    }
}

Write-Host "==> [3/3] 正在安装并冷启动至设备: $Serial" -ForegroundColor Cyan
& adb -s $Serial install -r $apkPath
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] APK 安装失败 (退出码 $LASTEXITCODE)" -ForegroundColor Red
    exit $LASTEXITCODE
}

& adb -s $Serial shell am force-stop com.teago
& adb -s $Serial logcat -c
& adb -s $Serial shell am start -n com.teago/.MainActivity
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] 启动主界面失败 (退出码 $LASTEXITCODE)" -ForegroundColor Red
    exit $LASTEXITCODE
}

Start-Sleep -Seconds 2
$pidOut = & adb -s $Serial shell pidof com.teago
$crashLogs = & adb -s $Serial logcat -d -s AndroidRuntime:E SQLiteDatabase:E

Write-Host "----------------------------------------" -ForegroundColor DarkGray
Write-Host "目标设备 : $Serial"
Write-Host "进程 PID : $pidOut"
if ([string]::IsNullOrWhiteSpace(($crashLogs | Out-String).Trim())) {
    Write-Host "异常日志 : 无 (AndroidRuntime:E / SQLiteDatabase:E 为空)" -ForegroundColor Green
} else {
    Write-Host "异常日志 :" -ForegroundColor Red
    $crashLogs | ForEach-Object { Write-Host $_ -ForegroundColor Red }
    exit 1
}
Write-Host "[DONE] 安装并启动成功！" -ForegroundColor Green
