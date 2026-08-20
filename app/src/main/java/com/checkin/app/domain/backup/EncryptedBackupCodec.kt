package com.checkin.app.domain.backup

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.util.Base64

/**
 * 加密备份编解码（纯逻辑，JVM 可测，无 Android 依赖）。
 *
 * AES-256/GCM + PBKDF2 密钥派生：密码不落盘，
 * 输出格式 base64(iv + ciphertext + tag)。
 */
object EncryptedBackupCodec {

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_ALGORITHM = "AES"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val KEY_BITS = 256
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 100_000
    private const val SALT_BYTES = 16

    private const val MAGIC = "CKIA-ENC-v1:"

    /** 是否加密备份格式。 */
    fun isEncrypted(text: String): Boolean = text.startsWith(MAGIC)

    /**
     * 加密明文 JSON。
     * @throws IllegalArgumentException 密码为空时
     */
    fun encrypt(json: String, password: String): String {
        require(password.isNotBlank()) { "加密密码不能为空" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, KEY_ALGORITHM), GCMParameterSpec(TAG_BITS, iv))
        val cipherText = cipher.doFinal(json.toByteArray(Charsets.UTF_8))

        val output = ByteArray(salt.size + iv.size + cipherText.size)
        salt.copyInto(output, 0)
        iv.copyInto(output, salt.size)
        cipherText.copyInto(output, salt.size + iv.size)
        return MAGIC + Base64.getEncoder().encodeToString(output)
    }

    /**
     * 解密备份文本。
     * @throws IllegalArgumentException 密码错误、格式损坏或内容被篡改时
     */
    fun decrypt(encrypted: String, password: String): String {
        if (!isEncrypted(encrypted)) {
            throw IllegalArgumentException("不是加密备份格式")
        }
        require(password.isNotBlank()) { "解密密码不能为空" }
        val raw = try {
            Base64.getDecoder().decode(encrypted.removePrefix(MAGIC))
        } catch (e: Exception) {
            throw IllegalArgumentException("加密备份格式损坏", e)
        }
        if (raw.size < SALT_BYTES + IV_BYTES) {
            throw IllegalArgumentException("加密备份格式损坏")
        }
        val salt = raw.copyOfRange(0, SALT_BYTES)
        val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val cipherText = raw.copyOfRange(SALT_BYTES + IV_BYTES, raw.size)
        val key = deriveKey(password, salt)

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, KEY_ALGORITHM), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (e: Exception) {
            throw IllegalArgumentException("解密失败：密码错误或数据被篡改", e)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
    }
}
