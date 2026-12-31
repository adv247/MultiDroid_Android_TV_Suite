package com.multidroid.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.multidroid.core.AdbTcpClient
import com.multidroid.core.LanScanner
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/**
 * Hop thoai cai APK sang may khac qua ADB TCP: nhap IP, cong, chon APK, xem nhat ky
 * tung buoc. Dung chung cho man hinh chinh va tab He thong.
 */
@Composable
fun AdbTcpInstallDialog(
    onDismiss: () -> Unit,
    onResult: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("5555") }
    var apkUri by remember { mutableStateOf<Uri?>(null) }
    var apkName by remember { mutableStateOf("") }
    var log by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var cleanupCopies by remember { mutableStateOf(true) }
    var scanning by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(listOf<String>()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            apkUri = uri
            apkName = uri.lastPathSegment?.substringAfterLast('/') ?: "app.apk"
        }
    }

    fun append(line: String) {
        scope.launch { log = (log + line + "\n").takeLast(4000) }
    }

    fun scanLan() {
        scope.launch {
            scanning = true
            devices = emptyList()
            append("Đang quét mạng Wi-Fi ở cổng 5555 ...")
            val found = runCatching { LanScanner.scan(5555) }.getOrDefault(emptyList())
            devices = found
            when {
                found.isEmpty() -> append(
                    "Không thấy máy nào mở cổng 5555. Trên máy đích hãy chạy adb tcpip 5555 " +
                        "rồi kiểm tra lại, hoặc nhập IP thủ công."
                )
                else -> {
                    append("Thấy ${found.size} máy: ${found.joinToString(", ")}")
                    if (found.size == 1) {
                        host = found.first().substringBefore(':')
                        port = found.first().substringAfter(':')
                        append("Đã điền sẵn địa chỉ máy tìm thấy.")
                    }
                }
            }
            scanning = false
        }
    }

    fun buildReport(): String = buildString {
        appendLine("=== MultiDroid - nhật ký cài APK qua ADB TCP ===")
        appendLine("Thời gian: " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date()))
        appendLine(
            "Máy chạy app: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} " +
                "(Android ${android.os.Build.VERSION.RELEASE}, API ${android.os.Build.VERSION.SDK_INT})"
        )
        appendLine("Phiên bản app: ${com.multidroid.BuildConfig.VERSION_NAME}")
        appendLine("Bản: ${com.multidroid.BuildConfig.EDITION_NAME}")
        appendLine("Máy đích: ${host.trim().ifBlank { "(chưa nhập)" }}:${port.trim()}")
        appendLine("APK: ${apkName.ifBlank { "(chưa chọn)" }}")
        appendLine("Đang chạy: $busy")
        appendLine("---- nhật ký ----")
        append(log.ifBlank { "(chưa có bước nào)" })
    }

    fun startInstall() {
        val uri = apkUri ?: return
        val safeName = apkName.ifBlank { "app.apk" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
        scope.launch {
            busy = true
            log = ""
            val cached = File(context.cacheDir, "adbpush-$safeName")
            val copied = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(cached).use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Không đọc được tệp APK đã chọn.")
            }
            if (copied.isFailure) {
                busy = false
                onResult(copied.exceptionOrNull()?.message ?: "Lỗi đọc tệp APK")
                return@launch
            }
            AdbTcpClient.installApk(
                context = context,
                host = host.trim(),
                port = port.trim().toIntOrNull() ?: 5555,
                apk = cached,
                cleanupOtherUsers = cleanupCopies,
                onLog = { append(it) }
            ).fold(
                onSuccess = {
                    append(it)
                    onResult(it)
                },
                onFailure = { error ->
                    val detail = buildString {
                        append(error.message ?: "Cài thất bại")
                        var cause = error.cause
                        while (cause != null) {
                            append(" <- ")
                            append(cause.message ?: cause.javaClass.simpleName)
                            cause = cause.cause
                        }
                    }
                    append(detail)
                    onResult(error.message ?: "Cài thất bại")
                }
            )
            busy = false
        }
    }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cài APK sang máy khác",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Máy đích bật ADB qua TCP bằng lệnh adb tcpip 5555, sau đó bấm Cho phép gỡ lỗi USB " +
                        "khi hộp thoại hiện ra. Cổng Wireless debugging Android 11+ dùng TLS nên không dùng được đường RSA này.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("IP máy đích") }
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { value -> port = value.filter { it.isDigit() }.take(5) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Cổng") }
                )
                OutlinedButton(
                    onClick = { scanLan() },
                    enabled = !busy && !scanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (scanning) "Đang quét mạng..." else "Tìm máy trong mạng Wi-Fi")
                }
                devices.forEach { device ->
                    OutlinedButton(
                        onClick = {
                            host = device.substringBefore(':')
                            port = device.substringAfter(':')
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Dùng $device") }
                }
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("application/vnd.android.package-archive")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (apkName.isBlank()) "Chọn APK để cài" else apkName) }
                if (log.isNotBlank()) {
                    Text(
                        text = log,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(buildReport()))
                            onResult("Đã sao chép nhật ký chẩn đoán")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Sao chép nhật ký chẩn đoán") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = cleanupCopies,
                        onCheckedChange = { cleanupCopies = it },
                        enabled = !busy
                    )
                    Text(
                        text = "Chỉ giữ bản ở người dùng chính, tự gỡ bản sao ở Dual Messenger " +
                            "và Secure Folder",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { startInstall() },
                        enabled = !busy && apkUri != null && host.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text(if (busy) "Đang cài..." else "Kết nối & cài") }
                    OutlinedButton(
                        onClick = { if (!busy) onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Đóng") }
                }
            }
        }
    }
}
