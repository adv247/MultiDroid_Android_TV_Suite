package com.multidroid.core

/** Cac hanh dong quan ly ung dung, sinh lenh shell tuong ung. */
enum class AppAction(val label: String, val destructive: Boolean = false) {
    DISABLE("Vô hiệu hoá"),
    ENABLE("Kích hoạt"),
    FORCE_STOP("Dừng chạy"),
    CLEAR_CACHE("Xoá cache"),
    CLEAR_DATA("Xoá dữ liệu", destructive = true),
    LAUNCH("Mở ứng dụng"),
    SUSPEND("Tạm ngưng"),
    RESTRICT_BACKGROUND("Chặn dữ liệu nền"),
    BACKUP_APK("Sao lưu APK"),
    UNINSTALL("Gỡ cài đặt", destructive = true)
}

object AppActionEngine {

    fun command(packageName: String, action: AppAction, userId: Int = UserScope.currentUserId()): String = when (action) {
        AppAction.DISABLE -> "pm disable-user --user $userId $packageName"
        AppAction.ENABLE -> "pm enable --user $userId $packageName"
        AppAction.FORCE_STOP -> "am force-stop $packageName"
        AppAction.CLEAR_CACHE -> "pm clear --cache-only $packageName"
        AppAction.CLEAR_DATA -> "pm clear $packageName"
        AppAction.LAUNCH -> "monkey -p $packageName -c android.intent.category.LAUNCHER 1"
        AppAction.SUSPEND -> "pm suspend $packageName"
        AppAction.RESTRICT_BACKGROUND ->
            "cmd netpolicy add restrict-background " +
                "$(dumpsys package $packageName | grep -m1 userId= | tr -d ' ' | cut -d= -f2)"
        AppAction.BACKUP_APK ->
            "mkdir -p /sdcard/MultiDroid/Backups/$packageName; " +
                "for f in \$(pm path $packageName | sed 's/package://'); " +
                "do cp \"\$f\" /sdcard/MultiDroid/Backups/$packageName/; done"
        AppAction.UNINSTALL -> "pm uninstall --user $userId $packageName"
    }

    fun preview(packageName: String, action: AppAction): String = command(packageName, action)
}
