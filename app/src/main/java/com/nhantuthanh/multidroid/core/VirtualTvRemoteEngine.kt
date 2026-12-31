package com.nhantuthanh.multidroid.core

enum class TvRemoteKey(val keycode: Int, val label: String) {
    DPAD_UP(19, "Up"),
    DPAD_DOWN(20, "Down"),
    DPAD_LEFT(21, "Left"),
    DPAD_RIGHT(22, "Right"),
    DPAD_CENTER(23, "OK"),
    BACK(4, "Back"),
    HOME(3, "Home"),
    MENU(82, "Menu"),
    POWER(26, "Power"),
    VOLUME_UP(24, "Vol+"),
    VOLUME_DOWN(25, "Vol-"),
    VOLUME_MUTE(164, "Mute"),
    PLAY_PAUSE(85, "Play/Pause")
}

/**
 * Clean-room Android TV / Google TV Virtual D-Pad Remote & Kiosk Controller
 */
object VirtualTvRemoteEngine {
    fun keyEventCommand(key: TvRemoteKey): List<String> =
        listOf("input", "keyevent", key.keycode.toString())

    fun inputTextCommand(text: String): List<String> =
        listOf("input", "text", text.replace(" ", "%s"))

    fun kioskStayAwakeCommand(enable: Boolean): List<String> =
        listOf("svc", "power", "stayon", if (enable) "true" else "false")
}
