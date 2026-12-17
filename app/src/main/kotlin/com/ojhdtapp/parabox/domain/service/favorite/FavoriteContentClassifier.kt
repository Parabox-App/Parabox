package com.ojhdtapp.parabox.domain.service.favorite

import com.ojhdtapp.parabox.data.local.entity.FavoriteCategoryMask
import com.ojhdtapp.parabox.domain.service.entity_extraction.EntityMetadata
import com.ojhdtapp.parabox.domain.service.entity_extraction.StructuredEntityExtractor
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo

data class FavoriteClassificationResult(
    val categoryMask: Int,
    val extractedUrls: List<String>,
)

class FavoriteContentClassifier(
    private val structuredExtractor: StructuredEntityExtractor = StructuredEntityExtractor(),
) {
    fun classify(
        contents: List<ParaboxMessageElement>,
        contentString: String,
    ): FavoriteClassificationResult {
        var mask = 0
        val textParts = mutableListOf<String>()

        fun inspectElement(element: ParaboxMessageElement) {
            when (element) {
                is ParaboxPlainText -> {
                    if (element.text.isNotBlank()) {
                        mask = mask or FavoriteCategoryMask.TEXT
                        textParts.add(element.text)
                    }
                }
                is ParaboxAnnotatedText -> {
                    element.list.forEach { child -> inspectElement(child) }
                }
                is ParaboxAt -> {
                    mask = mask or FavoriteCategoryMask.TEXT
                    textParts.add("@${element.target.basicInfo.name ?: element.target.uid}")
                }
                is ParaboxAtAll -> {
                    mask = mask or FavoriteCategoryMask.TEXT
                }
                is ParaboxImage -> {
                    mask = mask or FavoriteCategoryMask.MEDIA
                }
                is ParaboxVideo -> {
                    mask = mask or FavoriteCategoryMask.MEDIA
                }
                is ParaboxFile -> {
                    mask = mask or FavoriteCategoryMask.FILE
                }
                is ParaboxAudio -> {
                    mask = mask or FavoriteCategoryMask.AUDIO
                }
                is ParaboxLocation -> {
                    mask = mask or FavoriteCategoryMask.OTHER
                }
                is ParaboxForward -> {
                    mask = mask or FavoriteCategoryMask.OTHER
                }
                is ParaboxQuoteReply -> {
                    // Quote header does not independently determine category
                }
                is ParaboxUnsupported -> {
                    mask = mask or FavoriteCategoryMask.OTHER
                }
            }
        }

        contents.forEach(::inspectElement)

        val combinedText = if (textParts.isNotEmpty()) {
            textParts.joinToString("\n")
        } else {
            contentString
        }

        val urls = if (combinedText.isNotBlank()) {
            structuredExtractor.extractUrls(combinedText)
                .mapNotNull { (it.metadata as? EntityMetadata.Url)?.normalizedUrl }
                .distinct()
        } else {
            emptyList()
        }

        if (urls.isNotEmpty()) {
            mask = mask or FavoriteCategoryMask.LINK
        }

        if (mask == 0 && contentString.isNotBlank()) {
            mask = FavoriteCategoryMask.TEXT
        }

        return FavoriteClassificationResult(
            categoryMask = mask,
            extractedUrls = urls,
        )
    }
}
