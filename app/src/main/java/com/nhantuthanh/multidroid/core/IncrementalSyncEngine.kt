package com.nhantuthanh.multidroid.core

enum class SyncDirection { TWO_WAY, LOCAL_TO_REMOTE, REMOTE_TO_LOCAL }
enum class SyncAction { PUSH, PULL, SKIP }

data class SyncFileEntry(val name: String, val sizeBytes: Long, val modifiedEpochSec: Long = 0L)
data class SyncPlanItem(val name: String, val action: SyncAction, val reason: String)

/**
 * Clean-room 2-Way Smart Incremental Sync Planner (skips identical byte-size files)
 */
object IncrementalSyncEngine {
    fun buildPlan(
        localFiles: List<SyncFileEntry>,
        remoteFiles: List<SyncFileEntry>,
        direction: SyncDirection
    ): List<SyncPlanItem> {
        val lMap = localFiles.associateBy { it.name }
        val rMap = remoteFiles.associateBy { it.name }
        val allNames = (lMap.keys + rMap.keys).sorted()
        return allNames.mapNotNull { name ->
            val l = lMap[name]
            val r = rMap[name]
            when {
                l != null && r != null && l.sizeBytes == r.sizeBytes ->
                    SyncPlanItem(name, SyncAction.SKIP, "Không đổi (${l.sizeBytes} bytes)")
                l != null && (direction == SyncDirection.LOCAL_TO_REMOTE || (direction == SyncDirection.TWO_WAY && (r == null || l.modifiedEpochSec >= r.modifiedEpochSec))) ->
                    SyncPlanItem(name, SyncAction.PUSH, if (r == null) "File mới cục bộ" else "Khác dung lượng")
                r != null && (direction == SyncDirection.REMOTE_TO_LOCAL || direction == SyncDirection.TWO_WAY) ->
                    SyncPlanItem(name, SyncAction.PULL, if (l == null) "File mới từ xa" else "Khác dung lượng")
                else -> null
            }
        }
    }
}
