# MultiDroid Android & TV Suite v2.4

Bộ công cụ Kotlin / Jetpack Compose quản lý điện thoại, máy tính bảng, Android TV và Google TV box qua ADB + Shizuku.

## Giao diện (v2.4)

Thiết kế lại theo mô hình app quản lý ứng dụng, toàn bộ icon dùng vector của Material:

1. **Ứng dụng** — header gradient hiển thị thiết bị, trạng thái backend, số ứng dụng / đã tắt / yêu thích / pin. Bên dưới là ô tìm kiếm, bộ lọc (tất cả / người dùng / hệ thống / đã tắt / yêu thích), sắp xếp, danh sách app có icon thật, nhãn trạng thái, gắn sao yêu thích.
2. **Chi tiết app** — chạm vào một app để mở hộp thoại với đủ hành động: vô hiệu hoá / kích hoạt, dừng chạy, xoá cache, sao lưu APK, xoá dữ liệu, gỡ cài đặt (2 thao tác phá huỷ có bước xác nhận), kèm xem trước và sao chép lệnh.
3. **Tinh giản** — danh sách gói debloat theo Mobile / TV / tất cả, phân mức rủi ro, tắt an toàn hoặc khoá chạy nền bằng một chạm.
4. **Công cụ** — Wi-Fi ADB tự động, Shizuku (kiểm tra / mở app), Private DNS (AdGuard, Cloudflare, Google), điều khiển TV từ xa bằng D-Pad, dọn cache sâu và bật 120Hz.
5. **Thông tin** — tác giả, thông tin build, chọn theme (Obsidian / Carbon / Aurora), liên kết Shizuku và libadb-android.

Mọi thao tác shell chạy qua Shizuku. Khi Shizuku chưa sẵn sàng, app hiển thị hướng dẫn và cho phép sao chép lệnh để chạy bằng ADB thay vì crash.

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
