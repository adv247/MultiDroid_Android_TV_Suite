package com.nhantuthanh.multidroid.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Thong tin mot ung dung da cai tren thiet bi (khong giu icon de tiet kiem RAM). */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val isSystem: Boolean,
    val enabled: Boolean
)

object InstalledAppRepository {

    /**
     * Doc toan bo ung dung he thong + nguoi dung. Chay tren Dispatchers.IO,
     * chi doc metadata nen nhanh va khong ton bo nho cho icon.
     */
    suspend fun load(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val raw = runCatching { pm.getInstalledApplications(PackageManager.GET_META_DATA) }
            .getOrDefault(emptyList())

        raw.mapNotNull { info ->
            runCatching { info.toInstalledApp(pm) }.getOrNull()
        }.sortedBy { it.label.lowercase() }
    }

    private fun ApplicationInfo.toInstalledApp(pm: PackageManager): InstalledApp {
        val pkgInfo = runCatching { pm.getPackageInfo(packageName, 0) }.getOrNull()
        val displayLabel = runCatching { loadLabel(pm)?.toString() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: packageName

        return InstalledApp(
            packageName = packageName,
            label = displayLabel,
            versionName = pkgInfo?.versionName ?: "-",
            isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            enabled = enabled
        )
    }
}
