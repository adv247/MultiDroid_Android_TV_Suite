package com.multidroid.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.multidroid.core.CantaPresetImporter
import com.multidroid.core.RiskTier
import com.multidroid.core.SafeDebloatEngine
import com.multidroid.core.UadEntry
import com.multidroid.core.UadListRepository
import com.multidroid.data.InstalledApp
import com.multidroid.theme.MdColors
import com.multidroid.ui.components.TagChip
import kotlinx.coroutines.launch

@Composable
fun SafeDebloatScreen(apps: List<InstalledApp>, onResult: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var query by remember { mutableStateOf("") }
    var removed by remember { mutableStateOf(SafeDebloatEngine.removedApps(context)) }
    var pending by remember { mutableStateOf<InstalledApp?>(null) }
    var importedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    var source by remember { mutableStateOf(DebloatSource.DEVICE) }
    var removalFilter by remember { mutableStateOf("All") }
    var uad by remember { mutableStateOf<Map<String, UadEntry>>(emptyMap()) }

    LaunchedEffect(Unit) {
        uad = UadListRepository.load(context)
    }

    val removedNames = removed.map { it.packageName }.toSet()
    val visible = remember(apps, query, importedPackages, source, uad, removedNames, removalFilter) {
        val priority = mapOf("Recommended" to 0, "Advanced" to 1, "Expert" to 2, "Unsafe" to 3)
        apps.filter { app ->
            val matchQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchImport = importedPackages.isEmpty() || app.packageName in importedPackages
            val baseMatch = matchQuery && matchImport && (app.isSystem || app.packageName in removedNames)
            if (source == DebloatSource.UAD) {
                val entry = uad[app.packageName]
                baseMatch && entry != null &&
                    (removalFilter == "All" || entry.removal == removalFilter)
            } else {
                baseMatch
            }
        }.sortedBy { app ->
            val entry = uad[app.packageName]
            if (source == DebloatSource.UAD && entry != null) priority[entry.removal] ?: 4 else 0
        }.take(300)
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
                    text = "Gỡ app hệ thống an toàn",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Kiểu Canta: chỉ gỡ cho người dùng hiện tại bằng pm uninstall --user, " +
                        "bản gốc vẫn nằm trong phân vùng hệ thống nên khôi phục được bất cứ lúc nào. " +
                        "Gói lõi bị chặn tự động. Chuyển sang Chuẩn UAD để xem đánh giá của " +
                        "Universal Debloat List cho ứng dụng đang cài trên máy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val text = clipboard.getText()?.text.orEmpty()
                        val parsed = CantaPresetImporter.parsePackagesFromClipboard(text)
                        importedPackages = parsed.toSet()
                        onResult(
                            if (parsed.isEmpty()) "Không thấy tên gói nào trong bộ nhớ tạm"
                            else "Đã nạp ${parsed.size} gói từ danh sách Canta/UAD"
                        )
                    }) { Text("Nạp danh sách Canta/UAD") }
                    if (importedPackages.isNotEmpty()) {
                        TextButton(onClick = { importedPackages = emptySet() }) { Text("Bỏ lọc") }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DebloatSource.entries.forEach { option ->
                FilterChip(
                    selected = source == option,
                    onClick = { source = option },
                    label = { Text(option.label) }
                )
            }
        }

        if (source == DebloatSource.UAD) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uadRiskFilters.forEach { (key, label) ->
                    FilterChip(
                        selected = removalFilter == key,
                        onClick = { removalFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Tìm ứng dụng hệ thống") }
        )

        if (removed.isNotEmpty()) {
            Text(
                text = "Đã gỡ (${removed.size}) - chạm để khôi phục",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            removed.take(6).forEach { entry ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Text(
                                entry.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = {
                            scope.launch {
                                SafeDebloatEngine.restore(entry.packageName).fold(
                                    onSuccess = {
                                        SafeDebloatEngine.markRestored(context, entry.packageName)
                                        removed = SafeDebloatEngine.removedApps(context)
                                        onResult("Đã khôi phục ${entry.label}")
                                    },
                                    onFailure = { onResult(it.message ?: "Khôi phục thất bại") }
                                )
                            }
                        }) { Text("Khôi phục") }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(visible, key = { it.packageName }) { app ->
                val uadEntry = if (source == DebloatSource.UAD) uad[app.packageName] else null
                val risk = if (uadEntry != null) {
                    UadListRepository.riskOf(uadEntry.removal)
                } else {
                    SafeDebloatEngine.riskFor(app.packageName)
                }
                val riskLabel = if (uadEntry != null) {
                    UadListRepository.removalLabel(uadEntry.removal)
                } else {
                    riskLabelFor(risk)
                }
                val riskNote = if (uadEntry != null) {
                    val description = uadEntry.description.ifBlank { "Universal Debloat List không có mô tả" }
                    "$description • UAD ${uadEntry.removal} • ${uadEntry.list}"
                } else {
                    SafeDebloatEngine.riskNote(app.packageName)
                }
                val blockedPackage = SafeDebloatEngine.isBlocked(app.packageName)
                val isRemoved = app.packageName in removedNames
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = riskColorFor(risk),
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
                            TagChip(text = riskLabel, color = riskColorFor(risk))
                        }
                        Text(
                            text = riskNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { pending = app },
                                enabled = !blockedPackage && !isRemoved
                            ) {
                                Text(if (isRemoved) "Đã gỡ" else "Gỡ an toàn")
                            }
                            if (isRemoved) {
                                TextButton(onClick = {
                                    scope.launch {
                                        SafeDebloatEngine.restore(app.packageName).fold(
                                            onSuccess = {
                                                SafeDebloatEngine.markRestored(context, app.packageName)
                                                removed = SafeDebloatEngine.removedApps(context)
                                                onResult("Đã khôi phục ${app.label}")
                                            },
                                            onFailure = { onResult(it.message ?: "Khôi phục thất bại") }
                                        )
                                    }
                                }) { Text("Khôi phục") }
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                clipboard.setText(
                                    AnnotatedString(
                                        SafeDebloatEngine.uninstallCommand(app.packageName)
                                    )
                                )
                                onResult("Đã sao chép lệnh gỡ ${app.label}")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Sao chép lệnh")
                            }
                        }
                    }
                }
            }
        }
    }

    val confirm = pending
    if (confirm != null) {
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Gỡ ${confirm.label}?") },
            text = {
                Text(
                    "Chỉ gỡ cho người dùng hiện tại. Bản gốc vẫn còn trong hệ thống, " +
                        "khôi phục lại được bằng nút Khôi phục.\n\n${confirm.packageName}"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = confirm
                    pending = null
                    scope.launch {
                        SafeDebloatEngine.remove(target.packageName).fold(
                            onSuccess = {
                                SafeDebloatEngine.markRemoved(context, target.packageName, target.label)
                                removed = SafeDebloatEngine.removedApps(context)
                                onResult("Đã gỡ ${target.label}")
                            },
                            onFailure = { onResult(it.message ?: "Gỡ thất bại") }
                        )
                    }
                }) { Text("Gỡ") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Huỷ") }
            }
        )
    }
}

private val uadRiskFilters = listOf(
    "All" to "Tất cả",
    "Recommended" to "Nên gỡ",
    "Advanced" to "Cần kinh nghiệm",
    "Expert" to "Chuyên gia",
    "Unsafe" to "Không an toàn"
)

private enum class DebloatSource(val label: String) {
    DEVICE("Thiết bị"),
    UAD("Chuẩn UAD")
}

private fun riskColorFor(risk: RiskTier) = when (risk) {
    RiskTier.SAFE -> MdColors.success
    RiskTier.CAUTION -> MdColors.warning
    RiskTier.USER -> MdColors.danger
}

private fun riskLabelFor(risk: RiskTier) = when (risk) {
    RiskTier.SAFE -> "An toàn"
    RiskTier.CAUTION -> "Thận trọng"
    RiskTier.USER -> "Gói lõi"
}
