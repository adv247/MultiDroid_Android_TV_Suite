package com.nhantuthanh.multidroid.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nhantuthanh.multidroid.BuildConfig
import com.nhantuthanh.multidroid.theme.MdColors
import com.nhantuthanh.multidroid.theme.MultiDroidThemeOption
import com.nhantuthanh.multidroid.ui.components.MdSectionCard

private const val TELEGRAM_URL = "https://t.me/NhanTuThanh"
private const val SHIZUKU_URL = "https://github.com/RikkaApps/Shizuku"
private const val LIBADB_URL = "https://github.com/MuntashirAkon/libadb-android"

@Composable
fun AboutScreen(
    currentTheme: MultiDroidThemeOption,
    onThemeChange: (MultiDroidThemeOption) -> Unit,
    onResult: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { onResult(it.message ?: "Khong mo duoc lien ket") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MdSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp).size(30.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NhanTuThanh",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@NhanTuThanh • MultiDroid Suite",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { openUrl(TELEGRAM_URL) }) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Telegram")
                }
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(TELEGRAM_URL))
                    onResult("Da sao chep lien ket Telegram")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sao chep")
                }
            }
        }

        MdSectionCard {
            SectionTitle(
                icon = Icons.Rounded.OpenInNew,
                title = "Thong tin phan mem",
                subtitle = "Build dang chay tren thiet bi"
            )
            InfoRow("Phien ban", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            InfoRow("Edition", BuildConfig.EDITION_NAME)
            InfoRow("Package", BuildConfig.APPLICATION_ID)
            InfoRow("Build type", if (BuildConfig.DEBUG) "debug" else "release")
            InfoRow("TV Leanback", if (BuildConfig.ENABLE_TV_LEANBACK) "Bat" else "Tat")
            InfoRow("Da thiet bi", if (BuildConfig.ENABLE_PRO_MULTI_DEVICE) "Bat" else "Tat")
        }

        MdSectionCard {
            SectionTitle(
                icon = Icons.Rounded.Person,
                title = "Giao dien",
                subtitle = "Chon bang mau (theme) yeu thich"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MultiDroidThemeOption.entries.forEach { option ->
                    FilterChip(
                        selected = option == currentTheme,
                        onClick = { onThemeChange(option) },
                        label = { Text(option.shortLabel) }
                    )
                }
            }
        }

        MdSectionCard {
            SectionTitle(
                icon = Icons.Rounded.Send,
                title = "Cong cu & nguon mo",
                subtitle = "Cac thanh phan ma MultiDroid dua vao"
            )
            LinkRow(
                icon = Icons.Rounded.OpenInNew,
                title = "Shizuku",
                subtitle = "RikkaApps — chay lenh shell khong can root",
                onOpen = { openUrl(SHIZUKU_URL) }
            )
            LinkRow(
                icon = Icons.Rounded.OpenInNew,
                title = "libadb-android",
                subtitle = "MuntashirAkon — ADB khong day",
                onOpen = { openUrl(LIBADB_URL) }
            )
            Text(
                text = "Jetpack Compose • Material 3 • Kotlin",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.padding(bottom = 4.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MdColors.info
        )
    }
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onOpen: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onOpen),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = shape
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
