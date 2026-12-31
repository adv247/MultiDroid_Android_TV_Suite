package com.multidroid.core

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.lang.reflect.Method

/**
 * Thuc thi lenh shell qua Shizuku (quyen shell/root khong can root that).
 *
 * Thu tu tao tien trinh:
 * 1. `rikka.shizuku.Shell.newProcess` neu ban Shizuku moi co lop nay.
 * 2. `Shizuku.newProcess` an qua reflection cho ban cu.
 *
 * Moi loi duoc doi thanh thong bao tieng Viet co huong dan, dac biet la loi
 * "khong co ket noi dich vu Shizuku" (binder chua duoc nhan).
 */
object ShellActionRunner {

    const val NO_PERMISSION_HINT =
        "Không có kết nối dịch vụ Shizuku. Mở app Shizuku để bật dịch vụ (hoặc chạy lệnh start.sh qua ADB), " +
            "sau đó cấp quyền cho MultiDroid."

    private val legacyNewProcess: Method? by lazy {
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

    private val shellNewProcess: Method? by lazy {
        runCatching {
            Class.forName("rikka.shizuku.Shell")
                .getMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                )
        }.getOrNull()
    }

    fun isShizukuReady(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun statusLabel(): String = when {
        !runCatching { Shizuku.pingBinder() }.getOrDefault(false) ->
            "Shizuku chưa chạy - mở Shizuku để có kết nối dịch vụ"
        !runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false) ->
            "Shizuku chưa được cấp quyền - bấm Cấp quyền"
        else -> "Sẵn sàng (Shizuku)"
    }

    suspend fun execute(command: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isShizukuReady()) throw IllegalStateException(currentHint())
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

    /** Goi y dung voi tung trang thai: chua co binder khac voi chua cap quyen. */
    private fun currentHint(): String {
        val binder = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        return if (!binder) ShizukuConnection.NO_BINDER_HINT else NO_PERMISSION_HINT
    }

    private fun createProcess(command: String): Process {
        val args = arrayOf("sh", "-c", command)

        shellNewProcess?.let { method ->
            val process = runCatching { method.invoke(null, args, null, null) as? Process }.getOrNull()
            if (process != null) return process
        }

        legacyNewProcess?.let { method ->
            val process = runCatching { method.invoke(null, args, null, null) as? Process }.getOrNull()
            if (process != null) return process
        }

        val binder = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        throw IllegalStateException(
            if (!binder) ShizukuConnection.NO_BINDER_HINT
            else "Shizuku đã kết nối nhưng không tạo được tiến trình shell. " +
                "Hãy cập nhật Shizuku, hoặc sao chép lệnh và chạy qua ADB."
        )
    }
}
