package com.ojhdtapp.parabox.domain.service.entity_extraction

import java.util.concurrent.atomic.AtomicReference

data class ContactNameCandidate(
    val contactId: Long,
    val name: String,
)

class ContactAndHeuristicPersonExtractor : PersonNameExtractor {

    private class TrieNode {
        val children = HashMap<Char, TrieNode>()
        var contactId: Long? = null
        var matchedName: String? = null
    }

    private val trieRootRef = AtomicReference<TrieNode?>(null)

    fun updateContacts(contacts: List<ContactNameCandidate>) {
        if (contacts.isEmpty()) {
            trieRootRef.set(null)
            return
        }
        val root = TrieNode()
        var inserted = 0
        for (candidate in contacts) {
            val cleanName = candidate.name.trim()
            if (!isValidContactName(cleanName)) continue
            var node = root
            for (ch in cleanName) {
                node = node.children.getOrPut(ch) { TrieNode() }
            }
            if (node.contactId == null) {
                node.contactId = candidate.contactId
                node.matchedName = cleanName
                inserted++
            }
        }
        trieRootRef.set(if (inserted > 0) root else null)
    }

    override fun extract(text: String): List<ExtractedEntity> {
        if (text.isBlank()) return emptyList()
        val results = mutableListOf<ExtractedEntity>()
        val occupied = mutableListOf<IntRange>()

        // 1. Local IM contact Trie matching (longest-match-first at each offset)
        val root = trieRootRef.get()
        if (root != null) {
            var i = 0
            while (i < text.length) {
                // Skip if inside an ASCII word to avoid matching "Al" inside "Always"
                if (i > 0 && text[i].isAsciiLetter() && text[i - 1].isAsciiLetter()) {
                    i++
                    continue
                }
                var node: TrieNode? = root
                var bestEnd = -1
                var bestId: Long? = null
                var bestName: String? = null
                var j = i
                while (j < text.length && node != null) {
                    node = node.children[text[j]]
                    if (node != null && node.contactId != null) {
                        val nextEnd = j + 1
                        val asciiBoundaryOk = !(text[j].isAsciiLetter() && nextEnd < text.length && text[nextEnd].isAsciiLetter())
                        if (asciiBoundaryOk) {
                            bestEnd = nextEnd
                            bestId = node.contactId
                            bestName = node.matchedName
                        }
                    }
                    j++
                }
                if (bestEnd > i && bestId != null && bestName != null) {
                    val range = i until bestEnd
                    occupied += range
                    results += ExtractedEntity(
                        type = EntityType.PERSON,
                        rawText = bestName,
                        startIndex = i,
                        endIndex = bestEnd,
                        metadata = EntityMetadata.Person(
                            name = bestName,
                            matchedContactId = bestId,
                        ),
                    )
                    i = bestEnd
                } else {
                    i++
                }
            }
        }

        // 2. Chinese surname + title heuristic (e.g. 张总, 李老师, 王经理, 欧阳教授)
        SURNAME_TITLE_REGEX.findAll(text).forEach { match ->
            val start = match.range.first
            val end = match.range.last + 1
            val raw = match.value
            val range = start until end
            if (occupied.any { overlaps(it, range) }) return@forEach
            if (raw in STOPLIST) return@forEach

            // Guard against "总" being the start of "总结/总监/总之/总共/总计/总体/总是"
            if (raw.endsWith("总") && end < text.length && text[end] in ZONG_FOLLOW_BLOCK) {
                return@forEach
            }
            // Guard against preceding Chinese surname/prefix that makes this a common word (e.g. "副经理" / "总经理")
            if (start > 0 && text[start - 1] in PRECEDING_TITLE_MODIFIERS && raw.length == 2) {
                return@forEach
            }

            occupied += range
            results += ExtractedEntity(
                type = EntityType.PERSON,
                rawText = raw,
                startIndex = start,
                endIndex = end,
                metadata = EntityMetadata.Person(
                    name = raw,
                    matchedContactId = null,
                ),
            )
        }

        return results.sortedBy { it.startIndex }
    }

    private fun isValidContactName(name: String): Boolean {
        if (name.length < 2 || name.length > 20) return false
        if (name in STOPLIST) return false
        if (name.all { it.isDigit() || !it.isLetterOrDigit() }) return false
        // Require at least 3 chars for pure ASCII names to reduce noise like "ok", "hi"
        if (name.all { it.code < 128 } && name.length < 3) return false
        return true
    }

    private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'

    private fun overlaps(a: IntRange, b: IntRange): Boolean =
        a.first <= b.last && b.first <= a.last

    companion object {
        private val COMPOUND_SURNAMES = listOf(
            "欧阳", "司马", "上官", "诸葛", "东方", "皇甫", "令狐", "慕容",
            "司徒", "夏侯", "宇文", "长孙", "轩辕", "独孤", "南宫", "端木",
        )

        // Common Chinese single surnames (excluding ultra-high-frequency grammar chars like 于/万/白/高/方/马/金/石/田/任/常/康 when paired ambiguously, handled via stoplist)
        private const val SINGLE_SURNAMES =
            "王李张刘陈杨黄赵周吴徐孙马朱胡郭何林罗高郑梁谢宋唐许邓冯韩曹曾彭萧蔡潘田董袁于余叶蒋杜苏魏程吕丁沈任姚卢傅钟姜崔谭廖范汪陆金石戴贾韦夏邱方侯邹熊孟秦白江阎薛尹段雷黎史龙陶贺顾毛郝龚邵万钱严赖覃洪武莫孔汤向常温康施文牛樊葛邢安齐易乔伍庞颜倪庄聂章鲁岳翟殷詹申欧耿关兰焦俞左柳甘祝包宁尚符舒阮柯纪梅童凌毕单季裴霍涂成苗谷盛曲翁冉骆蓝路游辛靳管柴蒙鲍喻祁蒲房滕屈饶解牟艾尤阳时穆农司"

        private val TITLES = listOf(
            "老师", "经理", "主任", "医生", "教授", "博士", "院长", "校长",
            "律师", "警官", "师傅", "老板", "先生", "女士", "同学", "总监",
            "部长", "局长", "处长", "科长", "书记", "总",
        )

        private val SURNAME_TITLE_REGEX = Regex(
            "(?:${COMPOUND_SURNAMES.joinToString("|")}|[$SINGLE_SURNAMES])(?:${TITLES.joinToString("|")})"
        )

        private val ZONG_FOLLOW_BLOCK = setOf('结', '监', '之', '共', '计', '体', '是', '算', '合', '理', '裁', '部', '统', '管')
        private val PRECEDING_TITLE_MODIFIERS = setOf('副', '总', '老', '小', '大', '主')

        private val STOPLIST = setOf(
            "老总", "副总", "汇总", "总之", "总结", "总监", "总共", "总计", "总体", "总是",
            "大家", "大人", "大师", "大夫", "大小", "小姐", "小时", "先生", "女士",
            "高总", "高管", "主管", "白领", "方总", "马总", "常总", "文总",
            "客服", "系统", "通知", "文件", "群主", "管理员", "机器人", "小助手",
        )
    }
}
