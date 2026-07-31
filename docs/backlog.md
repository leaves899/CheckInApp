# Backlog（v1.0.1 之后）

按优先级排序。本次 v1.0.1 聚焦 CI、测试、备份安全、模板编辑体验与文档同步。

## P0（影响正确性 / 数据安全）

- 增加基于 Room in-memory / 仪器测试的 `BackupService.importJson` 端到端事务测试（当前以 `BackupCodec` 纯校验 + 事务语义保证为主）
- 生产签名配置文档化（仍不入库密钥）：CI 可选 secrets 签名
- 导入后强制刷新 Home/Statistics 订阅（目前依赖 Flow 与重新进入页面；可增加全局 “dataGeneration” 事件）

## P1（体验与可维护性）

- 模板编辑器实时防抖解析（大量 Markdown 时避免每次按键全量 parse）
- 统计页图表（原计划 Vico，尚未落地）
- 备份文件选择器 MIME 兼容性（部分 ROM 仅 `*/*`）
- Instrumentation / Compose UI 冒烟（需模拟器）

## P2（增强）

- 多语言 / 无障碍标签完善
- 小部件（桌面今日进度）
- 导出 CSV 周报
- 可选生物识别锁定本地备份文件

## 已知限制（不阻塞内测）

- Release APK 默认 debug 签名，不可用于 Play 上架
- 无真机自动化 E2E 在 CI 中运行
- `exportSchema = false`，复杂迁移依赖手写 Migration + 单测
