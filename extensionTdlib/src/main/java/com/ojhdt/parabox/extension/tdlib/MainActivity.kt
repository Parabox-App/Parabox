package com.ojhdt.parabox.extension.tdlib

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ojhdt.parabox.extension.tdlib.core.TdAccountMeta
import com.ojhdt.parabox.extension.ui.components.ExtensionAccountUi
import com.ojhdt.parabox.extension.ui.components.ExtensionHeroInfo
import com.ojhdt.parabox.extension.ui.components.ExtensionHomeScaffold
import com.ojhdt.parabox.extension.ui.theme.ExtensionBrand
import com.ojhdt.parabox.extension.ui.theme.ParaboxExtensionExpressiveTheme
import com.ojhdt.parabox.extension.ui.theme.enableExpressiveEdgeToEdge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableExpressiveEdgeToEdge()
        setContent {
            ParaboxExtensionExpressiveTheme(brand = ExtensionBrand.TELEGRAM) {
                TdAccountManagerScreen()
            }
        }
    }
}

private data class AccountRowUi(
    val meta: TdAccountMeta,
    val active: Boolean,
    val storageBytes: Long,
)

@Composable
private fun TdAccountManagerScreen() {
    val context = LocalContext.current
    val coordinator = remember { TdExtensionContainer.getCoordinator(context) }
    val scope = rememberCoroutineScope()
    var accounts by remember { mutableStateOf<List<AccountRowUi>>(emptyList()) }

    fun refresh() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                coordinator.storage.listAccounts().map { meta ->
                    AccountRowUi(
                        meta = meta,
                        active = coordinator.isAccountActive(meta.accountId),
                        storageBytes = coordinator.storage.computeAccountBytes(meta.accountId),
                    )
                }
            }
            accounts = loaded
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val accountItems = accounts.map { item ->
        val subtitle = buildString {
            if (item.meta.phoneNumber.isNotBlank()) {
                append(item.meta.phoneNumber)
                append(" · ")
            }
            append(item.meta.accountId)
        }
        val mb = String.format("%.2f MB", item.storageBytes / (1024.0 * 1024.0))
        ExtensionAccountUi(
            accountId = item.meta.accountId,
            displayName = item.meta.displayName.ifBlank { item.meta.accountId },
            subtitle = subtitle,
            isActive = item.active,
            storageLabel = mb,
        )
    }

    ExtensionHomeScaffold(
        hero = ExtensionHeroInfo(
            title = stringResource(R.string.tdlib_manager_title),
            subtitle = stringResource(R.string.tdlib_extension_name),
            guideText = stringResource(R.string.tdlib_extension_description),
            icon = Icons.AutoMirrored.Rounded.Send,
        ),
        accounts = accountItems,
        emptyTitle = stringResource(R.string.tdlib_empty_accounts_title),
        emptyDescription = stringResource(R.string.tdlib_empty_accounts_desc),
        onRefresh = { refresh() },
        onClearCache = { acct ->
            val freed = withContext(Dispatchers.IO) {
                coordinator.storage.clearMediaCache(acct.accountId)
            }
            refresh()
            val freedMb = String.format("%.2f MB", freed / (1024.0 * 1024.0))
            context.getString(R.string.tdlib_toast_cache_cleared, freedMb)
        },
        onLogout = { acct ->
            withContext(Dispatchers.IO) {
                coordinator.logoutAndPurgeAccount(acct.accountId)
            }
            refresh()
            context.getString(R.string.tdlib_toast_logged_out)
        },
        logoutDialogTitle = stringResource(R.string.tdlib_logout_dialog_title),
        logoutDialogConfirmText = stringResource(R.string.tdlib_action_logout_confirm),
        clearCacheLabel = stringResource(R.string.tdlib_action_clear_cache),
        logoutLabel = stringResource(R.string.tdlib_action_logout),
    )
}
