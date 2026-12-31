package com.nhantuthanh.multidroid.core

enum class PermissionGroup(val ops: List<String>) {
    LOCATION(listOf("COARSE_LOCATION", "FINE_LOCATION")),
    CAMERA(listOf("CAMERA")),
    MICROPHONE(listOf("RECORD_AUDIO")),
    NOTIFICATIONS(listOf("POST_NOTIFICATION")),
    BACKGROUND(listOf("RUN_IN_BACKGROUND", "RUN_ANY_IN_BACKGROUND")),
    AUTOSTART(listOf("BOOT_COMPLETED"))
}

object BatchPermissionMatrixEngine {
    fun buildCommands(packages: List<String>, groups: Set<PermissionGroup>, allow: Boolean): List<List<String>> {
        val mode = if (allow) "allow" else "ignore"
        return buildList {
            for (pkg in packages) {
                for (grp in groups) {
                    for (op in grp.ops) {
                        add(listOf("cmd", "appops", "set", pkg, op, mode))
                    }
                }
            }
        }
    }
}
