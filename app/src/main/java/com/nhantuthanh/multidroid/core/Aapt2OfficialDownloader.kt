package com.nhantuthanh.multidroid.core

import java.security.MessageDigest

data class Aapt2ReleaseSpec(
    val version: String = "8.7.3-12006047",
    val artifactUrl: String = "https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/8.7.3-12006047/aapt2-8.7.3-12006047-windows.jar",
    val sha256Url: String = "https://dl.google.com/dl/android/maven2/com/android/tools/build/aapt2/8.7.3-12006047/aapt2-8.7.3-12006047-windows.jar.sha256"
)

/**
 * Clean-room Official Google Maven aapt2 SHA-256 Verifier
 */
object Aapt2OfficialDownloader {
    fun sha256Hex(bytes: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    fun verifyDigest(bytes: ByteArray, expectedHex: String): Boolean {
        return sha256Hex(bytes).equals(expectedHex.trim().substringBefore(" "), ignoreCase = true)
    }
}
