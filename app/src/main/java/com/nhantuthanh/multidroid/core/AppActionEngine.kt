package com.nhantuthanh.multidroid.core

/** Cac hanh dong quan ly ung dung, sinh lenh shell tuong ung. */
enum class AppAction(val label: String, val destructive: Boolean = false) {
    DISABLE("Vo hieu hoa"),
    ENABLE("Kich hoat"),
    FORCE_STOP("Dung chay"),
    CLEAR_CACHE("Xoa cache"),
    CLEAR_DATA("Xoa du lieu", destructive = true),
    BACKUP_APK("Sao luu APK"),
    UNINSTALL("Go cai dat", destructive = true)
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
