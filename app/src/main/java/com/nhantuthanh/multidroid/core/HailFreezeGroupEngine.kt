package com.nhantuthanh.multidroid.core

data class FreezeGroup(val name: String, val packages: List<String>)

object HailFreezeGroupEngine {
    fun buildFreezeCommands(group: FreezeGroup): List<String> =
        group.packages.flatMap { pkg ->
            listOf(
                "pm disable-user --user 0 $pkg",
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore"
            )
        }

    fun buildUnfreezeCommands(group: FreezeGroup): List<String> =
        group.packages.flatMap { pkg ->
            listOf(
                "pm enable $pkg",
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
            )
        }
}
