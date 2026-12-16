package com.ojhdt.parabox.extension.whatsapp.auth

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.ojhdt.parabox.extension.ui.components.ExtensionAuthModeSelector
import com.ojhdt.parabox.extension.ui.components.ExtensionAuthScaffold
import com.ojhdt.parabox.extension.ui.components.ExtensionExpressiveLoading
import com.ojhdt.parabox.extension.ui.components.ExtensionPairingCodeCard
import com.ojhdt.parabox.extension.ui.components.ExtensionQrCard
import com.ojhdt.parabox.extension.ui.components.ExtensionStatusBanner
import com.ojhdt.parabox.extension.ui.theme.ExtensionBrand
import com.ojhdt.parabox.extension.ui.theme.ParaboxExtensionExpressiveTheme
import com.ojhdt.parabox.extension.ui.theme.enableExpressiveEdgeToEdge
import com.ojhdt.parabox.extension.whatsapp.R
import com.ojhdt.parabox.extension.whatsapp.WaExtensionProvider
import com.ojhdt.parabox.extension.whatsapp.core.WaAccountMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaClientCoordinator
import com.ojhdt.parabox.extension.whatsapp.core.WaEvent
import com.ojhdt.parabox.extension.whatsapp.core.WaExtensionContainer
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMessageMapper
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionConstants
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

class WaAuthActivity : ComponentActivity() {

    private var completed = false
    private lateinit var accountId: String
    private lateinit var coordinator: WaClientCoordinator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableExpressiveEdgeToEdge()
        coordinator = WaExtensionContainer.getCoordinator(applicationContext)
        accountId = "wa_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        setContent {
            ParaboxExtensionExpressiveTheme(brand = ExtensionBrand.WHATSAPP) {
                WaAuthScreen(
                    accountId = accountId,
                    coordinator = coordinator,
                    onPaired = { jid, pushName ->
                        finishWithResult(jid, pushName)
                    },
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                )
            }
        }
    }

    private fun finishWithResult(rawJid: String, pushName: String) {
        if (completed) return
        completed = true
        val cleanJid = WaMessageMapper.stripDeviceFromJid(rawJid)
        val phone = WaMessageMapper.phoneFromJid(cleanJid)
        val effectiveName = pushName.ifBlank { phone.ifBlank { cleanJid } }

        coordinator.storage.saveMeta(
            WaAccountMeta(
                accountId = accountId,
                jid = cleanJid,
                phone = phone,
                pushName = effectiveName,
            )
        )
        kotlinx.coroutines.runBlocking {
            runCatching { coordinator.stopSession(accountId) }
        }

        val payload = JSONObject().apply {
            put(WaExtensionProvider.KEY_ACCOUNT_ID, accountId)
            put(WaExtensionProvider.KEY_ACCOUNT_JID, cleanJid)
            put(WaExtensionProvider.KEY_ACCOUNT_PHONE, phone)
            put(WaExtensionProvider.KEY_ACCOUNT_PUSH_NAME, effectiveName)
        }
        val resultIntent = Intent().apply {
            putExtra(ParaboxExtensionConstants.EXTRA_AUTH_RESULT_KEY, payload.toString())
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!completed && isFinishing) {
            kotlinx.coroutines.runBlocking {
                runCatching { coordinator.stopSession(accountId) }
                runCatching { coordinator.storage.deleteAccount(accountId) }
            }
        }
    }

    companion object {
        const val ACTION_AUTH = "com.ojhdt.parabox.extension.whatsapp.ACTION_AUTH"
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WaAuthScreen(
    accountId: String,
    coordinator: WaClientCoordinator,
    onPaired: (jid: String, pushName: String) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var qrContent by remember { mutableStateOf<String?>(null) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var phoneInput by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf(context.getString(R.string.auth_status_connecting)) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(accountId) {
        coordinator.eventsFor(accountId).collect { event ->
            when (event) {
                is WaEvent.QrCode -> {
                    errorText = null
                    isLoading = false
                    qrContent = event.code
                    qrBitmap = renderQrBitmap(event.code, 640)
                    statusText = context.getString(R.string.auth_tab_qr)
                }
                is WaEvent.PairCode -> {
                    errorText = null
                    isLoading = false
                    pairCode = event.code
                    statusText = context.getString(R.string.auth_pair_code_hint)
                }
                is WaEvent.PairSuccess -> {
                    errorText = null
                    statusText = context.getString(R.string.auth_status_paired)
                    if (event.jid.isNotBlank()) {
                        onPaired(event.jid, event.pushName)
                    }
                }
                is WaEvent.Connected -> {
                    if (event.jid.isNotBlank()) {
                        onPaired(event.jid, event.pushName)
                    }
                }
                is WaEvent.Error -> {
                    isLoading = false
                    errorText = event.message
                }
                is WaEvent.RestrictionError -> {
                    isLoading = false
                    errorText = event.reason
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(selectedTab) {
        errorText = null
        if (selectedTab == 0 && qrContent == null) {
            isLoading = true
            statusText = context.getString(R.string.auth_qr_loading)
            val ok = coordinator.startLoginQr(accountId)
            if (!ok) {
                isLoading = false
                errorText = context.getString(R.string.session_error_start_failed)
            }
        }
    }

    ExtensionAuthScaffold(
        title = stringResource(R.string.auth_activity_title),
        onClose = onCancel,
        snackbarHostState = snackbarHostState,
    ) {
        ExtensionAuthModeSelector(
            options = listOf(
                stringResource(R.string.auth_tab_qr),
                stringResource(R.string.auth_tab_pair_code),
            ),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
        )

        AnimatedContent(
            targetState = selectedTab,
            label = "wa_auth_mode",
        ) { tab ->
            if (tab == 0) {
                ExtensionQrCard(
                    qrBitmap = qrBitmap,
                    statusText = statusText,
                    hintText = stringResource(R.string.auth_qr_hint),
                    isLoading = isLoading,
                    refreshLabel = stringResource(R.string.action_retry),
                    onRefresh = {
                        scope.launch {
                            qrBitmap = null
                            qrContent = null
                            errorText = null
                            isLoading = true
                            statusText = context.getString(R.string.auth_qr_loading)
                            coordinator.stopSession(accountId)
                            coordinator.startLoginQr(accountId)
                        }
                    },
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' } },
                                label = { Text(stringResource(R.string.auth_phone_label)) },
                                placeholder = { Text(stringResource(R.string.auth_phone_placeholder)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    val digits = phoneInput.filter { it.isDigit() }
                                    if (digits.length < 7) {
                                        errorText = context.getString(R.string.auth_error_invalid_phone)
                                        return@Button
                                    }
                                    scope.launch {
                                        errorText = null
                                        pairCode = null
                                        isLoading = true
                                        coordinator.stopSession(accountId)
                                        val ok = coordinator.startLoginPairCode(accountId, digits)
                                        if (!ok) {
                                            isLoading = false
                                            errorText = context.getString(R.string.session_error_start_failed)
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                shape = CircleShape,
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (isLoading && pairCode == null) {
                                    LoadingIndicator(modifier = Modifier.size(22.dp))
                                } else {
                                    Text(stringResource(R.string.auth_phone_submit))
                                }
                            }
                        }
                    }

                    if (isLoading && pairCode == null) {
                        ExtensionExpressiveLoading(label = stringResource(R.string.auth_status_connecting))
                    }

                    pairCode?.let { code ->
                        ExtensionPairingCodeCard(
                            code = code,
                            hintText = stringResource(R.string.auth_pair_code_hint),
                            copyLabel = stringResource(R.string.action_copy),
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("WhatsApp Pairing Code", code))
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.auth_pair_code_copied))
                                }
                            },
                        )
                    }
                }
            }
        }

        errorText?.let { err ->
            ExtensionStatusBanner(message = err, isError = true)
        }
    }
}

private fun renderQrBitmap(content: String, sizePx: Int): Bitmap? {
    return runCatching {
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }.getOrNull()
}
