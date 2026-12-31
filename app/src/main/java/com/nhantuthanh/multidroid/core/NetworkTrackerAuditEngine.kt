package com.nhantuthanh.multidroid.core

data class NetworkAuditSnapshot(
    val privateDnsMode: String,
    val privateDnsHostname: String,
    val httpProxy: String,
    val vpnActive: Boolean,
    val openSocketsPreview: String
)

object NetworkTrackerAuditEngine {
    fun buildAuditSnapshot(dnsMode: String, dnsHost: String, proxy: String, connectivityDump: String, socketsRaw: String): NetworkAuditSnapshot {
        val vpnOn = connectivityDump.contains("VPN", ignoreCase = true) || connectivityDump.contains("tun0", ignoreCase = true)
        return NetworkAuditSnapshot(
            privateDnsMode = dnsMode.trim().ifEmpty { "default" },
            privateDnsHostname = dnsHost.trim().ifEmpty { "-" },
            httpProxy = proxy.trim().ifEmpty { "none" },
            vpnActive = vpnOn,
            openSocketsPreview = socketsRaw.trim()
        )
    }
}
