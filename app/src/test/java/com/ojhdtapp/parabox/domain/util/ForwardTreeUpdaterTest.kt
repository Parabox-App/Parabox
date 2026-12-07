package com.ojhdtapp.parabox.domain.util

import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardTreeUpdaterTest {

    @Test
    fun legacyPlaceholderForwardIsDetectedAsUnloadedAndResolvesId() {
        val legacy = ParaboxForward(
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = null,
                    timestamp = null,
                    id = "g:u1mV8z7HvIUsd9qxfEmPyCLnHhLkilNu",
                    messages = listOf(ParaboxPlainText("[聊天记录]")),
                )
            )
        )
        assertFalse(legacy.hasLoadedNodes())
        assertEquals("g:u1mV8z7HvIUsd9qxfEmPyCLnHhLkilNu", legacy.resolveForwardId())
    }

    @Test
    fun replaceTopLevelForwardPreservesMetadataAndBuildsPreview() {
        val unloaded = ParaboxForward(
            list = emptyList(),
            id = "g:top_res",
            title = "研发群的聊天记录",
            isLoaded = false,
        )
        val loaded = ParaboxForward(
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = ParaboxContact(ParaboxBasicInfo(name = "Alice", avatar = ParaboxResourceInfo.ParaboxEmptyInfo), uid = "1001"),
                    timestamp = 1700000000000L,
                    id = "1",
                    messages = listOf(ParaboxPlainText("明天下午 3 点评审")),
                ),
                ParaboxForward.ForwardNode(
                    sender = ParaboxContact(ParaboxBasicInfo(name = "Bob", avatar = ParaboxResourceInfo.ParaboxEmptyInfo), uid = "1002"),
                    timestamp = 1700000005000L,
                    id = "2",
                    messages = listOf(ParaboxPlainText("收到")),
                ),
            ),
            id = "g:top_res",
            title = "聊天记录",
            isLoaded = true,
        )

        val (updated, changed) = ForwardTreeUpdater.replaceForwardById(
            elements = listOf(unloaded),
            targetForwardId = "g:top_res",
            loadedForward = loaded,
        )
        assertTrue(changed)
        val result = updated.single() as ParaboxForward
        assertTrue(result.hasLoadedNodes())
        assertEquals("研发群的聊天记录", result.title)
        assertEquals("共 2 条转发消息", result.summary)
        assertEquals(listOf("Alice: 明天下午 3 点评审", "Bob: 收到"), result.preview)
        assertEquals(2, result.list.size)
    }

    @Test
    fun replaceNestedForwardUpdatesBothMessageTreeAndViewerStack() {
        val nestedUnloaded = ParaboxForward(
            list = emptyList(),
            id = "fwd_nested_1",
            title = "子聊天记录",
            isLoaded = false,
        )
        val topLoaded = ParaboxForward(
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = ParaboxContact(ParaboxBasicInfo(name = "Alice", avatar = ParaboxResourceInfo.ParaboxEmptyInfo), uid = "1001"),
                    timestamp = 1700000000000L,
                    id = "n1",
                    messages = listOf(nestedUnloaded),
                )
            ),
            id = "fwd_root_1",
            title = "主聊天记录",
            isLoaded = true,
        )
        val nestedLoaded = ParaboxForward(
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = ParaboxContact(ParaboxBasicInfo(name = "Charlie", avatar = ParaboxResourceInfo.ParaboxEmptyInfo), uid = "1003"),
                    timestamp = 1700000010000L,
                    id = "c1",
                    messages = listOf(ParaboxPlainText("第二层消息内容")),
                )
            ),
            id = "fwd_nested_1",
            title = "子聊天记录",
            isLoaded = true,
        )

        val (updatedTree, changed) = ForwardTreeUpdater.replaceForwardById(
            elements = listOf(topLoaded),
            targetForwardId = "fwd_nested_1",
            loadedForward = nestedLoaded,
        )
        assertTrue(changed)
        val updatedTop = updatedTree.single() as ParaboxForward
        val updatedNested = updatedTop.list.single().messages.single() as ParaboxForward
        assertTrue(updatedNested.hasLoadedNodes())
        assertEquals("第二层消息内容", (updatedNested.list.single().messages.single() as ParaboxPlainText).text)

        val updatedStack = ForwardTreeUpdater.replaceInStack(
            stack = listOf(topLoaded),
            targetForwardId = "fwd_nested_1",
            loadedForward = nestedLoaded,
        )
        val stackNested = updatedStack.single().list.single().messages.single() as ParaboxForward
        assertTrue(stackNested.hasLoadedNodes())
        assertEquals(listOf("Charlie: 第二层消息内容"), stackNested.preview)
    }

    @Test
    fun replaceNestedForwardWithSameIdAsLoadedParentUpdatesChildFirst() {
        val sharedId = "g:same_resid_123"
        val nestedUnloaded = ParaboxForward(
            list = emptyList(),
            id = sharedId,
            title = "嵌套聊天记录",
            isLoaded = false,
        )
        val topLoaded = ParaboxForward(
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = ParaboxContact(ParaboxBasicInfo(name = "Alice", avatar = ParaboxResourceInfo.ParaboxEmptyInfo), uid = "1001"),
                    timestamp = 1700000000000L,
                    id = "n1",
                    messages = listOf(nestedUnloaded),
                )
            ),
            id = sharedId,
            title = "外层聊天记录",
            isLoaded = true,
        )
        val nestedLoaded = ParaboxForward(
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = ParaboxContact(ParaboxBasicInfo(name = "Bob", avatar = ParaboxResourceInfo.ParaboxEmptyInfo), uid = "1002"),
                    timestamp = 1700000020000L,
                    id = "c1",
                    messages = listOf(ParaboxPlainText("子层真实内容")),
                )
            ),
            id = sharedId,
            title = "嵌套聊天记录",
            isLoaded = true,
        )

        val (updatedTree, changed) = ForwardTreeUpdater.replaceForwardById(
            elements = listOf(topLoaded),
            targetForwardId = sharedId,
            loadedForward = nestedLoaded,
        )
        assertTrue(changed)
        val updatedTop = updatedTree.single() as ParaboxForward
        assertEquals("外层聊天记录", updatedTop.title)
        val updatedNested = updatedTop.list.single().messages.single() as ParaboxForward
        assertTrue(updatedNested.hasLoadedNodes())
        assertEquals("子层真实内容", (updatedNested.list.single().messages.single() as ParaboxPlainText).text)
    }
}
