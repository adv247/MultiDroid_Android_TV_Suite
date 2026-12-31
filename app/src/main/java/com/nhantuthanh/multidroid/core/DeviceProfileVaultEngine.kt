package com.nhantuthanh.multidroid.core

data class DeviceVaultProfile(
    val friendlyName: String,
    val modelSerial: String,
    val privateDnsHost: String,
    val debloatPresetName: String,
    val backupSchedule: String,
    val notes: String = ""
)

object DeviceProfileVaultEngine {
    private val vault = linkedMapOf<String, DeviceVaultProfile>()

    fun upsert(profile: DeviceVaultProfile) {
        vault[profile.friendlyName] = profile
    }

    fun listAll(): List<DeviceVaultProfile> = vault.values.toList()

    fun remove(friendlyName: String): Boolean = vault.remove(friendlyName) != null

    fun buildApplyCommands(profile: DeviceVaultProfile): List<List<String>> = buildList {
        val dns = profile.privateDnsHost.trim()
        if (dns.isNotBlank()) {
            val resolved = if (dns.contains(".")) dns else "$dns.dns.nextdns.io"
            add(listOf("settings", "put", "global", "private_dns_mode", "hostname"))
            add(listOf("settings", "put", "global", "private_dns_specifier", resolved))
        }
    }
}
