package com.nhantuthanh.multidroid.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Hop thoai Thong tin tac gia chuan hoa dong bo theo ban Desktop (image_5ad4b6.png).
 */
@Composable
fun AuthorInfoDialog(
    editionTitle: String = "MultiDroid Android & TV Suite v1.2",
    subtitle: String = "Kotlin Jetpack Compose • Android & TV",
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    val telegramUrl = "https://t.me/NhanTuThanh"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Thông tin tác giả — MultiDroid", style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = editionTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                HorizontalDivider()
                Text(text = "Tác giả:  @NhanTuThanh", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(text = "Telegram: $telegramUrl", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(telegramUrl))
                    context.startActivity(intent)
                }) { Text("Mở Telegram") }

                FilledTonalButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Telegram", telegramUrl))
                    onCopied()
                }) { Text("Sao chép Link") }

                OutlinedButton(onClick = onDismiss) { Text("Đóng") }
            }
        }
    )
}
