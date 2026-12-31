package com.nhantuthanh.multidroid.core

data class DisplayMetricsState(
    val physicalSize: String,
    val overrideSize: String?,
    val physicalDensity: Int?,
    val overrideDensity: Int?
)

object DisplayVirtualStudioEngine {
    fun buildResetDisplayCommands(): List<String> = listOf(
        "wm size reset",
        "wm density reset"
    )

    fun buildVirtualDisplayScrcpyArgs(width: Int, height: Int, dpi: Int, startAppPackage: String? = null): List<String> {
        val args = mutableListOf("--new-display=${width}x${height}/$dpi")
        if (!startAppPackage.isNullOrBlank()) {
            args += "--start-app=${startAppPackage.trim()}"
        }
        return args
    }
}
