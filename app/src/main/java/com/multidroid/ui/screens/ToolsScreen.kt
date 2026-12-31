package com.multidroid.ui.screens

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multidroid.adb.AutoWifiAdbShizukuEngine
import com.multidroid.adb.ShizukuSelfTestEngine
import com.multidroid.core.PrivateDnsPreset
import com.multidroid.core.ShizukuConnection
import com.multidroid.core.PrivateDnsProxyEngine
import com.multidroid.core.ShellActionRunner
import com.multidroid.core.SystemOptimizeEngine
import com.multidroid.core.VirtualTvRemoteEngine
import com.multidroid.theme.MdColors
import com.multidroid.ui.components.MdSectionCard
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

@Composable
fun ToolsScreen(onResult: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var shizukuReport by remember { mutableStateOf(ShizukuConnection.diagnose(context)) }

    DisposableEffect(Unit) {
        val onReceived = Shizuku.OnBinderReceivedListener {
            shizukuReport = ShizukuConnection.diagnose(context)
        }
        val onDead = Shizuku.OnBinderDeadListener {
            shizukuReport = ShizukuConnection.diagnose(context)
        }
        runCatching {
            Shizuku.addBinderReceivedListener(onReceived)
            Shizuku.addBinderDeadListener(onDead)
        }
        onDispose {
            runCatching {
                Shizuku.removeBinderReceivedListener(onReceived)
                Shizuku.removeBinderDeadListener(onDead)
            }
        }
    }
    val backendHint = remember { ShellActionRunner.statusLabel() }

    fun copy(text: String, message: String) {
        clipboard.setText(AnnotatedString(text))
        onResult(message)
    }

    fun runCommands(commands: List<String>, successMessage: String) {
        scope.launch {
            val result = ShellActionRunner.executeAll(commands)
            onResult(result.fold({ "$successMessage (${it.take(90)})" }, { it.message ?: "That bai" }))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.Bolt,
                    title = "Wi-Fi ADB tự động",
                    subtitle = "Mở cổng 5555 và bật adb_wifi_enabled"
                )
                Text(
                    text = backendHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (backendHint.startsWith("Sẵn sàng")) MdColors.success else MdColors.warning
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val result = AutoWifiAdbShizukuEngine.tryEnableWirelessDebuggingLocally(context)
                        onResult(result.fold({ it }, { it.message ?: "Loi quyen" }))
                    }) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bật ngay")
                    }
                    OutlinedButton(onClick = {
                        copy(
                            AutoWifiAdbShizukuEngine.buildAutoWifiAdbShellScript(context.packageName),
                            "Đã sao chép script Wi-Fi ADB + Shizuku"
                        )
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Script")
                    }
                }
            }
        }

        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Shizuku",
                    subtitle = "Chạy lệnh shell không cần root"
                )
                Text(
                    text = shizukuReport,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val report = ShizukuConnection.diagnose(context)
                        shizukuReport = report
                        onResult(ShizukuConnection.statusShort())
                    }) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kiểm tra")
                    }
                    OutlinedButton(onClick = {
                        val intent = context.packageManager
                            .getLaunchIntentForPackage(ShizukuSelfTestEngine.SHIZUKU_PKG)
                        if (intent == null) {
                            onResult("Chưa cài Shizuku trên thiết bị này")
                        } else {
                            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                .onFailure { onResult(it.message ?: "Không mở được Shizuku") }
                        }
                    }) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mở Shizuku")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val result = ShizukuConnection.requestPermission()
                        shizukuReport = ShizukuConnection.diagnose(context)
                        onResult(
                            result.fold(
                                { "Đã gửi yêu cầu cấp quyền, hãy chọn Cho phép" },
                                { it.message ?: "Không cấp được quyền" }
                            )
                        )
                    }) {
                        Text("Cấp quyền Shizuku")
                    }
                    OutlinedButton(onClick = {
                        copy(ShizukuConnection.START_COMMAND, "Đã sao chép lệnh khởi động Shizuku")
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lệnh khởi động")
                    }
                }
            }
        }

        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.Dns,
                    title = "Private DNS",
                    subtitle = "Chặn quảng cáo cấp hệ thống, áp dụng qua Shizuku"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrivateDnsPreset.entries.forEach { preset ->
                        AssistChip(
                            onClick = {
                                runCommands(
                                    PrivateDnsProxyEngine
                                        .applyPrivateDnsCommands(preset.mode, preset.hostname)
                                        .map { it.joinToString(" ") },
                                    "Đã áp dụng DNS ${preset.label}"
                                )
                            },
                            label = { Text(preset.label) }
                        )
                    }
                }
            }
        }

        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.Cast,
                    title = "Điều khiển TV từ xa",
                    subtitle = "Gửi phím D-Pad tới Android TV / TV Box"
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RemoteKey(Icons.Rounded.KeyboardArrowUp, "Lên") {
                        runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.DPAD_UP), "Đã gửi phím Lên")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RemoteKey(Icons.Rounded.KeyboardArrowLeft, "Trái") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.DPAD_LEFT), "Đã gửi phím Trái")
                        }
                        RemoteKey(Icons.Rounded.Check, "OK") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.DPAD_CENTER), "Đã gửi phím OK")
                        }
                        RemoteKey(Icons.Rounded.KeyboardArrowRight, "Phải") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.DPAD_RIGHT), "Đã gửi phím Phải")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RemoteKey(Icons.Rounded.ArrowBack, "Back") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.BACK), "Đã gửi phím Back")
                        }
                        RemoteKey(Icons.Rounded.KeyboardArrowDown, "Xuống") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.DPAD_DOWN), "Đã gửi phím Xuống")
                        }
                        RemoteKey(Icons.Rounded.Home, "Home") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.multidroid.core.TvRemoteKey.HOME), "Đã gửi phím Home")
                        }
                    }
                }
            }
        }

        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.CleaningServices,
                    title = "Bảo trì & tối ưu",
                    subtitle = "Dọn cache sâu và tăng tần số quét"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        runCommands(SystemOptimizeEngine.buildSdMaidDeepCacheCommands(), "Đã dọn cache sâu")
                    }) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dọn cache")
                    }
                    OutlinedButton(onClick = {
                        runCommands(SystemOptimizeEngine.buildHyperOs120HzCommands(), "Đã bật 120Hz")
                    }) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("120Hz")
                    }
                    OutlinedButton(onClick = {
                        copy(SystemOptimizeEngine.buildSdMaidDeepCacheCommands().joinToString("\n"), "Đã sao chép lệnh dọn cache")
                    }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteKey(icon: ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick) {
        Icon(icon, contentDescription = label)
    }
}

@Composable
fun SectionTitle(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
