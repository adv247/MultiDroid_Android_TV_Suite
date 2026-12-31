package com.nhantuthanh.multidroid.core

import com.nhantuthanh.multidroid.adb.AdbDeviceTarget

enum class MaintenanceCadence(val labelVi: String, val intervalHours: Long) {
    DAILY_2300("Hàng ngày lúc 23:00 (Backup + Dọn Cache)", 24L),
    WEEKLY_SUN_2200("Hàng tuần Chủ nhật 22:00 (Dọn Cache sâu)", 168L)
}

data class MaintenanceScheduleConfig(
    val id: String,
    val cadence: MaintenanceCadence,
    val enableTrimCache: Boolean = true,
    val enableDownloadSnapshot: Boolean = true,
    val enabled: Boolean = true
)

data class MaintenanceRunReport(
    val scheduleId: String,
    val devicesProcessed: Int,
    val trimCacheSuccess: Int,
    val summary: String
)

/**
 * Clean-room Scheduled Auto-Backup & Deep Cache Maintenance Engine
 */
object ScheduledMaintenanceEngine {
    const val CMD_TRIM_DEEP_CACHE = "pm trim-caches 999999999999"

    suspend fun executeNow(
        config: MaintenanceScheduleConfig,
        devices: List<AdbDeviceTarget>,
        shellRunner: suspend (AdbDeviceTarget, String) -> Result<String>
    ): MaintenanceRunReport {
        val online = devices.filter { it.connected }
        var okCount = 0
        for (dev in online) {
            if (config.enableTrimCache) {
                val res = shellRunner(dev, CMD_TRIM_DEEP_CACHE)
                if (res.isSuccess) okCount++
            }
        }
        return MaintenanceRunReport(
            scheduleId = config.id,
            devicesProcessed = online.size,
            trimCacheSuccess = okCount,
            summary = "Đã chạy bảo trì [${config.cadence.labelVi}] cho ${online.size} thiết bị (thành công: $okCount)."
        )
    }
}
