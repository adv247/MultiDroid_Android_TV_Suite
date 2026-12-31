package com.nhantuthanh.multidroid.core

data class SystemSettingsSnapshot(
    val fontScale: String = "1.0",
    val screenOffTimeoutMs: String = "60000",
    val defaultIme: String = "",
    val windowAnimScale: String = "1.0",
    val transitionAnimScale: String = "1.0",
    val animatorDurationScale: String = "1.0",
    val privateDnsMode: String = "opportunistic",
    val privateDnsSpecifier: String = ""
)

object SystemSettingsSnapshotEngine {
    fun buildRestoreCommands(s: SystemSettingsSnapshot): List<List<String>> = buildList {
        if (s.fontScale.isNotBlank()) add(listOf("settings", "put", "system", "font_scale", s.fontScale))
        if (s.screenOffTimeoutMs.isNotBlank()) add(listOf("settings", "put", "system", "screen_off_timeout", s.screenOffTimeoutMs))
        if (s.windowAnimScale.isNotBlank()) add(listOf("settings", "put", "global", "window_animation_scale", s.windowAnimScale))
        if (s.transitionAnimScale.isNotBlank()) add(listOf("settings", "put", "global", "transition_animation_scale", s.transitionAnimScale))
        if (s.animatorDurationScale.isNotBlank()) add(listOf("settings", "put", "global", "animator_duration_scale", s.animatorDurationScale))
        if (s.defaultIme.isNotBlank()) {
            add(listOf("ime", "enable", s.defaultIme))
            add(listOf("ime", "set", s.defaultIme))
        }
        if (s.privateDnsMode.isNotBlank()) add(listOf("settings", "put", "global", "private_dns_mode", s.privateDnsMode))
        if (s.privateDnsSpecifier.isNotBlank()) add(listOf("settings", "put", "global", "private_dns_specifier", s.privateDnsSpecifier))
    }
}
