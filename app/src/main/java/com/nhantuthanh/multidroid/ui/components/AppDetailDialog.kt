package com.nhantuthanh.multidroid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nhantuthanh.multidroid.core.AppAction
import com.nhantuthanh.multidroid.core.AppActionEngine
import com.nhantuthanh.multidroid.core.ShellActionRunner
import com.nhantuthanh.multidroid.data.InstalledApp
import com.nhantuthanh.multidroid.theme.MdColors

private data class AppActionSpec(
    val action: AppAction,
    val icon: ImageVector,
    val tint: Color
)

/** Dialog chi tiet app voi day du hanh dong quan ly (giong ADB AppControl). */
@Composable
fun AppDetailDialog(
    app: InstalledApp,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onCopyCommand: (String) -> Unit,
    onAction: (AppAction) -> Unit
) {
    var pendingAction by remember { mutableStateOf<AppAction?>(null) }
    val backendLabel = remember { ShellActionRunner.statusLabel() }

    val specs = buildList {
        add(
            AppActionSpec(
                action = if (app.enabled) AppAction.DISABLE else AppAction.ENABLE,
                icon = Icons.Rounded.PowerSettingsNew,
                tint = if (app.enabled) MdColors.warning else MdColors.success
            )
        )
        add(AppActionSpec(AppAction.FORCE_STOP, Icons.Rounded.Stop, MdColors.info))
        add(AppActionSpec(AppAction.CLEAR_CACHE, Icons.Rounded.CleaningServices, MdColors.success))
        add(AppActionSpec(AppAction.BACKUP_APK, Icons.Rounded.SaveAlt, MdColors.info))
        add(AppActionSpec(AppAction.CLEAR_DATA, Icons.Rounded.Storage, MdColors.danger))
        add(AppActionSpec(AppAction.UNINSTALL, Icons.Rounded.Delete, MdColors.danger))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(packageName = app.packageName, size = 56.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            TagChip(
                                text = if (app.isSystem) "He thong" else "Nguoi dung",
                                color = if (app.isSystem) MdColors.systemTag else MdColors.success
                            )
                            TagChip(text = "v${app.versionName}", color = MdColors.info)
                            if (!app.enabled) TagChip(text = "Da tat", color = MdColors.warning)
                        }
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = if (isFavorite) "Bo yeu thich" else "Them yeu thich",
                            tint = if (isFavorite) MdColors.favorite else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Text(
                    text = "Hanh dong",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                specs.chunked(2).forEach { rowSpecs ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowSpecs.forEach { spec ->
                            ActionTile(
                                icon = spec.icon,
                                label = spec.action.label,
                                tint = spec.tint,
                                onClick = {
                                    if (spec.action.destructive) pendingAction = spec.action else onAction(spec.action)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowSpecs.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Text(
                    text = "Backend: $backendLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (backendLabel.startsWith("San sang")) MdColors.success else MdColors.warning
                )
                Text(
                    text = "Lenh vi du: " + AppActionEngine.preview(
                        app.packageName,
                        if (app.enabled) AppAction.DISABLE else AppAction.ENABLE
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onCopyCommand(
                                AppActionEngine.preview(
                                    app.packageName,
                                    if (app.enabled) AppAction.DISABLE else AppAction.ENABLE
                                )
                            )
                        }
                    ) { Text("Sao chep lenh") }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = onDismiss) { Text("Dong") }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }

    val confirming = pendingAction
    if (confirming != null) {
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text("Xac nhan: ${confirming.label}") },
            text = { Text("Thao tac \"${confirming.label}\" voi ${app.label} khong the hoan tac. Tiep tuc?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingAction = null
                    onAction(confirming)
                }) { Text("Dong y") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text("Huy") }
            }
        )
    }
}
