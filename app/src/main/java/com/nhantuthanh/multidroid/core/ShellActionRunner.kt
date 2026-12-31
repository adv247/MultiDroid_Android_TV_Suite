package com.nhantuthanh.multidroid.core

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.lang.reflect.Method

/**
 * Thuc thi lenh shell qua Shizuku (quyen shell/root khong can root that).
 * Neu Shizuku chua san sang, tra ve Result.failure voi huong dan tieng Viet
 * thay vi crash, va UI se goi y sao chep lenh de chay bang ADB.
 *
 * Luu y: tu Shizuku 13, `Shizuku.newProcess` khong con public. Ta goi qua
 * reflection va bat moi loi de app khong bao gio crash vi thieu quyen.
 */
object ShellActionRunner {

    const val NO_PERMISSION_HINT =
        "Chưa có quyền Shizuku. Vào tab Công cụ để kích hoạt Shizuku, hoặc sao chép lệnh và chạy bằng ADB."

    private val newProcessMethod: Method? by lazy {
        runCatching {
            Shizuku::class.java
                .getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                )
                .apply { isAccessible = true }
        }.getOrNull()
    }

    fun isShizukuReady(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun statusLabel(): String = when {
        !runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> "Shizuku chưa chạy"
        !runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false) ->
            "Shizuku chưa được cấp quyền"
        else -> "Sẵn sàng (Shizuku)"
    }

    suspend fun execute(command: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isShizukuReady()) throw IllegalStateException(NO_PERMISSION_HINT)
            val process = createProcess(command)
            val stdout = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val stderr = process.errorStream.bufferedReader().use { it.readText() }.trim()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                throw IllegalStateException(
                    stderr.ifBlank { stdout }.ifBlank { "Lệnh thất bại (exit $exitCode)" }
                )
            }
            stdout.ifBlank { "OK" }
        }
    }

    suspend fun executeAll(commands: List<String>): Result<String> {
        if (commands.isEmpty()) return Result.success("Không có lệnh nào.")
        val output = StringBuilder()
        for (cmd in commands) {
            val result = execute(cmd)
            result.fold(
                onSuccess = { if (it.isNotBlank()) output.appendLine(it) },
                onFailure = { return Result.failure(it) }
            )
        }
        return Result.success(output.toString().trim().ifBlank { "OK" })
    }

    private fun createProcess(command: String): Process {
        val method = newProcessMethod
            ?: throw IllegalStateException(
                "Bản Shizuku này không hỗ trợ chạy lệnh trực tiếp. Hãy cập nhật Shizuku, hoặc sao chép lệnh và chạy bằng ADB."
            )
        val process = runCatching {
            method.invoke(null, arrayOf("sh", "-c", command), null, null)
        }.getOrElse { throw IllegalStateException("Không khởi chạy được shell qua Shizuku: ${it.message}") }
        return process as? Process
            ?: throw IllegalStateException("Shizuku không trả về tiến trình shell hợp lệ.")
    }
}
