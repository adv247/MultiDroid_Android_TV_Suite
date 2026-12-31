package com.multidroid.core

import android.content.Context

/**
 * Chan mang va chan chay nen theo tung ung dung bang quyen shell (Shizuku).
 *
 * Cach lam that te tren may khong root:
 * - AppOps RUN_ANY_IN_BACKGROUND = ignore: app bi khoa chay nen, keo theo khong
 *   con du lieu nen tren ca Wi-Fi lan du lieu di dong. Khong chiem VPN slot.
 * - iptables theo uid: chi chay khi Shizuku dang chay bang root, nen duoc tach
 *   rieng va bao loi ro rang thay vi am tham that bai.
 */
object AppFirewallEngine {

    enum class Mode(val label: String, val hint: String) {
        BACKGROUND("Chặn nền", "Khoá chạy nền và dữ liệu nền, không cần root"),
        FULL("Chặn toàn bộ", "Chặn mọi kết nối mạng, cần Shizuku chạy bằng root")
    }

    fun appOpsCommand(packageName: String, block: Boolean): String =
        "cmd appops set $packageName RUN_ANY_IN_BACKGROUND ${if (block) "ignore" else "allow"}"

    fun forceStopCommand(packageName: String): String = "am force-stop $packageName"

    fun iptablesBlockCommand(uid: Int): String =
        "iptables -I OUTPUT -m owner --uid-owner $uid -j REJECT"

    fun iptablesUnblockCommand(uid: Int): String =
        "iptables -D OUTPUT -m owner --uid-owner $uid -j REJECT"

    fun uidOf(context: Context, packageName: String): Int? = runCatching {
        context.packageManager.getApplicationInfo(packageName, 0).uid
    }.getOrNull()

    suspend fun block(context: Context, packageName: String, mode: Mode): Result<String> {
        val base = ShellActionRunner.executeAll(
            listOf(appOpsCommand(packageName, true), forceStopCommand(packageName))
        )
        if (base.isFailure) return base
        if (mode == Mode.BACKGROUND) return Result.success("Đã chặn nền $packageName")

        val uid = uidOf(context, packageName)
            ?: return Result.failure(IllegalStateException("Không lấy được UID của $packageName"))
        val firewall = ShellActionRunner.execute(iptablesBlockCommand(uid))
        return firewall.fold(
            onSuccess = { Result.success("Đã chặn toàn bộ mạng $packageName") },
            onFailure = {
                Result.failure(
                    IllegalStateException(
                        "Đã chặn nền, nhưng chặn toàn bộ mạng cần root: " +
                            (it.message ?: "iptables bị từ chối")
                    )
                )
            }
        )
    }

    suspend fun unblock(context: Context, packageName: String, mode: Mode): Result<String> {
        val base = ShellActionRunner.execute(appOpsCommand(packageName, false))
        if (base.isFailure) return base
        if (mode == Mode.BACKGROUND) return Result.success("Đã mở nền $packageName")

        val uid = uidOf(context, packageName)
            ?: return Result.failure(IllegalStateException("Không lấy được UID của $packageName"))
        val firewall = ShellActionRunner.execute(iptablesUnblockCommand(uid))
        return firewall.fold(
            onSuccess = { Result.success("Đã mở toàn bộ mạng $packageName") },
            onFailure = {
                Result.failure(
                    IllegalStateException(
                        "Đã mở nền, nhưng gỡ chặn mạng cần root: " +
                            (it.message ?: "iptables bị từ chối")
                    )
                )
            }
        )
    }
}
