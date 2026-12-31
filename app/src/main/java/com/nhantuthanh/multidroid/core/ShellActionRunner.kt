package com.nhantuthanh.multidroid.core

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

/**
 * Thuc thi lenh shell qua Shizuku (quyen shell/root khong can root that).
 * Neu Shizuku chua san sang, tra ve Result.failure voi huong dan tieng Viet
 * thay vi crash, va UI se goi y sao chep lenh de chay bang ADB.
 */
object ShellActionRunner {

    const val NO_PERMISSION_HINT =
        "Chua co quyen Shizuku. Vao tab Cong cu de kich hoat Shizuku, hoac sao chep lenh va chay bang ADB."

    fun isShizukuReady(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun statusLabel(): String = when {
        !runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> "Shizuku chua chay"
        !runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false) ->
            "Shizuku chua duoc cap quyen"
        else -> "San sang (Shizuku)"
    }

    suspend fun execute(command: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isShizukuReady()) throw IllegalStateException(NO_PERMISSION_HINT)
            @Suppress("DEPRECATION")
            val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
            val stdout = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val stderr = process.errorStream.bufferedReader().use { it.readText() }.trim()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                throw IllegalStateException(
                    stderr.ifBlank { stdout }.ifBlank { "Lenh that bai (exit $exitCode)" }
                )
            }
            stdout.ifBlank { "OK" }
        }
    }

    suspend fun executeAll(commands: List<String>): Result<String> {
        if (commands.isEmpty()) return Result.success("Khong co lenh nao.")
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
}
