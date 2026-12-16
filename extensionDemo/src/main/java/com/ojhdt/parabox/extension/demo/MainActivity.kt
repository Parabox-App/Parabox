package com.ojhdt.parabox.extension.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Science
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ojhdt.parabox.extension.ui.components.ExtensionHeroInfo
import com.ojhdt.parabox.extension.ui.components.ExtensionHomeScaffold
import com.ojhdt.parabox.extension.ui.theme.ExtensionBrand
import com.ojhdt.parabox.extension.ui.theme.ParaboxExtensionExpressiveTheme
import com.ojhdt.parabox.extension.ui.theme.enableExpressiveEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableExpressiveEdgeToEdge()
        setContent {
            ParaboxExtensionExpressiveTheme(brand = ExtensionBrand.DEMO) {
                DemoExtensionHomeScreen()
            }
        }
    }
}

@Composable
private fun DemoExtensionHomeScreen() {
    ExtensionHomeScaffold(
        hero = ExtensionHeroInfo(
            title = stringResource(R.string.app_name),
            subtitle = stringResource(R.string.demo_extension_name),
            guideText = stringResource(R.string.demo_extension_description),
            icon = Icons.Rounded.Science,
        ),
        showAccountsSection = false,
    )
}
