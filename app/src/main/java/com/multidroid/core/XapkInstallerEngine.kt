package com.multidroid.core

import java.io.File
import java.util.zip.ZipInputStream

data class XapkExtractResult(
    val splitApks: List<File>,
    val obbDirectory: File?
)

/**
 * Clean-room 1-Click XAPK / APKS / APKM Extractor & Split-APK Install Command Builder
 */
object XapkInstallerEngine {
    fun extractBundle(bundleFile: File, workDir: File): XapkExtractResult {
        if (!workDir.exists()) workDir.mkdirs()
        val apks = mutableListOf<File>()
        ZipInputStream(bundleFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(workDir, entry.name).canonicalFile
                if (!outFile.path.startsWith(workDir.canonicalPath)) {
                    throw SecurityException("Blocked Zip Slip entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { zis.copyTo(it) }
                    if (outFile.name.endsWith(".apk", ignoreCase = true)) {
                        apks.add(outFile)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val obbDir = File(workDir, "Android/obb").takeIf { it.exists() && it.isDirectory }
        return XapkExtractResult(apks, obbDir)
    }

    /**
     * Luon truyen --user tuong minh. Truoc day nguoi dung 0 bi bo qua tham so nay,
     * khien pm install-multiple cai cho moi nguoi dung tren may, sinh ban sao o
     * Dual Messenger (user 95) va Secure Folder (user 150).
     */
    fun buildInstallMultipleArgs(
        apks: List<File>,
        userId: Int = UserScope.currentUserId()
    ): List<String> = buildList {
        add("install-multiple")
        add("-r")
        add("--user")
        add(userId.toString())
        apks.forEach { add(it.absolutePath) }
    }
}
