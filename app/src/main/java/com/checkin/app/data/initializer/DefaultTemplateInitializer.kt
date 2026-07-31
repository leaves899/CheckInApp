package com.checkin.app.data.initializer

import android.content.Context
import android.util.Log
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.parser.MarkdownParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 默认模板初始化器
 * 负责在应用首次启动时加载预置模板到数据库
 */
@Singleton
class DefaultTemplateInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val templateRepository: TemplateRepository,
    private val markdownParser: MarkdownParser
) {
    companion object {
        private const val TAG = "DefaultTemplateInitializer"
    }
    /**
     * 检查并初始化默认模板
     * 仅在数据库为空时执行
     */
    fun initializeIfNeeded() {
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            val templateList = templateRepository.getAllTemplates().first()
            if (templateList.isEmpty()) {
                loadDefaultTemplates()
            }
        }
    }

    /**
     * 从assets加载默认模板
     * 自动从Markdown内容中提取标题和描述
     */
    suspend fun loadDefaultTemplates() {
        try {
            val markdownContent = context.assets.open("templates/fat_loss_muscle_running.md")
                .bufferedReader()
                .use { it.readText() }

            // 从Markdown内容中自动提取标题和描述
            val title = markdownParser.extractTitle(markdownContent) ?: "减脂增肌跑步版"
            val description = markdownParser.extractDescription(markdownContent)
                ?: "周打卡总表，包含力量训练、跑步和腹肌训练，适合减脂增肌目标"

            val template = PlanTemplate(
                name = title,
                description = description,
                markdownContent = markdownContent,
                createdAt = System.currentTimeMillis(),
                isActive = true
            )

            val templateId = templateRepository.insertTemplate(template)

            // 解析Markdown并创建任务
            val tasksMap = markdownParser.parse(markdownContent)
            val tasks = tasksMap.flatMap { (_, dayTasks) ->
                dayTasks.map { task ->
                    task.copy(templateId = templateId)
                }
            }

            if (tasks.isNotEmpty()) {
                templateRepository.insertAllTasks(tasks)
            }

            // 默认模板恢复后成为唯一当前模板。
            templateRepository.activateTemplate(templateId)

            Log.d(TAG, "Default template loaded: $title")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load default templates", e)
        }
    }
}
