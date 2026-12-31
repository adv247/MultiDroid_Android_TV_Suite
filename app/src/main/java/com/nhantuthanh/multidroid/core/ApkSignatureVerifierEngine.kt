package com.nhantuthanh.multidroid.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class ApkCertComparison(
    val packageName: String,
    val apkCertSha256: String?,
    val installedCertSha256: String?,
    val isMatch: Boolean
)

object ApkSignatureVerifierEngine {
    fun sha256Hex(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(bytes).joinToString("") { "%02X".format(it) }
    }

    @Suppress("DEPRECATION")
    fun installedCertSha256(context: Context, packageName: String): String? {
        return try {
            val pm = context.packageManager
            val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pi = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                pi.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                val pi = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                pi.signatures?.firstOrNull()?.toByteArray()
            }
            sigBytes?.let { sha256Hex(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun compareCerts(packageName: String, apkSha: String?, installedSha: String?): ApkCertComparison =
        ApkCertComparison(
            packageName = packageName,
            apkCertSha256 = apkSha,
            installedCertSha256 = installedSha,
            isMatch = apkSha != null && installedSha != null && apkSha.equals(installedSha, ignoreCase = true)
        )
}
