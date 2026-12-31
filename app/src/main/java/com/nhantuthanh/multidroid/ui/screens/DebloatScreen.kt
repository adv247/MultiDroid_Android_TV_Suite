package com.nhantuthanh.multidroid.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nhantuthanh.multidroid.core.AppDebloatEntry
import com.nhantuthanh.multidroid.core.DebloatPresetRepo
import com.nhantuthanh.multidroid.core.RiskTier
import com.nhantuthanh.multidroid.core.ShellActionRunner
import com.nhantuthanh.multidroid.theme.MdColors
import com.nhantuthanh.multidroid.ui.components.TagChip
import kotlinx.coroutines.launch

private val platformOptions = listOf(
    "all" to "Tất cả",
    "mobile" to "Mobile",
    "tv" to "TV / Box"
)

@Composable
fun DebloatScreen(onResult: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var platform by remember { mutableStateOf("all") }

    val presets = remember(platform) {
        DebloatPresetRepo.defaultPresets.filter {
            platform == "all" || it.platform == platform || it.platform == "both"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            platformOptions.forEach { (key, label) ->
                FilterChip(
                    selected = platform == key,
                    onClick = { platform = key },
                    label = { Text(label) }
                )
            }
        }

        Text(
            text = "${presets.size} gói đề xuất • tắt bằng pm disable-user",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(presets, key = { it.packageName }) { entry ->
                DebloatCard(
                    entry = entry,
                    onDisable = {
                        scope.launch {
                            val cmd = DebloatPresetRepo.buildSafeDisableCommand(entry.packageName)
                            val result = ShellActionRunner.execute(cmd)
                            onResult(result.fold({ "Đã tắt ${entry.label}" }, { it.message ?: "That bai" }))
                        }
                    },
                    onBlockBackground = {
                        scope.launch {
                            val cmd = DebloatPresetRepo.buildBackgroundFirewallCommand(entry.packageName, true)
                            val result = ShellActionRunner.execute(cmd)
                            onResult(result.fold({ "Đã khoá chạy nền ${entry.label}" }, { it.message ?: "That bai" }))
                        }
                    },
                    onCopy = {
                        val cmd = DebloatPresetRepo.buildSafeDisableCommand(entry.packageName)
                        clipboard.setText(AnnotatedString(cmd))
                        onResult("Đã sao chép: $cmd")
                    }
                )
            }
        }
    }
}

@Composable
private fun DebloatCard(
    entry: AppDebloatEntry,
    onDisable: () -> Unit,
    onBlockBackground: () -> Unit,
    onCopy: () -> Unit
) {
    val riskColor = riskColor(entry.risk)
    val riskLabel = when (entry.risk) {
        RiskTier.SAFE -> "An toàn"
        RiskTier.CAUTION -> "Thận trọng"
        RiskTier.USER -> "Tuỳ chọn"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = riskColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TagChip(text = riskLabel, color = riskColor)
            }

            Text(
                text = entry.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDisable) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tắt an toàn")
                }
                TextButton(onClick = onBlockBackground) {
                    Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Khoá nền")
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCopy) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Sao chép lệnh")
                }
            }
        }
    }
}

private fun riskColor(risk: RiskTier): Color = when (risk) {
    RiskTier.SAFE -> MdColors.success
    RiskTier.CAUTION -> MdColors.warning
    RiskTier.USER -> MdColors.danger
}
