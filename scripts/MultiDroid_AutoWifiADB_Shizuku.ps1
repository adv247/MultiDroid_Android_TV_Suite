<#
.SYNOPSIS
    MultiDroid Backup (Windows) — Tu dong bat Wi-Fi ADB (5555 + Android 11+ Wireless Debugging)
    va tu dong cai + kich hoat Shizuku cho moi thiet bi Android & Android TV.
#>
param(
    [string]$AdbPath = "adb",
    [int]$TcpPort = 5555,
    [string]$ShizukuApkPath = ""
)

Write-Host "[MultiDroid] Dang quet thiet bi Android / Android TV qua USB hoac LAN..." -ForegroundColor Cyan
$devices = & $AdbPath devices | Select-String "\tdevice$"
if (-not $devices) {
    Write-Host "[LOI] Khong tim thay thiet bi nao. Hay cam cap USB (hoac bat ADB Debugging tren TV) 1 lan dau." -ForegroundColor Red
    exit 1
}

foreach ($line in $devices) {
    $serial = ($line.ToString().Split("`t")[0]).Trim()
    Write-Host "`n=== Xu ly thiet bi: $serial ===" -ForegroundColor Green

    # 1. Bat Developer Settings + ADB + Wireless Debugging (Android 11-17)
    & $AdbPath -s $serial shell settings put global development_settings_enabled 1
    & $AdbPath -s $serial shell settings put global adb_enabled 1
    & $AdbPath -s $serial shell settings put global adb_wifi_enabled 1

    # 2. Cap quyen WRITE_SECURE_SETTINGS cho ca 3 ban MultiDroid (neu da cai)
    foreach ($pkg in @("com.nhantuthanh.multidroid.mobile", "com.nhantuthanh.multidroid.tv", "com.nhantuthanh.multidroid.pro")) {
        & $AdbPath -s $serial shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS 2>$null
    }

    # 3. Mo cong ADB Wi-Fi TCP/IP 5555
    & $AdbPath -s $serial tcpip $TcpPort
    Start-Sleep -Seconds 2
    $ipLine = & $AdbPath -s $serial shell ip route | Select-String "src ([0-9\.]+)"
    if ($ipLine -and $ipLine.Matches.Count -gt 0) {
        $devIp = $ipLine.Matches[0].Groups[1].Value
        Write-Host "[OK] Da mo Wi-Fi ADB tai: $devIp`:$TcpPort" -ForegroundColor Cyan
        & $AdbPath connect "$devIp`:$TcpPort"
    }

    # 4. Kiem tra, cai dat (neu cung cap APK) & kich hoat Shizuku
    $shizukuPath = & $AdbPath -s $serial shell pm path moe.shizuku.privileged.api
    if (-not $shizukuPath -and $ShizukuApkPath -and (Test-Path $ShizukuApkPath)) {
        Write-Host "[INFO] Dang cai dat Shizuku APK chuan CH Play (-i)..." -ForegroundColor Yellow
        & $AdbPath -s $serial install -r -i com.android.vending "$ShizukuApkPath"
    }

    Write-Host "[INFO] Dang kich hoat Shizuku Server..." -ForegroundColor Yellow
    & $AdbPath -s $serial shell "if [ -f /sdcard/Android/data/moe.shizuku.privileged.api/start.sh ]; then sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh; else LIB=\$(pm path moe.shizuku.privileged.api | head -n 1 | sed 's/package://;s/base.apk//'); BIN=\$(find "\${LIB}lib" -name libshizuku.so 2>/dev/null | head -n 1); [ -n "\$BIN" ] && "\$BIN" & fi"
    Start-Sleep -Seconds 1
    $shizukuPid = & $AdbPath -s $serial shell pidof shizuku_server
    if ($shizukuPid) {
        Write-Host "[OK] Shizuku da hoat dong (PID: $shizukuPid)!" -ForegroundColor Green
    } else {
        Write-Host "[LUU Y] Hay cai Shizuku (hoac ban fork thedjchi cho Android 16/17) roi chay lai lenh nay." -ForegroundColor Yellow
    }
}
