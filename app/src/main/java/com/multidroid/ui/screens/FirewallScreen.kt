package com.multidroid.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multidroid.core.AppFirewallEngine
import com.multidroid.data.InstalledApp
import com.multidroid.theme.MdColors
import kotlinx.coroutines.launch

private const val FIREWALL_PREFS = "multidroid_firewall"
private const val FIREWALL_KEY = "blocked"

@Composable
fun FirewallScreen(apps: List<InstalledApp>, onResult: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val prefs = remember { context.getSharedPreferences(FIREWALL_PREFS, android.content.Context.MODE_PRIVATE) }

    var blocked by remember { mutableStateOf(prefs.getStringSet(FIREWALL_KEY, emptySet()) ?: emptySet()) }
    var mode by remember { mutableStateOf(AppFirewallEngine.Mode.BACKGROUND) }
    var query by remember { mutableStateOf("") }

    val visible = remember(apps, query) {
        if (query.isBlank()) apps.take(400)
        else apps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }.take(400)
    }

    fun persist(next: Set<String>) {
        blocked = next
        prefs.edit().putStringSet(FIREWALL_KEY, next).apply()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Firewall theo app",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${blocked.size} app đang bị chặn. Chặn nền dùng AppOps nên không chiếm VPN slot; " +
                        "chặn toàn bộ mạng cần Shizuku chạy bằng root.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppFirewallEngine.Mode.entries.forEach { option ->
                FilterChip(
                    selected = mode == option,
                    onClick = { mode = option },
                    label = { Text(option.label) }
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Tìm ứng dụng") }
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(visible, key = { it.packageName }) { app ->
                val isBlocked = app.packageName in blocked
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = if (isBlocked) MdColors.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            val uid = AppFirewallEngine.uidOf(context, app.packageName)
                            val command = if (uid != null) {
                                AppFirewallEngine.iptablesBlockCommand(uid)
                            } else {
                                AppFirewallEngine.appOpsCommand(app.packageName, true)
                            }
                            clipboard.setText(AnnotatedString(command))
                            onResult("Đã sao chép lệnh cho ${app.label}")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Sao chép lệnh")
                        }
                        Switch(
                            checked = isBlocked,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    val result = if (checked) {
                                        AppFirewallEngine.block(context, app.packageName, mode)
                                    } else {
                                        AppFirewallEngine.unblock(context, app.packageName, mode)
                                    }
                                    result.fold(
                                        onSuccess = {
                                            persist(
                                                if (checked) blocked + app.packageName
                                                else blocked - app.packageName
                                            )
                                            onResult(it)
                                        },
                                        onFailure = { onResult(it.message ?: "Thao tác thất bại") }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
