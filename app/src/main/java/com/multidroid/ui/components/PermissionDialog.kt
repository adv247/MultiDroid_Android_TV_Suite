package com.multidroid.ui.components

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.multidroid.core.ShellActionRunner
import com.multidroid.theme.MdColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Quan ly quyen cua mot ung dung: xem quyen da cap va cap / thu hoi bang pm grant - pm revoke.
 */
@Composable
fun PermissionDialog(
    packageName: String,
    label: String,
    onDismiss: () -> Unit,
    onResult: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadToken by remember { mutableStateOf(0) }
    var permissions by remember { mutableStateOf<List<Pair<String, Boolean>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadToken) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val info = context.packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                val requested = info.requestedPermissions ?: emptyArray()
                requested
                    .filter { it.startsWith("android.permission.") }
                    .distinct()
                    .sorted()
                    .map { permission ->
                        permission to (
                            context.packageManager.checkPermission(permission, packageName) ==
                                PackageManager.PERMISSION_GRANTED
                            )
                    }
            }
        }
        result.fold(
            onSuccess = { permissions = it },
            onFailure = { error = it.message ?: "Không đọc được danh sách quyền" }
        )
        loading = false
    }

    fun toggle(permission: String, granted: Boolean) {
        val command = if (granted) {
            "pm revoke $packageName $permission"
        } else {
            "pm grant $packageName $permission"
        }
        scope.launch {
            ShellActionRunner.execute(command).fold(
                onSuccess = {
                    onResult(if (granted) "Đã thu hồi quyền" else "Đã cấp quyền")
                    reloadToken += 1
                },
                onFailure = { onResult(it.message ?: "Thao tác quyền thất bại") }
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.8f),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quyền ứng dụng",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng")
                    }
                }

                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.padding(12.dp))
                }
                val issue = error
                if (issue != null) {
                    Text(
                        text = issue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MdColors.danger
                    )
                }
                if (!loading && permissions.isEmpty() && issue == null) {
                    Text(
                        text = "Ứng dụng không khai báo quyền hệ thống nào.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(permissions, key = { it.first }) { entry ->
                        val permission = entry.first
                        val granted = entry.second
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = permission.removePrefix("android.permission."),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (granted) "Đã cấp" else "Chưa cấp",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (granted) MdColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { toggle(permission, granted) }) {
                                Text(if (granted) "Thu hồi" else "Cấp")
                            }
                        }
                    }
                }

                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Đóng")
                }
            }
        }
    }
}
