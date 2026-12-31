package com.nhantuthanh.multidroid.core

import java.io.File
import java.security.MessageDigest

object OfficialReleaseVerifier {
    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read > 0) {
                digest.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyExpectedSha256(file: File, expectedHex: String): Boolean =
        computeSha256(file).equals(expectedHex.trim(), ignoreCase = true)
}
