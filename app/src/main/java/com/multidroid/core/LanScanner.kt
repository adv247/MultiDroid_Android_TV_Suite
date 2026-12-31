package com.multidroid.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Collections

/**
 * Quet nhanh dai dia chi IPv4 cua mang Wi-Fi hien tai de tim may dang mo cong
 * ADB (mac dinh 5555). Moi dia chi chi thu ket noi TCP trong thoi gian ngan nen
 * khong gay tai mang, va ket qua tra ve theo thu tu so cuoi cua IP.
 */
object LanScanner {

    suspend fun scan(
        port: Int = 5555,
        timeoutMs: Int = 300,
        onFound: (String) -> Unit = {}
    ): List<String> = withContext(Dispatchers.IO) {
        val prefix = localPrefix() ?: return@withContext emptyList<String>()
        val found = coroutineScope {
            (1..254).map { index ->
                async {
                    val ip = "$prefix.$index"
                    val open = runCatching {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(ip, port), timeoutMs)
                            true
                        }
                    }.getOrDefault(false)
                    if (open) {
                        onFound("$ip:$port")
                        "$ip:$port"
                    } else {
                        null
                    }
                }
            }.awaitAll().filterNotNull()
        }
        found.sortedBy { it.substringBefore(':').substringAfterLast('.').toIntOrNull() ?: 0 }
    }

    /** Ba so dau cua dia chi Wi-Fi dang dung, vi du 192.168.1. */
    fun localPrefix(): String? = runCatching {
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .asSequence()
            .filter { iface -> runCatching { iface.isUp && !iface.isLoopback }.getOrDefault(false) }
            .flatMap { iface -> Collections.list(iface.inetAddresses).asSequence() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { address -> address.isSiteLocalAddress }
            ?.hostAddress
            ?.substringBeforeLast('.')
    }.getOrNull()
}
