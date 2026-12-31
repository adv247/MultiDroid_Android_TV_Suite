package com.multidroid.core

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec

/**
 * Client ADB toi gian chay tren Android: ket noi TCP toi adbd cua may khac,
 * xac thuc bang khoa RSA (may dich hien hop thoai "Cho phep go loi USB"),
 * day APK bang giao thuc sync roi cai bang pm install.
 *
 * Chi hoat dong khi adbd cua may dich dang lang nghe TCP khong TLS, tuc che do
 * `adb tcpip 5555`. Cong Wireless debugging cua Android 11+ dung TLS + SPAKE2
 * nen khong dung duoc duong RSA nay.
 */
object AdbTcpClient {

    private const val A_CNXN = 0x4e584e43
    private const val A_AUTH = 0x48545541
    private const val A_OPEN = 0x4e45504f
    private const val A_OKAY = 0x59414b4f
    private const val A_CLSE = 0x45534c43
    private const val A_WRTE = 0x45545257
    private const val A_STLS = 0x534c5453

    private const val AUTH_TOKEN = 1
    private const val AUTH_SIGNATURE = 2
    private const val AUTH_RSAPUBLICKEY = 3

    private const val MAX_PAYLOAD = 64 * 1024
    private const val SYNCMODE_MODE = 33188 // 0100644

    data class Packet(val cmd: Int, val arg0: Int, val arg1: Int, val data: ByteArray)

    /** Ket noi toi may dich, xac thuc, day APK va cai dat. */
    suspend fun installApk(
        context: Context,
        host: String,
        port: Int,
        apk: File,
        cleanupOtherUsers: Boolean = true,
        onLog: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (host.isBlank()) throw IllegalStateException("Chưa nhập địa chỉ IP máy đích.")
            if (port !in 1..65535) throw IllegalStateException("Cổng không hợp lệ.")
            if (!apk.exists() || apk.length() < 1024) throw IllegalStateException("Tệp APK không hợp lệ.")

            val keyPair = loadOrCreateKeyPair(context)
            onLog("Đang kết nối $host:$port ...")
            val socket = Socket()
            socket.connect(InetSocketAddress(host, port), 10_000)
            socket.soTimeout = 180_000

            socket.use { raw ->
                val input = DataInputStream(raw.getInputStream())
                val output: OutputStream = raw.getOutputStream()

                val chunkSize = handshake(input, output, keyPair, onLog)

                val remotePath = "/data/local/tmp/" +
                    apk.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                onLog("Đang đẩy ${apk.name} (${apk.length() / 1024} KB) sang máy đích ...")
                pushFile(input, output, apk, remotePath, chunkSize, onLog)
                onLog("Đã đẩy tệp. Đang cài đặt ...")

                val targetUser = shell(input, output, "am get-current-user").trim().toIntOrNull() ?: 0
                onLog("Máy đích đang ở người dùng $targetUser, chỉ cài cho người dùng này.")
                var installOutput = shell(input, output, "pm install -r --user $targetUser $remotePath")
                if (!isInstallSuccess(installOutput)) {
                    onLog("pm install chưa nhận tham số --user, thử lại bằng cmd package install.")
                    installOutput = shell(
                        input, output,
                        "cmd package install -r --user $targetUser $remotePath"
                    )
                }
                shell(input, output, "rm -f $remotePath")
                if (!isInstallSuccess(installOutput)) {
                    throw IllegalStateException(
                        "Máy đích báo cài thất bại: " +
                            installOutput.ifBlank { "(không có phản hồi)" }
                    )
                }

                var cleaned = 0
                val packageName = runCatching {
                    context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)?.packageName
                }.getOrNull()
                if (packageName == null) {
                    onLog("Không đọc được tên gói trong APK nên bỏ qua bước kiểm tra bản sao.")
                } else {
                    onLog("Kiểm tra gói $packageName trên từng người dùng của máy đích ...")
                    val others = listUsers(input, output)
                        .filter { it != targetUser }
                        .filter { uid ->
                            shell(input, output, "pm list packages --user $uid $packageName")
                                .contains(packageName)
                        }
                    if (others.isEmpty()) {
                        onLog("Đã kiểm tra: chỉ có ở người dùng $targetUser.")
                    } else {
                        onLog("Có bản sao ở người dùng: ${others.joinToString(", ")}")
                        if (cleanupOtherUsers) {
                            others.forEach { uid ->
                                val removed = shell(
                                    input, output,
                                    "pm uninstall --user $uid $packageName"
                                )
                                if (removed.contains("Success", ignoreCase = true)) {
                                    cleaned += 1
                                    onLog("Đã gỡ khỏi người dùng $uid.")
                                } else {
                                    onLog(
                                        "Không gỡ được ở người dùng $uid: " +
                                            removed.ifBlank { "(không có phản hồi)" }
                                    )
                                }
                            }
                        } else {
                            onLog("Đang tắt dọn bản sao nên giữ nguyên các bản ở người dùng khác.")
                        }
                    }
                }
                "Cài thành công trên $host:$port" +
                    if (cleaned > 0) ", đã gỡ $cleaned bản sao" else ""
            }
        }
    }

    // ----------------------------- handshake -----------------------------

    private fun handshake(
        input: DataInputStream,
        output: OutputStream,
        keyPair: KeyPair,
        onLog: (String) -> Unit
    ): Int {
        sendPacket(output, A_CNXN, 0x01000000, MAX_PAYLOAD, "host::\u0000".toByteArray())
        var sentPublicKey = false

        while (true) {
            val packet = readPacket(input)
            when (packet.cmd) {
                A_AUTH -> when (packet.arg0) {
                    AUTH_TOKEN -> {
                        if (packet.data.isEmpty()) {
                            throw IllegalStateException("Máy đích gửi token rỗng, không ký được.")
                        }
                        sendPacket(output, A_AUTH, AUTH_SIGNATURE, 0, signToken(keyPair, packet.data))
                    }
                    AUTH_RSAPUBLICKEY -> {
                        if (sentPublicKey) {
                            throw IllegalStateException(
                                "Máy đích từ chối khoá. Vào Cài đặt > Tuỳ chọn nhà phát triển > " +
                                    "Bỏ uỷ quyền gỡ lỗi USB trên máy đích rồi thử lại."
                            )
                        }
                        sendPacket(output, A_AUTH, AUTH_RSAPUBLICKEY, 0, adbPublicKeyPayload(keyPair))
                        sentPublicKey = true
                        onLog("Đã gửi khoá RSA. Trên máy đích hãy bấm Cho phép gỡ lỗi USB.")
                    }
                    else -> throw IllegalStateException("Kiểu xác thực không hỗ trợ: ${packet.arg0}")
                }
                A_CNXN -> {
                    onLog("Đã xác thực và kết nối máy đích.")
                    val deviceMax = if (packet.arg1 > 0) packet.arg1 else MAX_PAYLOAD
                    return minOf(MAX_PAYLOAD, maxOf(deviceMax, 4096))
                }
                A_STLS -> throw IllegalStateException(
                    "Máy đích yêu cầu TLS của Wireless debugging (Android 11+), " +
                        "cần ghép cặp SPAKE2 nên không dùng khoá RSA được. " +
                        "Hãy bật ADB qua TCP bằng lệnh adb tcpip 5555 trên máy đích rồi thử lại."
                )
                else -> throw IllegalStateException("Gói không mong đợi: ${cmdName(packet.cmd)}")
            }
        }
    }

    // ----------------------------- stream -----------------------------

    private fun openStream(input: DataInputStream, output: OutputStream, localId: Int, service: String): Int {
        sendPacket(output, A_OPEN, localId, 0, (service + "\u0000").toByteArray())
        while (true) {
            val packet = readPacket(input)
            if (packet.cmd == A_OKAY && packet.arg1 == localId) return packet.arg0
            if (packet.cmd == A_CLSE && packet.arg1 == localId) {
                throw IllegalStateException("Máy đích đóng kênh $service.")
            }
        }
    }

    private fun writeStream(
        input: DataInputStream,
        output: OutputStream,
        localId: Int,
        remoteId: Int,
        data: ByteArray,
        chunkSize: Int
    ) {
        var offset = 0
        while (offset < data.size) {
            val size = minOf(chunkSize, data.size - offset)
            val chunk = data.copyOfRange(offset, offset + size)
            sendPacket(output, A_WRTE, localId, remoteId, chunk)
            offset += size
            awaitOkay(input, output, localId)
        }
    }

    private fun awaitOkay(input: DataInputStream, output: OutputStream, localId: Int) {
        while (true) {
            val packet = readPacket(input)
            when {
                packet.cmd == A_OKAY && packet.arg1 == localId -> return
                packet.cmd == A_WRTE && packet.arg1 == localId -> {
                    // Du lieu den som (vi du log lenh shell) - xac nhan va bo qua.
                    sendPacket(output, A_OKAY, localId, packet.arg0, ByteArray(0))
                }
                packet.cmd == A_CLSE && packet.arg1 == localId ->
                    throw IllegalStateException("Máy đích đóng kênh giữa lúc truyền dữ liệu.")
            }
        }
    }

    // ----------------------------- sync push -----------------------------

    private fun pushFile(
        input: DataInputStream,
        output: OutputStream,
        localFile: File,
        remotePath: String,
        chunkSize: Int,
        onLog: (String) -> Unit
    ) {
        val localId = 1
        val remoteId = openStream(input, output, localId, "sync:")

        val spec = "$remotePath,$SYNCMODE_MODE".toByteArray()
        var pending = ByteArrayOutputStream()
        pending.write(syncRequest("SEND", spec.size))
        pending.write(spec)

        localFile.inputStream().use { stream ->
            val buffer = ByteArray(chunkSize)
            var sent = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                pending.write(syncRequest("DATA", read))
                pending.write(buffer, 0, read)
                sent += read
                if (pending.size() >= chunkSize * 8) {
                    writeStream(input, output, localId, remoteId, pending.toByteArray(), chunkSize)
                    pending = ByteArrayOutputStream()
                    onLog("Đã gửi ${sent / 1024} KB ...")
                }
            }
        }
        pending.write(syncRequest("DONE", 0))
        writeStream(input, output, localId, remoteId, pending.toByteArray(), chunkSize)

        val response = readSyncResponse(input, output, localId)
        if (!response.startsWith("OKAY")) {
            throw IllegalStateException("Máy đích từ chối nhận tệp: ${response.ifBlank { "không rõ lỗi" }}")
        }
        sendPacket(output, A_CLSE, localId, remoteId, ByteArray(0))
    }

    private fun readSyncResponse(input: DataInputStream, output: OutputStream, localId: Int): String {
        val collected = ByteArrayOutputStream()
        while (collected.size() < 8) {
            val packet = readPacket(input)
            when {
                packet.cmd == A_WRTE && packet.arg1 == localId -> {
                    collected.write(packet.data)
                    sendPacket(output, A_OKAY, localId, packet.arg0, ByteArray(0))
                }
                packet.cmd == A_CLSE && packet.arg1 == localId ->
                    throw IllegalStateException("Máy đích đóng kênh trước khi xác nhận tệp.")
            }
        }
        val bytes = collected.toByteArray()
        val id = String(bytes, 0, 4)
        if (id == "OKAY") return "OKAY"
        val message = if (bytes.size > 8) String(bytes, 8, bytes.size - 8) else ""
        return "FAIL: $message"
    }

    private fun syncRequest(id: String, length: Int): ByteArray =
        ByteBuffer.allocate(8)
            .order(ByteOrder.LITTLE_ENDIAN)
            .put(id.toByteArray())
            .putInt(length)
            .array()

    // ----------------------------- shell -----------------------------

    private fun isInstallSuccess(output: String): Boolean =
        output.contains("Success", ignoreCase = true)

    /** Danh sach id nguoi dung tren may dich, doc tu pm list users. */
    private fun listUsers(input: DataInputStream, output: OutputStream): List<Int> {
        val text = shell(input, output, "pm list users")
        return Regex("UserInfo\\{(\\d+):").findAll(text)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .distinct()
            .toList()
    }

    private fun shell(input: DataInputStream, output: OutputStream, command: String): String {
        val localId = 2
        val remoteId = openStream(input, output, localId, "shell:$command")
        val collected = ByteArrayOutputStream()
        while (true) {
            val packet = readPacket(input)
            when {
                packet.cmd == A_WRTE && packet.arg1 == localId -> {
                    collected.write(packet.data)
                    sendPacket(output, A_OKAY, localId, packet.arg0, ByteArray(0))
                }
                packet.cmd == A_CLSE && packet.arg1 == localId -> return collected.toString("UTF-8").trim()
            }
        }
    }

    // ----------------------------- packet io -----------------------------

    private fun sendPacket(output: OutputStream, cmd: Int, arg0: Int, arg1: Int, payload: ByteArray) {
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(cmd)
        header.putInt(arg0)
        header.putInt(arg1)
        header.putInt(payload.size)
        header.putInt(checksum(payload))
        header.putInt(cmd.inv())
        output.write(header.array())
        if (payload.isNotEmpty()) output.write(payload)
        output.flush()
    }

    private fun readPacket(input: DataInputStream): Packet {
        val header = ByteArray(24)
        input.readFully(header)
        val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
        val cmd = buffer.int
        val arg0 = buffer.int
        val arg1 = buffer.int
        val length = buffer.int
        val data = ByteArray(if (length > 0) length else 0)
        if (data.isNotEmpty()) input.readFully(data)
        return Packet(cmd, arg0, arg1, data)
    }

    private fun checksum(data: ByteArray): Int {
        var sum = 0
        for (byte in data) sum += byte.toInt() and 0xFF
        return sum
    }

    private fun cmdName(cmd: Int): String = when (cmd) {
        A_CNXN -> "CNXN"
        A_AUTH -> "AUTH"
        A_OPEN -> "OPEN"
        A_OKAY -> "OKAY"
        A_CLSE -> "CLSE"
        A_WRTE -> "WRTE"
        A_STLS -> "STLS"
        else -> "0x${Integer.toHexString(cmd)}"
    }

    // ----------------------------- crypto -----------------------------

    private fun loadOrCreateKeyPair(context: Context): KeyPair {
        val prefs = context.getSharedPreferences("multidroid_adb_key", Context.MODE_PRIVATE)
        val privateKey = prefs.getString("private", null)
        val publicKey = prefs.getString("public", null)
        if (privateKey != null && publicKey != null) {
            val restored = runCatching {
                val factory = KeyFactory.getInstance("RSA")
                val priv = factory.generatePrivate(
                    PKCS8EncodedKeySpec(Base64.decode(privateKey, Base64.NO_WRAP))
                )
                val pub = factory.generatePublic(
                    X509EncodedKeySpec(Base64.decode(publicKey, Base64.NO_WRAP))
                )
                KeyPair(pub, priv)
            }.getOrNull()
            if (restored != null) return restored
        }
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(2048)
        val created = generator.generateKeyPair()
        prefs.edit()
            .putString("private", Base64.encodeToString(created.private.encoded, Base64.NO_WRAP))
            .putString("public", Base64.encodeToString(created.public.encoded, Base64.NO_WRAP))
            .apply()
        return created
    }

    private fun signToken(keyPair: KeyPair, token: ByteArray): ByteArray {
        val signature = Signature.getInstance("SHA1withRSA")
        signature.initSign(keyPair.private)
        signature.update(token)
        return signature.sign()
    }

    private fun adbPublicKeyPayload(keyPair: KeyPair): ByteArray {
        val publicKey = keyPair.public as RSAPublicKey
        val encoded = encodeAdbPublicKey(publicKey)
        val base64 = Base64.encodeToString(encoded, Base64.NO_WRAP)
        return "$base64 multidroid@android\u0000".toByteArray()
    }

    /**
     * Dinh dang ANDROID_PUBKEY ma adbd mong doi: so tu 32-bit little-endian cua
     * words, n0inv, modulus, rr va so mu cong khai.
     */
    private fun encodeAdbPublicKey(publicKey: RSAPublicKey): ByteArray {
        val modulus = publicKey.modulus
        val words = (modulus.bitLength() + 31) / 32
        val r32 = BigInteger.ONE.shiftLeft(32)
        val n0inv = r32.subtract(modulus.mod(r32).modInverse(r32)).mod(r32)
        val rr = BigInteger.ONE.shiftLeft(words * 64).mod(modulus)

        val buffer = ByteBuffer.allocate(4 + 4 + words * 4 + words * 4 + 4)
            .order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(words)
        buffer.putInt(n0inv.toLong().toInt())
        putLittleEndianWords(buffer, modulus, words)
        putLittleEndianWords(buffer, rr, words)
        buffer.putInt(publicKey.publicExponent.toInt())
        return buffer.array()
    }

    private fun putLittleEndianWords(buffer: ByteBuffer, value: BigInteger, words: Int) {
        val raw = value.toByteArray()
        val fixed = ByteArray(words * 4)
        val usable = if (raw.size > fixed.size) raw.copyOfRange(raw.size - fixed.size, raw.size) else raw
        System.arraycopy(usable, 0, fixed, fixed.size - usable.size, usable.size)
        for (index in 0 until words) {
            val start = fixed.size - (index + 1) * 4
            val word = ((fixed[start].toInt() and 0xFF) shl 24) or
                ((fixed[start + 1].toInt() and 0xFF) shl 16) or
                ((fixed[start + 2].toInt() and 0xFF) shl 8) or
                (fixed[start + 3].toInt() and 0xFF)
            buffer.putInt(word)
        }
    }
}
