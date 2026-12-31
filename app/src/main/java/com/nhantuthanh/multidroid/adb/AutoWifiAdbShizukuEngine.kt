package com.nhantuthanh.multidroid.adb

import android.content.Context
import android.provider.Settings

/**
 * Clean-Room Auto Wireless ADB & Shizuku Activation Engine
 * Works across Android Phones, Tablets, Android TV, and TV-Boxes.
 */
object AutoWifiAdbShizukuEngine {
    const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    /**
     * Enables Android 11+ Wireless Debugging directly if WRITE_SECURE_SETTINGS was granted
     * once via MultiDroid Backup PC or Shizuku.
     */
    fun tryEnableWirelessDebuggingLocally(context: Context): Result<String> {
        return try {
            Settings.Global.putInt(context.contentResolver, "adb_enabled", 1)
            Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", 1)
            Result.success("Da bat adb_enabled=1 & adb_wifi_enabled=1 thanh cong.")
        } catch (se: SecurityException) {
            Result.failure(
                SecurityException(
                    "Can cap quyen WRITE_SECURE_SETTINGS 1 lan qua MultiDroid PC hoac Shizuku: " +
                        "adb shell pm grant ${context.packageName} android.permission.WRITE_SECURE_SETTINGS"
                )
            )
        }
    }

    /**
     * Universal Shell command batch for enabling Wi-Fi ADB (Android 8-17 + Android TV)
     * and starting Shizuku server (supports both legacy start.sh and modern libshizuku.so).
     */
    fun buildAutoWifiAdbShellScript(targetPackage: String, tcpPort: Int = 5555): String = """
        settings put global development_settings_enabled 1
        settings put global adb_enabled 1
        settings put global adb_wifi_enabled 1
        pm grant $targetPackage android.permission.WRITE_SECURE_SETTINGS 2>/dev/null || true
        setprop service.adb.tcp.port $tcpPort
        SHIZUKU_LIB=${'$'}(pm path $SHIZUKU_PKG 2>/dev/null | head -n 1 | sed 's/package://;s/base.apk//')
        if [ -f "/sdcard/Android/data/$SHIZUKU_PKG/start.sh" ]; then
          sh /sdcard/Android/data/$SHIZUKU_PKG/start.sh
        elif [ -n "${'$'}SHIZUKU_LIB" ]; then
          BIN=${'$'}(find "${'$'}SHIZUKU_LIB/lib" -name "libshizuku.so" 2>/dev/null | head -n 1)
          [ -n "${'$'}BIN" ] && "${'$'}BIN" &
        fi
        pidof shizuku_server && echo "[OK] Shizuku Active" || echo "[INFO] Shizuku chua cai hoac dang khoi dong"
    """.trimIndent()
}
