package com.nhantuthanh.multidroid.core

data class DeviceDiagnosticSummary(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val batteryPercent: Int,
    val shizukuStatus: String,
    val thirdPartyPackages: List<String>
)

object FullDeviceDiagnosticReportEngine {
    fun toMarkdown(d: DeviceDiagnosticSummary): String = buildString {
        appendLine("# BAO CAO TONG HOP THIET BI — MULTIDROID v2.2")
        appendLine("- **Thiet bi:** ${d.manufacturer} ${d.model}")
        appendLine("- **Android:** ${d.androidVersion} (API ${d.sdkInt})")
        appendLine("- **Pin:** ${d.batteryPercent}% | **Shizuku:** ${d.shizukuStatus}")
        appendLine("- **Ung dung ben thu 3:** ${d.thirdPartyPackages.size}")
        appendLine()
        d.thirdPartyPackages.sorted().forEach { appendLine("- `$it`") }
    }
}
