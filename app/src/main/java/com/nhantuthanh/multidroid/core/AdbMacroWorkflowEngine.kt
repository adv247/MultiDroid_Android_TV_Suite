package com.nhantuthanh.multidroid.core

data class AdbMacroWorkflow(
    val name: String,
    val steps: List<String>
)

object AdbMacroWorkflowEngine {
    val defaultWorkflows = listOf(
        AdbMacroWorkflow("Bảo dưỡng nhanh hàng ngày", listOf("tcpip 5555", "shell pm trim-caches 999999999999", "shell dumpsys battery")),
        AdbMacroWorkflow("Tối ưu Android TV / Box", listOf("shell settings put global private_dns_mode hostname", "shell settings put global private_dns_specifier dns.adguard-dns.com", "shell pm trim-caches 999999999999", "shell svc power stayon true")),
        AdbMacroWorkflow("Kiểm tra Zalo trước khi cài Mod", listOf("devices -l", "shell pm path com.zing.zalo"))
    )
}
