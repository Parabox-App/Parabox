package com.ojhdtapp.parabox.domain.service.entity_extraction

enum class EntityType(val priority: Int) {
    URL(5),
    EMAIL(4),
    PHONE(3),
    DATE_TIME(2),
    PERSON(1),
}

sealed interface EntityMetadata {
    data class Url(
        val normalizedUrl: String,
    ) : EntityMetadata

    data class Phone(
        val dialNumber: String,
        val displayFormatted: String,
    ) : EntityMetadata

    data class Email(
        val address: String,
    ) : EntityMetadata

    data class DateTime(
        val startEpochMillis: Long,
        val endEpochMillis: Long?,
        val isAllDay: Boolean,
        val formattedSummary: String,
    ) : EntityMetadata

    data class Person(
        val name: String,
        val matchedContactId: Long? = null,
    ) : EntityMetadata
}

data class ExtractedEntity(
    val type: EntityType,
    val rawText: String,
    val startIndex: Int,
    val endIndex: Int,
    val metadata: EntityMetadata,
) {
    val range: IntRange get() = startIndex until endIndex
}

interface PersonNameExtractor {
    fun extract(text: String): List<ExtractedEntity>
}
