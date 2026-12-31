package com.nhantuthanh.multidroid.core

import android.content.Context
import android.content.pm.PackageManager
import java.io.File

data class CachedApkMeta(
    val filePath: String,
    val appLabel: String,
    val packageName: String,
    val versionName: String,
    val sizeBytes: Long
)

/**
 * Clean-room APK Friendly Name & Version Metadata Reader with In-Memory Cache
 */
object ApkMetadataCacheEngine {
    private val cache = mutableMapOf<String, CachedApkMeta>()

    fun inspectApk(context: Context, apkFile: File): CachedApkMeta {
        val key = "${apkFile.absolutePath}|${apkFile.length()}|${apkFile.lastModified()}"
        cache[key]?.let { return it }

        val pm = context.packageManager
        val info = pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
        val appInfo = info?.applicationInfo?.apply {
            sourceDir = apkFile.absolutePath
            publicSourceDir = apkFile.absolutePath
        }
        val label = appInfo?.loadLabel(pm)?.toString() ?: apkFile.nameWithoutExtension
        val meta = CachedApkMeta(
            filePath = apkFile.absolutePath,
            appLabel = label,
            packageName = info?.packageName ?: "-",
            versionName = info?.versionName ?: "-",
            sizeBytes = apkFile.length()
        )
        cache[key] = meta
        return meta
    }

    fun clearCache() = cache.clear()
}
