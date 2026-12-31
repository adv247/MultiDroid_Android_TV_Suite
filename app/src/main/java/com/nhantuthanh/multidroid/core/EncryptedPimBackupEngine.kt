package com.nhantuthanh.multidroid.core

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Clean-room AES-256-CBC + PBKDF2-HMAC-SHA256 (.mdenc) interoperable with MultiDroid Desktop v32.4
 */
object EncryptedPimBackupEngine {
    private val MAGIC = "MDENC1".toByteArray(Charsets.US_ASCII)

    fun encrypt(plainBytes: ByteArray, passphrase: String): ByteArray {
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(16).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(iv))
        val enc = cipher.doFinal(plainBytes)
        return MAGIC + salt + iv + enc
    }

    fun decrypt(mdencBytes: ByteArray, passphrase: String): ByteArray {
        require(mdencBytes.size > 38 && mdencBytes.copyOfRange(0, 6).contentEquals(MAGIC)) {
            "Invalid MDENC1 header"
        }
        val salt = mdencBytes.copyOfRange(6, 22)
        val iv = mdencBytes.copyOfRange(22, 38)
        val cipherBytes = mdencBytes.copyOfRange(38, mdencBytes.size)
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
        return cipher.doFinal(cipherBytes)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 100_000, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}
