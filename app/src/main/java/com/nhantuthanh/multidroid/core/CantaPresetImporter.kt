package com.nhantuthanh.multidroid.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Clean-room Canta / UAD-ng Preset Importer (Clipboard JSON or plain text package list)
 * + Batch Force Stop & Clear Cache command generator.
 */
object CantaPresetImporter {
    private val pkgRegex = Regex("\\b(?:com|org|net|io|miui|android)\\.[a-zA-Z0-9_]+(?:\\.[a-zA-Z0-9_]+)+\\b")

    fun parsePackagesFromClipboard(rawText: String): List<String> {
        val result = LinkedHashSet<String>()
        val trimmed = rawText.trim()
        if (trimmed.startsWith("[")) {
            runCatching {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    when (item) {
                        is String -> if (pkgRegex.matches(item)) result.add(item)
                        is JSONObject -> {
                            val pkg = item.optString("id", item.optString("packageName", ""))
                            if (pkgRegex.matches(pkg)) result.add(pkg)
                        }
                    }
                }
            }
        }
        pkgRegex.findAll(trimmed).forEach { result.add(it.value) }
        return result.toList()
    }

    fun buildBatchForceStopAndCacheCommands(packages: List<String>): List<String> {
        val cmds = mutableListOf<String>()
        packages.forEach { pkg ->
            cmds.add("am force-stop $pkg")
            cmds.add("pm clear --cache-only $pkg 2>/dev/null || true")
        }
        cmds.add("pm trim-caches 999999999999")
        return cmds
    }
}
