# MultiDroid Android & TV Suite v2.5

Bộ công cụ Kotlin / Jetpack Compose quản lý điện thoại, máy tính bảng, Android TV và Google TV box qua ADB + Shizuku, không cần root.

## Có gì trong v2.5

1. **Đổi package**: `com.multidroid.mobile`, `com.multidroid.tv`, `com.multidroid.pro` (bỏ tiền tố cũ). Đây là app mới với hệ thống, cài song song được bản cũ.
2. **Tab Hệ thống**: thông tin thiết bị (model, Android, bản vá, RAM, lưu trữ), đổi độ phân giải và DPI bằng `wm size` / `wm density`, chụp màn hình, xem logcat có lọc, bảng lệnh ADB, danh sách tiến trình kèm nút dừng, cài APK từ bộ nhớ máy.
3. **Chọn nhiều ứng dụng**: bật biểu tượng chọn ở danh sách app rồi vô hiệu hoá, kích hoạt, dừng chạy hoặc gỡ hàng loạt, có xác nhận trước khi gỡ.
4. **Quản lý quyền**: trong hộp thoại chi tiết app, xem quyền đã cấp và cấp / thu hồi bằng `pm grant` - `pm revoke`.
5. **Giao diện**: 5 tab (Ứng dụng, Tinh giản, Hệ thống, Công cụ, Thông tin), toàn bộ icon vector Material, header gradient, thẻ bo tròn, nhãn trạng thái theo màu.

Mọi thao tác shell chạy qua Shizuku. Khi Shizuku chưa sẵn sàng, app hiển thị hướng dẫn và cho sao chép lệnh để chạy bằng ADB thay vì crash.

## Build 3 phiên bản APK (Mobile, TV, Pro)

Workflow: **Build MultiDroid 3-Edition APKs (Mobile, TV, Pro)** — tab **Actions** > Run workflow.

Build cục bộ:

```bash
gradle assembleMobileDebug assembleTvDebug assembleProDebug
```

Kết quả: `app/build/outputs/apk/{mobile,tv,pro}/debug/*.apk`

## Tự động bật Wi-Fi ADB + Shizuku

1. Cắm cáp USB một lần (hoặc LAN với Android TV), chạy `scripts/MultiDroid_AutoWifiADB_Shizuku.ps1` (thêm `-ShizukuApkPath "Shizuku.apk"` nếu máy chưa có Shizuku).
2. Sau khi được cấp `WRITE_SECURE_SETTINGS` một lần, dùng nút **Bật Wi-Fi ADB** trong tab Công cụ.
