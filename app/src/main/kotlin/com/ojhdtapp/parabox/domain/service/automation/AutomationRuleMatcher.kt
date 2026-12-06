package com.ojhdtapp.parabox.domain.service.automation

import com.ojhdtapp.parabox.data.local.entity.AutomationActionType
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.ui.file.WorkFileCategory

data class AutomationCandidate(
    val messageId: Long,
    val elementIndex: Int,
    val connectionId: Long,
    val connectionName: String,
    val chatId: Long,
    val chatName: String,
    val fileName: String,
    val extension: String,
    val fileSize: Long,
    val mimeType: String,
    val isVideo: Boolean,
    val category: WorkFileCategory,
)

/**
 * Pure rule-matching and multi-rule coordination helper for Work tab automation.
 */
object AutomationRuleMatcher {

    fun matches(rule: AutomationRuleEntity, candidate: AutomationCandidate): Boolean {
        if (!rule.enabled) return false

        val connectionIds = rule.connectionIdList()
        if (connectionIds.isNotEmpty() && candidate.connectionId !in connectionIds) {
            return false
        }

        val chatIds = rule.chatIdList()
        if (chatIds.isNotEmpty() && candidate.chatId !in chatIds) {
            return false
        }

        val categories = rule.fileCategoryList()
        if (categories.isNotEmpty() && candidate.category.name !in categories) {
            return false
        }

        val minSize = rule.minSizeBytes
        val maxSize = rule.maxSizeBytes
        if (minSize != null || maxSize != null) {
            if (candidate.fileSize <= 0L) return false
            if (minSize != null && candidate.fileSize < minSize) return false
            if (maxSize != null && candidate.fileSize > maxSize) return false
        }

        return true
    }

    fun findMatchingRules(
        rules: List<AutomationRuleEntity>,
        candidate: AutomationCandidate,
    ): List<AutomationRuleEntity> = rules.filter { matches(it, candidate) }

    /**
     * Multi-rule safety policy: if any matching rule wants to keep the downloaded file locally
     * (`DOWNLOAD_ONLY` or `DOWNLOAD_AND_UPLOAD`), do not delete the local file even if another
     * matching rule requested `DOWNLOAD_UPLOAD_AND_DELETE_LOCAL`.
     */
    fun shouldDeleteLocalAfterUpload(matchingRules: List<AutomationRuleEntity>): Boolean {
        if (matchingRules.isEmpty()) return false
        val anyRequestsDelete = matchingRules.any {
            it.actionType == AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL
        }
        val anyRequestsKeepLocal = matchingRules.any {
            it.actionType == AutomationActionType.DOWNLOAD_ONLY ||
                it.actionType == AutomationActionType.DOWNLOAD_AND_UPLOAD
        }
        return anyRequestsDelete && !anyRequestsKeepLocal
    }
}
