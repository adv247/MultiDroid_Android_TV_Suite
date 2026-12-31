package com.nhantuthanh.multidroid.adb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class BroadcastResult(
    val deviceId: String,
    val displayName: String,
    val success: Boolean,
    val output: String
)

/**
 * Parallel Multi-Device Batch Broadcast Engine (Phones + Android TV Boxes on LAN)
 */
object MultiDeviceBroadcastEngine {
    suspend fun broadcastCommand(
        devices: List<AdbDeviceTarget>,
        command: String,
        executor: suspend (AdbDeviceTarget, String) -> Result<String>
    ): List<BroadcastResult> = coroutineScope {
        devices.filter { it.connected }.map { dev ->
            async(Dispatchers.IO) {
                val res = executor(dev, command)
                BroadcastResult(
                    deviceId = dev.id,
                    displayName = dev.displayName,
                    success = res.isSuccess,
                    output = res.getOrElse { it.message ?: "Error" }
                )
            }
        }.awaitAll()
    }
}
