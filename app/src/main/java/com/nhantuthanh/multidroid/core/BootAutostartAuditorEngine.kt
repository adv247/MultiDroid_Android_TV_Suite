package com.nhantuthanh.multidroid.core

object BootAutostartAuditorEngine {
    private val ops = listOf("BOOT_COMPLETED", "RUN_IN_BACKGROUND", "RUN_ANY_IN_BACKGROUND")

    fun restrictCommands(packageName: String): List<List<String>> =
        ops.map { listOf("cmd", "appops", "set", packageName, it, "ignore") }

    fun allowCommands(packageName: String): List<List<String>> =
        ops.map { listOf("cmd", "appops", "set", packageName, it, "allow") }
}
