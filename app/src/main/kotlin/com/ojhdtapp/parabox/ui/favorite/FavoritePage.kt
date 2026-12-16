package com.ojhdtapp.parabox.ui.favorite

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.FavoriteCategory
import com.ojhdtapp.parabox.domain.model.FavoriteCategoryCounts
import com.ojhdtapp.parabox.domain.model.FavoriteItem
import com.ojhdtapp.parabox.domain.model.FavoriteJumpTarget
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.domain.model.FavoriteViewMode
import com.ojhdtapp.parabox.ui.common.LayoutType

@Composable
private fun FavoriteCategory.label(): String = when (this) {
    FavoriteCategory.ALL -> stringResource(R.string.favorite_cat_all)
    FavoriteCategory.TEXT -> stringResource(R.string.favorite_cat_text)
    FavoriteCategory.MEDIA -> stringResource(R.string.favorite_cat_media)
    FavoriteCategory.FILE -> stringResource(R.string.favorite_cat_file)
    FavoriteCategory.LINK -> stringResource(R.string.favorite_cat_link)
    FavoriteCategory.AUDIO -> stringResource(R.string.favorite_cat_audio)
}

private fun FavoriteCategory.icon(): ImageVector = when (this) {
    FavoriteCategory.ALL -> Icons.Outlined.Bookmarks
    FavoriteCategory.TEXT -> Icons.Outlined.TextFields
    FavoriteCategory.MEDIA -> Icons.Outlined.PhotoLibrary
    FavoriteCategory.FILE -> Icons.AutoMirrored.Outlined.InsertDriveFile
    FavoriteCategory.LINK -> Icons.Outlined.Link
    FavoriteCategory.AUDIO -> Icons.Outlined.GraphicEq
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun FavoritePage(
    modifier: Modifier = Modifier,
    initialCategory: String? = null,
    initialTagId: Long? = null,
    initialChatId: Long? = null,
    layoutType: LayoutType,
    viewModel: FavoriteViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onJumpToOriginal: (FavoriteJumpTarget) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(initialCategory, initialTagId, initialChatId) {
        viewModel.applyInitialFilter(initialCategory, initialTagId, initialChatId)
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is FavoriteUiEffect.JumpToOriginal -> onJumpToOriginal(effect.target)
                is FavoriteUiEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var tagPickerItem by remember { mutableStateOf<FavoriteItem?>(null) }
    var editingTag by remember { mutableStateOf<FavoriteTag?>(null) }
    var showCreateTagDialog by remember { mutableStateOf(false) }
    var pendingAssignFavoriteId by remember { mutableStateOf<Long?>(null) }
    var editingNoteItem by remember { mutableStateOf<FavoriteItem?>(null) }

    fun closeSearch() {
        keyboardController?.hide()
        searchExpanded = false
        viewModel.updateQuery("")
    }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = searchExpanded || state.filter.selectedChatId != null) {
        when {
            searchExpanded -> closeSearch()
            state.filter.selectedChatId != null -> viewModel.clearChatFilter()
        }
    }

    // Portrait Tags & Platform Filter BottomSheet
    if (showFilterSheet) {
        FavoriteFilterBottomSheet(
            tags = state.tags,
            selectedTagId = state.filter.selectedTagId,
            availablePlatforms = state.availablePlatforms,
            selectedExtensionId = state.filter.selectedExtensionId,
            onSelectTag = { tagId ->
                viewModel.selectTag(tagId)
                showFilterSheet = false
            },
            onCreateTag = {
                showFilterSheet = false
                showCreateTagDialog = true
            },
            onEditTag = { tag ->
                showFilterSheet = false
                editingTag = tag
            },
            onSelectPlatform = { extId ->
                viewModel.selectPlatform(extId)
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    // Dialogs & BottomSheets
    tagPickerItem?.let { item ->
        val latestItem = state.items.firstOrNull { it.favoriteId == item.favoriteId } ?: item
        FavoriteTagPickerBottomSheet(
            allTags = state.tags,
            initialSelectedTagIds = latestItem.tags.map { it.tagId }.toSet(),
            onConfirm = { selectedIds ->
                viewModel.setTagsForFavorite(latestItem.favoriteId, selectedIds)
            },
            onCreateNewTag = {
                pendingAssignFavoriteId = latestItem.favoriteId
                showCreateTagDialog = true
            },
            onDismiss = { tagPickerItem = null },
        )
    }

    if (showCreateTagDialog || editingTag != null) {
        FavoriteTagEditorDialog(
            editingTag = editingTag,
            onConfirm = { name, emoji, colorToken ->
                val target = editingTag
                if (target == null) {
                    viewModel.createTag(
                        name = name,
                        emoji = emoji,
                        colorToken = colorToken,
                        assignToFavoriteId = pendingAssignFavoriteId,
                    )
                } else {
                    viewModel.updateTag(target.tagId, name, emoji, colorToken)
                }
                pendingAssignFavoriteId = null
            },
            onDelete = if (editingTag != null) {
                { tagId -> viewModel.deleteTag(tagId) }
            } else {
                null
            },
            onDismiss = {
                showCreateTagDialog = false
                editingTag = null
                pendingAssignFavoriteId = null
            },
        )
    }

    editingNoteItem?.let { item ->
        FavoriteNoteEditorDialog(
            initialNote = item.note,
            onConfirm = { note -> viewModel.updateNote(item.favoriteId, note) },
            onDismiss = { editingNoteItem = null },
        )
    }

    val isSplit = layoutType == LayoutType.SPLIT
    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val rightPaneHorizontalInsets = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .only(if (isSplit) WindowInsetsSides.End else WindowInsetsSides.Horizontal)
    val topBarInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Top))

    val activeTag = state.tags.firstOrNull { it.tagId == state.filter.selectedTagId }
    val activePlatform = state.availablePlatforms.firstOrNull { it.extensionId == state.filter.selectedExtensionId }
    val activeCount = state.items.size

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 76.dp),
            )
        },
    ) { _ ->
        Row(
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isSplit) {
                FavoriteSidebarPane(
                    selectedCategory = state.filter.category,
                    selectedTagId = state.filter.selectedTagId,
                    categoryCounts = state.categoryCounts,
                    tags = state.tags,
                    onNavigateBack = onNavigateBack,
                    onSelectCategory = viewModel::selectCategory,
                    onSelectTag = viewModel::selectTag,
                    onCreateTag = { showCreateTagDialog = true },
                    onEditTag = { editingTag = it },
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(rightPaneHorizontalInsets),
            ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // Top App Bar with NormalChatTopBar-style Search Morph Animation
                val showNavBack = searchExpanded || !isSplit || state.filter.selectedChatId != null
                TopAppBar(
                    windowInsets = topBarInsets,
                    navigationIcon = {
                        if (showNavBack) {
                            IconButton(
                                onClick = {
                                    when {
                                        searchExpanded -> closeSearch()
                                        state.filter.selectedChatId != null -> viewModel.clearChatFilter()
                                        else -> onNavigateBack()
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "back",
                                )
                            }
                        }
                    },
                    title = {
                        AnimatedContent(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            targetState = searchExpanded,
                            contentAlignment = Alignment.CenterStart,
                            transitionSpec = {
                                val slideSpec = tween<IntOffset>(280, easing = FastOutSlowInEasing)
                                val fadeSpec = tween<Float>(220, easing = FastOutSlowInEasing)
                                if (targetState) {
                                    (slideInHorizontally(slideSpec) { it / 4 } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(fadeSpec))
                                } else {
                                    (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(fadeSpec))
                                        .togetherWith(slideOutHorizontally(slideSpec) { it / 4 } + fadeOut(fadeSpec))
                                }.using(SizeTransform(clip = true))
                            },
                            label = "favorite_topbar_search_morph",
                        ) { searching ->
                            if (searching) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .padding(end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        BasicTextField(
                                            value = state.filter.query,
                                            onValueChange = viewModel::updateQuery,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(searchFocusRequester),
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = { keyboardController?.hide() },
                                            ),
                                            decorationBox = { inner ->
                                                if (state.filter.query.isEmpty()) {
                                                    Text(
                                                        text = stringResource(R.string.favorite_search_hint),
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                inner()
                                            },
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = state.filter.query.isNotEmpty(),
                                        enter = fadeIn(tween(150)),
                                        exit = fadeOut(tween(150)),
                                    ) {
                                        IconButton(onClick = { viewModel.updateQuery("") }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "clear_search")
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Main title stays stable across view-mode switches
                                    val titleText = when {
                                        state.filter.selectedChatName != null -> state.filter.selectedChatName.orEmpty()
                                        activeTag != null -> "${activeTag.emoji} ${activeTag.name}"
                                        state.filter.category != FavoriteCategory.ALL -> state.filter.category.label()
                                        else -> stringResource(R.string.favorites_center_title)
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (state.categoryCounts.all > 0) {
                                            Text(
                                                text = stringResource(R.string.favorite_items_count, activeCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    if (state.filter.category == FavoriteCategory.MEDIA && state.filter.viewMode == FavoriteViewMode.TIMELINE) {
                                        IconButton(onClick = viewModel::toggleMediaGridMode) {
                                            Icon(
                                                imageVector = if (state.filter.mediaGridMode) {
                                                    Icons.AutoMirrored.Outlined.ViewList
                                                } else {
                                                    Icons.Outlined.GridView
                                                },
                                                contentDescription = stringResource(R.string.favorite_view_grid),
                                            )
                                        }
                                    }

                                    IconButton(onClick = { searchExpanded = true }) {
                                        Icon(Icons.Outlined.Search, contentDescription = "search")
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )

                // Portrait: ONE single, clean M3 Expressive filter strip (applies to both Timeline & By Chat)
                if (!isSplit) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Leading Tag & Platform Filter Dropdown Pill
                        item(key = "tag_filter_trigger") {
                            val hasFilter = activeTag != null || activePlatform != null
                            FilterChip(
                                selected = hasFilter,
                                onClick = { showFilterSheet = true },
                                shape = CircleShape,
                                leadingIcon = {
                                    if (activeTag != null) {
                                        Text(text = activeTag.emoji, fontSize = 14.sp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Label,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                },
                                label = {
                                    val label = when {
                                        activeTag != null && activePlatform != null -> "${activeTag.name} · ${activePlatform.name}"
                                        activeTag != null -> activeTag.name
                                        activePlatform != null -> activePlatform.name
                                        else -> stringResource(R.string.favorite_tags_filter)
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (hasFilter) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                    )
                                },
                                trailingIcon = {
                                    if (hasFilter) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "clear_tag_filter",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable {
                                                    if (activeTag != null) viewModel.selectTag(null)
                                                    if (activePlatform != null) viewModel.selectPlatform(null)
                                                },
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = activeTag?.let { favoriteTagContainerColor(it.colorToken) }
                                        ?: MaterialTheme.colorScheme.tertiaryContainer,
                                    selectedLabelColor = activeTag?.let { favoriteTagContentColor(it.colorToken) }
                                        ?: MaterialTheme.colorScheme.onTertiaryContainer,
                                    selectedLeadingIconColor = activeTag?.let { favoriteTagContentColor(it.colorToken) }
                                        ?: MaterialTheme.colorScheme.onTertiaryContainer,
                                    selectedTrailingIconColor = activeTag?.let { favoriteTagContentColor(it.colorToken) }
                                        ?: MaterialTheme.colorScheme.onTertiaryContainer,
                                ),
                            )
                        }

                        items(FavoriteCategory.entries, key = { it.name }) { category ->
                            val selected = state.filter.selectedTagId == null && state.filter.category == category
                            val count = state.categoryCounts.countFor(category)
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectCategory(category) },
                                shape = CircleShape,
                                leadingIcon = {
                                    Icon(
                                        imageVector = category.icon(),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (count > 0 && category != FavoriteCategory.ALL) {
                                            "${category.label()} $count"
                                        } else {
                                            category.label()
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }
                }

                // Landscape multi-platform filter ribbon (only when > 1 platform exists)
                if (isSplit && state.availablePlatforms.size > 1) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = state.filter.selectedExtensionId == null,
                                onClick = { viewModel.selectPlatform(null) },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = stringResource(R.string.favorite_all_platforms),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                        items(state.availablePlatforms, key = { it.extensionId }) { platform ->
                            FilterChip(
                                selected = state.filter.selectedExtensionId == platform.extensionId,
                                onClick = { viewModel.selectPlatform(platform.extensionId) },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = platform.name,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                            )
                        }
                    }
                }

                // Active Chat Drill-down Banner
                AnimatedVisibility(
                    visible = state.filter.selectedChatId != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(
                                        R.string.favorite_from_chat,
                                        state.filter.selectedChatName.orEmpty(),
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = viewModel::clearChatFilter,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "clear_chat_filter",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Main Content Area
                val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                val floatingBarClearance = 88.dp + navBarBottomPadding
                AnimatedContent(
                    targetState = Triple(
                        state.filter.viewMode,
                        state.filter.category == FavoriteCategory.MEDIA && state.filter.mediaGridMode,
                        state.items.isEmpty() && state.chatGroups.isEmpty(),
                    ),
                    transitionSpec = {
                        fadeIn(fastEffectsSpec) togetherWith fadeOut(fastEffectsSpec)
                    },
                    label = "favorite_content_switch",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { (viewMode, isMediaGrid, _) ->
                    when {
                        viewMode == FavoriteViewMode.BY_CHAT -> {
                            if (state.chatGroups.isEmpty()) {
                                FavoriteEmptyState(
                                    hasAnyFavorites = state.categoryCounts.all > 0,
                                )
                            } else {
                                FavoriteChatGroupList(
                                    groups = state.chatGroups,
                                    itemsByGroupKey = state.itemsByChatGroupKey,
                                    expandedKeys = state.filter.expandedChatKeys,
                                    onToggleGroup = viewModel::toggleChatGroupExpanded,
                                    onJumpToOriginal = viewModel::jumpToOriginalMessage,
                                    onTagClick = { tag -> viewModel.selectTag(tag.tagId) },
                                    onManageTags = { item -> tagPickerItem = item },
                                    onEditNote = { item -> editingNoteItem = item },
                                    onTogglePin = viewModel::togglePin,
                                    onRemove = { item -> viewModel.removeFavorite(item.favoriteId) },
                                    bottomContentPadding = floatingBarClearance,
                                )
                            }
                        }

                        state.items.isEmpty() -> {
                            FavoriteEmptyState(
                                hasAnyFavorites = state.categoryCounts.all > 0,
                            )
                        }

                        isMediaGrid -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 140.dp),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = floatingBarClearance,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(state.items, key = { it.favoriteId }) { item ->
                                    FavoriteMediaGridTile(
                                        item = item,
                                        onClick = { viewModel.jumpToOriginalMessage(item) },
                                    )
                                }
                            }
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = floatingBarClearance,
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.items, key = { it.favoriteId }) { item ->
                                    FavoriteItemCard(
                                        item = item,
                                        onJumpToOriginal = { viewModel.jumpToOriginalMessage(item) },
                                        onTagClick = { tag -> viewModel.selectTag(tag.tagId) },
                                        onManageTags = { tagPickerItem = item },
                                        onEditNote = { editingNoteItem = item },
                                        onTogglePin = { viewModel.togglePin(item) },
                                        onRemove = { viewModel.removeFavorite(item.favoriteId) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom M3 Expressive Floating Toolbar for View Mode Switching
            FavoriteFloatingViewToolbar(
                viewMode = state.filter.viewMode,
                onSelectViewMode = viewModel::setViewMode,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp),
            )
            }
        }
    }
}

@Composable
private fun FavoriteFloatingViewToolbar(
    viewMode: FavoriteViewMode,
    onSelectViewMode: (FavoriteViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FavoriteFloatingToolbarItem(
                selected = viewMode == FavoriteViewMode.TIMELINE,
                icon = Icons.AutoMirrored.Outlined.ViewList,
                label = stringResource(R.string.favorite_view_timeline),
                onClick = { onSelectViewMode(FavoriteViewMode.TIMELINE) },
            )
            FavoriteFloatingToolbarItem(
                selected = viewMode == FavoriteViewMode.BY_CHAT,
                icon = Icons.Outlined.Forum,
                label = stringResource(R.string.favorite_view_by_chat),
                onClick = { onSelectViewMode(FavoriteViewMode.BY_CHAT) },
            )
        }
    }
}

@Composable
private fun FavoriteFloatingToolbarItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FavoriteFilterBottomSheet(
    tags: List<FavoriteTag>,
    selectedTagId: Long?,
    availablePlatforms: List<FavoritePlatformOption>,
    selectedExtensionId: Long?,
    onSelectTag: (Long?) -> Unit,
    onCreateTag: () -> Unit,
    onEditTag: (FavoriteTag) -> Unit,
    onSelectPlatform: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Custom Tags section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.favorite_custom_tags),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FilledTonalButton(
                    onClick = onCreateTag,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.favorite_new_tag),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                tags.forEach { tag ->
                    val selected = selectedTagId == tag.tagId
                    val container = if (selected) {
                        favoriteTagContainerColor(tag.colorToken)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val content = if (selected) {
                        favoriteTagContentColor(tag.colorToken)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = CircleShape,
                        color = container,
                        border = if (selected) BorderStroke(1.5.dp, content.copy(alpha = 0.45f)) else null,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectTag(tag.tagId) },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(text = tag.emoji, fontSize = 15.sp)
                            Text(
                                text = if (tag.itemCount > 0) "${tag.name} ${tag.itemCount}" else tag.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = content,
                            )
                            IconButton(
                                onClick = { onEditTag(tag) },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.favorite_edit_tag),
                                    tint = content.copy(alpha = 0.75f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Platform filter section (only if multiple platforms exist)
            if (availablePlatforms.size > 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = stringResource(R.string.favorite_platform_filter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedExtensionId == null,
                        onClick = { onSelectPlatform(null) },
                        shape = CircleShape,
                        label = { Text(stringResource(R.string.favorite_all_platforms)) },
                    )
                    availablePlatforms.forEach { platform ->
                        FilterChip(
                            selected = selectedExtensionId == platform.extensionId,
                            onClick = { onSelectPlatform(platform.extensionId) },
                            shape = CircleShape,
                            label = { Text(platform.name) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FavoriteSidebarPane(
    selectedCategory: FavoriteCategory,
    selectedTagId: Long?,
    categoryCounts: FavoriteCategoryCounts,
    tags: List<FavoriteTag>,
    onNavigateBack: () -> Unit,
    onSelectCategory: (FavoriteCategory) -> Unit,
    onSelectTag: (Long?) -> Unit,
    onCreateTag: () -> Unit,
    onEditTag: (FavoriteTag) -> Unit,
) {
    var tagsExpanded by rememberSaveable { mutableStateOf(true) }
    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedContainerColor = Color.Transparent,
        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val sidebarInsets = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Start + WindowInsetsSides.Top + WindowInsetsSides.Bottom)

    Surface(
        modifier = Modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(sidebarInsets)
                .width(280.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalIconButton(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "back",
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.favorites_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FavoriteCategory.entries.forEach { category ->
                val selected = selectedTagId == null && selectedCategory == category
                val count = categoryCounts.countFor(category)
                NavigationDrawerItem(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = drawerItemColors,
                    selected = selected,
                    onClick = { onSelectCategory(category) },
                    icon = {
                        Icon(
                            imageVector = category.icon(),
                            contentDescription = category.label(),
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = {
                        Text(
                            text = category.label(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    badge = if (count > 0) {
                        {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    } else {
                        null
                    },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            // Custom Tags Section Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { tagsExpanded = !tagsExpanded }
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (tagsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.favorite_custom_tags),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onCreateTag,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.favorite_new_tag),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            AnimatedVisibility(visible = tagsExpanded) {
                Column {
                    tags.forEach { tag ->
                        val selected = selectedTagId == tag.tagId
                        NavigationDrawerItem(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .height(46.dp),
                            shape = CircleShape,
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = favoriteTagContainerColor(tag.colorToken),
                                unselectedContainerColor = Color.Transparent,
                                selectedTextColor = favoriteTagContentColor(tag.colorToken),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            selected = selected,
                            onClick = { onSelectTag(tag.tagId) },
                            icon = {
                                Text(text = tag.emoji, fontSize = 16.sp)
                            },
                            label = {
                                Text(
                                    text = tag.name,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            badge = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (tag.itemCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                        ) {
                                            Text(
                                                text = "${tag.itemCount}",
                                                modifier = Modifier.padding(horizontal = 3.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onEditTag(tag) },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.favorite_edit_tag),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteEmptyState(
    hasAnyFavorites: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bookmarks,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
            Text(
                text = stringResource(
                    if (hasAnyFavorites) R.string.favorite_empty_filter_title else R.string.favorite_empty_title
                ),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    if (hasAnyFavorites) R.string.favorite_empty_filter_desc else R.string.favorite_empty_desc
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
