package com.ojhdtapp.parabox.domain.service.entity_extraction

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

class ChineseDateTimeExtractor(
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    fun extract(text: String, referenceTimeMillis: Long): List<ExtractedEntity> {
        if (text.isBlank()) return emptyList()
        val refDateTime = Instant.ofEpochMilli(referenceTimeMillis).atZone(zoneId).toLocalDateTime()
        val results = mutableListOf<ExtractedEntity>()
        val occupied = mutableListOf<IntRange>()

        fun addIfFree(entity: ExtractedEntity) {
            if (occupied.none { overlaps(it, entity.range) }) {
                occupied += entity.range
                results += entity
            }
        }

        // 1. Relative duration offsets: "半小时后", "2小时后", "30分钟后", "3天后", "两周后", "1个月后"
        RELATIVE_OFFSET_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            val raw = match.value
            val halfHour = match.groups["halfHour"]?.value
            val amountStr = match.groups["amount"]?.value
            val unit = match.groups["unit"]?.value
            val dir = match.groups["dir"]?.value ?: "后"
            val sign = if (dir == "前") -1L else 1L

            val targetDateTime: LocalDateTime?
            var isAllDay = false
            if (halfHour != null) {
                targetDateTime = refDateTime.plusMinutes(30L * sign)
            } else {
                val amount = parseChineseOrArabicInt(amountStr) ?: return@forEach
                if (amount <= 0 || amount > 365) return@forEach
                targetDateTime = when (unit) {
                    "分钟", "分" -> refDateTime.plusMinutes(amount * sign)
                    "小时", "个小时", "钟头", "个钟头" -> refDateTime.plusHours(amount * sign)
                    "天", "日" -> {
                        isAllDay = true
                        refDateTime.plusDays(amount * sign)
                    }
                    "周", "星期", "个星期", "礼拜", "个礼拜" -> {
                        isAllDay = true
                        refDateTime.plusWeeks(amount * sign)
                    }
                    "个月", "月" -> {
                        isAllDay = true
                        refDateTime.plusMonths(amount * sign)
                    }
                    else -> null
                }
            }
            if (targetDateTime != null) {
                addIfFree(buildEntity(raw, start, end, targetDateTime.toLocalDate(), if (isAllDay) null else targetDateTime.toLocalTime(), isAllDay))
            }
        }

        // 2. Date + optional time expressions (ISO/slash dates, CN Y/M/D, M/D, relative day, weekday, 今晚/明早 etc.)
        COMBINED_DATE_TIME_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            val raw = match.value
            if (occupied.any { overlaps(it, start until end) }) return@forEach

            // Guard against matching inside a longer number like "1232026-12-08"
            if (start > 0 && text[start - 1].isDigit() && raw.first().isDigit()) return@forEach
            if (end < text.length && text[end].isDigit() && raw.last().isDigit()) return@forEach

            val parsed = parseCombinedMatch(match, refDateTime) ?: return@forEach
            addIfFree(buildEntity(raw, start, end, parsed.date, parsed.time, parsed.isAllDay))
        }

        // 3. Standalone time expressions with explicit period or clock format: "下午3点半", "晚上8点", "15:30"
        STANDALONE_TIME_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            val raw = match.value
            if (occupied.any { overlaps(it, start until end) }) return@forEach
            if (start > 0 && text[start - 1].isDigit() && raw.first().isDigit()) return@forEach
            if (end < text.length && text[end].isDigit() && raw.last().isDigit()) return@forEach

            val period = match.groups["period"]?.value
            val colonHour = match.groups["cHour"]?.value
            val colonMin = match.groups["cMin"]?.value
            val cnHour = match.groups["cnHour"]?.value
            val cnMin = match.groups["cnMin"]?.value
            val cnSpecial = match.groups["cnSpecial"]?.value
            // Require explicit period, colon format, or minute/special suffix to avoid false positives like "有3点建议"
            if (period == null && colonHour == null && cnSpecial == null && cnMin == null) return@forEach

            val time = parseTimeParts(
                period = period,
                colonHour = colonHour,
                colonMin = colonMin,
                cnHour = cnHour,
                cnMin = cnMin,
                cnSpecial = cnSpecial,
            ) ?: return@forEach

            val targetDate = refDateTime.toLocalDate()
            addIfFree(buildEntity(raw, start, end, targetDate, time, isAllDay = false))
        }

        return results.sortedBy { it.startIndex }
    }

    private data class ParsedDateTime(
        val date: LocalDate,
        val time: LocalTime?,
        val isAllDay: Boolean,
    )

    private fun parseCombinedMatch(match: MatchResult, ref: LocalDateTime): ParsedDateTime? {
        val refDate = ref.toLocalDate()
        var date: LocalDate? = null
        var impliedPeriod: String? = null

        // A. Numeric Y-M-D / Y/M/D / Y.M.D
        val numYear = match.groups["numY"]?.value?.toIntOrNull()
        val numMonth = match.groups["numM"]?.value?.toIntOrNull()
        val numDay = match.groups["numD"]?.value?.toIntOrNull()
        if (numYear != null && numMonth != null && numDay != null) {
            date = safeLocalDate(numYear, numMonth, numDay) ?: return null
        }

        // B. Chinese Y年M月D日/号 or M月D日/号
        if (date == null) {
            val cnM = match.groups["cnM"]?.value
            val cnD = match.groups["cnD"]?.value
            if (cnM != null && cnD != null) {
                val month = parseChineseOrArabicInt(cnM)?.toInt() ?: return null
                val day = parseChineseOrArabicInt(cnD)?.toInt() ?: return null
                val cnYStr = match.groups["cnY"]?.value
                val year = if (cnYStr != null) {
                    val parsedY = parseChineseYear(cnYStr) ?: return null
                    if (parsedY < 100) 2000 + parsedY else parsedY
                } else {
                    refDate.year
                }
                date = safeLocalDate(year, month, day) ?: return null
            }
        }

        // C. Relative month + day: "下个月5号", "这个月10日"
        if (date == null) {
            val relMonthPrefix = match.groups["relMonth"]?.value
            val relMonthDay = match.groups["relMonthDay"]?.value
            if (relMonthPrefix != null && relMonthDay != null) {
                val monthDelta = when (relMonthPrefix) {
                    "上", "上个" -> -1L
                    "下", "下个" -> 1L
                    "下下", "下下个" -> 2L
                    else -> 0L
                }
                val targetMonth = refDate.plusMonths(monthDelta)
                val day = parseChineseOrArabicInt(relMonthDay)?.toInt() ?: return null
                date = safeLocalDate(targetMonth.year, targetMonth.monthValue, day) ?: return null
            }
        }

        // D. Shorthand day+period: 今晚, 今早, 今晨, 明早, 明晚, 昨晚, 后晚
        if (date == null) {
            val shortDayPeriod = match.groups["shortDP"]?.value
            if (shortDayPeriod != null) {
                date = when (shortDayPeriod.first()) {
                    '昨' -> refDate.minusDays(1)
                    '今' -> refDate
                    '明' -> refDate.plusDays(1)
                    '后' -> refDate.plusDays(2)
                    else -> refDate
                }
                impliedPeriod = when (shortDayPeriod.last()) {
                    '早', '晨' -> "早上"
                    '晚' -> "晚上"
                    else -> null
                }
            }
        }

        // E. Relative day: 大前天, 前天, 昨天, 今天, 明天, 后天, 大后天
        if (date == null) {
            val relDay = match.groups["relDay"]?.value
            if (relDay != null) {
                val delta = when (relDay) {
                    "大前天" -> -3L
                    "前天" -> -2L
                    "昨天", "昨日" -> -1L
                    "今天", "今日", "今儿" -> 0L
                    "明天", "明日", "明儿" -> 1L
                    "后天", "后日" -> 2L
                    "大后天" -> 3L
                    else -> 0L
                }
                date = refDate.plusDays(delta)
            }
        }

        // F. Weekday: (这|本|下|下下|上)?(周|星期|礼拜)[一二三四五六日天1-7]
        if (date == null) {
            val weekDayChar = match.groups["wkDay"]?.value
            if (weekDayChar != null) {
                val targetDow = parseDayOfWeek(weekDayChar) ?: return null
                val weekPrefix = match.groups["wkPrefix"]?.value
                val currentMonday = refDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val targetInThisWeek = currentMonday.plusDays((targetDow.value - 1).toLong())
                date = when (weekPrefix) {
                    "上" -> targetInThisWeek.minusWeeks(1)
                    "下" -> targetInThisWeek.plusWeeks(1)
                    "下下" -> targetInThisWeek.plusWeeks(2)
                    "这", "本" -> targetInThisWeek
                    else -> {
                        if (!targetInThisWeek.isBefore(refDate)) targetInThisWeek else targetInThisWeek.plusWeeks(1)
                    }
                }
            }
        }

        if (date == null) return null

        val explicitPeriod = match.groups["period"]?.value ?: impliedPeriod
        val parsedClock = parseTimeParts(
            period = explicitPeriod,
            colonHour = match.groups["cHour"]?.value,
            colonMin = match.groups["cMin"]?.value,
            cnHour = match.groups["cnHour"]?.value,
            cnMin = match.groups["cnMin"]?.value,
            cnSpecial = match.groups["cnSpecial"]?.value,
        )

        return when {
            parsedClock != null -> ParsedDateTime(date = date, time = parsedClock, isAllDay = false)
            explicitPeriod != null -> ParsedDateTime(date = date, time = defaultTimeForPeriod(explicitPeriod), isAllDay = false)
            else -> ParsedDateTime(date = date, time = null, isAllDay = true)
        }
    }

    private fun parseTimeParts(
        period: String?,
        colonHour: String?,
        colonMin: String?,
        cnHour: String?,
        cnMin: String?,
        cnSpecial: String?,
    ): LocalTime? {
        var hour: Int
        var minute: Int

        if (colonHour != null && colonMin != null) {
            hour = colonHour.toIntOrNull() ?: return null
            minute = colonMin.toIntOrNull() ?: return null
        } else if (cnHour != null) {
            hour = parseChineseOrArabicInt(cnHour)?.toInt() ?: return null
            minute = when {
                cnSpecial == "半" -> 30
                cnSpecial == "一刻" -> 15
                cnSpecial == "三刻" -> 45
                cnMin != null -> parseChineseOrArabicInt(cnMin)?.toInt() ?: 0
                else -> 0
            }
        } else {
            return null
        }

        hour = adjustHourForPeriod(hour, period)
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    private fun adjustHourForPeriod(rawHour: Int, period: String?): Int {
        if (rawHour == 24) return 0
        if (period == null || rawHour > 12) return rawHour
        return when (period) {
            "下午", "傍晚", "晚上", "晚", "夜里" -> when {
                rawHour in 1..11 -> rawHour + 12
                else -> rawHour
            }
            "中午" -> when {
                rawHour in 1..5 -> rawHour + 12
                else -> rawHour
            }
            "凌晨", "半夜" -> if (rawHour == 12) 0 else rawHour
            else -> rawHour
        }
    }

    private fun defaultTimeForPeriod(period: String): LocalTime = when (period) {
        "凌晨", "半夜" -> LocalTime.of(1, 0)
        "早上", "早晨", "清晨", "早" -> LocalTime.of(8, 0)
        "上午" -> LocalTime.of(9, 0)
        "中午" -> LocalTime.of(12, 0)
        "下午" -> LocalTime.of(14, 0)
        "傍晚" -> LocalTime.of(18, 0)
        "晚上", "晚", "夜里" -> LocalTime.of(20, 0)
        else -> LocalTime.of(9, 0)
    }

    private fun buildEntity(
        rawText: String,
        start: Int,
        end: Int,
        date: LocalDate,
        time: LocalTime?,
        isAllDay: Boolean,
    ): ExtractedEntity {
        val startLdt = if (isAllDay || time == null) {
            date.atStartOfDay()
        } else {
            LocalDateTime.of(date, time)
        }
        val startMillis = startLdt.atZone(zoneId).toInstant().toEpochMilli()
        val endMillis = if (isAllDay || time == null) {
            date.plusDays(1).atStartOfDay().atZone(zoneId).toInstant().toEpochMilli()
        } else {
            startLdt.plusHours(1).atZone(zoneId).toInstant().toEpochMilli()
        }

        val dowLabel = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "周一"
            DayOfWeek.TUESDAY -> "周二"
            DayOfWeek.WEDNESDAY -> "周三"
            DayOfWeek.THURSDAY -> "周四"
            DayOfWeek.FRIDAY -> "周五"
            DayOfWeek.SATURDAY -> "周六"
            DayOfWeek.SUNDAY -> "周日"
        }
        val datePart = date.format(DATE_FORMATTER)
        val summary = if (isAllDay || time == null) {
            "$datePart $dowLabel（全天）"
        } else {
            "$datePart $dowLabel ${time.format(TIME_FORMATTER)}"
        }

        return ExtractedEntity(
            type = EntityType.DATE_TIME,
            rawText = rawText,
            startIndex = start,
            endIndex = end,
            metadata = EntityMetadata.DateTime(
                startEpochMillis = startMillis,
                endEpochMillis = endMillis,
                isAllDay = isAllDay || time == null,
                formattedSummary = summary,
            ),
        )
    }

    private fun safeLocalDate(year: Int, month: Int, day: Int): LocalDate? {
        if (year !in 1970..2100 || month !in 1..12 || day !in 1..31) return null
        return try {
            LocalDate.of(year, month, day)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseDayOfWeek(ch: String): DayOfWeek? = when (ch) {
        "一", "1" -> DayOfWeek.MONDAY
        "二", "2" -> DayOfWeek.TUESDAY
        "三", "3" -> DayOfWeek.WEDNESDAY
        "四", "4" -> DayOfWeek.THURSDAY
        "五", "5" -> DayOfWeek.FRIDAY
        "六", "6" -> DayOfWeek.SATURDAY
        "日", "天", "7" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseChineseYear(str: String): Int? {
        str.toIntOrNull()?.let { return it }
        val sb = StringBuilder()
        for (c in str) {
            val d = CN_DIGIT_MAP[c] ?: return null
            sb.append(d)
        }
        return sb.toString().toIntOrNull()
    }

    private fun parseChineseOrArabicInt(str: String?): Long? {
        if (str.isNullOrBlank()) return null
        str.toLongOrNull()?.let { return it }
        if (str == "两" || str == "俩") return 2L
        if (str == "十") return 10L
        if (str == "廿") return 20L
        if (str == "卅") return 30L

        var total = 0L
        var current = 0L
        for (ch in str) {
            when (ch) {
                '十' -> {
                    total += if (current == 0L) 10L else current * 10L
                    current = 0L
                }
                '廿' -> {
                    total += 20L
                    current = 0L
                }
                '卅' -> {
                    total += 30L
                    current = 0L
                }
                else -> {
                    val d = CN_DIGIT_MAP[ch] ?: return null
                    current = d.toLong()
                }
            }
        }
        return total + current
    }

    private fun overlaps(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy年M月d日")
        private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

        private val CN_DIGIT_MAP = mapOf(
            '零' to 0, '〇' to 0, '0' to 0,
            '一' to 1, '1' to 1,
            '二' to 2, '两' to 2, '俩' to 2, '2' to 2,
            '三' to 3, '3' to 3,
            '四' to 4, '4' to 4,
            '五' to 5, '5' to 5,
            '六' to 6, '6' to 6,
            '七' to 7, '7' to 7,
            '八' to 8, '8' to 8,
            '九' to 9, '9' to 9,
        )

        private const val CN_NUM = "[0-9零〇一二两三四五六七八九十廿卅]{1,3}"
        private const val PERIOD_OPT = "(?<period>凌晨|半夜|早上|早晨|清晨|上午|中午|下午|傍晚|晚上|夜里|早|晚)"
        private const val TIME_PART =
            "(?:(?<cHour>[01]?\\d|2[0-3])[:：](?<cMin>[0-5]\\d)(?:[:：][0-5]\\d)?|(?<cnHour>$CN_NUM)[点时](?:(?<cnSpecial>半|一刻|三刻)|(?<cnMin>$CN_NUM)分?)?)"

        private val RELATIVE_OFFSET_REGEX = Regex(
            "(?:(?<halfHour>半个?小时)|(?<amount>$CN_NUM)(?<unit>分钟|小时|个小时|钟头|个钟头|天|日|周|个?星期|个?礼拜|个月))(?<dir>[前后])"
        )

        private val DATE_CORE = listOf(
            "(?<numY>(?:19|20)\\d{2})[-/.](?<numM>0?[1-9]|1[0-2])[-/.](?<numD>0?[1-9]|[12]\\d|3[01])",
            "(?:(?<cnY>[0-9零〇一二三四五六七八九]{2,4})年)?(?<cnM>$CN_NUM)月(?<cnD>$CN_NUM)[日号]",
            "(?<relMonth>下下个?|下个?|上个?|这个?|本)月(?<relMonthDay>$CN_NUM)[日号]",
            "(?<shortDP>今晚|今早|今晨|明早|明晚|昨晚|后晚)",
            "(?<relDay>大前天|大后天|前天|昨天|昨日|今天|今日|今儿|明天|明日|明儿|后天|后日)",
            "(?<wkPrefix>下下|这|本|下|上)?(?:周|星期|礼拜)(?<wkDay>[一二三四五六日天1-7])",
        ).joinToString("|", prefix = "(?:", postfix = ")")

        private val COMBINED_DATE_TIME_REGEX = Regex(
            "$DATE_CORE(?:\\s*$PERIOD_OPT)?(?:\\s*$TIME_PART)?"
        )

        private val STANDALONE_TIME_REGEX = Regex(
            "(?:$PERIOD_OPT\\s*)?$TIME_PART"
        )
    }
}
