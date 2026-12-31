# MultiDroid Android & TV Suite v2.3

Kotlin / Jetpack Compose toolkit for managing Android phones, tablets, Android TV and Google TV boxes over ADB + Shizuku.

## Build 3 APK editions (Mobile, TV, Pro)

GitHub Actions workflow: **Build MultiDroid 3-Edition APKs (Mobile, TV, Pro)** — tab **Actions** > Run workflow.

Local build:

```bash
gradle assembleMobileDebug assembleTvDebug assembleProDebug
```

Outputs: `app/build/outputs/apk/{mobile,tv,pro}/debug/*.apk`

## Auto Wi-Fi ADB + Shizuku

1. Connect the device by USB once (or LAN for Android TV), then run `scripts/MultiDroid_AutoWifiADB_Shizuku.ps1` (optional `-ShizukuApkPath "Shizuku.apk"`).
2. After `WRITE_SECURE_SETTINGS` is granted once, use the **Bat Wi-Fi ADB Tu Dong** button inside the app.
