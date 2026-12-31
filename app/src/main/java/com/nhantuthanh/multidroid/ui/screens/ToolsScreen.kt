package com.nhantuthanh.multidroid.ui.screens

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
import com.nhantuthanh.multidroid.adb.AutoWifiAdbShizukuEngine
import com.nhantuthanh.multidroid.adb.ShizukuSelfTestEngine
import com.nhantuthanh.multidroid.core.PrivateDnsPreset
import com.nhantuthanh.multidroid.core.PrivateDnsProxyEngine
import com.nhantuthanh.multidroid.core.ShellActionRunner
import com.nhantuthanh.multidroid.core.SystemOptimizeEngine
import com.nhantuthanh.multidroid.core.VirtualTvRemoteEngine
import com.nhantuthanh.multidroid.theme.MdColors
import com.nhantuthanh.multidroid.ui.components.MdSectionCard
import kotlinx.coroutines.launch

@Composable
fun ToolsScreen(onResult: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var shizukuReport by remember { mutableStateOf(ShizukuSelfTestEngine.runSelfTest(context).summary) }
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
                    title = "Wi-Fi ADB tu dong",
                    subtitle = "Mo cong 5555 va bat adb_wifi_enabled"
                )
                Text(
                    text = backendHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (backendHint.startsWith("San sang")) MdColors.success else MdColors.warning
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val result = AutoWifiAdbShizukuEngine.tryEnableWirelessDebuggingLocally(context)
                        onResult(result.fold({ it }, { it.message ?: "Loi quyen" }))
                    }) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bat ngay")
                    }
                    OutlinedButton(onClick = {
                        copy(
                            AutoWifiAdbShizukuEngine.buildAutoWifiAdbShellScript(context.packageName),
                            "Da sao chep script Wi-Fi ADB + Shizuku"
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
                    subtitle = "Backend chay lenh shell khong can root"
                )
                Text(
                    text = shizukuReport,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val report = ShizukuSelfTestEngine.runSelfTest(context)
                        shizukuReport = report.summary
                        onResult(report.summary)
                    }) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kiem tra")
                    }
                    OutlinedButton(onClick = {
                        val intent = context.packageManager
                            .getLaunchIntentForPackage(ShizukuSelfTestEngine.SHIZUKU_PKG)
                        if (intent == null) {
                            onResult("Chua cai Shizuku tren thiet bi nay")
                        } else {
                            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                .onFailure { onResult(it.message ?: "Khong mo duoc Shizuku") }
                        }
                    }) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mo Shizuku")
                    }
                }
            }
        }

        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.Dns,
                    title = "Private DNS",
                    subtitle = "Chan quang cao cap he thong, ap dung qua Shizuku"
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
                                    "Da ap dung DNS ${preset.label}"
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
                    title = "Dieu khien TV tu xa",
                    subtitle = "Gui phim D-Pad toi Android TV / TV Box"
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RemoteKey(Icons.Rounded.KeyboardArrowUp, "Len") {
                        runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.DPAD_UP), "Da gui phim Len")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RemoteKey(Icons.Rounded.KeyboardArrowLeft, "Trai") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.DPAD_LEFT), "Da gui phim Trai")
                        }
                        RemoteKey(Icons.Rounded.Check, "OK") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.DPAD_CENTER), "Da gui phim OK")
                        }
                        RemoteKey(Icons.Rounded.KeyboardArrowRight, "Phai") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.DPAD_RIGHT), "Da gui phim Phai")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RemoteKey(Icons.Rounded.ArrowBack, "Back") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.BACK), "Da gui phim Back")
                        }
                        RemoteKey(Icons.Rounded.KeyboardArrowDown, "Xuong") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.DPAD_DOWN), "Da gui phim Xuong")
                        }
                        RemoteKey(Icons.Rounded.Home, "Home") {
                            runCommands(VirtualTvRemoteEngine.keyEventCommand(com.nhantuthanh.multidroid.core.TvRemoteKey.HOME), "Da gui phim Home")
                        }
                    }
                }
            }
        }

        item {
            MdSectionCard {
                SectionTitle(
                    icon = Icons.Rounded.CleaningServices,
                    title = "Bao tri & toi uu",
                    subtitle = "Don cache sau va tang tan so quet"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        runCommands(SystemOptimizeEngine.buildSdMaidDeepCacheCommands(), "Da don cache sau")
                    }) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Don cache")
                    }
                    OutlinedButton(onClick = {
                        runCommands(SystemOptimizeEngine.buildHyperOs120HzCommands(), "Da bat 120Hz")
                    }) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("120Hz")
                    }
                    OutlinedButton(onClick = {
                        copy(SystemOptimizeEngine.buildSdMaidDeepCacheCommands().joinToString("\n"), "Da sao chep lenh don cache")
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
