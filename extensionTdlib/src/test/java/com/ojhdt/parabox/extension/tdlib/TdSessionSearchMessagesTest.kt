package com.ojhdt.parabox.extension.tdlib

import com.ojhdt.parabox.extension.tdlib.core.TdAccountDirectories
import com.ojhdt.parabox.extension.tdlib.core.TdAccountStorage
import com.ojhdt.parabox.extension.tdlib.core.TdClientApi
import com.ojhdt.parabox.extension.tdlib.core.TdClientCoordinator
import com.ojhdt.parabox.extension.tdlib.core.TdClientFactory
import com.ojhdt.parabox.extension.tdlib.core.TdProxyConfig
import com.ojhdt.parabox.extension.tdlib.mapper.TdMediaBridge
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSession
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSessionEmitter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import org.drinkless.tdlib.TdApi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList

class TdSessionSearchMessagesTest {

    private class FakeTdClient(
        override val accountId: String = "acct-search",
        private val onFunction: (TdApi.Function<*>) -> TdApi.Object,
    ) : TdClientApi {
        val updateChannel = Channel<TdApi.Object>(Channel.UNLIMITED)
        override val updates: Flow<TdApi.Object> = updateChannel.receiveAsFlow()
        override val authorizationState = MutableStateFlow<TdApi.AuthorizationState?>(TdApi.AuthorizationStateReady())
        override val connectionState = MutableStateFlow<TdApi.ConnectionState?>(TdApi.ConnectionStateReady())
        val recorded = CopyOnWriteArrayList<TdApi.Function<*>>()

        override suspend fun sendRaw(function: TdApi.Function<*>): TdApi.Object {
            recorded.add(function)
            return when (function) {
                is TdApi.GetMe -> TdApi.User().apply { id = 100L; firstName = "Me" }
                is TdApi.GetUser -> TdApi.User().apply { id = function.userId; firstName = "User-${function.userId}" }
                is TdApi.GetChat -> TdApi.Chat().apply {
                    id = function.chatId
                    title = "Chat-${function.chatId}"
                    type = TdApi.ChatTypePrivate(function.chatId)
                }
                else -> onFunction(function)
            }
        }

        override suspend fun applyProxy(proxyConfig: TdProxyConfig) = Unit
        override suspend fun closeAndWait(timeoutMs: Long) {
            updateChannel.close()
        }
    }

    private val stubMediaBridge = object : TdMediaBridge {
        override suspend fun downloadAndShareFile(
            client: TdClientApi,
            tdFile: TdApi.File,
            hostPackageName: String,
            maxSizeBytes: Long,
            timeoutMs: Long,
        ): ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo

        override suspend fun stageResourceForUpload(
            accountId: String,
            resourceInfo: ParaboxResourceInfo,
            suggestedName: String?,
        ): File? = null
    }

    @Test
    fun onSearchMessagesForwardsFiltersAndFiltersByTimestamp() = runBlocking {
        val tempRoot = Files.createTempDirectory("td-search-test").toFile()
        val storage = TdAccountStorage(tempRoot)
        var capturedRequest: TdApi.SearchChatMessages? = null
        val msgInRange = TdApi.Message().apply {
            id = 5001L
            chatId = 900L
            date = 1_700_005_000
            senderId = TdApi.MessageSenderUser(200L)
            content = TdApi.MessageText(TdApi.FormattedText("hello match", emptyArray()), null, null)
        }
        val msgOutOfRange = TdApi.Message().apply {
            id = 5002L
            chatId = 900L
            date = 1_600_000_000
            senderId = TdApi.MessageSenderUser(200L)
            content = TdApi.MessageText(TdApi.FormattedText("old match", emptyArray()), null, null)
        }
        val fakeClient = FakeTdClient { fn ->
            when (fn) {
                is TdApi.SearchChatMessages -> {
                    capturedRequest = fn
                    TdApi.FoundChatMessages(2, arrayOf(msgInRange, msgOutOfRange), 0L)
                }
                is TdApi.GetChats -> TdApi.Chats(0, longArrayOf())
                else -> TdApi.Ok()
            }
        }
        val coordinator = TdClientCoordinator(
            storage = storage,
            apiId = 12345,
            apiHash = "test-hash",
            clientFactory = object : TdClientFactory {
                override fun create(
                    accountId: String,
                    directories: TdAccountDirectories,
                    apiId: Int,
                    apiHash: String,
                    proxyConfig: TdProxyConfig,
                ): TdClientApi = fakeClient
            },
        )
        val session = TdSession(
            sessionId = "s-search",
            extra = JSONObject().put(TdExtensionProvider.KEY_ACCOUNT_ID, "acct-search"),
            hostPackageName = "com.ojhdtapp.parabox",
            coordinator = coordinator,
            mediaBridge = stubMediaBridge,
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val emitter = object : ParaboxSessionEmitter {
            override suspend fun emitMessage(message: ReceiveMessage, isBackfill: Boolean) =
                ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG)
            override suspend fun emitRecall(messageUuid: String) =
                ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG)
            override fun emitStatus(status: ParaboxConnectionStatus) = Unit
        }
        val attachMethod = ParaboxSession::class.java.getDeclaredMethod(
            "attach\$Parabox_Development_Kit_debug",
            CoroutineScope::class.java,
            ParaboxSessionEmitter::class.java,
        )
        attachMethod.isAccessible = true
        attachMethod.invoke(session, scope, emitter)

        try {
            assertTrue(session.onInitialize())
            val results = session.onSearchMessages(
                chatUid = "900",
                query = "match",
                senderUid = "200",
                minTimestamp = 1_700_000_000_000L,
                maxTimestamp = 1_700_010_000_000L,
                contentType = ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal,
                limit = 25,
            )

            val req = capturedRequest!!
            assertEquals(900L, req.chatId)
            assertEquals("match", req.query)
            assertEquals(200L, (req.senderId as TdApi.MessageSenderUser).userId)
            assertEquals(25, req.limit)
            assertTrue(req.filter is TdApi.SearchMessagesFilterPhoto)

            assertEquals(1, results.size)
            assertEquals("hello match", (results.first().contents.first() as ParaboxPlainText).text)
        } finally {
            session.onClose()
            scope.cancel()
            tempRoot.deleteRecursively()
        }
    }
}
