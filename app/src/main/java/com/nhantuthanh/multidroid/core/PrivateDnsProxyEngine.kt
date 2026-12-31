package com.nhantuthanh.multidroid.core

enum class PrivateDnsPreset(val label: String, val mode: String, val hostname: String) {
    ADGUARD("AdGuard DNS", "hostname", "dns.adguard-dns.com"),
    CLOUDFLARE("Cloudflare DNS", "hostname", "1dot1dot1dot1.cloudflare-dns.com"),
    GOOGLE("Google DNS", "hostname", "dns.google"),
    AUTO("Automatic", "opportunistic", ""),
    OFF("Off", "off", "")
}

object PrivateDnsProxyEngine {
    fun nextDnsHostname(profileId: String): String {
        val clean = profileId.trim()
        return if (clean.contains(".")) clean else "$clean.dns.nextdns.io"
    }

    fun applyPrivateDnsCommands(mode: String, hostname: String = ""): List<List<String>> = buildList {
        add(listOf("settings", "put", "global", "private_dns_mode", mode))
        if (mode == "hostname" && hostname.isNotBlank()) {
            add(listOf("settings", "put", "global", "private_dns_specifier", hostname))
        }
    }

    fun setGlobalProxyCommand(hostPort: String?): List<String> =
        if (hostPort.isNullOrBlank()) listOf("settings", "put", "global", "http_proxy", ":0")
        else listOf("settings", "put", "global", "http_proxy", hostPort.trim())
}
