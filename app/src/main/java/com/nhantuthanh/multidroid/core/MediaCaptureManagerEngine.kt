package com.nhantuthanh.multidroid.core

data class ScreenRecordConfig(
    val widthHeight: String? = null,
    val bitRate: Int = 8_000_000,
    val timeLimitSec: Int = 60
)

object MediaCaptureManagerEngine {
    fun buildScreenshotCommand(): List<String> = listOf("exec-out", "screencap", "-p")

    fun buildScreenRecordCommand(config: ScreenRecordConfig, remotePath: String = "/sdcard/md_rec_tmp.mp4"): List<String> {
        val cmd = mutableListOf("shell", "screenrecord", "--bit-rate", config.bitRate.toString(), "--time-limit", config.timeLimitSec.toString())
        if (!config.widthHeight.isNullOrBlank()) {
            cmd += listOf("--size", config.widthHeight.trim())
        }
        cmd += remotePath
        return cmd
    }
}
