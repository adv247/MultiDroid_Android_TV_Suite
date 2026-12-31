package com.multidroid.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.multidroid.core.WifiApkServer

/**
 * Hop thoai chia se APK qua Wi-Fi: ma QR de may khac quet, dia chi tai truc tiep,
 * va nhat ky tung luot tai de biet may kia da nhan tep hay chua.
 */
@Composable
fun WifiShareDialog(
    session: WifiApkServer.Session,
    onStop: () -> Unit,
    onResult: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var events by remember { mutableStateOf(listOf<String>()) }
    var downloadCount by remember { mutableStateOf(WifiApkServer.downloadCount) }

    DisposableEffect(session.url) {
        WifiApkServer.listener = { line ->
            events = (events + line).takeLast(6)
            downloadCount = WifiApkServer.downloadCount
        }
        onDispose { WifiApkServer.listener = null }
    }

    val qr = remember(session.url) { qrBitmap(session.url, 480) }

    Dialog(onDismissRequest = onStop) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cài APK qua Wi-Fi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Máy khác trong cùng mạng quét mã QR hoặc mở địa chỉ bên dưới, " +
                        "tải tệp về rồi bấm cài. Không cần cáp và không cần bật gỡ lỗi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (qr != null) {
                    Image(
                        bitmap = qr,
                        contentDescription = "Mã QR để tải APK",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(200.dp)
                    )
                }
                Text(
                    text = session.url,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Tệp: ${session.fileName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Máy này phát ở ${session.ip} cổng ${session.port}. " +
                        "Nếu máy kia không mở được, kiểm tra hai máy đang chung một mạng Wi-Fi " +
                        "và điểm phát sóng không bật cô lập thiết bị.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(session.url))
                            onResult("Đã sao chép địa chỉ tải APK")
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Sao chép liên kết") }
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier.weight(1f)
                    ) { Text("Dừng chia sẻ") }
                }
                Text(
                    text = if (downloadCount == 0) {
                        "Chưa có máy nào tải tệp."
                    } else {
                        "Đã phục vụ $downloadCount lượt tải."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                events.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Tao ma QR tu dia chi tai, tra ve null neu thiet bi khong tao duoc. */
private fun qrBitmap(text: String, size: Int) = runCatching {
    val hints = mapOf(
        com.google.zxing.EncodeHintType.MARGIN to 1,
        com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"
    )
    val matrix = com.google.zxing.qrcode.QRCodeWriter()
        .encode(text, com.google.zxing.BarcodeFormat.QR_CODE, size, size, hints)
    val pixels = IntArray(matrix.width * matrix.height)
    var index = 0
    for (y in 0 until matrix.height) {
        for (x in 0 until matrix.width) {
            pixels[index++] = if (matrix.get(x, y)) {
                android.graphics.Color.BLACK
            } else {
                android.graphics.Color.WHITE
            }
        }
    }
    android.graphics.Bitmap
        .createBitmap(pixels, matrix.width, matrix.height, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}.getOrNull()
