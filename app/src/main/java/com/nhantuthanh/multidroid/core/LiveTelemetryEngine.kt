package com.nhantuthanh.multidroid.core

data class LiveTelemetrySnapshot(
    val batteryPercent: Int,
    val batteryTempC: Double,
    val cpuTempC: Double?,
    val voltageMv: Int,
    val ramUsedMb: Int,
    val ramTotalMb: Int,
    val refreshFps: Double?
)

/**
 * Clean-room Live Telemetry Parser (dumpsys battery, thermal_zone, /proc/meminfo, display FPS)
 */
object LiveTelemetryEngine {
    fun parseBatteryAndThermal(dumpsysBattery: String, thermalRaw: String, memInfo: String, displayInfo: String): LiveTelemetrySnapshot {
        val lvl = Regex("level:\\s*(\\d+)").find(dumpsysBattery)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        val bTemp = (Regex("temperature:\\s*(\\d+)").find(dumpsysBattery)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0) / 10.0
        val volt = Regex("voltage:\\s*(\\d+)").find(dumpsysBattery)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val cTemp = thermalRaw.trim().toDoubleOrNull()?.let { v ->
            when {
                v > 1000.0 -> v / 1000.0
                v > 150.0 -> v / 10.0
                else -> v
            }
        }
        val totKb = Regex("MemTotal:\\s*(\\d+)").find(memInfo)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val avlKb = Regex("MemAvailable:\\s*(\\d+)").find(memInfo)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val fps = Regex("fps=([\\d\\.]+)").find(displayInfo)?.groupValues?.get(1)?.toDoubleOrNull()
        return LiveTelemetrySnapshot(
            batteryPercent = lvl,
            batteryTempC = bTemp,
            cpuTempC = cTemp,
            voltageMv = volt,
            ramUsedMb = ((totKb - avlKb) / 1024L).toInt().coerceAtLeast(0),
            ramTotalMb = (totKb / 1024L).toInt().coerceAtLeast(0),
            refreshFps = fps
        )
    }
}
