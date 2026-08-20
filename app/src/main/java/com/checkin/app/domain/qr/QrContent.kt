package com.checkin.app.domain.qr

/**
 * 二维码内容策略（纯逻辑，无 Android 依赖）。
 *
 * QR 码容量有限（字节模式约 2953 字节），模板分享内容需检查长度。
 */
object QrContent {

    /** 允许的最大内容长度（字节），超出拒绝生成。 */
    const val MAX_LENGTH = 2000

    /**
     * 校验内容可编码为二维码。
     * @return 校验通过返回 true；空白或超长返回 false
     */
    fun isValidForQr(content: String): Boolean {
        if (content.isBlank()) return false
        return content.toByteArray(Charsets.UTF_8).size <= MAX_LENGTH
    }
}
