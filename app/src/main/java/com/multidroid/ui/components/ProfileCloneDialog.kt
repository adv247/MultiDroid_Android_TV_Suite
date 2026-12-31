package com.multidroid.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.multidroid.core.ProfileClone
import com.multidroid.core.ProfileCloneEngine
import com.multidroid.core.ProfileUser
import com.multidroid.theme.MdColors
import kotlinx.coroutines.launch

/**
 * Liet ke cac goi dang nam o nhieu nguoi dung (Dual Messenger, Secure Folder,
 * work profile) va cho go tung ban sao. Day la cach don cac ban sao da sinh ra
 * truoc khi app cai dung --user.
 */
@Composable
fun ProfileCloneDialog(
    onDismiss: () -> Unit,
    onResult: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var clones by remember { mutableStateOf(listOf<ProfileClone>()) }
    var users by remember { mutableStateOf(listOf<ProfileUser>()) }
    var busy by remember { mutableStateOf(false) }

    suspend fun load() {
        loading = true
        error = null
        ProfileCloneEngine.listUsers().onSuccess { users = it }
        ProfileCloneEngine.findClones().fold(
            onSuccess = { clones = it },
            onFailure = { error = it.message ?: "Không đọc được danh sách gói" }
        )
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Bản sao giữa các người dùng",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Danh sách app do bạn cài mà đang có mặt ở nhiều người dùng, " +
                        "ví dụ Dual Messenger hoặc Secure Folder. Gỡ ở profile không dùng " +
                        "sẽ xóa bản sao đó, app ở người dùng còn lại không bị ảnh hưởng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "  Đang quét người dùng và gói đã cài ...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                val problem = error
                if (problem != null) {
                    Text(
                        text = problem,
                        style = MaterialTheme.typography.bodySmall,
                        color = MdColors.danger
                    )
                }
                if (!loading && problem == null) {
                    Text(
                        text = if (clones.isEmpty()) {
                            "Không thấy bản sao nào. Mỗi app chỉ nằm ở một người dùng."
                        } else {
                            "${clones.size} gói đang nằm ở từ hai người dùng trở lên"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                clones.forEach { clone ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = clone.packageName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            clone.userIds.forEach { userId ->
                                val label = users.firstOrNull { it.id == userId }?.name
                                    ?: "user $userId"
                                OutlinedButton(
                                    enabled = !busy,
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            ProfileCloneEngine
                                                .removeFromUser(clone.packageName, userId)
                                                .fold(
                                                    onSuccess = {
                                                        onResult("Đã gỡ ${clone.packageName} khỏi $label")
                                                    },
                                                    onFailure = {
                                                        onResult(it.message ?: "Không gỡ được bản sao")
                                                    }
                                                )
                                            load()
                                            busy = false
                                        }
                                    }
                                ) { Text("Gỡ khỏi $label") }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { scope.launch { load() } },
                        enabled = !loading && !busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Quét lại") }
                    OutlinedButton(
                        onClick = { if (!busy) onDismiss() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Đóng") }
                }
            }
        }
    }
}
