package com.ojhdtapp.parabox.ui.guide

import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState.DataStore
import com.ojhdtapp.parabox.ui.theme.Theme
import com.ojhdtapp.parabox.ui.theme.applyAppNightMode

@Composable
internal fun GuideArt(page: GuideRoute, prefs: DataStore, modifier: Modifier) {
    if (page == GuideRoute.Extensions) {
        ConnectionArt(modifier)
        return
    }
    val colors = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "breathe").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    )
    val reveal = remember { Animatable(.72f) }
    LaunchedEffect(page) { reveal.animateTo(1f, spring(.62f, 180f)) }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxHeight, maxWidth)
        if (page == GuideRoute.Appearance) {
            ChatPreview(prefs.useFloatingNavigation)
            return@BoxWithConstraints
        }
        Box(Modifier.size(side).scale(reveal.value), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val u = size.width / 100
                val t = pulse.value
                fun point(x: Float, y: Float) = Offset(x*u, y*u)
                fun pill(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = h/2) =
                    drawRoundRect(color, point(x,y), Size(w*u,h*u), CornerRadius(r*u))
                rotate(14f*t - 7f) {
                    repeat(12) {
                        rotate(it * 30f) {
                            drawCircle(colors.secondaryContainer, 16*u, point(50f, 26f))
                        }
                    }
                    drawCircle(colors.secondaryContainer, 30*u)
                }
                when (page) {
                    GuideRoute.Notifications -> {
                        repeat(2) {
                            val x = 8f + it*10
                            val y = 25f + it*28 - 4*t
                            pill(x,y,74f,24f,colors.surfaceContainerLowest,8f)
                            drawCircle(if (it == 0) colors.primary else colors.tertiary,7*u,point(x+12,y+12))
                            pill(x+24,y+7,24f,4f,colors.onSurface)
                            pill(x+24,y+15,40f,2f,colors.outlineVariant)
                        }
                    }
                    GuideRoute.Battery -> {
                        rotate(-12f) {
                            pill(20f,33f,58f,34f,colors.surface,8f)
                            pill(80f,44f,4f,12f,colors.primary)
                            pill(23f,36f,42f+t*10,28f,colors.primary,6f)
                        }
                    }
                    else -> {
                        rotate(-16f + 6*t) { pill(24f,24f,52f,52f,colors.primary,18f) }
                        drawCircle(colors.tertiary, (5+2*t)*u, point(83f,24f))
                        rotate(35f*t,point(16f,75f)) { pill(10f,69f,12f,12f,colors.tertiary,2f) }
                    }
                }
            }
            when (page) {
                GuideRoute.Notifications -> Unit
                GuideRoute.Battery, GuideRoute.Finish -> Icon(
                    if (page == GuideRoute.Finish) Icons.Outlined.Check else Icons.Outlined.Bolt,
                    null, Modifier.size(side * if (page == GuideRoute.Finish) .32f else .22f), colors.onPrimary)
                else -> Unit
            }
        }
    }
}

@Composable
private fun ConnectionArt(modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val phase by rememberInfiniteTransition(label = "Connections").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "Messages")
    val path = remember { Path() }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxHeight * 2.15f, 390.dp)
        val height = width / 2.15f
        Box(Modifier.size(width, height), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                repeat(4) { i ->
                    val sign = if (i < 2) -1f else 1f
                    val vertical = if (i % 2 == 0) -1f else 1f
                    val start = center + Offset(sign * w * .36f, vertical * h * .25f)
                    val control = center + Offset(sign * w * .18f, vertical * h * .27f)
                    path.reset()
                    path.moveTo(start.x, start.y)
                    path.quadraticTo(control.x, control.y, center.x, center.y)
                    drawPath(path, c.outlineVariant, style = Stroke(2.dp.toPx()))
                    val t = (phase * 2 + i * .25f) % 1f
                    val u = 1f - t
                    val dot = start * (u*u) + control * (2*u*t) + center * (t*t)
                    drawCircle(if (i % 2 == 0) c.tertiary else c.primary, h * .028f, dot)
                }
            }
            listOf(Icons.Outlined.ChatBubble, Icons.Outlined.Mail,
                Icons.Outlined.Forum, Icons.AutoMirrored.Outlined.Send).forEachIndexed { i, icon ->
                val upper = i % 2 == 0
                val left = i < 2
                Box(Modifier.offset(width * if (left) -.36f else .36f, height * if (upper) -.25f else .25f)
                    .size(height * .32f).graphicsLayer {
                        rotationZ = (if (left == upper) -9f else 9f) +
                            5f * kotlin.math.sin(phase * 6.283185f + i)
                    }.background(if (upper) c.tertiaryContainer else c.secondaryContainer,
                        if (left == upper) CircleShape else RoundedCornerShape(32)),
                    contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(height * .16f),
                        if (upper) c.onTertiaryContainer else c.onSecondaryContainer)
                }
            }
            Box(Modifier.size(height * .56f).background(c.primary, RoundedCornerShape(36)),
                contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_launcher_monochrome), null,
                    Modifier.requiredSize(height * .97f), c.onPrimary)
            }
        }
    }
}

@Composable
private fun ChatPreview(floating: Boolean) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.widthIn(max = 196.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(c.surfaceContainer).padding(top = 12.dp),
    ) {
        repeat(4) { i ->
            Row(Modifier.padding(horizontal = 13.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).background(listOf(c.primaryContainer,c.tertiaryContainer,c.secondaryContainer)[i % 3], CircleShape),
                    contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Person, null, Modifier.size(20.dp)) }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Box(Modifier.size((46 + i*9).dp, 6.dp).background(c.onSurfaceVariant, CircleShape))
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth(.88f - .12f*i).height(4.dp).background(c.outlineVariant, CircleShape))
                }
                if (i == 0) Box(Modifier.size(10.dp).background(c.primary, CircleShape))
            }
        }
        MiniNav(floating)
    }
}

@Composable
private fun MiniNav(floating: Boolean) {
    val c = MaterialTheme.colorScheme
    val inset by animateDpAsState(if (floating) 12.dp else 0.dp)
    val corner by animateDpAsState(if (floating) 24.dp else 0.dp)
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = inset / 2).padding(horizontal = inset)
        .background(c.surfaceContainerHighest, RoundedCornerShape(corner)).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        listOf(Icons.Outlined.ChatBubble, Icons.Outlined.Person, Icons.Outlined.Folder).forEachIndexed { index, icon ->
            Icon(icon, null, Modifier.background(if (index == 0) c.primaryContainer else Color.Transparent, CircleShape)
                .padding(horizontal = 7.dp, vertical = 4.dp).size(16.dp), c.onSurface)
        }
    }
}

private val DataStore.dynamic get() = Build.VERSION.SDK_INT >= 31 && enableDynamicColor

@Composable
internal fun AppearanceOptions(prefs: DataStore, update: (MainSharedEvent) -> Unit) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val usingBackgroundColors = prefs.chatBackgroundUri.isNotBlank() &&
        prefs.enableChatBackgroundMonet && prefs.chatBackgroundSeedColor != null
    val config = LocalViewConfiguration.current
    // Only the swatches opt out of Compose extending a small target into adjacent gaps.
    val swatchConfig = remember(config) {
        object : ViewConfiguration by config {
            override val minimumTouchTargetSize = DpSize.Zero
        }
    }
    Text(stringResource(R.string.user_interface_theme), style = MaterialTheme.typography.titleMedium)
    FlowRow(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        val palette = if (Build.VERSION.SDK_INT >= 31) listOf(null) + Theme.entries else Theme.entries
        CompositionLocalProvider(LocalViewConfiguration provides swatchConfig) {
            palette.forEach { theme ->
                val selected = !usingBackgroundColors &&
                    (if (theme == null) prefs.dynamic else !prefs.dynamic && prefs.theme == theme)
                val radius by animateDpAsState(if (selected) 12.dp else 24.dp)
                val mark by animateFloatAsState(if (selected) 1f else 0f, spring(.6f))
                val label = stringResource(theme?.nameResId ?: R.string.user_interface_monet_title)
                val brush = if (theme == null) {
                    Brush.sweepGradient(listOf(c.primary,c.tertiary,c.secondaryContainer,c.primary))
                } else Brush.linearGradient(listOf(theme.primaryColor,theme.primaryColor))
                Box(Modifier.padding(3.dp).size(42.dp).clip(RoundedCornerShape(radius))
                    .background(brush).semantics { contentDescription = label }
                    .selectable(selected, role = Role.RadioButton) {
                        if (prefs.chatBackgroundUri.isNotBlank() && prefs.enableChatBackgroundMonet) {
                            update(MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET, false))
                        }
                        if (theme != null) update(MainSharedEvent.UpdateSettingMenu(DataStoreKeys.SETTINGS_THEME, theme.ordinal))
                        update(MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR, theme == null))
                    }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Check, null, Modifier.scale(mark).background(c.surface, CircleShape).padding(2.dp).size(18.dp))
                }
            }
        }
    }
    Text(stringResource(R.string.darkmode), style = MaterialTheme.typography.titleMedium)
    val darkModeOptions = listOf(
        DataStoreKeys.DarkMode.FOLLOW_SYSTEM to R.string.setup_system,
        DataStoreKeys.DarkMode.NO to R.string.setup_light,
        DataStoreKeys.DarkMode.YES to R.string.setup_dark,
    )
    ButtonGroup(
        overflowIndicator = {},
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        darkModeOptions.forEachIndexed { index, (mode, label) ->
            val selected = prefs.darkMode == mode
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        darkModeOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = selected,
                        onCheckedChange = {
                            update(MainSharedEvent.UpdateSettingMenu(DataStoreKeys.SETTINGS_DARK_MODE, mode.ordinal))
                            applyAppNightMode(context, mode)
                        },
                        interactionSource = interactionSource,
                        shapes = shapes,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource),
                    ) {
                        Text(stringResource(label), maxLines = 1)
                    }
                },
                menuContent = {},
            )
        }
    }
    Text(stringResource(R.string.navigation_bar_style), style = MaterialTheme.typography.titleMedium)
    val navStyleOptions = listOf(false, true)
    ButtonGroup(
        overflowIndicator = {},
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        navStyleOptions.forEachIndexed { index, floating ->
            val selected = prefs.useFloatingNavigation == floating
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    }
                    FilledTonalToggleButton(
                        checked = selected,
                        onCheckedChange = {
                            update(MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_USE_FLOATING_NAVIGATION, floating))
                        },
                        interactionSource = interactionSource,
                        shapes = shapes,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource),
                    ) {
                        Text(stringResource(if (floating) R.string.setup_floating else R.string.setup_classic), maxLines = 1)
                    }
                },
                menuContent = {},
            )
        }
    }
}

@Composable
internal fun ChatBackgroundOptions(
    prefs: DataStore,
    update: (MainSharedEvent) -> Unit,
    choose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val hasImage = prefs.chatBackgroundUri.isNotBlank()
    Text(stringResource(R.string.setting_chat_background_title),
        Modifier.padding(top = 8.dp, bottom = 10.dp), style = MaterialTheme.typography.titleMedium)
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth().background(colors.surfaceContainer),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(onClick = choose, modifier = Modifier.weight(1f), color = Color.Transparent) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (hasImage) {
                        AsyncImage(
                            model = prefs.chatBackgroundUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp, 68.dp).clip(RoundedCornerShape(14.dp)),
                        )
                    } else {
                        Box(Modifier.size(44.dp).background(colors.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AddPhotoAlternate, null, tint = colors.onSecondaryContainer)
                        }
                    }
                    Text(stringResource(if (hasImage) R.string.setting_chat_background_change
                        else R.string.setting_chat_background_subtitle_unset),
                        Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (hasImage) {
                IconButton(onClick = { update(MainSharedEvent.ClearChatBackground) },
                    modifier = Modifier.padding(end = 8.dp)) {
                    Icon(Icons.Outlined.RestartAlt, stringResource(R.string.setting_chat_background_reset))
                }
            }
        }
        if (hasImage) {
            BackgroundSwitch(R.string.setting_chat_background_monet_title,
                R.string.setting_chat_background_monet_subtitle, prefs.enableChatBackgroundMonet) {
                update(MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET, it))
            }
            BackgroundSwitch(R.string.setting_chat_background_blur_title,
                R.string.setting_chat_background_blur_subtitle, prefs.enableChatBackgroundBlur) {
                update(MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_BLUR, it))
            }
        }
    }
}

@Composable
private fun BackgroundSwitch(title: Int, subtitle: Int, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
        .toggleable(checked, role = Role.Switch, onValueChange = change)
        .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(subtitle), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
