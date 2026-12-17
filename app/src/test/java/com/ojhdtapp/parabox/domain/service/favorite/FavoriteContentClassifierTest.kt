package com.ojhdtapp.parabox.domain.service.favorite

import com.ojhdtapp.parabox.data.local.entity.FavoriteCategoryMask
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteContentClassifierTest {

    private val classifier = FavoriteContentClassifier()

    @Test
    fun classifyPlainTextWithoutLinks() {
        val result = classifier.classify(
            contents = listOf(ParaboxPlainText("明天上午十点开会讨论需求")),
            contentString = "明天上午十点开会讨论需求",
        )
        assertEquals(FavoriteCategoryMask.TEXT, result.categoryMask)
        assertTrue(result.extractedUrls.isEmpty())
    }

    @Test
    fun classifyTextWithLinksSetsBothTextAndLinkMask() {
        val text = "参考设计文档 https://telegram.org/blog/saved-messages-2-0 和 github.com/ojhdt/Parabox"
        val result = classifier.classify(
            contents = listOf(ParaboxPlainText(text)),
            contentString = text,
        )
        assertTrue((result.categoryMask and FavoriteCategoryMask.TEXT) > 0)
        assertTrue((result.categoryMask and FavoriteCategoryMask.LINK) > 0)
        assertEquals(
            listOf(
                "https://telegram.org/blog/saved-messages-2-0",
                "https://github.com/ojhdt/Parabox",
            ),
            result.extractedUrls,
        )
    }

    @Test
    fun classifyMediaFileAndAudioMessages() {
        val imageResult = classifier.classify(
            contents = listOf(ParaboxImage(resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo)),
            contentString = "[Image]",
        )
        assertEquals(FavoriteCategoryMask.MEDIA, imageResult.categoryMask)

        val videoResult = classifier.classify(
            contents = listOf(ParaboxVideo(length = 12L, resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo)),
            contentString = "[Video]",
        )
        assertEquals(FavoriteCategoryMask.MEDIA, videoResult.categoryMask)

        val fileResult = classifier.classify(
            contents = listOf(
                ParaboxFile(
                    name = "spec.pdf",
                    extension = "pdf",
                    size = 1024L,
                    lastModifiedTime = 0L,
                    resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                )
            ),
            contentString = "[File]spec.pdf",
        )
        assertEquals(FavoriteCategoryMask.FILE, fileResult.categoryMask)

        val audioResult = classifier.classify(
            contents = listOf(ParaboxAudio(length = 5L, resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo)),
            contentString = "[Audio]",
        )
        assertEquals(FavoriteCategoryMask.AUDIO, audioResult.categoryMask)
    }

    @Test
    fun classifyMixedImageAndCaptionText() {
        val result = classifier.classify(
            contents = listOf(
                ParaboxImage(resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo),
                ParaboxPlainText("UI 规范参考图"),
            ),
            contentString = "[Image] UI 规范参考图",
        )
        assertTrue((result.categoryMask and FavoriteCategoryMask.MEDIA) > 0)
        assertTrue((result.categoryMask and FavoriteCategoryMask.TEXT) > 0)
    }
}
