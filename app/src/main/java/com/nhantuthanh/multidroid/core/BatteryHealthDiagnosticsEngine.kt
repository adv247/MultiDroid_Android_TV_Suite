package com.nhantuthanh.multidroid.core

data class BatteryHealthReport(
    val levelPercent: Int,
    val tempC: Double,
    val voltageMv: Int,
    val cycleCount: Int?,
    val chargeFullMah: Int?,
    val designCapacityMah: Int?,
    val estimatedHealthPercent: Double?
)

object BatteryHealthDiagnosticsEngine {
    fun parse(dumpsysBattery: String, cycleRaw: String, chargeFullUah: String, designUah: String): BatteryHealthReport {
        val lvl = Regex("level:\\s*(\\d+)").find(dumpsysBattery)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        val temp = (Regex("temperature:\\s*(\\d+)").find(dumpsysBattery)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0) / 10.0
        val volt = Regex("voltage:\\s*(\\d+)").find(dumpsysBattery)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val cyc = cycleRaw.trim().toIntOrNull()
        val cf = chargeFullUah.trim().toLongOrNull()?.let { (it / 1000L).toInt() }
        val cd = designUah.trim().toLongOrNull()?.let { (it / 1000L).toInt() }
        val health = if (cf != null && cd != null && cd > 0) (cf.toDouble() / cd.toDouble()) * 100.0 else null
        return BatteryHealthReport(lvl, temp, volt, cyc, cf, cd, health)
    }
}
