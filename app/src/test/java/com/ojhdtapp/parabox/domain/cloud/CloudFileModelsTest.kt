package com.ojhdtapp.parabox.domain.cloud

import org.junit.Assert.assertEquals
import org.junit.Test

class CloudFileModelsTest {

    private val sampleFiles = listOf(
        CloudFileItem(
            id = "1",
            name = "vacation_photo.jpg",
            sizeBytes = 2_000_000L,
            mimeType = "image/jpeg",
            modifiedTimeMillis = 1000L,
            provider = CloudProviderType.GOOGLE_DRIVE,
        ),
        CloudFileItem(
            id = "2",
            name = "demo_clip.mp4",
            sizeBytes = 15_000_000L,
            mimeType = "video/mp4",
            modifiedTimeMillis = 3000L,
            provider = CloudProviderType.GOOGLE_DRIVE,
        ),
        CloudFileItem(
            id = "3",
            name = "voice_note.m4a",
            sizeBytes = 500_000L,
            mimeType = "application/octet-stream",
            modifiedTimeMillis = 2000L,
            provider = CloudProviderType.ONEDRIVE,
        ),
        CloudFileItem(
            id = "4",
            name = "Report_Final.pdf",
            sizeBytes = 4_000_000L,
            mimeType = "application/pdf",
            modifiedTimeMillis = 4000L,
            provider = CloudProviderType.ONEDRIVE,
        ),
    )

    @Test
    fun categoryDetection_handlesMimeAndExtensionFallback() {
        assertEquals(CloudFileCategory.IMAGE, sampleFiles[0].category)
        assertEquals(CloudFileCategory.VIDEO, sampleFiles[1].category)
        assertEquals(CloudFileCategory.AUDIO, sampleFiles[2].category)
        assertEquals(CloudFileCategory.OTHER, sampleFiles[3].category)
    }

    @Test
    fun filterAndSort_sortsByModifiedAndSize() {
        val byTime = CloudFileFilterHelper.filterAndSort(
            items = sampleFiles,
            query = "",
            category = CloudFileCategory.ALL,
            sortOrder = CloudFileSortOrder.MODIFIED_DESC,
        )
        assertEquals(listOf("4", "2", "3", "1"), byTime.map { it.id })

        val bySize = CloudFileFilterHelper.filterAndSort(
            items = sampleFiles,
            query = "",
            category = CloudFileCategory.ALL,
            sortOrder = CloudFileSortOrder.SIZE_DESC,
        )
        assertEquals(listOf("2", "4", "1", "3"), bySize.map { it.id })
    }

    @Test
    fun filterAndSort_filtersByCategoryAndCaseInsensitiveQuery() {
        val onlyVideo = CloudFileFilterHelper.filterAndSort(
            items = sampleFiles,
            query = "",
            category = CloudFileCategory.VIDEO,
            sortOrder = CloudFileSortOrder.MODIFIED_DESC,
        )
        assertEquals(listOf("2"), onlyVideo.map { it.id })

        val queryMatch = CloudFileFilterHelper.filterAndSort(
            items = sampleFiles,
            query = "report",
            category = CloudFileCategory.ALL,
            sortOrder = CloudFileSortOrder.MODIFIED_DESC,
        )
        assertEquals(listOf("4"), queryMatch.map { it.id })
    }

    @Test
    fun parseIso8601ToEpochMillis_parsesValidAndInvalidInputs() {
        assertEquals(1700000000000L, CloudFileFilterHelper.parseIso8601ToEpochMillis("2023-11-14T22:13:20Z"))
        assertEquals(0L, CloudFileFilterHelper.parseIso8601ToEpochMillis(null))
        assertEquals(0L, CloudFileFilterHelper.parseIso8601ToEpochMillis("not-a-date"))
    }
}
