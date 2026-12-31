package com.nhantuthanh.multidroid.core

enum class LogcatPreset(val label: String, val keyword: String?) {
    CRASH_FATAL("Crash & Fatal (AndroidRuntime)", null),
    ZALO("Zalo", "zalo"),
    AYUGRAM("AyuGram", "ayugram"),
    SHIZUKU("Shizuku", "shizuku"),
    MULTIDROID("MultiDroid", "multidroid"),
    ALL("All Logs", null)
}

/**
 * Clean-room Live Logcat Filter & Crash Report Formatter
 */
object LiveLogcatInspectorEngine {
    fun buildLogcatCommand(preset: LogcatPreset, maxLines: Int = 350): List<String> {
        val base = mutableListOf("logcat", "-d", "-v", "time", "-t", maxLines.toString())
        if (preset == LogcatPreset.CRASH_FATAL) {
            base.add("*:E")
            base.add("AndroidRuntime:E")
        }
        return base
    }

    fun filterLines(rawLog: String, preset: LogcatPreset, customKeyword: String = ""): List<String> {
        return rawLog.lineSequence().filter { line ->
            val matchPreset = preset.keyword?.let { line.contains(it, ignoreCase = true) } ?: true
            val matchCustom = if (customKeyword.isBlank()) true else line.contains(customKeyword, ignoreCase = true)
            matchPreset && matchCustom
        }.toList()
    }
}
