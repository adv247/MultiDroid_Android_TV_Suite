package com.multidroid.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RemovedApp(val packageName: String, val label: String, val removedAt: Long)

/**
 * Go ung dung he thong theo kieu Canta: chi go cho nguoi dung hien tai bang
 * `pm uninstall --user`, giu lai ban goc trong phan vung he thong nen khoi phuc
 * duoc bang `cmd package install-existing`. Khong xoa vinh vien, khong can root.
 */
object SafeDebloatEngine {

    private const val PREFS = "multidroid_safe_debloat"
    private const val KEY_REMOVED = "removed"

    /** Cac goi tuyet doi khong go, neu go se lam hong may. */
    val criticalPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.shell",
        "com.android.providers.settings",
        "com.android.providers.media",
        "com.android.providers.contacts",
        "com.android.providers.telephony",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.keychain",
        "com.android.certinstaller"
    )

    private val safeKeywords = listOf(
        "ads", "adservice", "analytics", "tracking", "telemetry",
        "partner", "recommendation", "retaildemo", "feedback", "survey"
    )

    private val sensitiveKeywords = listOf(
        "launcher", "systemui", "telephony", "phone", "settings", "bluetooth",
        "wifi", "nfc", "keyboard", "inputmethod", "setupwizard", "gms"
    )

    fun uninstallCommand(packageName: String, userId: Int = UserScope.currentUserId()): String =
        "pm uninstall --user $userId $packageName"

    fun restoreCommand(packageName: String, userId: Int = UserScope.currentUserId()): String =
        "cmd package install-existing --user $userId $packageName"

    fun disableCommand(packageName: String, userId: Int = UserScope.currentUserId()): String =
        "pm disable-user --user $userId $packageName"

    fun isBlocked(packageName: String): Boolean = packageName in criticalPackages

    /** Danh gia rui ro theo ten goi, chi mang tinh goi y, khong thay the hieu biet nguoi dung. */
    fun riskFor(packageName: String): RiskTier = when {
        isBlocked(packageName) -> RiskTier.USER
        safeKeywords.any { packageName.contains(it, ignoreCase = true) } -> RiskTier.SAFE
        sensitiveKeywords.any { packageName.contains(it, ignoreCase = true) } -> RiskTier.CAUTION
        else -> RiskTier.CAUTION
    }

    fun riskNote(packageName: String): String = when {
        isBlocked(packageName) -> "Gói lõi của hệ thống, không nên gỡ"
        riskFor(packageName) == RiskTier.SAFE -> "Trùng từ khoá quảng cáo/thống kê, thường gỡ được"
        sensitiveKeywords.any { packageName.contains(it, ignoreCase = true) } ->
            "Có thể ảnh hưởng chức năng hệ thống, cân nhắc trước khi gỡ"
        else -> "Chưa phân loại, gỡ xong nên kiểm tra lại máy"
    }

    suspend fun remove(packageName: String, userId: Int = UserScope.currentUserId()): Result<String> {
        if (isBlocked(packageName)) {
            return Result.failure(
                IllegalStateException("$packageName là gói lõi, đã chặn để tránh hỏng máy.")
            )
        }
        return ShellActionRunner.execute(uninstallCommand(packageName, userId))
    }

    suspend fun restore(packageName: String, userId: Int = UserScope.currentUserId()): Result<String> =
        ShellActionRunner.execute(restoreCommand(packageName, userId))

    // ----------------------------- luu tru -----------------------------

    fun removedApps(context: Context): List<RemovedApp> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REMOVED, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val pkg = item.optString("packageName")
                if (pkg.isBlank()) null else RemovedApp(
                    packageName = pkg,
                    label = item.optString("label", pkg),
                    removedAt = item.optLong("removedAt", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun markRemoved(context: Context, packageName: String, label: String) {
        val current = removedApps(context).filterNot { it.packageName == packageName }
        save(context, current + RemovedApp(packageName, label, System.currentTimeMillis()))
    }

    fun markRestored(context: Context, packageName: String) {
        save(context, removedApps(context).filterNot { it.packageName == packageName })
    }

    private fun save(context: Context, items: List<RemovedApp>) {
        val array = JSONArray()
        items.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("packageName", entry.packageName)
                    put("label", entry.label)
                    put("removedAt", entry.removedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REMOVED, array.toString())
            .apply()
    }
}
