package com.checkin.app.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedBackupCodecTest {

    private val json = "{\"schemaVersion\":1,\"templates\":[]}"

    @Test
    fun `encrypt produces encrypted format`() {
        val encrypted = EncryptedBackupCodec.encrypt(json, "password123")

        assertTrue(EncryptedBackupCodec.isEncrypted(encrypted))
        assertFalse(encrypted.contains("schemaVersion"))
    }

    @Test
    fun `round trip decrypts with same password`() {
        val encrypted = EncryptedBackupCodec.encrypt(json, "secret")

        assertEquals(json, EncryptedBackupCodec.decrypt(encrypted, "secret"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `wrong password fails`() {
        val encrypted = EncryptedBackupCodec.encrypt(json, "correct")

        EncryptedBackupCodec.decrypt(encrypted, "wrong")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `tampered payload fails`() {
        val encrypted = EncryptedBackupCodec.encrypt(json, "secret")
        val tampered = encrypted.dropLast(4) + "AAAA"

        EncryptedBackupCodec.decrypt(tampered, "secret")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `plain text is rejected`() {
        EncryptedBackupCodec.decrypt(json, "secret")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty password rejected`() {
        EncryptedBackupCodec.encrypt(json, "  ")
    }

    @Test
    fun `isEncrypted detects magic prefix only`() {
        assertFalse(EncryptedBackupCodec.isEncrypted("plain json"))
    }
}
