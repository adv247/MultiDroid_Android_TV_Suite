package com.multidroid.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Cai dat file APK nguoi dung chon bang PackageInstaller cua he thong.
 * Khong can Shizuku: he thong se hoi xac nhan cai dat, giong moi app thuong.
 */
object ApkInstaller {

    suspend fun install(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apkFile = File(context.cacheDir, "install-${System.currentTimeMillis()}.apk")
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Không đọc được tệp đã chọn.")
            input.use { source ->
                FileOutputStream(apkFile).use { target -> source.copyTo(target) }
            }
            if (apkFile.length() < 2048L) {
                throw IllegalStateException("Tệp quá nhỏ, có thể không phải APK hợp lệ.")
            }

            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apkFile.inputStream().use { source ->
                    session.openWrite("base.apk", 0L, apkFile.length()).use { target ->
                        source.copyTo(target)
                        session.fsync(target)
                    }
                }
                val callback = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                session.commit(callback.intentSender)
            }
            "Đã gửi yêu cầu cài đặt ${apkFile.name}. Xác nhận trên hộp thoại của hệ thống."
        }
    }
}

/** Nhan ket qua cai dat tu PackageInstaller va bao cho nguoi dung. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val text = if (status == PackageInstaller.STATUS_SUCCESS) {
            "Đã cài đặt xong."
        } else {
            "Cài đặt thất bại" + if (message.isBlank()) "." else ": $message"
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }
}
