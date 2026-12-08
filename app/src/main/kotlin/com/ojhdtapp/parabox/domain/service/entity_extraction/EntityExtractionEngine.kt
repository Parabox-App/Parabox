package com.ojhdtapp.parabox.domain.service.entity_extraction

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class EntityExtractionEngine(
    private val structuredExtractor: StructuredEntityExtractor = StructuredEntityExtractor(),
    private val dateTimeExtractor: ChineseDateTimeExtractor = ChineseDateTimeExtractor(),
    private val personNameExtractor: PersonNameExtractor = ContactAndHeuristicPersonExtractor(),
    private val maxCacheEntries: Int = 512,
) {
    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, List<ExtractedEntity>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<ExtractedEntity>>?): Boolean {
            return size > maxCacheEntries
        }
    }

    @Volatile
    private var contactVersion: Int = 0

    fun updateKnownContacts(contacts: List<ContactNameCandidate>) {
        val extractor = personNameExtractor as? ContactAndHeuristicPersonExtractor ?: return
        extractor.updateContacts(contacts)
        contactVersion++
        clearCache()
    }

    fun clearCache() {
        synchronized(cacheLock) {
            cache.clear()
        }
    }

    suspend fun extract(
        text: String,
        referenceTimeMillis: Long,
        excludedRanges: List<IntRange> = emptyList(),
    ): List<ExtractedEntity> = withContext(Dispatchers.Default) {
        extractSync(text, referenceTimeMillis, excludedRanges)
    }

    fun extractSync(
        text: String,
        referenceTimeMillis: Long,
        excludedRanges: List<IntRange> = emptyList(),
    ): List<ExtractedEntity> {
        if (text.isBlank()) return emptyList()

        // Bucket referenceTimeMillis to the minute so cache keys stay compact while preserving minute accuracy
        val refMinuteBucket = referenceTimeMillis / 60_000L
        val excludedKey = if (excludedRanges.isEmpty()) "" else excludedRanges.joinToString(",") { "${it.first}-${it.last}" }
        val cacheKey = "$contactVersion|$refMinuteBucket|$excludedKey|${text.hashCode()}|$text"

        synchronized(cacheLock) {
            cache[cacheKey]?.let { return it }
        }

        val candidates = mutableListOf<ExtractedEntity>()
        candidates += structuredExtractor.extract(text)
        candidates += dateTimeExtractor.extract(text, referenceTimeMillis)
        candidates += personNameExtractor.extract(text)

        val resolved = resolveConflicts(candidates, excludedRanges)

        synchronized(cacheLock) {
            cache[cacheKey] = resolved
        }
        return resolved
    }

    private fun resolveConflicts(
        candidates: List<ExtractedEntity>,
        excludedRanges: List<IntRange>,
    ): List<ExtractedEntity> {
        if (candidates.isEmpty()) return emptyList()

        // Filter out entities overlapping excluded ranges (e.g. @mentions)
        val filtered = if (excludedRanges.isEmpty()) {
            candidates
        } else {
            candidates.filter { entity ->
                excludedRanges.none { overlaps(it, entity.range) }
            }
        }

        // Sort by: higher priority first, then longer span first, then earlier startIndex
        val sorted = filtered.sortedWith(
            compareByDescending<ExtractedEntity> { it.type.priority }
                .thenByDescending { it.endIndex - it.startIndex }
                .thenBy { it.startIndex }
        )

        val accepted = mutableListOf<ExtractedEntity>()
        for (candidate in sorted) {
            if (accepted.none { overlaps(it.range, candidate.range) }) {
                accepted += candidate
            }
        }
        return accepted.sortedBy { it.startIndex }
    }

    private fun overlaps(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last
}
