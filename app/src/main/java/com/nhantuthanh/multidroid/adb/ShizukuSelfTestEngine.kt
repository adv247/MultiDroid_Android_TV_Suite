package com.nhantuthanh.multidroid.adb

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

data class ShizukuSelfTestReport(
    val installed: Boolean,
    val androidApi: Int,
    val recommendThedjchiFork: Boolean,
    val summary: String
)

object ShizukuSelfTestEngine {
    const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    fun runSelfTest(context: Context): ShizukuSelfTestReport {
        val installed = try {
            context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
        val api = Build.VERSION.SDK_INT
        val needFork = api >= 36 // Android 16 / 17
        val summary = when {
            !installed && needFork -> "Chưa cài Shizuku. Android 16/17 khuyến nghị cài bản fork thedjchi v13.7.0+."
            !installed -> "Chưa cài Shizuku (moe.shizuku.privileged.api). Cài đặt hoặc kích hoạt qua MultiDroid PC."
            needFork -> "Đã phát hiện Shizuku (API $api). Đảm bảo đang dùng bản fork thedjchi nếu gặp lỗi autostart."
            else -> "Self-Test OK: Đã cài Shizuku (API $api), sẵn sàng nhận quyền Binder / Wireless ADB."
        }
        return ShizukuSelfTestReport(installed, api, needFork, summary)
    }
}
