package com.teago.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Android APK 安装器与未知来源应用安装权限辅助工具。
 * 基于 FileProvider 授予系统安装器临时只读权限，不依赖外部存储权限。
 */
object TeaApkInstaller {

    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    /** 判断当前应用是否已获得「安装未知应用」授权（TeaGo minSdk = 29 >= Android O）。 */
    fun canRequestPackageInstalls(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    /** 构造跳转到系统「安装未知应用」授权页的 Intent。 */
    fun buildUnknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** 校验文件存在后，通过 FileProvider 调起系统 APK 安装界面。 */
    fun launchInstallApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.isFile && apkFile.length() > 0L) { "安装包文件不存在或已清理，请重新下载" }
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}
