package com.nhantuthanh.multidroid.core

enum class BackupMode(val label: String) {
    APK_AND_DATA("Sao lưu APK + DATA"),
    APK_ONLY("Sao lưu APK"),
    DATA_ONLY("Sao lưu DATA")
}

object BackupModeEngine {
    fun buildBackupShellCommands(pkg: String, mode: BackupMode, outDir: String = "/sdcard/MultiDroid/Backups"): List<String> {
        val target = "$outDir/$pkg"
        val cmds = mutableListOf("mkdir -p \"$target\"")
        if (mode == BackupMode.APK_AND_DATA || mode == BackupMode.APK_ONLY) {
            cmds.add("for f in $(pm path $pkg | sed 's/package://'); do cp \"\$f\" \"$target/\"; done")
        }
        if (mode == BackupMode.APK_AND_DATA || mode == BackupMode.DATA_ONLY) {
            cmds.add("[ -d /sdcard/Android/data/$pkg ] && tar -cf \"$target/android_data.tar\" -C /sdcard/Android/data $pkg")
        }
        return cmds
    }
}
