package com.nhantuthanh.multidroid.core

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Clean-room Split APK -> Single .APKS Archive Packer (compatible with SAI & MultiDroid 1-Click Installer)
 */
object SplitApksPackerEngine {
    fun packToApks(packageName: String, apkFiles: List<File>, destApks: File): File {
        destApks.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(destApks)).use { zos ->
            apkFiles.filter { it.isFile && it.extension.equals("apk", ignoreCase = true) }.forEach { f ->
                zos.putNextEntry(ZipEntry(f.name))
                f.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
            val meta = "{\"package\":\"$packageName\",\"split_apk\":${apkFiles.size > 1},\"apk_count\":${apkFiles.size},\"created_by\":\"MultiDroid v1.9\"}"
            zos.putNextEntry(ZipEntry("meta.sai.json"))
            zos.write(meta.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return destApks
    }
}
