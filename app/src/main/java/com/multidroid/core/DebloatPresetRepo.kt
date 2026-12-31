package com.multidroid.core

import org.json.JSONArray
import org.json.JSONObject

enum class RiskTier { SAFE, CAUTION, USER }

data class AppDebloatEntry(
    val packageName: String,
    val label: String,
    val risk: RiskTier,
    val platform: String,
    val note: String
)

object DebloatPresetRepo {
    val defaultPresets = listOf(
        AppDebloatEntry("com.miui.msa.global", "MIUI System Ads", RiskTier.SAFE, "mobile", "Quang cao he thong Xiaomi/HyperOS"),
        AppDebloatEntry("com.miui.analytics", "Xiaomi Analytics", RiskTier.SAFE, "mobile", "Gui du lieu thong ke nen"),
        AppDebloatEntry("com.google.android.partnersetup", "Partner Setup", RiskTier.SAFE, "both", "Thiet lap doi tac OEM"),
        AppDebloatEntry("com.google.android.tvrecommendations", "TV Recommendations", RiskTier.SAFE, "tv", "Goi y quang cao tren man hinh chinh Android TV"),
        AppDebloatEntry("com.google.android.videos", "Google Play Movies", RiskTier.SAFE, "tv", "Co the tat an toan tren TV Box"),
        AppDebloatEntry("com.android.retaildemo", "Retail Demo Mode", RiskTier.SAFE, "tv", "Che do trung bay cua hang")
    )

    fun buildSafeDisableCommand(packageName: String, userId: Int = UserScope.currentUserId()): String =
        "pm disable-user --user $userId $packageName"

    fun buildSafeEnableCommand(packageName: String, userId: Int = UserScope.currentUserId()): String =
        "pm enable --user $userId $packageName"

    fun buildBackgroundFirewallCommand(packageName: String, block: Boolean): String =
        "cmd appops set $packageName RUN_ANY_IN_BACKGROUND ${if (block) "ignore" else "allow"}"

    fun buildPlayStoreInstallCommand(
        apkRemotePath: String,
        userId: Int = UserScope.currentUserId()
    ): String =
        "pm install -r --user $userId -i com.android.vending \"$apkRemotePath\""

    fun exportRollbackJson(disabledPackages: List<String>): String {
        val root = JSONObject()
        root.put("suite", "MultiDroid_Android_TV_Suite")
        root.put("version", "1.1.0")
        val arr = JSONArray()
        disabledPackages.forEach { arr.put(it) }
        root.put("restore_packages", arr)
        return root.toString(2)
    }
}
