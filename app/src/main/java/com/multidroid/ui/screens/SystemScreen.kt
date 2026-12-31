package com.multidroid.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.multidroid.core.ApkInstaller
import com.multidroid.core.DeviceInfoRow
import com.multidroid.core.ProcessEntry
import com.multidroid.core.ShellActionRunner
import com.multidroid.core.SystemOps
import com.multidroid.core.WifiApkServer
import com.multidroid.theme.MdColors
import com.multidroid.ui.components.AdbTcpInstallDialog
import com.multidroid.ui.components.ConsoleDialog
import com.multidroid.ui.components.MdSectionCard
import com.multidroid.ui.components.TagChip
import kotlinx.coroutines.launch

/**
 * Man hinh He thong: thong tin thiet bi, do phan giai/DPI, chup man hinh,
 * logcat, bang lenh va cai dat APK.
 */
@Composable
fun SystemScreen(onResult: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var info by remember { mutableStateOf<List<DeviceInfoRow>>(emptyList()) }
    var infoLoading by remember { mutableStateOf(false) }
    var infoError by remember { mutableStateOf<String?>(null) }

    var processes by remember { mutableStateOf<List<ProcessEntry>>(emptyList()) }
    var processLoading by remember { mutableStateOf(false) }
    var processError by remember { mutableStateOf<String?>(null) }

    var screenshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var showConsole by remember { mutableStateOf(false) }
    var shareSession by remember { mutableStateOf<WifiApkServer.Session?>(null) }
    val clipboard = LocalClipboardManager.current
    var showLogcat by remember { mutableStateOf(false) }
    var showAdbDialog by remember { mutableStateOf(false) }

    fun loadInfo() {
        if (infoLoading) return
        infoLoading = true
        infoError = null
        scope.launch {
            ShellActionRunner.execute(SystemOps.INFO_COMMAND).fold(
                onSuccess = { info = SystemOps.parseInfo(it) },
                onFailure = { infoError = it.message ?: "Không đọc được thông tin thiết bị" }
            )
            infoLoading = false
        }
    }

    fun loadProcesses() {
        if (processLoading) return
        processLoading = true
        processError = null
        scope.launch {
            ShellActionRunner.execute(SystemOps.PROCESS_COMMAND).fold(
                onSuccess = { processes = SystemOps.parseProcesses(it) },
                onFailure = { processError = it.message ?: "Không đọc được danh sách tiến trình" }
            )
            processLoading = false
        }
    }

    fun runCommands(commands: List<String>, label: String) {
        scope.launch {
            ShellActionRunner.executeAll(commands).fold(
                onSuccess = { onResult("$label: ${it.take(160)}") },
                onFailure = { onResult(it.message ?: "$label thất bại") }
            )
        }
    }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                ApkInstaller.install(context, uri).fold(
                    onSuccess = { onResult(it) },
                    onFailure = { onResult(it.message ?: "Cài đặt thất bại") }
                )
            }
        }
    }

    val apkSharePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "multidroid.apk"
                WifiApkServer.start(context, uri, name).fold(
                    onSuccess = { shareSession = it },
                    onFailure = { onResult(it.message ?: "Không mở được chia sẻ Wi-Fi") }
                )
            }
        }
    }

    LaunchedEffect(Unit) { loadInfo() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MdSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Smartphone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Thông tin thiết bị",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { loadInfo() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại")
                }
            }
            if (infoLoading && info.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Đang đọc thông tin...", style = MaterialTheme.typography.bodySmall)
                }
            }
            val error = infoError
            if (error != null && info.isEmpty()) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MdColors.danger
                )
            }
            info.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(130.dp)
                    )
                    Text(
                        text = row.value,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        MdSectionCard {
            Text(
                text = "Độ phân giải & DPI",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Đổi kích thước hiển thị bằng wm size / wm density, dùng khi giao diện TV bị phóng to hoặc app không vừa màn hình.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SystemOps.displayPresets.forEach { preset ->
                    AssistChip(
                        onClick = { runCommands(preset.commands, preset.label) },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
            OutlinedButton(onClick = { runCommands(SystemOps.displayReset, "Khôi phục hiển thị") }) {
                Text("Khôi phục mặc định")
            }
        }

        MdSectionCard {
            Text(
                text = "Màn hình & nhật ký",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            ShellActionRunner.execute(SystemOps.SCREENSHOT_COMMAND).fold(
                                onSuccess = { raw ->
                                    val decoded = runCatching {
                                        val bytes = Base64.decode(
                                            raw.filterNot { it.isWhitespace() },
                                            Base64.DEFAULT
                                        )
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    }.getOrNull()
                                    if (decoded != null) {
                                        screenshot = decoded.asImageBitmap()
                                    } else {
                                        onResult("Không giải mã được ảnh chụp màn hình")
                                    }
                                },
                                onFailure = { onResult(it.message ?: "Chụp màn hình thất bại") }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chụp màn hình")
                }
                Button(
                    onClick = { showLogcat = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Logcat")
                }
            }
            OutlinedButton(
                onClick = { showConsole = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Bảng lệnh ADB")
            }
        }

        MdSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MdColors.info,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Tiến trình",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { loadProcesses() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại")
                }
            }
            if (processLoading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            }
            val processIssue = processError
            if (processIssue != null) {
                Text(text = processIssue, style = MaterialTheme.typography.bodySmall, color = MdColors.danger)
            }
            if (processes.isEmpty() && processError == null && !processLoading) {
                Text(
                    text = "Bấm tải lại để xem tiến trình đang chạy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            processes.take(40).forEach { process ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = process.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                        Text(
                            text = "PID ${process.pid} • ${process.user}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            ShellActionRunner.execute(SystemOps.killCommand(process.pid)).fold(
                                onSuccess = { onResult("Đã dừng ${process.name}") },
                                onFailure = { onResult(it.message ?: "Không dừng được tiến trình") }
                            )
                            loadProcesses()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Dừng tiến trình",
                            tint = MdColors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (processes.size > 40) {
                Text(
                    text = "Đang hiển thị 40 trong ${processes.size} tiến trình.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        MdSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.InstallMobile,
                    contentDescription = null,
                    tint = MdColors.success,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cài đặt APK",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Chọn file .apk trong máy để cài, không cần cáp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Chọn APK để cài")
            }
            OutlinedButton(
                onClick = { apkSharePicker.launch(arrayOf("application/vnd.android.package-archive")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Chia sẻ APK qua Wi-Fi")
            }
            Text(
                text = "Máy khác trong cùng mạng mở địa chỉ hiện ra để tải và cài, không cần cáp hay ADB.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { showAdbDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cài sang máy khác (ADB TCP)")
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    val shot = screenshot
    if (shot != null) {
        Dialog(onDismissRequest = { screenshot = null }) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Image(
                    bitmap = shot,
                    contentDescription = "Ảnh chụp màn hình",
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }

    if (showConsole) {
        ConsoleDialog(onDismiss = { showConsole = false })
    }

    if (showLogcat) {
        LogcatDialog(
            onDismiss = { showLogcat = false },
            onResult = onResult
        )
    }

    if (showAdbDialog) {
        AdbTcpInstallDialog(
            onDismiss = { showAdbDialog = false },
            onResult = onResult
        )
    }

    val session = shareSession
    if (session != null) {
        Dialog(onDismissRequest = {
            WifiApkServer.stop()
            shareSession = null
        }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Chia sẻ qua Wi-Fi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Trên máy khác trong cùng mạng, mở địa chỉ sau rồi tải và cài:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = session.url,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MdColors.info
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(session.url))
                                onResult("Đã sao chép địa chỉ chia sẻ")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Sao chép") }
                        OutlinedButton(
                            onClick = {
                                WifiApkServer.stop()
                                shareSession = null
                                onResult("Đã dừng chia sẻ")
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Dừng") }
                    }
                }
            }
        }
    }
}
