package com.ojhdtapp.parabox.domain.service.automation

import com.ojhdtapp.parabox.data.local.entity.AutomationActionType
import com.ojhdtapp.parabox.data.local.entity.AutomationCloudProvider
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.ui.file.AutomationRuleDraft
import com.ojhdtapp.parabox.ui.file.AutomationSizeUnit
import com.ojhdtapp.parabox.ui.file.WorkFileCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationRuleMatcherTest {

    private fun sampleCandidate(
        connectionId: Long = 10L,
        chatId: Long = 100L,
        category: WorkFileCategory = WorkFileCategory.VIDEO,
        fileSize: Long = 20L * 1024L * 1024L,
    ) = AutomationCandidate(
        messageId = 1L,
        elementIndex = 0,
        connectionId = connectionId,
        connectionName = "Telegram",
        chatId = chatId,
        chatName = "Test Group",
        fileName = "clip.mp4",
        extension = "mp4",
        fileSize = fileSize,
        mimeType = "video/mp4",
        isVideo = category == WorkFileCategory.VIDEO,
        category = category,
    )

    @Test
    fun disabledRuleNeverMatches() {
        val rule = AutomationRuleEntity(
            ruleId = "r1",
            name = "Disabled",
            enabled = false,
        )
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate()))
    }

    @Test
    fun emptyFiltersMatchAnyCandidate() {
        val rule = AutomationRuleEntity(
            ruleId = "r1",
            name = "All",
            enabled = true,
        )
        assertTrue(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = 0L)))
        assertTrue(AutomationRuleMatcher.matches(rule, sampleCandidate(category = WorkFileCategory.DOCUMENT)))
    }

    @Test
    fun combinedConnectionChatAndCategoryFiltersUseAndSemantics() {
        val rule = AutomationRuleEntity(
            ruleId = "r2",
            name = "Filtered",
            enabled = true,
            connectionIdsJson = AutomationRuleEntity.encodeLongList(listOf(10L, 11L)),
            chatIdsJson = AutomationRuleEntity.encodeLongList(listOf(100L, 101L)),
            fileCategoriesJson = AutomationRuleEntity.encodeStringList(listOf(WorkFileCategory.VIDEO.name, WorkFileCategory.ARCHIVE.name)),
        )
        assertTrue(AutomationRuleMatcher.matches(rule, sampleCandidate(connectionId = 10L, chatId = 101L, category = WorkFileCategory.VIDEO)))
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate(connectionId = 99L, chatId = 100L, category = WorkFileCategory.VIDEO)))
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate(connectionId = 10L, chatId = 200L, category = WorkFileCategory.VIDEO)))
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate(connectionId = 10L, chatId = 100L, category = WorkFileCategory.DOCUMENT)))
    }

    @Test
    fun fileSizeBoundsAndUnknownSizeHandling() {
        val min = 10L * 1024L * 1024L
        val max = 50L * 1024L * 1024L
        val rule = AutomationRuleEntity(
            ruleId = "r3",
            name = "Size range",
            enabled = true,
            minSizeBytes = min,
            maxSizeBytes = max,
        )
        assertTrue(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = min)))
        assertTrue(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = max)))
        assertTrue(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = 25L * 1024L * 1024L)))
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = min - 1L)))
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = max + 1L)))
        assertFalse(AutomationRuleMatcher.matches(rule, sampleCandidate(fileSize = 0L)))
    }

    @Test
    fun multiRuleDeleteLocalSafetyPolicy() {
        val deleteRule = AutomationRuleEntity(
            ruleId = "del",
            name = "Upload and delete",
            actionType = AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL,
        )
        val keepDownloadRule = AutomationRuleEntity(
            ruleId = "dl",
            name = "Download only",
            actionType = AutomationActionType.DOWNLOAD_ONLY,
        )
        val keepUploadRule = AutomationRuleEntity(
            ruleId = "up",
            name = "Download and upload",
            actionType = AutomationActionType.DOWNLOAD_AND_UPLOAD,
        )

        assertTrue(AutomationRuleMatcher.shouldDeleteLocalAfterUpload(listOf(deleteRule)))
        assertFalse(AutomationRuleMatcher.shouldDeleteLocalAfterUpload(listOf(deleteRule, keepDownloadRule)))
        assertFalse(AutomationRuleMatcher.shouldDeleteLocalAfterUpload(listOf(deleteRule, keepUploadRule)))
        assertFalse(AutomationRuleMatcher.shouldDeleteLocalAfterUpload(listOf(keepUploadRule)))
        assertFalse(AutomationRuleMatcher.shouldDeleteLocalAfterUpload(emptyList()))
    }

    @Test
    fun draftSizeParsingAndEntityRoundTrip() {
        assertEquals(50L * 1024L * 1024L, AutomationRuleDraft.parseSizeToBytes("50", AutomationSizeUnit.MB))
        assertEquals(512L * 1024L, AutomationRuleDraft.parseSizeToBytes("512", AutomationSizeUnit.KB))
        assertNull(AutomationRuleDraft.parseSizeToBytes("", AutomationSizeUnit.MB))
        assertNull(AutomationRuleDraft.parseSizeToBytes("0", AutomationSizeUnit.MB))

        val entity = AutomationRuleEntity(
            ruleId = "rt",
            name = "RoundTrip",
            enabled = true,
            connectionIdsJson = AutomationRuleEntity.encodeLongList(listOf(1L, 2L)),
            chatIdsJson = AutomationRuleEntity.encodeLongList(listOf(42L)),
            fileCategoriesJson = AutomationRuleEntity.encodeStringList(listOf(WorkFileCategory.DOCUMENT.name)),
            minSizeBytes = 5L * 1024L * 1024L,
            maxSizeBytes = 100L * 1024L * 1024L,
            actionType = AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL,
            cloudProvider = AutomationCloudProvider.ONEDRIVE,
        )
        val draft = AutomationRuleDraft.fromEntity(entity)
        assertEquals("rt", draft.editingRuleId)
        assertEquals(setOf(1L, 2L), draft.selectedConnectionIds)
        assertEquals(setOf(42L), draft.selectedChatIds)
        assertEquals(setOf(WorkFileCategory.DOCUMENT), draft.selectedCategories)
        assertEquals("5", draft.minSizeText)
        assertEquals("100", draft.maxSizeText)
        assertEquals(AutomationSizeUnit.MB, draft.sizeUnit)
        assertEquals(AutomationCloudProvider.ONEDRIVE, draft.cloudProvider)
    }
}
