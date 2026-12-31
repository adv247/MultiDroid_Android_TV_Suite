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
 * trong cung mang mo dia chi (hoac quet ma QR) de tai va cai dat.
 * Khong can ADB, khong can cap quyen.
 */
object WifiApkServer {

    data class Session(val url: String, val fileName: String, val ip: String, val port: Int)

    @Volatile
    var downloadCount: Int = 0
        private set

    @Volatile
    var lastClient: String? = null
        private set

    /** Nhan thong bao tung luot tai de hop thoai hien thi tien trinh. */
    @Volatile
    var listener: ((String) -> Unit)? = null

    private var serverSocket: ServerSocket? = null
    private var worker: Thread? = null
    private var servedFile: File? = null
    private var sessionUrl: String? = null

    fun isRunning(): Boolean = serverSocket?.isClosed == false

    fun currentUrl(): String? = sessionUrl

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
                downloadCount = 0
                lastClient = null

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

                val url = "http://$ip:${server.localPort}/$safeName"
                sessionUrl = url
                Session(url = url, fileName = safeName, ip = ip, port = server.localPort)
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
        var sent = 0L
        file.inputStream().use { source ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = source.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, read)
                sent += read
            }
        }
        output.flush()
        if (sent >= file.length()) {
            downloadCount += 1
            val peer = runCatching { client.inetAddress.hostAddress }.getOrNull()
            lastClient = peer
            listener?.invoke(
                "Đã gửi ${file.name} (${sent / 1024} KB) cho ${peer ?: "máy khác"}"
            )
        }
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        worker = null
        sessionUrl = null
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
