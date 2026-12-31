package com.nhantuthanh.multidroid.core

object SystemOptimizeEngine {
    fun buildSdMaidDeepCacheCommands(): List<String> = listOf(
        "pm trim-caches 999999999999",
        "rm -rf /sdcard/Android/data/*/cache/* 2>/dev/null || true"
    )

    fun buildHyperOs120HzCommands(): List<String> = listOf(
        "settings put system min_refresh_rate 120",
        "settings put system peak_refresh_rate 120",
        "settings put system user_refresh_rate 120"
    )
}
