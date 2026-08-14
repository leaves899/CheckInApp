package com.checkin.app.domain.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {

    @Test
    fun `lock requires unlock when enabled and not unlocked`() {
        assertTrue(AppLockPolicy.shouldRequireUnlock(enabled = true, unlocked = false))
    }

    @Test
    fun `no lock when disabled`() {
        assertFalse(AppLockPolicy.shouldRequireUnlock(enabled = false, unlocked = false))
    }

    @Test
    fun `no lock after unlock`() {
        assertFalse(AppLockPolicy.shouldRequireUnlock(enabled = true, unlocked = true))
    }

    @Test
    fun `backgrounding resets unlocked state`() {
        assertFalse(AppLockPolicy.onBackgrounded(unlocked = true))
    }
}
