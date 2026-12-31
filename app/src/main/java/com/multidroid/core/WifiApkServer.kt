package com.multidroid.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections

/**
 * Chia se file APK qua Wi-Fi: mo mot HTTP server nho tren may nay, may khac
 * trong cung mang mo dia chi hien thi de tai va cai dat. Khong can ADB, khong can cap quyen.
 */
object WifiApkServer {

    data class Session(val url: String, val fileName: String, val ip: String, val port: Int)

    private var serverSocket: ServerSocket? = null
    private var worker: Thread? = null
    private var servedFile: File? = null

    fun isRunning(): Boolean = serverSocket?.isClosed == false

    fun currentUrl(): String? = null

    suspend fun start(context: Context, uri: Uri, fileName: String): Result<Session> =
        withContext(Dispatchers.IO) {
            runCatching {
                stop()
                val safeName = fileName.ifBlank { "app.apk" }.substringAfterLast('/')
                val target = File(context.cacheDir, "wifi-share-$safeName")
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Không đọc được tệp đã chọn.")
                input.use { source ->
                    FileOutputStream(target).use { sink -> source.copyTo(sink) }
                }
                if (target.length() < 2048L) {
                    throw IllegalStateException("Tệp quá nhỏ, có thể không phải APK hợp lệ.")
                }

                val ip = localIpv4()
                    ?: throw IllegalStateException("Không tìm thấy địa chỉ Wi-Fi. Hãy bật Wi-Fi rồi thử lại.")
                val server = ServerSocket(0)
                serverSocket = server
                servedFile = target

                worker = Thread {
                    while (!server.isClosed) {
                        val client = runCatching { server.accept() }.getOrNull() ?: break
                        runCatching { serve(client, target) }
                        runCatching { client.close() }
                    }
                }.apply {
                    isDaemon = true
                    start()
                }

                Session(
                    url = "http://$ip:${server.localPort}/$safeName",
                    fileName = safeName,
                    ip = ip,
                    port = server.localPort
                )
            }
        }

    private fun serve(client: Socket, file: File) {
        val reader = client.getInputStream().bufferedReader()
        reader.readLine()
        var header = reader.readLine()
        while (!header.isNullOrBlank()) {
            header = reader.readLine()
        }
        val output = client.getOutputStream()
        val head = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: application/vnd.android.package-archive\r\n")
            append("Content-Length: ${file.length()}\r\n")
            append("Content-Disposition: attachment; filename=\"${file.name}\"\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(head.toByteArray())
        file.inputStream().use { it.copyTo(output) }
        output.flush()
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        worker = null
        runCatching { servedFile?.delete() }
        servedFile = null
    }

    private fun localIpv4(): String? = runCatching {
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .asSequence()
            .filter { iface -> runCatching { iface.isUp && !iface.isLoopback }.getOrDefault(false) }
            .flatMap { iface -> Collections.list(iface.inetAddresses).asSequence() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull { address -> address.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()
}
