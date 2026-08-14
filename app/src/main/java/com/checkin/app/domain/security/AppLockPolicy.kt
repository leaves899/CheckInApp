package com.checkin.app.domain.security

/**
 * 应用锁策略（纯逻辑，无 Android 依赖）。
 *
 * 生物识别/设备凭据锁：开启后应用启动或从后台恢复时要求验证解锁。
 */
object AppLockPolicy {

    /**
     * 是否要求解锁：锁开启且当前未解锁。
     */
    fun shouldRequireUnlock(enabled: Boolean, unlocked: Boolean): Boolean =
        enabled && !unlocked

    /**
     * 应用进入后台后视为锁定（下次恢复需重新验证）。
     */
    fun onBackgrounded(unlocked: Boolean): Boolean = false
}
