package com.checkin.app.data.repository

import com.checkin.app.data.database.dao.DailyTaskDao
import com.checkin.app.data.database.dao.PlanTemplateDao
import com.checkin.app.data.model.PlanTemplate
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TemplateRepositoryTest {

    private val templateDao = mockk<PlanTemplateDao>(relaxed = true)
    private val taskDao = mockk<DailyTaskDao>(relaxed = true)
    private val repository = TemplateRepository(templateDao, taskDao)

    @Test
    fun activateTemplate_doesNotDeactivateOthers() = runTest {
        repository.activateTemplate(2L)

        coVerify(exactly = 0) { templateDao.deactivateAll() }
        coVerify { templateDao.activate(2L) }
    }

    @Test
    fun deactivateTemplate_deactivatesSingleTemplate() = runTest {
        repository.deactivateTemplate(1L)

        coVerify { templateDao.deactivate(1L) }
        coVerify(exactly = 0) { templateDao.deactivateAll() }
    }

    @Test
    fun getActiveTemplatesOnce_returnsAllActiveTemplates() = runTest {
        val templates = listOf(
            PlanTemplate(id = 1L, name = "A", description = "", markdownContent = "# A", createdAt = 1L, isActive = true),
            PlanTemplate(id = 2L, name = "B", description = "", markdownContent = "# B", createdAt = 2L, isActive = true)
        )
        every { templateDao.getActiveTemplates() } returns flowOf(templates)

        val result = repository.getActiveTemplatesOnce()

        assertEquals(2, result.size)
        assertEquals(listOf(1L, 2L), result.map { it.id })
    }

    @Test
    fun getActiveTemplatesOnce_returnsEmptyWhenNoneActive() = runTest {
        every { templateDao.getActiveTemplates() } returns flowOf(emptyList())

        val result = repository.getActiveTemplatesOnce()

        assertEquals(0, result.size)
    }
}