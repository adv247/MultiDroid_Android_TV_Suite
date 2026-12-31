package com.nhantuthanh.multidroid.core

data class AppBundleProfile(
    val name: String,
    val packagePaths: List<String>
)

object AppBundleInstallerProfilesEngine {
    val defaultProfiles = listOf(
        AppBundleProfile("Bộ App Cơ Bản (Điện thoại mới)", emptyList()),
        AppBundleProfile("Bộ Android TV / Google TV Box", emptyList()),
        AppBundleProfile("Bộ Tiện ích Shizuku + Canta + Hail", emptyList())
    )

    fun isSplitArchive(path: String): Boolean {
        val lower = path.lowercase()
        return lower.endsWith(".xapk") || lower.endsWith(".apks") || lower.endsWith(".apkm")
    }
}
