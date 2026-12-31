package com.nhantuthanh.multidroid

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nhantuthanh.multidroid.adb.AutoWifiAdbShizukuEngine
import com.nhantuthanh.multidroid.core.DebloatPresetRepo
import com.nhantuthanh.multidroid.theme.MultiDroidTheme
import com.nhantuthanh.multidroid.theme.MultiDroidThemeOption

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
        val isTelevision = uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION

        setContent {
            var selectedTheme by remember { mutableStateOf(MultiDroidThemeOption.OBSIDIAN_MICA) }
            MultiDroidTheme(option = selectedTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MultiDroidHomeScreen(
                        isTvMode = isTelevision || BuildConfig.ENABLE_TV_LEANBACK,
                        editionName = BuildConfig.EDITION_NAME,
                        currentTheme = selectedTheme,
                        onThemeChange = { selectedTheme = it }
                    )
                }
            }
        }
    }
}

@Composable
fun MultiDroidHomeScreen(
    isTvMode: Boolean,
    editionName: String,
    currentTheme: MultiDroidThemeOption,
    onThemeChange: (MultiDroidThemeOption) -> Unit
) {
    val context = LocalContext.current
    val platformFilter = if (isTvMode) "tv" else "mobile"
    val presets = remember(platformFilter) {
        DebloatPresetRepo.defaultPresets.filter { it.platform == platformFilter || it.platform == "both" }
    }
    var statusMessage by remember { mutableStateOf("San sang Wi-Fi ADB + Shizuku ($editionName)") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "$editionName — ${if (isTvMode) "10-Foot Leanback TV" else "Mobile / Tablet"}", style = MaterialTheme.typography.titleLarge)
        Text(text = statusMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)

        // 3 Locked UI/UX Pro Max + Stitch Theme Switcher
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MultiDroidThemeOption.entries.forEach { opt ->
                FilterChip(
                    selected = opt == currentTheme,
                    onClick = { onThemeChange(opt) },
                    label = { Text(opt.label) }
                )
            }
        }

        // Auto-Enable Wireless ADB & Shizuku Action Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val res = AutoWifiAdbShizukuEngine.tryEnableWirelessDebuggingLocally(context)
                statusMessage = res.fold(onSuccess = { it }, onFailure = { it.message ?: "Loi quyen" })
            }) {
                Text("Bat Wi-Fi ADB Tu Dong")
            }
            OutlinedButton(onClick = {
                val script = AutoWifiAdbShizukuEngine.buildAutoWifiAdbShellScript(context.packageName)
                statusMessage = "Da chuan bi Shell Shizuku + Wi-Fi ADB (${script.lines().size} lenh)"
            }) {
                Text("Kich hoat Shizuku")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "${entry.label} [${entry.risk}]", style = MaterialTheme.typography.titleMedium)
                        Text(text = entry.packageName, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                statusMessage = "Safe Disable: ${DebloatPresetRepo.buildSafeDisableCommand(entry.packageName)}"
                            }) { Text("Tat an toan") }
                            OutlinedButton(onClick = {
                                statusMessage = "Firewall: ${DebloatPresetRepo.buildBackgroundFirewallCommand(entry.packageName, true)}"
                            }) { Text("Khoa chay nen") }
                        }
                    }
                }
            }
        }
    }
}
