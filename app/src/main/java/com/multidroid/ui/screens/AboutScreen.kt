package com.multidroid.ui.screens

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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multidroid.BuildConfig
import com.multidroid.theme.MdColors
import com.multidroid.theme.MultiDroidThemeOption
import com.multidroid.ui.components.MdSectionCard

private const val REPO_URL = "https://github.com/adv247/MultiDroid_Android_TV_Suite"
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
            .onFailure { onResult(it.message ?: "Không mở được liên kết") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MdSectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp).size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MultiDroid Suite",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Nhà phát triển ${BuildConfig.AUTHOR_TAG} • Bộ công cụ quản trị Android",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { openUrl(REPO_URL) }) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GitHub")
                }
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(REPO_URL))
                    onResult("Đã sao chép liên kết dự án")
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sao chép")
                }
            }
        }

        MdSectionCard {
            SectionTitle(
                icon = Icons.Rounded.Info,
                title = "Thông tin",
                subtitle = "Bản build, tác giả và quyền tính năng"
            )
            InfoGrid(
                listOf(
                    "Phiên bản" to BuildConfig.VERSION_NAME,
                    "Mã build" to BuildConfig.VERSION_CODE.toString(),
                    "Edition" to BuildConfig.EDITION_NAME,
                    "Nhà phát triển" to BuildConfig.AUTHOR_TAG,
                    "Package" to BuildConfig.APPLICATION_ID,
                    "Kiểu build" to if (BuildConfig.DEBUG) "debug" else "release",
                    "TV Leanback" to if (BuildConfig.ENABLE_TV_LEANBACK) "Bật" else "Tắt",
                    "Đa thiết bị" to if (BuildConfig.ENABLE_PRO_MULTI_DEVICE) "Bật" else "Tắt"
                )
            )
        }

        MdSectionCard {
            SectionTitle(
                icon = Icons.Rounded.Person,
                title = "Giao diện",
                subtitle = "Chọn bảng màu (theme) yêu thích"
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
                icon = Icons.Rounded.OpenInNew,
                title = "Công cụ & nguồn mở",
                subtitle = "Các thành phần mà MultiDroid dựa vào"
            )
            LinkRow(
                icon = Icons.Rounded.OpenInNew,
                title = "Shizuku",
                subtitle = "RikkaApps — chạy lệnh shell không cần root",
                onOpen = { openUrl(SHIZUKU_URL) }
            )
            LinkRow(
                icon = Icons.Rounded.OpenInNew,
                title = "libadb-android",
                subtitle = "MuntashirAkon — ADB không dây",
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

/** Hai cot nho gon de nhin duoc nhieu thong tin hon ma khong phai cuon nhieu. */
@Composable
private fun InfoGrid(items: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (label, value) ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MdColors.info,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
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
            modifier = Modifier.padding(10.dp),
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
