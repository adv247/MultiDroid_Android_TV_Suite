package com.nhantuthanh.multidroid.core

data class DeviceStateSnapshot(
    val timestamp: String,
    val model: String,
    val thirdPartyPackages: Set<String>,
    val disabledPackages: Set<String>,
    val settings: Map<String, String>
)

data class SnapshotDiffResult(
    val addedPackages: List<String>,
    val removedPackages: List<String>,
    val newlyDisabled: List<String>,
    val reEnabled: List<String>,
    val changedSettings: Map<String, Pair<String, String>>
)

object DeviceSnapshotDiffEngine {
    fun diff(before: DeviceStateSnapshot, after: DeviceStateSnapshot): SnapshotDiffResult {
        val added = (after.thirdPartyPackages - before.thirdPartyPackages).sorted()
        val removed = (before.thirdPartyPackages - after.thirdPartyPackages).sorted()
        val newDis = (after.disabledPackages - before.disabledPackages).sorted()
        val reEn = (before.disabledPackages - after.disabledPackages).sorted()
        val allKeys = (before.settings.keys + after.settings.keys).sorted()
        val changed = linkedMapOf<String, Pair<String, String>>()
        for (k in allKeys) {
            val v1 = before.settings[k] ?: ""
            val v2 = after.settings[k] ?: ""
            if (v1 != v2) changed[k] = v1 to v2
        }
        return SnapshotDiffResult(added, removed, newDis, reEn, changed)
    }

    fun toMarkdown(diff: SnapshotDiffResult): String = buildString {
        appendLine("# BAO CAO SO SANH BIEN DONG THIET BI — MULTIDROID v2.3")
        appendLine("- **App cai moi:** ${diff.addedPackages.size}")
        appendLine("- **App da go:** ${diff.removedPackages.size}")
        appendLine("- **Thay doi cau hinh:** ${diff.changedSettings.size}")
    }
}
