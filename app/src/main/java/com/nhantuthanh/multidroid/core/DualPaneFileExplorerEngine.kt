package com.nhantuthanh.multidroid.core

import com.nhantuthanh.multidroid.adb.AdbDeviceTarget
import java.io.File

data class ExplorerNode(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L
)

/**
 * Clean-room Dual-Pane File Explorer Engine (Local Storage <-> Remote ADB / Android TV over LAN)
 */
object DualPaneFileExplorerEngine {
    fun listLocal(dirPath: String): List<ExplorerNode> {
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles().orEmpty()
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { ExplorerNode(it.name, it.absolutePath, it.isDirectory, if (it.isDirectory) 0L else it.length()) }
    }

    fun parseRemoteLs1p(parentPath: String, lsOutput: String): List<ExplorerNode> {
        val base = parentPath.trimEnd('/')
        return lsOutput.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("ls:") }
            .map { raw ->
                val isDir = raw.endsWith("/")
                val clean = raw.removeSuffix("/")
                ExplorerNode(clean, "$base/$clean", isDir, 0L)
            }
            .sortedWith(compareByDescending<ExplorerNode> { it.isDirectory }.thenBy { it.name.lowercase() })
            .toList()
    }

    fun buildPushCommand(localPath: String, remoteDir: String): String =
        "adb push \"$localPath\" \"${remoteDir.trimEnd('/')}/\""

    fun buildPullCommand(remotePath: String, localDir: String): String =
        "adb pull \"$remotePath\" \"$localDir\""

    fun buildMkdirCommand(remoteDir: String, folderName: String): String =
        "mkdir -p \"${remoteDir.trimEnd('/')}/${folderName.trim()}\""

    fun buildRemoteDeleteCommand(remotePath: String): String =
        "rm -rf \"$remotePath\""

    suspend fun listRemote(
        target: AdbDeviceTarget,
        remoteDir: String,
        shellRunner: suspend (AdbDeviceTarget, String) -> Result<String>
    ): List<ExplorerNode> {
        val res = shellRunner(target, "ls -1p \"${remoteDir.trimEnd('/')}\"")
        return res.map { parseRemoteLs1p(remoteDir, it) }.getOrDefault(emptyList())
    }
}
