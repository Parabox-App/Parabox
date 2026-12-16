package com.ojhdt.parabox.extension.whatsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ojhdt.parabox.extension.ui.components.ExtensionAccountUi
import com.ojhdt.parabox.extension.ui.components.ExtensionHeroInfo
import com.ojhdt.parabox.extension.ui.components.ExtensionHomeScaffold
import com.ojhdt.parabox.extension.ui.theme.ExtensionBrand
import com.ojhdt.parabox.extension.ui.theme.ParaboxExtensionExpressiveTheme
import com.ojhdt.parabox.extension.ui.theme.enableExpressiveEdgeToEdge
import com.ojhdt.parabox.extension.whatsapp.core.WaAccountMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaExtensionContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableExpressiveEdgeToEdge()
        val coordinator = WaExtensionContainer.getCoordinator(applicationContext)
        setContent {
            ParaboxExtensionExpressiveTheme(brand = ExtensionBrand.WHATSAPP) {
                WaExtensionHomeScreen(
                    loadAccounts = { coordinator.storage.listAccounts() },
                    onClearCache = { coordinator.storage.clearMediaCache(it) },
                    onLogout = { coordinator.logoutAndPurgeAccount(it) },
                )
            }
        }
    }
}

@Composable
private fun WaExtensionHomeScreen(
    loadAccounts: () -> List<WaAccountMeta>,
    onClearCache: (String) -> Long,
    onLogout: suspend (String) -> Unit,
) {
    val context = LocalContext.current
    var accounts by remember { mutableStateOf(loadAccounts()) }

    val accountItems = accounts.map { acct ->
        ExtensionAccountUi(
            accountId = acct.accountId,
            displayName = acct.pushName.ifBlank { acct.phone.ifBlank { acct.jid } },
            subtitle = stringResource(
                R.string.main_account_subtitle,
                acct.phone.ifBlank { acct.jid },
                acct.accountId,
            ),
        )
    }

    ExtensionHomeScaffold(
        hero = ExtensionHeroInfo(
            title = stringResource(R.string.main_title),
            subtitle = stringResource(R.string.wa_extension_name),
            guideText = stringResource(R.string.main_setup_guide),
            icon = Icons.Rounded.Sms,
        ),
        accounts = accountItems,
        emptyTitle = stringResource(R.string.main_no_saved_accounts),
        emptyDescription = stringResource(R.string.main_setup_guide),
        onRefresh = { accounts = loadAccounts() },
        onClearCache = { item ->
            val freed = withContext(Dispatchers.IO) { onClearCache(item.accountId) }
            val mb = String.format("%.2f", freed / (1024.0 * 1024.0))
            val label = accounts.firstOrNull { it.accountId == item.accountId }?.phone?.ifBlank { item.accountId }
                ?: item.accountId
            context.getString(R.string.main_cache_cleared, label, mb)
        },
        onLogout = { item ->
            val label = accounts.firstOrNull { it.accountId == item.accountId }?.phone?.ifBlank { item.accountId }
                ?: item.accountId
            onLogout(item.accountId)
            accounts = loadAccounts()
            context.getString(R.string.main_logged_out, label)
        },
        clearCacheLabel = stringResource(R.string.main_clear_cache),
        logoutLabel = stringResource(R.string.main_logout),
    )
}
