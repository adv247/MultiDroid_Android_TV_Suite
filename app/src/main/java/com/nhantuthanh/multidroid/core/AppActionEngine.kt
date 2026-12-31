package com.nhantuthanh.multidroid.core

/** Cac hanh dong quan ly ung dung, sinh lenh shell tuong ung. */
enum class AppAction(val label: String, val destructive: Boolean = false) {
    DISABLE("Vô hiệu hoá"),
    ENABLE("Kích hoạt"),
    FORCE_STOP("Dừng chạy"),
    CLEAR_CACHE("Xoá cache"),
    CLEAR_DATA("Xoá dữ liệu", destructive = true),
    BACKUP_APK("Sao lưu APK"),
    UNINSTALL("Gỡ cài đặt", destructive = true)
}

object AppActionEngine {

    fun command(packageName: String, action: AppAction, userId: Int = 0): String = when (action) {
        AppAction.DISABLE -> "pm disable-user --user $userId $packageName"
        AppAction.ENABLE -> "pm enable --user $userId $packageName"
        AppAction.FORCE_STOP -> "am force-stop $packageName"
        AppAction.CLEAR_CACHE -> "pm clear --cache-only $packageName"
        AppAction.CLEAR_DATA -> "pm clear $packageName"
        AppAction.BACKUP_APK ->
            "mkdir -p /sdcard/MultiDroid/Backups/$packageName; " +
                "for f in \$(pm path $packageName | sed 's/package://'); " +
                "do cp \"\$f\" /sdcard/MultiDroid/Backups/$packageName/; done"
        AppAction.UNINSTALL -> "pm uninstall --user $userId $packageName"
    }

    fun preview(packageName: String, action: AppAction): String = command(packageName, action)
}
