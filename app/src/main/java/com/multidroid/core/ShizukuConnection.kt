package com.multidroid.core

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Trang thai va cach khoi phuc ket noi Shizuku.
 *
 * Loi "khong co ket noi dich vu Shizuku" xay ra khi tien trinh shizuku_server
 * chua chay, nen binder chua duoc gui sang app. Loi nay khong phai loi quyen:
 * phai khoi dong Shizuku truoc (bang root, bang Wireless debugging hoac bang
 * lenh start.sh qua ADB), sau do moi cap quyen cho MultiDroid.
 */
object ShizukuConnection {

    const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    /** Lenh khoi dong Shizuku tren chinh may, chay tu may tinh qua ADB. */
    const val START_COMMAND =
        "adb shell sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh"

    /** Lenh khoi dong Shizuku tren may khac trong cung mang sau khi da bat ADB TCP. */
    const val START_COMMAND_REMOTE =
        "adb -s <ip:port> shell sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh"

    const val NO_BINDER_HINT =
        "Không có kết nối dịch vụ Shizuku: tiến trình shizuku_server chưa chạy nên binder chưa được gửi sang app. " +
            "Hãy mở app Shizuku và bật dịch vụ (hoặc chạy lệnh start.sh qua ADB), rồi quay lại MultiDroid."

    fun isInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
        true
    }.getOrDefault(false)

    /** Binder da duoc nhan tu shizuku_server chua. */
    fun binderAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean = runCatching {
        binderAlive() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestPermission(): Result<Unit> = runCatching {
        if (!binderAlive()) throw IllegalStateException(NO_BINDER_HINT)
        Shizuku.requestPermission(0)
    }

    fun statusShort(): String = when {
        !binderAlive() -> "Shizuku chưa chạy"
        !hasPermission() -> "Shizuku chưa cấp quyền"
        else -> "Sẵn sàng (Shizuku)"
    }

    /** Chan doan chi tiet tung buoc, tra ve van ban nhieu dong de hien trong app. */
    fun diagnose(context: Context): String {
        val installed = isInstalled(context)
        val binder = binderAlive()
        val permission = if (binder) hasPermission() else false
        val builder = StringBuilder()
        builder.appendLine("Cài đặt Shizuku: ${if (installed) "có" else "chưa có"}")
        builder.appendLine("Kết nối dịch vụ (binder): ${if (binder) "đã kết nối" else "chưa kết nối"}")
        builder.appendLine("Quyền cho MultiDroid: ${if (permission) "đã cấp" else "chưa cấp"}")
        builder.appendLine()
        when {
            !installed -> builder.append(
                "Bước 1: cài Shizuku (moe.shizuku.privileged.api).\n" +
                    "Bước 2: bật dịch vụ Shizuku bằng root hoặc bằng Wireless debugging.\n" +
                    "Bước 3: mở MultiDroid và bấm Cấp quyền Shizuku."
            )
            !binder -> builder.append(
                "Đây chính là lỗi không có kết nối dịch vụ Shizuku: app Shizuku đã cài nhưng dịch vụ chưa chạy.\n" +
                    "Cách 1: mở app Shizuku, bật Wireless debugging rồi bấm Start.\n" +
                    "Cách 2: nối máy tính và chạy:\n$START_COMMAND\n" +
                    "Cách 3: máy đã root thì mở Shizuku và chọn Start qua root.\n" +
                    "Sau khi dịch vụ chạy, quay lại đây bấm Kiểm tra."
            )
            !permission -> builder.append(
                "Dịch vụ đã kết nối. Bấm Cấp quyền Shizuku và chọn Cho phép trong hộp thoại của Shizuku."
            )
            else -> builder.append("Shizuku sẵn sàng, MultiDroid chạy được lệnh shell.")
        }
        return builder.toString().trim()
    }
}
