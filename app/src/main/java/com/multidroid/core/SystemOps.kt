package com.multidroid.core

/** Mot dong thong tin thiet bi hien thi trong man hinh He thong. */
data class DeviceInfoRow(val label: String, val value: String)

/** Mot tien trinh dang chay tren thiet bi. */
data class ProcessEntry(val pid: String, val user: String, val name: String)

/** Mot muc dat do phan giai / DPI. */
data class DisplayPreset(val label: String, val commands: List<String>)

/**
 * Cac lenh shell va ham phan tich dung cho man hinh He thong
 * (thong tin thiet bi, do phan giai, tien trinh, logcat, chup man hinh).
 */
object SystemOps {

    const val INFO_COMMAND =
        "echo '@@model'; getprop ro.product.model; " +
            "echo '@@device'; getprop ro.product.device; " +
            "echo '@@android'; getprop ro.build.version.release; " +
            "echo '@@sdk'; getprop ro.build.version.sdk; " +
            "echo '@@patch'; getprop ro.build.version.security_patch; " +
            "echo '@@abi'; getprop ro.product.cpu.abi; " +
            "echo '@@size'; wm size; " +
            "echo '@@density'; wm density; " +
            "echo '@@mem'; cat /proc/meminfo; " +
            "echo '@@storage'; df /data"

    private val labels = mapOf(
        "model" to "Thiết bị",
        "device" to "Tên mã",
        "android" to "Phiên bản Android",
        "sdk" to "API",
        "patch" to "Bản vá bảo mật",
        "abi" to "Kiến trúc CPU",
        "size" to "Độ phân giải",
        "density" to "Mật độ điểm ảnh",
        "mem" to "Bộ nhớ RAM",
        "storage" to "Lưu trữ /data"
    )

    private val order = listOf("model", "device", "android", "sdk", "patch", "abi", "size", "density", "mem", "storage")

    fun parseInfo(raw: String): List<DeviceInfoRow> {
        val values = HashMap<String, String>()
        var current: String? = null
        var buffer = StringBuilder()
        fun flush() {
            val key = current
            if (key != null) values[key] = buffer.toString().trim()
            buffer = StringBuilder()
        }
        for (line in raw.lines()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("@@")) {
                flush()
                current = trimmed.removePrefix("@@").trim()
            } else if (current != null) {
                if (buffer.isNotEmpty()) buffer.append('\n')
                buffer.append(trimmed)
            }
        }
        flush()
        return order.mapNotNull { key ->
            val value = values[key] ?: return@mapNotNull null
            DeviceInfoRow(labels[key] ?: key, pretty(key, value))
        }
    }

    private fun pretty(key: String, raw: String): String = when (key) {
        "size" -> cleanDisplay(raw, "Physical size:", "Override size:")
        "density" -> cleanDisplay(raw, "Physical density:", "Override density:")
        "mem" -> memoryInfo(raw)
        "storage" -> storageInfo(raw)
        else -> raw.ifBlank { "Không rõ" }
    }

    private fun cleanDisplay(raw: String, physical: String, override: String): String {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }.map { line ->
            when {
                line.startsWith(physical) -> line.removePrefix(physical).trim()
                line.startsWith(override) -> "Ghi đè: " + line.removePrefix(override).trim()
                else -> line
            }
        }
        return lines.joinToString(" • ").ifBlank { "Không rõ" }
    }

    private fun memoryInfo(raw: String): String {
        val line = raw.lines().firstOrNull { it.contains("MemTotal") } ?: return "Không rõ"
        val kb = line.filter { it.isDigit() }.toLongOrNull() ?: return line.trim()
        val gb = kb / 1048576.0
        return String.format("%.1f GB", gb)
    }

    private fun storageInfo(raw: String): String {
        val line = raw.lines().lastOrNull { candidate ->
            candidate.trim().split(" ").count { it.isNotBlank() } >= 5
        } ?: return "Không rõ"
        val parts = line.trim().split(" ").filter { it.isNotBlank() }
        if (parts.size < 4) return line.trim()
        val totalKb = parts[1].toLongOrNull() ?: return line.trim()
        val freeKb = parts[3].toLongOrNull() ?: 0L
        return String.format(
            "%.1f GB trống / %.1f GB",
            freeKb / 1048576.0,
            totalKb / 1048576.0
        )
    }

    val displayPresets = listOf(
        DisplayPreset("Điện thoại FHD", listOf("wm size 1080x1920")),
        DisplayPreset("Điện thoại HD", listOf("wm size 720x1280")),
        DisplayPreset("Điện thoại QHD", listOf("wm size 1440x2560")),
        DisplayPreset("TV 1080p", listOf("wm size 1920x1080")),
        DisplayPreset("TV 4K", listOf("wm size 3840x2160")),
        DisplayPreset("DPI 240", listOf("wm density 240")),
        DisplayPreset("DPI 320", listOf("wm density 320")),
        DisplayPreset("DPI 420", listOf("wm density 420"))
    )

    val displayReset: List<String> = listOf("wm size reset", "wm density reset")

    const val PROCESS_COMMAND = "ps -A -o PID,USER,NAME"

    fun parseProcesses(raw: String): List<ProcessEntry> = raw.lines()
        .drop(1)
        .mapNotNull { line ->
            val parts = line.trim().split(" ").filter { it.isNotBlank() }
            if (parts.size < 3) return@mapNotNull null
            if (parts[0].toIntOrNull() == null) return@mapNotNull null
            ProcessEntry(parts[0], parts[1], parts.drop(2).joinToString(" "))
        }

    fun killCommand(pid: String): String = "kill -9 $pid"

    const val LOG_TAIL_COMMAND = "logcat -d -v brief -t 400"

    const val SCREENSHOT_COMMAND = "screencap -p | base64"

    /** Goi y khi lenh he thong bi tu choi (thiet bi chan shell). */
    const val DENIED_HINT =
        "Thiết bị từ chối lệnh này. Một số máy chặn shell với các lệnh wm/ps, hãy thử lại hoặc dùng bảng lệnh để kiểm tra."
}
