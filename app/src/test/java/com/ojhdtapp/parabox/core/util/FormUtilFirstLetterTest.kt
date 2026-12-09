package com.ojhdtapp.parabox.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormUtilFirstLetterTest {

    @Test
    fun `getFirstLetter handles english, chinese, leading whitespace, digits, and null`() {
        assertEquals("A", FormUtil.getFirstLetter("Alice"))
        assertEquals("B", FormUtil.getFirstLetter("bob"))
        assertEquals("C", FormUtil.getFirstLetter("  charlie"))
        assertEquals("Z", FormUtil.getFirstLetter("张三"))
        assertEquals("L", FormUtil.getFirstLetter("李四"))
        assertEquals("#", FormUtil.getFirstLetter("12345"))
        assertEquals("#", FormUtil.getFirstLetter("@user"))
        assertEquals("#", FormUtil.getFirstLetter(""))
        assertEquals("#", FormUtil.getFirstLetter("   "))
        assertEquals("#", FormUtil.getFirstLetter(null))
    }

    @Test
    fun `getFirstLetter returns consistent cached results`() {
        val first = FormUtil.getFirstLetter("王五")
        val second = FormUtil.getFirstLetter("王五")
        assertEquals("W", first)
        assertEquals(first, second)
    }

    @Test
    fun `getPinyinSortKey orders chinese and english consistently`() {
        val aKey = FormUtil.getPinyinSortKey("阿明")
        val bKey = FormUtil.getPinyinSortKey("Bob")
        val zKey = FormUtil.getPinyinSortKey("张三")
        assertTrue("Expected $aKey < $bKey", aKey < bKey)
        assertTrue("Expected $bKey < $zKey", bKey < zKey)
        assertEquals("", FormUtil.getPinyinSortKey(null))
    }
}
