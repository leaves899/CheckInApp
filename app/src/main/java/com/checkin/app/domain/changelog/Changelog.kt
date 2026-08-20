package com.checkin.app.domain.changelog

/**
 * 更新日志（纯逻辑，无 Android 依赖）。
 *
 * 维护各版本的功能要点，供设置页展示。
 */
object Changelog {

    /** 单个版本条目。 */
    data class VersionEntry(
        val version: String,
        val title: String,
        val highlights: List<String>
    )

    /** 全部版本条目（新版本在前）。 */
    val entries: List<VersionEntry> = listOf(
        VersionEntry("3.0.0", "智能与云", listOf("本地训练建议引擎", "健康聚合概览")),
        VersionEntry("2.3.0", "社区与生态", listOf("图片分享卡片", "模板二维码", "多维 CSV 导出", "模板 .md 导出")),
        VersionEntry("2.2.0", "质量与发布", listOf("Compose UI 自动化测试", "性能优化", "本地崩溃日志", "无障碍增强")),
        VersionEntry("2.1.0", "健康数据与个性化", listOf("体重体脂记录", "自定义主题", "提醒增强", "循环计划", "加密自动备份", "生物识别锁")),
        VersionEntry("2.0.0", "平台能力", listOf("桌面小部件", "多语言", "模板导入", "训练周期分段", "自动备份")),
        VersionEntry("1.3.0", "目标与成就", listOf("训练目标", "成就徽章", "日历热力图", "周期对比", "月年回顾", "分享卡片")),
        VersionEntry("1.2.0", "打卡体验增强", listOf("编辑器防抖", "补卡", "备注照片", "计时任务", "批量打卡", "多模板并行", "模板分享")),
        VersionEntry("1.1.0", "数据安全与统计", listOf("备份事务测试", "生产签名", "导入刷新", "Vico 图表", "CSV 周报"))
    )

    /** 按版本号查找。 */
    fun entryFor(version: String): VersionEntry? = entries.firstOrNull { it.version == version }
}
