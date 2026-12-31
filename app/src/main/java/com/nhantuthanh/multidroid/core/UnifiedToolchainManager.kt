package com.nhantuthanh.multidroid.core

import java.security.MessageDigest

data class ToolchainArtifact(
    val id: String,
    val displayName: String,
    val officialReleaseUrl: String
)

object UnifiedToolchainManager {
    val coreArtifacts = listOf(
        ToolchainArtifact("adb", "Android Platform-Tools (adb)", "https://dl.google.com/android/repository/platform-tools-latest-windows.zip"),
        ToolchainArtifact("scrcpy", "Genymobile scrcpy", "https://github.com/Genymobile/scrcpy/releases/latest"),
        ToolchainArtifact("aapt2", "Google Maven aapt2", "https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/8.7.3-12006047/aapt2-8.7.3-12006047-windows.jar"),
        ToolchainArtifact("shizuku", "RikkaApps Shizuku", "https://github.com/RikkaApps/Shizuku/releases/latest")
    )

    fun computeSha256(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
