package com.checkin.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.checkin.app.data.initializer.DefaultTemplateInitializer
import com.checkin.app.data.model.DailyTask
import com.checkin.app.data.model.PlanTemplate
import com.checkin.app.data.repository.TemplateRepository
import com.checkin.app.domain.parser.MarkdownParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 模板视图模型
 * 管理训练计划模板的创建、编辑、删除
 */
@HiltViewModel
class TemplateViewModel @Inject constructor(
    private val templateRepository: TemplateRepository,
    private val markdownParser: MarkdownParser,
    private val defaultTemplateInitializer: DefaultTemplateInitializer
) : ViewModel() {

    private val _templates = MutableStateFlow<List<PlanTemplate>>(emptyList())
    val templates: StateFlow<List<PlanTemplate>> = _templates.asStateFlow()

    private val _currentTemplate = MutableStateFlow<PlanTemplate?>(null)
    val currentTemplate: StateFlow<PlanTemplate?> = _currentTemplate.asStateFlow()

    private val _parsedTasks = MutableStateFlow<Map<Int, List<DailyTask>>>(emptyMap())
    val parsedTasks: StateFlow<Map<Int, List<DailyTask>>> = _parsedTasks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // 预览加载状态（独立于主加载状态，避免预览时影响UI）
    private val _isPreviewLoading = MutableStateFlow(false)
    val isPreviewLoading: StateFlow<Boolean> = _isPreviewLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // 编辑器状态
    private val _editorName = MutableStateFlow("")
    val editorName: StateFlow<String> = _editorName.asStateFlow()

    private val _editorDescription = MutableStateFlow("")
    val editorDescription: StateFlow<String> = _editorDescription.asStateFlow()

    private val _editorMarkdown = MutableStateFlow("")
    val editorMarkdown: StateFlow<String> = _editorMarkdown.asStateFlow()

    private val _isEditing = MutableStateFlow(false)  // 是否编辑模式
    val isEditing: StateFlow<Boolean> = _isEditing.asStateFlow()

    // 模板列表是否已加载（懒加载标记）
    private var templatesLoaded = false

    private val _saveSuccess = MutableStateFlow(false)
    val saveSuccess: StateFlow<Boolean> = _saveSuccess.asStateFlow()

    /**
     * 加载所有模板（懒加载，只在需要时调用）
     * 避免在编辑器页面不需要模板列表时浪费资源
     */
    fun loadTemplates() {
        if (templatesLoaded) return  // 已加载则跳过
        templatesLoaded = true
        viewModelScope.launch {
            templateRepository.getAllTemplates().collect { templates ->
                _templates.value = templates
            }
        }
    }

    /**
     * 解析Markdown内容（用于预览）
     * 使用独立的 _isPreviewLoading 状态，避免干扰主加载状态
     */
    fun parseMarkdown(markdown: String) {
        viewModelScope.launch {
            try {
                _isPreviewLoading.value = true
                _error.value = null
                val tasks = markdownParser.parse(markdown)
                _parsedTasks.value = tasks
            } catch (e: Exception) {
                _error.value = "解析失败: ${e.message}"
            } finally {
                _isPreviewLoading.value = false
            }
        }
    }

    /**
     * 删除模板
     */
    fun deleteTemplate(template: PlanTemplate) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                templateRepository.deleteTemplate(template)
                if (_currentTemplate.value?.id == template.id) {
                    _currentTemplate.value = null
                }
                val remaining = templateRepository.getAllTemplatesOnce()
                if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                    templateRepository.activateTemplate(remaining.first().id)
                }
            } catch (e: Exception) {
                _error.value = "删除失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * 选择模板
     */
    fun selectTemplate(template: PlanTemplate) {
        _currentTemplate.value = template
    }

    /** 将模板设为首页当前计划。 */
    fun activateTemplate(template: PlanTemplate) {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                templateRepository.activateTemplate(template.id)
            } catch (e: Exception) {
                _error.value = "切换模板失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * 初始化新建模板编辑器
     */
    fun initNewTemplate() {
        _isEditing.value = false
        _editorName.value = ""
        _editorDescription.value = ""
        _editorMarkdown.value = ""
        _parsedTasks.value = emptyMap()
        _saveSuccess.value = false
        _error.value = null
    }

    /**
     * 根据ID加载模板并初始化编辑器
     */
    fun loadAndInitEditTemplate(templateId: Long) {
        viewModelScope.launch {
            val template = templateRepository.getTemplateById(templateId)
            if (template != null) {
                initEditTemplate(template)
            } else {
                _error.value = "模板不存在"
            }
        }
    }

    /**
     * 初始化编辑现有模板
     */
    fun initEditTemplate(template: PlanTemplate) {
        _isEditing.value = true
        _currentTemplate.value = template
        _editorName.value = template.name
        _editorDescription.value = template.description
        _editorMarkdown.value = template.markdownContent
        _saveSuccess.value = false
        _error.value = null
        // 解析现有内容预览
        parseMarkdown(template.markdownContent)
    }

    /**
     * 更新编辑器名称
     */
    fun updateEditorName(name: String) {
        _editorName.value = name
    }

    /**
     * 更新编辑器描述
     */
    fun updateEditorDescription(description: String) {
        _editorDescription.value = description
    }

    /**
     * 更新编辑器Markdown内容
     * 自动提取标题作为模板名称（如果名称为空）
     */
    fun updateEditorMarkdown(markdown: String) {
        _editorMarkdown.value = markdown

        // 自动提取标题作为模板名称（仅当名称为空时）
        if (_editorName.value.isEmpty()) {
            val title = markdownParser.extractTitle(markdown)
            if (title != null) {
                _editorName.value = title
            }
        }

        // 自动提取描述（仅当描述为空时）
        if (_editorDescription.value.isEmpty()) {
            val description = markdownParser.extractDescription(markdown)
            if (description != null) {
                _editorDescription.value = description
            }
        }
    }

    /**
     * 预览当前Markdown
     */
    fun previewCurrentMarkdown() {
        parseMarkdown(_editorMarkdown.value)
    }

    /**
     * 保存编辑器中的模板（创建或更新）
     * 在协程中执行，保存完成后设置saveSuccess
     */
    fun saveFromEditor() {
        val name = _editorName.value.trim()
        val description = _editorDescription.value.trim()
        val markdown = _editorMarkdown.value.trim()

        if (name.isEmpty()) {
            _error.value = "请输入模板名称"
            return
        }
        if (markdown.isEmpty()) {
            _error.value = "请输入Markdown内容"
            return
        }

        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null

                val tasks = markdownParser.parse(markdown)
                val flattenedTasks = tasks.values.flatten()
                val validationError = validateTasks(flattenedTasks)
                if (validationError != null) {
                    _error.value = validationError
                    return@launch
                }

                if (_isEditing.value) {
                    // 更新现有模板
                    val existing = _currentTemplate.value ?: return@launch
                    val updated = existing.copy(
                        name = name,
                        description = description,
                        markdownContent = markdown
                    )
                    templateRepository.updateTemplate(updated)
                    val tasksWithTemplateId = flattenedTasks.map { task ->
                        task.copy(templateId = updated.id)
                    }
                    templateRepository.replaceTasksPreservingHistory(updated.id, tasksWithTemplateId)
                    _currentTemplate.value = updated
                } else {
                    // 创建新模板
                    val template = PlanTemplate(
                        name = name,
                        description = description,
                        markdownContent = markdown,
                        createdAt = System.currentTimeMillis()
                    )
                    val templateId = templateRepository.insertTemplate(template)
                    val tasksWithTemplateId = flattenedTasks.map { task ->
                        task.copy(templateId = templateId)
                    }
                    templateRepository.insertAllTasks(tasksWithTemplateId)
                    templateRepository.activateTemplate(templateId)
                    _currentTemplate.value = template.copy(id = templateId)
                }
                _saveSuccess.value = true
            } catch (e: Exception) {
                _error.value = "保存失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * 重置保存成功状态
     */
    fun resetSaveSuccess() {
        _saveSuccess.value = false
    }

    /**
     * 清除错误
     */
    fun clearError() {
        _error.value = null
    }

    private fun validateTasks(tasks: List<DailyTask>): String? {
        if (tasks.isEmpty()) return "Markdown中没有可识别的任务"
        if (tasks.any { it.taskType == "NUMBER" && it.targetValue == null }) {
            return "数字任务必须填写目标，例如：目标：20"
        }
        if (tasks.any { it.taskType == "NUMBER" && (it.targetValue ?: 0) <= 0 }) {
            return "数字任务目标必须大于0"
        }
        return null
    }

    /**
     * 恢复默认模板
     */
    fun restoreDefaultTemplates() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                defaultTemplateInitializer.loadDefaultTemplates()
            } catch (e: Exception) {
                _error.value = "恢复失败: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
