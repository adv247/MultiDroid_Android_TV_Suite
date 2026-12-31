package com.nhantuthanh.multidroid.adb

/**
 * Represents one reachable ADB target: a phone over USB, a phone over Wi-Fi ADB,
 * or an Android TV / Google TV box on the LAN.
 */
data class AdbDeviceTarget(
    val id: String,
    val displayName: String,
    val connected: Boolean = false,
    val transport: String = "usb",
    val address: String? = null
)
