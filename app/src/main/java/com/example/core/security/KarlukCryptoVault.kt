package com.example.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.RandomAccessFile
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local AES-256-GCM encryption-at-rest vault backed by Android Keystore (with a private local
 * fallback key only for headless JVM/Robolectric test environments where AndroidKeyStore is absent).
 * Provides authenticated encryption, strict path confinement, and zero-overwrite secure shredding.
 */
class KarlukCryptoVault(context: Context) {

    private val appContext = context.applicationContext
    private val vaultDir = File(appContext.filesDir, VAULT_DIR_NAME)
    private val secureRandom = SecureRandom()

    val isHardwareKeystoreAvailable: Boolean
        get() = runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE)
            ks.load(null)
            true
        }.getOrDefault(false)

    private fun ensureVaultDir(): File {
        if (!vaultDir.exists()) {
            vaultDir.mkdirs()
        }
        return vaultDir
    }

    private fun resolveSafeFile(fileName: String): File {
        require(fileName.isNotBlank() && !fileName.contains('/') && !fileName.contains('\\') && !fileName.contains("..")) {
            "Invalid vault filename"
        }
        val dir = ensureVaultDir()
        val candidate = File(dir, fileName)
        require(candidate.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
            "Vault path traversal rejected"
        }
        return candidate
    }

    private fun getOrCreateSecretKey(): SecretKey {
        // Prefer Android Keystore hardware-backed AES-256-GCM key
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            return keyGen.generateKey()
        }

        // Private local 256-bit fallback for headless/test runtimes without AndroidKeyStore
        val keyFile = resolveSafeFile(FALLBACK_KEY_FILE)
        if (keyFile.exists() && keyFile.length() == 32L) {
            val raw = keyFile.readBytes()
            if (raw.size == 32) {
                return SecretKeySpec(raw, "AES")
            }
        }
        val keyBytes = ByteArray(32).also { secureRandom.nextBytes(it) }
        keyFile.writeBytes(keyBytes)
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encrypt(plaintext: ByteArray): ByteArray {
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv ?: ByteArray(GCM_IV_LENGTH).also { secureRandom.nextBytes(it) }
        val ciphertext = cipher.doFinal(plaintext)
        val out = ByteArray(MAGIC_HEADER.size + 1 + iv.size + ciphertext.size)
        System.arraycopy(MAGIC_HEADER, 0, out, 0, MAGIC_HEADER.size)
        out[MAGIC_HEADER.size] = iv.size.toByte()
        System.arraycopy(iv, 0, out, MAGIC_HEADER.size + 1, iv.size)
        System.arraycopy(ciphertext, 0, out, MAGIC_HEADER.size + 1 + iv.size, ciphertext.size)
        return out
    }

    fun decrypt(payload: ByteArray): ByteArray {
        require(payload.size > MAGIC_HEADER.size + 1 + GCM_IV_LENGTH + 16) {
            "Encrypted vault payload is truncated or invalid"
        }
        for (i in MAGIC_HEADER.indices) {
            require(payload[i] == MAGIC_HEADER[i]) { "Invalid vault payload header" }
        }
        val ivLen = payload[MAGIC_HEADER.size].toInt() and 0xFF
        require(ivLen in 12..16) { "Unsupported IV length" }
        val ivOffset = MAGIC_HEADER.size + 1
        val cipherOffset = ivOffset + ivLen
        require(payload.size > cipherOffset + 16) { "Encrypted vault payload is missing tag" }

        val iv = payload.copyOfRange(ivOffset, cipherOffset)
        val ciphertext = payload.copyOfRange(cipherOffset, payload.size)
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun writeEncrypted(fileName: String, plaintext: ByteArray): Boolean {
        return runCatching {
            val target = resolveSafeFile(fileName)
            val encrypted = encrypt(plaintext)
            val tmp = resolveSafeFile("$fileName.tmp")
            tmp.writeBytes(encrypted)
            if (!tmp.renameTo(target)) {
                target.writeBytes(encrypted)
                tmp.delete()
            }
            true
        }.getOrDefault(false)
    }

    fun readEncrypted(fileName: String): ByteArray? {
        return runCatching {
            val target = resolveSafeFile(fileName)
            if (!target.exists()) return null
            decrypt(target.readBytes())
        }.getOrNull()
    }

    fun hasEncryptedSnapshot(fileName: String = DEFAULT_STATE_FILE): Boolean {
        return runCatching {
            val target = resolveSafeFile(fileName)
            target.exists() && target.length() > MAGIC_HEADER.size + GCM_IV_LENGTH
        }.getOrDefault(false)
    }

    /**
     * Overwrites every file in the encrypted vault with zeros before unlinking and removes
     * the Android Keystore master key entry for clean-uninstall privacy guarantees.
     */
    fun secureShredAll(): Boolean {
        var success = true
        runCatching {
            if (vaultDir.exists()) {
                vaultDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        shredFile(file)
                    } else {
                        file.deleteRecursively()
                    }
                }
                vaultDir.delete()
            }
        }.onFailure { success = false }

        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE)
            ks.load(null)
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS)
            }
        }
        return success
    }

    private fun shredFile(file: File) {
        runCatching {
            val len = file.length()
            if (len > 0L) {
                RandomAccessFile(file, "rws").use { raf ->
                    raf.seek(0L)
                    val zeros = ByteArray(4096)
                    var remaining = len
                    while (remaining > 0L) {
                        val chunk = minOf(zeros.size.toLong(), remaining).toInt()
                        raf.write(zeros, 0, chunk)
                        remaining -= chunk
                    }
                    raf.fd.sync()
                }
            }
        }
        file.delete()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "karluk_vault_aes256_gcm_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val VAULT_DIR_NAME = "karluk_vault"
        private const val FALLBACK_KEY_FILE = ".vault_local.key"
        const val DEFAULT_STATE_FILE = "karluk_state.enc"
        private val MAGIC_HEADER = byteArrayOf('K'.code.toByte(), 'V'.code.toByte(), 'L'.code.toByte(), 'T'.code.toByte(), 1)
    }
}
