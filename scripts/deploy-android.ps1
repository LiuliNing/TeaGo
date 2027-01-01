<#
.SYNOPSIS
    TeaGo Android 本地一键增量编译、安装与冷启动冒烟脚本（Windows PowerShell 5.1 兼容）。
.DESCRIPTION
    自动检测已连接的 USB 或无线 ADB 设备，默认执行 Gradle Daemon 增量 Debug 构建、安装 APK、
    强停并冷启动 com.teago/.MainActivity，随后输出进程 PID 与崩溃检查结果。
    自动读取设备自带名称（优先「设置 → 设备名称」，回退 ro.product.marketname / model），
    并按硬件序列号 ro.serialno 合并同一设备的重复连接（优先保留 USB，其次无线 mDNS，最后无线 IP）。
    单台在线设备时直接安装；检测到多台在线设备且未指定 -Serial 时，进入交互式设备选择，
    支持输入编号单选、输入 A / all 全部安装或 Q 取消。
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

function Get-AdbDeviceProfile {
    param(
        [Parameter(Mandatory = $true)]
        [string]$DevSerial,
        [string]$FallbackModel = "",
        [string]$FallbackDevice = ""
    )

    if ($DevSerial -match "\._adb-tls-connect\._tcp$" -or $DevSerial -like "adb-*") {
        $transport = "无线"
        $priority = 2
    } elseif ($DevSerial -match ":\d+$") {
        $transport = "无线IP"
        $priority = 3
    } else {
        $transport = "USB"
        $priority = 1
    }

    $deviceNameProp = ""
    $marketNameProp = ""
    $serialNoProp = ""

    $prevEncoding = $null
    $encodingChanged = $false
    try {
        try {
            $prevEncoding = [Console]::OutputEncoding
            [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
            $encodingChanged = $true
        } catch {
            $encodingChanged = $false
        }

        $propLines = @(& adb -s $DevSerial shell -n "echo DEVICE_NAME=`$(settings get global device_name 2>/dev/null); echo MARKET_NAME=`$(getprop ro.product.marketname 2>/dev/null); echo SERIALNO=`$(getprop ro.serialno 2>/dev/null)")
        if ($LASTEXITCODE -eq 0) {
            foreach ($propLine in $propLines) {
                $cleanLine = ($propLine -as [string])
                if ($null -eq $cleanLine) {
                    continue
                }
                $cleanLine = $cleanLine.Trim("`r", "`n", " ", "`t")
                if ($cleanLine -match "^DEVICE_NAME=(.*)$") {
                    $deviceNameProp = $Matches[1].Trim()
                } elseif ($cleanLine -match "^MARKET_NAME=(.*)$") {
                    $marketNameProp = $Matches[1].Trim()
                } elseif ($cleanLine -match "^SERIALNO=(.*)$") {
                    $serialNoProp = $Matches[1].Trim()
                }
            }
        }
    } finally {
        if ($encodingChanged -and $null -ne $prevEncoding) {
            try {
                [Console]::OutputEncoding = $prevEncoding
            } catch {
            }
        }
    }

    $displayName = ""
    if (-not [string]::IsNullOrWhiteSpace($deviceNameProp) -and $deviceNameProp -ine "null") {
        $displayName = $deviceNameProp
    } elseif (-not [string]::IsNullOrWhiteSpace($marketNameProp)) {
        $displayName = $marketNameProp
    } elseif (-not [string]::IsNullOrWhiteSpace($FallbackModel)) {
        $displayName = $FallbackModel
    } elseif (-not [string]::IsNullOrWhiteSpace($FallbackDevice)) {
        $displayName = $FallbackDevice
    } else {
        $displayName = "Android Device"
    }

    if (-not [string]::IsNullOrWhiteSpace($FallbackDevice) -and $displayName -ne $FallbackDevice) {
        $label = "$displayName ($FallbackDevice)"
    } else {
        $label = $displayName
    }

    $hardwareKey = if (-not [string]::IsNullOrWhiteSpace($serialNoProp)) {
        $serialNoProp
    } else {
        $DevSerial
    }

    return [PSCustomObject]@{
        Serial      = $DevSerial
        Label       = $label
        Transport   = $transport
        Priority    = $priority
        HardwareKey = $hardwareKey
    }
}

function Invoke-InstallAndSmokeTest {
    param(
        [Parameter(Mandatory = $true)]
        [PSCustomObject]$Device,
        [Parameter(Mandatory = $true)]
        [string]$ApkFile,
        [Parameter(Mandatory = $true)]
        [int]$CurrentIndex,
        [Parameter(Mandatory = $true)]
        [int]$TotalCount
    )

    $serial = $Device.Serial
    Write-Host "==> [3/3] ($CurrentIndex/$TotalCount) 正在安装并冷启动至设备: $($Device.Label) [$serial]" -ForegroundColor Cyan

    & adb -s $serial install -r $ApkFile | Out-Host
    if ($LASTEXITCODE -ne 0) {
        $msg = "APK 安装失败 (退出码 $LASTEXITCODE)"
        Write-Host "[ERROR] $msg" -ForegroundColor Red
        return [PSCustomObject]@{
            Serial  = $serial
            Label   = $Device.Label
            Success = $false
            Pid     = ""
            Message = $msg
        }
    }

    & adb -s $serial shell am force-stop com.teago | Out-Null
    & adb -s $serial logcat -c | Out-Null
    & adb -s $serial shell am start -n com.teago/.MainActivity | Out-Host
    if ($LASTEXITCODE -ne 0) {
        $msg = "启动主界面失败 (退出码 $LASTEXITCODE)"
        Write-Host "[ERROR] $msg" -ForegroundColor Red
        return [PSCustomObject]@{
            Serial  = $serial
            Label   = $Device.Label
            Success = $false
            Pid     = ""
            Message = $msg
        }
    }

    Start-Sleep -Seconds 2
    $pidOut = (& adb -s $serial shell pidof com.teago | Out-String).Trim()
    $crashLogs = (& adb -s $serial logcat -d -s AndroidRuntime:E SQLiteDatabase:E | Out-String).Trim()

    Write-Host "----------------------------------------" -ForegroundColor DarkGray
    Write-Host "目标设备 : $($Device.Label) [$serial]"
    Write-Host "进程 PID : $pidOut"
    if ([string]::IsNullOrWhiteSpace($crashLogs)) {
        Write-Host "异常日志 : 无 (AndroidRuntime:E / SQLiteDatabase:E 为空)" -ForegroundColor Green
        return [PSCustomObject]@{
            Serial  = $serial
            Label   = $Device.Label
            Success = $true
            Pid     = $pidOut
            Message = "成功"
        }
    }

    Write-Host "异常日志 :" -ForegroundColor Red
    $crashLogs -split "`r?`n" | ForEach-Object { Write-Host $_ -ForegroundColor Red }
    return [PSCustomObject]@{
        Serial  = $serial
        Label   = $Device.Label
        Success = $false
        Pid     = $pidOut
        Message = "检测到启动异常日志"
    }
}

$targetDevices = @()
if (-not [string]::IsNullOrWhiteSpace($Serial)) {
    $targetDevices = @([PSCustomObject]@{
        Serial = $Serial
        Label  = $Serial
    })
} else {
    Write-Host "==> [2/3] 正在检测已连接的 ADB 设备..." -ForegroundColor Cyan
    $deviceLines = @(& adb devices -l)
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ERROR] 调用 adb 失败，请确认 adb 已加入系统 PATH。" -ForegroundColor Red
        exit $LASTEXITCODE
    }

    $rawDevices = @()
    foreach ($line in $deviceLines) {
        if ($line -match "^(\S+)\s+device(?:\s+(.*))?$") {
            $devSerial = $Matches[1]
            $devDetails = if ($Matches[2]) { $Matches[2] } else { "" }

            $modelName = ""
            if ($devDetails -match "model:(\S+)") {
                $modelName = $Matches[1]
            }
            $deviceName = ""
            if ($devDetails -match "device:(\S+)") {
                $deviceName = $Matches[1]
            }

            $rawDevices += Get-AdbDeviceProfile -DevSerial $devSerial -FallbackModel $modelName -FallbackDevice $deviceName
        }
    }

    $deviceByKey = @{}
    $orderedKeys = @()
    foreach ($devProfile in $rawDevices) {
        $key = $devProfile.HardwareKey
        if (-not $deviceByKey.ContainsKey($key)) {
            $deviceByKey[$key] = $devProfile
            $orderedKeys += $key
        } elseif ($devProfile.Priority -lt $deviceByKey[$key].Priority) {
            $deviceByKey[$key] = $devProfile
        }
    }

    $connectedDevices = @()
    foreach ($key in $orderedKeys) {
        $connectedDevices += $deviceByKey[$key]
    }
    $mergedCount = $rawDevices.Count - $connectedDevices.Count

    if ($connectedDevices.Count -eq 0) {
        Write-Host "[ERROR] 未检测到状态为 device 的 Android 设备，请先连接 USB 或开启无线调试。" -ForegroundColor Red
        Write-Host "提示：无线调试可通过 adb pair <ip:配对端口> <配对码> 与 adb connect <ip:连接端口> 连接。" -ForegroundColor Yellow
        exit 1
    }

    if ($connectedDevices.Count -eq 1) {
        $targetDevices = @($connectedDevices[0])
        $mergeHint = if ($mergedCount -gt 0) { "（已按硬件序列号合并 $mergedCount 条重复连接）" } else { "" }
        Write-Host "    已自动选中唯一在线设备: $($targetDevices[0].Label) [$($targetDevices[0].Transport)] [$($targetDevices[0].Serial)]$mergeHint" -ForegroundColor DarkCyan
    } else {
        if ($mergedCount -gt 0) {
            Write-Host "检测到 $($connectedDevices.Count) 台在线设备（已按硬件序列号合并 $mergedCount 条重复连接）：" -ForegroundColor Yellow
        } else {
            Write-Host "检测到 $($connectedDevices.Count) 台在线设备：" -ForegroundColor Yellow
        }
        for ($i = 0; $i -lt $connectedDevices.Count; $i++) {
            $num = $i + 1
            $dev = $connectedDevices[$i]
            Write-Host "  [$num] $($dev.Label)  [$($dev.Transport)]  -  $($dev.Serial)"
        }
        Write-Host "  [A] 全部设备安装 (共 $($connectedDevices.Count) 台)" -ForegroundColor Cyan

        while ($true) {
            $choice = Read-Host "请选择目标设备：输入编号 1-$($connectedDevices.Count) 单选，A/all 全部安装，Q 取消（直接回车默认 1）"
            if ($null -eq $choice) {
                Write-Host "[ERROR] 非交互式输入已结束，未选择任何设备；请通过 -Serial 参数指定设备。" -ForegroundColor Red
                exit 1
            }

            $trimmed = $choice.Trim()
            if ([string]::IsNullOrEmpty($trimmed)) {
                $targetDevices = @($connectedDevices[0])
                break
            }
            if ($trimmed -match "^(?i)(a|all)$") {
                $targetDevices = @($connectedDevices)
                break
            }
            if ($trimmed -match "^(?i)(q|quit|exit)$") {
                Write-Host "[CANCELLED] 已取消安装。" -ForegroundColor Yellow
                exit 0
            }
            if ($trimmed -match "^\d+$") {
                $selectedIndex = [int]$trimmed
                if ($selectedIndex -ge 1 -and $selectedIndex -le $connectedDevices.Count) {
                    $targetDevices = @($connectedDevices[$selectedIndex - 1])
                    break
                }
            }

            Write-Host "输入无效：$trimmed，请输入 1-$($connectedDevices.Count)、A/all 或 Q。" -ForegroundColor Yellow
        }
    }
}

$results = New-Object System.Collections.ArrayList
for ($idx = 0; $idx -lt $targetDevices.Count; $idx++) {
    $result = Invoke-InstallAndSmokeTest -Device $targetDevices[$idx] -ApkFile $apkPath -CurrentIndex ($idx + 1) -TotalCount $targetDevices.Count
    [void]$results.Add($result)
}

$failedResults = @($results | Where-Object { -not $_.Success })
if ($results.Count -gt 1) {
    $successCount = $results.Count - $failedResults.Count
    Write-Host "========================================" -ForegroundColor DarkGray
    Write-Host "多设备安装汇总：成功 $successCount / $($results.Count) 台，失败 $($failedResults.Count) 台" -ForegroundColor Cyan
    foreach ($item in $results) {
        if ($item.Success) {
            Write-Host "  [OK]   $($item.Label) [$($item.Serial)] - PID: $($item.Pid)" -ForegroundColor Green
        } else {
            Write-Host "  [FAIL] $($item.Label) [$($item.Serial)] - $($item.Message)" -ForegroundColor Red
        }
    }
}

if ($failedResults.Count -gt 0) {
    Write-Host "[ERROR] 部分或全部设备安装/冒烟未通过，请查看上方详情。" -ForegroundColor Red
    exit 1
}

Write-Host "[DONE] 安装并启动成功！" -ForegroundColor Green
