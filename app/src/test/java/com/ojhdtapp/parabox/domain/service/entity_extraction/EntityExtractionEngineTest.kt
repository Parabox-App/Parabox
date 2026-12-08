package com.ojhdtapp.parabox.domain.service.entity_extraction

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class EntityExtractionEngineTest {

    private val testZone = ZoneId.of("Asia/Shanghai")
    // 2026-12-08 (Tuesday) 10:00:00 +08:00
    private val refMillis = LocalDateTime.of(2026, 12, 8, 10, 0)
        .atZone(testZone)
        .toInstant()
        .toEpochMilli()

    private fun newEngine(): EntityExtractionEngine = EntityExtractionEngine(
        structuredExtractor = StructuredEntityExtractor(),
        dateTimeExtractor = ChineseDateTimeExtractor(zoneId = testZone),
        personNameExtractor = ContactAndHeuristicPersonExtractor(),
    )

    @Test
    fun extractsUrlsWithChinesePunctuationBoundaries() {
        val engine = newEngine()
        val text = "请看https://github.com/ojhdt/Parabox?tab=readme，或者访问example.com/doc。"
        val entities = engine.extractSync(text, refMillis)
        val urls = entities.filter { it.type == EntityType.URL }

        assertEquals(2, urls.size)
        assertEquals("https://github.com/ojhdt/Parabox?tab=readme", urls[0].rawText)
        assertEquals("example.com/doc", urls[1].rawText)
        assertEquals("https://example.com/doc", (urls[1].metadata as EntityMetadata.Url).normalizedUrl)
    }

    @Test
    fun extractsBalancedParenthesesInUrl() {
        val engine = newEngine()
        val text = "参考资料(https://en.wikipedia.org/wiki/Kotlin_(programming_language))很详细"
        val urls = engine.extractSync(text, refMillis).filter { it.type == EntityType.URL }

        assertEquals(1, urls.size)
        assertEquals("https://en.wikipedia.org/wiki/Kotlin_(programming_language)", urls[0].rawText)
    }

    @Test
    fun extractsChinaMobileLandlineAnd400Phones() {
        val engine = newEngine()
        val text = "请拨打138-0013-8000或座机010-87654321，客服热线400-800-8888，订单号1234567890123456不算。"
        val phones = engine.extractSync(text, refMillis).filter { it.type == EntityType.PHONE }

        assertEquals(3, phones.size)
        assertEquals("138-0013-8000", phones[0].rawText)
        assertEquals("010-87654321", phones[1].rawText)
        assertEquals("400-800-8888", phones[2].rawText)
    }

    @Test
    fun extractsChineseRelativeAndAbsoluteDateTimesAnchoredToMessageTimestamp() {
        val engine = newEngine()
        val text = "明天下午3点半开会，下周二上午10点复盘，2026年12月25日放假。"
        val dates = engine.extractSync(text, refMillis).filter { it.type == EntityType.DATE_TIME }

        assertEquals(3, dates.size)

        // 明天下午3点半 -> 2026-12-09 15:30
        val d0 = dates[0].metadata as EntityMetadata.DateTime
        assertEquals("明天下午3点半", dates[0].rawText)
        assertFalse(d0.isAllDay)
        assertEquals(
            LocalDateTime.of(2026, 12, 9, 15, 30).atZone(testZone).toInstant().toEpochMilli(),
            d0.startEpochMillis,
        )

        // 下周二上午10点 -> 2026-12-15 10:00
        val d1 = dates[1].metadata as EntityMetadata.DateTime
        assertEquals("下周二上午10点", dates[1].rawText)
        assertEquals(
            LocalDateTime.of(2026, 12, 15, 10, 0).atZone(testZone).toInstant().toEpochMilli(),
            d1.startEpochMillis,
        )

        // 2026年12月25日 -> all-day 2026-12-25
        val d2 = dates[2].metadata as EntityMetadata.DateTime
        assertEquals("2026年12月25日", dates[2].rawText)
        assertTrue(d2.isAllDay)
        assertEquals(
            LocalDateTime.of(2026, 12, 25, 0, 0).atZone(testZone).toInstant().toEpochMilli(),
            d2.startEpochMillis,
        )
    }

    @Test
    fun extractsRelativeHourAndMinuteOffsets() {
        val engine = newEngine()
        val text = "半小时后出发，2小时后到达。"
        val dates = engine.extractSync(text, refMillis).filter { it.type == EntityType.DATE_TIME }

        assertEquals(2, dates.size)
        val first = dates[0].metadata as EntityMetadata.DateTime
        assertEquals(
            LocalDateTime.of(2026, 12, 8, 10, 30).atZone(testZone).toInstant().toEpochMilli(),
            first.startEpochMillis,
        )
        val second = dates[1].metadata as EntityMetadata.DateTime
        assertEquals(
            LocalDateTime.of(2026, 12, 8, 12, 0).atZone(testZone).toInstant().toEpochMilli(),
            second.startEpochMillis,
        )
    }

    @Test
    fun extractsKnownContactsAndChineseSurnameTitlesWithoutFalsePositives() {
        val engine = newEngine()
        engine.updateKnownContacts(
            listOf(
                ContactNameCandidate(contactId = 42L, name = "林知夏"),
                ContactNameCandidate(contactId = 99L, name = "Alice"),
            )
        )
        val text = "麻烦联系林知夏和张总，顺便给李老师发一下，大家总结一下，另外问问Alice。"
        val persons = engine.extractSync(text, refMillis).filter { it.type == EntityType.PERSON }

        assertEquals(4, persons.size)

        val known = persons.first { it.rawText == "林知夏" }
        assertEquals(42L, (known.metadata as EntityMetadata.Person).matchedContactId)

        assertNotNull(persons.find { it.rawText == "张总" })
        assertNotNull(persons.find { it.rawText == "李老师" })
        assertNotNull(persons.find { it.rawText == "Alice" && (it.metadata as EntityMetadata.Person).matchedContactId == 99L })

        // "大家", "总结" must NOT be extracted as persons
        assertTrue(persons.none { it.rawText.contains("大家") || it.rawText.contains("总结") })
    }

    @Test
    fun resolvesMixedMessageAndRespectsExcludedAtRanges() {
        val engine = newEngine()
        val text = "@小明 明天下午3点半麻烦联系张总（138-0013-8000），资料在 https://example.com/doc，发 test@example.com。"
        val excluded = listOf(0 until 3) // "@小明"
        val entities = engine.extractSync(text, refMillis, excludedRanges = excluded)

        assertTrue(entities.none { it.startIndex < 3 })
        assertEquals(
            listOf(
                EntityType.DATE_TIME,
                EntityType.PERSON,
                EntityType.PHONE,
                EntityType.URL,
                EntityType.EMAIL,
            ),
            entities.map { it.type },
        )
    }
}
