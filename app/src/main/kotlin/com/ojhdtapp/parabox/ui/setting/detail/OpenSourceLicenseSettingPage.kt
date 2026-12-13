package com.ojhdtapp.parabox.ui.setting.detail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.BrowserUtil
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.setting.settingGroupPosition
import kotlinx.coroutines.launch

@Composable
fun OpenSourceLicenseSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.open_source_license),
        layoutType = layoutType,
        showBackInSplit = true,
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Content(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            state = state,
            mainSharedState = mainSharedState,
            layoutType = layoutType,
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) =
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        itemsIndexed(items = License.defaultList) { index, item ->
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
            SettingItem(
                title = item.name,
                subTitle = item.license,
                selected = false,
                layoutType = layoutType,
                position = settingGroupPosition(index, License.defaultList.size),
            ) {
                coroutineScope.launch {
                    BrowserUtil.launchURL(context, item.url)
                }
            }
        }
    }

data class License(
    val name: String,
    val url: String,
    val license: String,
) {
    companion object {
        val defaultList = listOf<License>(
            License(
                "Accompanist",
                "https://github.com/google/accompanist/blob/main/LICENSE",
                "Apache License 2.0",
            ),
            License(
                "AndroidX",
                "https://developer.android.com/jetpack/androidx",
                "Apache License 2.0"
            ),
            License(
                "AndroidX DataStore",
                "https://developer.android.com/jetpack/androidx/releases/datastore",
                "Apache License 2.0"
            ),
            License(
                "AndroidX Lifecycle",
                "https://developer.android.com/jetpack/androidx/releases/lifecycle",
                "Apache License 2.0"
            ),
            License(
                "AndroidX Compose",
                "https://developer.android.com/jetpack/androidx/releases/compose",
                "Apache License 2.0"
            ),
            License(
                "AndroidX Compose Material",
                "https://developer.android.com/jetpack/androidx/releases/compose-material",
                "Apache License 2.0"
            ),
            License(
                "Coil",
                "https://github.com/coil-kt/coil/blob/main/LICENSE.txt",
                "Apache License 2.0"
            ),
            License(
                "Kotlin",
                "https://github.com/JetBrains/kotlin",
                "Apache License 2.0"
            ),
            License(
                "Android Room-Database Backup",
                "https://github.com/rafi0101/Android-Room-Database-Backup/blob/master/LICENSE",
                "MIT License"
            ),
            License(
                "ImageViewer",
                "https://github.com/jvziyaoyao/ImageViewer/blob/main/LICENSE",
                "MIT License"
            ),
            License(
                "Compose Extended Gestures",
                "https://github.com/SmartToolFactory/Compose-Extended-Gestures/blob/master/LICENSE.md",
                "Apache License 2.0"
            ),
            License(
                "Amplituda",
                "https://github.com/lincollincol/Amplituda/blob/master/LICENSE",
                "Apache License 2.0"
            ),
            License(
                "Retrofit",
                "https://github.com/square/retrofit/blob/master/LICENSE.txt",
                "Apache License 2.0"
            ),
            License(
                "Compose Destinations",
                "https://github.com/raamcosta/compose-destinations/blob/main/LICENSE.txt",
                "Apache License 2.0"
            ),
            License(
                "Gson",
                "https://github.com/google/gson/blob/master/LICENSE",
                "Apache License 2.0"
            ),
        )
    }
}
