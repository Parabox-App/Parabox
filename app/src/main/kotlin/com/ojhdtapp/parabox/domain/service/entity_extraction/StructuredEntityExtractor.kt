package com.ojhdtapp.parabox.domain.service.entity_extraction

import com.google.i18n.phonenumbers.PhoneNumberUtil

class StructuredEntityExtractor(
    private val phoneNumberUtil: PhoneNumberUtil = PhoneNumberUtil.getInstance(),
    private val defaultRegion: String = "CN",
) {
    fun extract(text: String): List<ExtractedEntity> {
        if (text.isBlank()) return emptyList()
        val results = mutableListOf<ExtractedEntity>()
        results += extractUrls(text)
        results += extractEmails(text)
        results += extractPhones(text)
        return results
    }

    internal fun extractUrls(text: String): List<ExtractedEntity> {
        val results = mutableListOf<ExtractedEntity>()
        val seenRanges = mutableListOf<IntRange>()

        // 1. Explicit scheme URLs (http://, https://) and www.
        EXPLICIT_URL_REGEX.findAll(text).forEach { match ->
            val trimmed = trimUrlEnd(match.value)
            if (trimmed.length >= 4) {
                val start = match.range.first
                val end = start + trimmed.length
                val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true)
                ) {
                    trimmed
                } else {
                    "https://$trimmed"
                }
                seenRanges += start until end
                results += ExtractedEntity(
                    type = EntityType.URL,
                    rawText = trimmed,
                    startIndex = start,
                    endIndex = end,
                    metadata = EntityMetadata.Url(normalizedUrl = normalized),
                )
            }
        }

        // 2. Bare domains (e.g. github.com/foo/bar, example.cn)
        BARE_DOMAIN_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            // Skip if preceded by '@', alphanumeric, '.', '/', or already inside an explicit URL
            if (start > 0) {
                val prev = text[start - 1]
                if (prev == '@' || prev == '.' || prev == '/' || prev.isAsciiAlphaNum()) {
                    return@forEach
                }
            }
            val trimmed = trimUrlEnd(match.value)
            val end = start + trimmed.length
            val range = start until end
            if (seenRanges.any { it.first <= range.first && it.last >= range.last || overlaps(it, range) }) {
                return@forEach
            }
            // Skip if followed immediately by '@' (part of an email local part)
            if (end < text.length && text[end] == '@') return@forEach

            seenRanges += range
            results += ExtractedEntity(
                type = EntityType.URL,
                rawText = trimmed,
                startIndex = start,
                endIndex = end,
                metadata = EntityMetadata.Url(normalizedUrl = "https://$trimmed"),
            )
        }

        return results
    }

    internal fun extractEmails(text: String): List<ExtractedEntity> {
        val results = mutableListOf<ExtractedEntity>()
        EMAIL_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            if (start > 0 && text[start - 1].isAsciiAlphaNum()) return@forEach
            val value = match.value
            results += ExtractedEntity(
                type = EntityType.EMAIL,
                rawText = value,
                startIndex = start,
                endIndex = end,
                metadata = EntityMetadata.Email(address = value),
            )
        }
        return results
    }

    internal fun extractPhones(text: String): List<ExtractedEntity> {
        val results = mutableListOf<ExtractedEntity>()
        val seenRanges = mutableListOf<IntRange>()

        // 1. libphonenumber findNumbers with CN region
        try {
            val matches = phoneNumberUtil.findNumbers(
                text,
                defaultRegion,
                PhoneNumberUtil.Leniency.VALID,
                Long.MAX_VALUE,
            )
            for (match in matches) {
                val raw = match.rawString()
                val start = match.start()
                val end = start + raw.length

                // Avoid matching a slice inside a longer digit sequence (e.g. order IDs / timestamps)
                if (start > 0 && text[start - 1].isDigit()) continue
                if (end < text.length && text[end].isDigit()) continue

                // Avoid false-positive date-like strings such as 2026-12-08
                if (DATE_LIKE_REGEX.matches(raw.trim())) continue

                val number = match.number()
                val dialNumber = try {
                    if (number.countryCode == 86 && !raw.trimStart().startsWith("+") && !raw.trimStart().startsWith("00")) {
                        phoneNumberUtil.format(number, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
                            .replace(Regex("[^\\d+]"), "")
                    } else {
                        phoneNumberUtil.format(number, PhoneNumberUtil.PhoneNumberFormat.E164)
                    }
                } catch (_: Exception) {
                    raw.replace(Regex("[^\\d+]"), "")
                }

                val formatted = try {
                    if (number.countryCode == 86 && !raw.trimStart().startsWith("+")) {
                        phoneNumberUtil.format(number, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
                    } else {
                        phoneNumberUtil.format(number, PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL)
                    }
                } catch (_: Exception) {
                    raw
                }

                seenRanges += start until end
                results += ExtractedEntity(
                    type = EntityType.PHONE,
                    rawText = raw,
                    startIndex = start,
                    endIndex = end,
                    metadata = EntityMetadata.Phone(
                        dialNumber = dialNumber.ifBlank { raw },
                        displayFormatted = formatted.ifBlank { raw },
                    ),
                )
            }
        } catch (_: Exception) {
            // Fallback to regex below if metadata fails to load
        }

        // 2. Supplement Chinese 400 / 800 service hotlines and tightly embedded CN mobile numbers
        CN_SERVICE_PHONE_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            val range = start until end
            if (seenRanges.any { overlaps(it, range) }) return@forEach
            val raw = match.value
            val digits = raw.replace(Regex("[^\\d]"), "")
            seenRanges += range
            results += ExtractedEntity(
                type = EntityType.PHONE,
                rawText = raw,
                startIndex = start,
                endIndex = end,
                metadata = EntityMetadata.Phone(
                    dialNumber = digits,
                    displayFormatted = raw,
                ),
            )
        }

        CN_MOBILE_FALLBACK_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            val range = start until end
            if (seenRanges.any { overlaps(it, range) }) return@forEach
            val raw = match.value
            val digits = raw.replace(Regex("[^\\d+]"), "")
            seenRanges += range
            results += ExtractedEntity(
                type = EntityType.PHONE,
                rawText = raw,
                startIndex = start,
                endIndex = end,
                metadata = EntityMetadata.Phone(
                    dialNumber = digits,
                    displayFormatted = raw,
                ),
            )
        }

        return results
    }

    private fun trimUrlEnd(raw: String): String {
        var end = raw.length
        while (end > 0) {
            val ch = raw[end - 1]
            when {
                ch in TRAILING_PUNCTUATION -> end--
                ch == ')' -> {
                    val sub = raw.substring(0, end)
                    if (sub.count { it == ')' } > sub.count { it == '(' }) end-- else break
                }
                ch == ']' -> {
                    val sub = raw.substring(0, end)
                    if (sub.count { it == ']' } > sub.count { it == '[' }) end-- else break
                }
                ch == '}' -> {
                    val sub = raw.substring(0, end)
                    if (sub.count { it == '}' } > sub.count { it == '{' }) end-- else break
                }
                else -> break
            }
        }
        return raw.substring(0, end)
    }

    private fun Char.isAsciiAlphaNum(): Boolean =
        this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'

    private fun overlaps(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

    companion object {
        private val TRAILING_PUNCTUATION = setOf(
            '.', ',', ';', ':', '!', '?', '\'', '"', '`', '>', '<',
            '，', '。', '！', '？', '；', '：', '、', '）', '】', '》', '”', '’', '」', '』',
        )

        // Matches http(s)://... or www.... stopping before whitespace, CJK characters, or full-width punctuation
        private const val URL_ALLOWED_CHARS =
            """[A-Za-z0-9\-._~:/?#\[\]@!$&'()*+,;=%]"""

        private val EXPLICIT_URL_REGEX = Regex(
            """(?i)\b(?:https?://|www\.)(?:$URL_ALLOWED_CHARS)+""",
        )

        private const val COMMON_TLDS =
            "com|cn|net|org|io|dev|app|gov|edu|co|me|tv|cc|top|xyz|ai|hk|tw|jp|uk|de|info|vip|icu|site|online|tech|store|shop|pro|gg|ly|to|be|sh|so|fm|im|ru|fr|kr|sg"

        private val BARE_DOMAIN_REGEX = Regex(
            """(?i)(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\.)+(?:$COMMON_TLDS)(?:/(?:$URL_ALLOWED_CHARS)*|\?(?:$URL_ALLOWED_CHARS)*)?(?![A-Za-z0-9-])""",
        )

        private val EMAIL_REGEX = Regex(
            """[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""",
        )

        private val CN_SERVICE_PHONE_REGEX = Regex(
            """(?<!\d)(?:400|800)[-\s]?\d{3}[-\s]?\d{4}(?!\d)""",
        )

        private val CN_MOBILE_FALLBACK_REGEX = Regex(
            """(?<!\d)(?:\+?86[-\s]?)?1[3-9]\d[-\s]?\d{4}[-\s]?\d{4}(?!\d)""",
        )

        private val DATE_LIKE_REGEX = Regex("""\d{4}[-/.]\d{1,2}[-/.]\d{1,2}""")
    }
}
