#!/system/bin/sh
# MultiDroid On-Device / Android TV Shell Helper — Auto Wireless ADB + Shizuku Start
TCP_PORT="${1:-5555}"
settings put global development_settings_enabled 1
settings put global adb_enabled 1
settings put global adb_wifi_enabled 1
setprop service.adb.tcp.port "$TCP_PORT"

for PKG in com.nhantuthanh.multidroid.mobile com.nhantuthanh.multidroid.tv com.nhantuthanh.multidroid.pro; do
  pm grant "$PKG" android.permission.WRITE_SECURE_SETTINGS 2>/dev/null || true
done

if [ -f /sdcard/Android/data/moe.shizuku.privileged.api/start.sh ]; then
  sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
else
  BASE_DIR=$(pm path moe.shizuku.privileged.api 2>/dev/null | head -n 1 | sed 's/package://;s/base.apk//')
  if [ -n "$BASE_DIR" ]; then
    SHIZUKU_BIN=$(find "${BASE_DIR}lib" -name "libshizuku.so" 2>/dev/null | head -n 1)
    [ -n "$SHIZUKU_BIN" ] && "$SHIZUKU_BIN" &
  fi
fi
pidof shizuku_server && echo "[OK] Shizuku Server Running" || echo "[WARN] Shizuku not installed or needs start"
