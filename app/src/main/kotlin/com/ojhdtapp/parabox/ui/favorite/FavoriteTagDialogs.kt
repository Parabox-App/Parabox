package com.ojhdtapp.parabox.ui.favorite

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog

val FavoriteTagEmojiPresets = listOf(
    "💼", "📚", "📌", "💡", "🔥", "🎯", "⭐", "❤️", "📎", "🎵", "🖼️", "🚀", "📝", "🏷️"
)

@Composable
fun favoriteTagContainerColor(colorToken: Int): Color = when (colorToken % 6) {
    0 -> MaterialTheme.colorScheme.primaryContainer
    1 -> MaterialTheme.colorScheme.secondaryContainer
    2 -> MaterialTheme.colorScheme.tertiaryContainer
    3 -> MaterialTheme.colorScheme.errorContainer
    4 -> MaterialTheme.colorScheme.surfaceContainerHighest
    else -> MaterialTheme.colorScheme.inversePrimary.copy(alpha = 0.35f)
}

@Composable
fun favoriteTagContentColor(colorToken: Int): Color = when (colorToken % 6) {
    0 -> MaterialTheme.colorScheme.onPrimaryContainer
    1 -> MaterialTheme.colorScheme.onSecondaryContainer
    2 -> MaterialTheme.colorScheme.onTertiaryContainer
    3 -> MaterialTheme.colorScheme.onErrorContainer
    4 -> MaterialTheme.colorScheme.onSurface
    else -> MaterialTheme.colorScheme.onPrimaryContainer
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FavoriteTagPickerBottomSheet(
    allTags: List<FavoriteTag>,
    initialSelectedTagIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onCreateNewTag: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIds by remember(initialSelectedTagIds) { mutableStateOf(initialSelectedTagIds) }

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
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.favorite_manage_tags),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FilledTonalButton(
                    onClick = onCreateNewTag,
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.favorite_new_tag))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                allTags.forEach { tag ->
                    val selected = tag.tagId in selectedIds
                    val bg = if (selected) {
                        favoriteTagContainerColor(tag.colorToken)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val fg = if (selected) {
                        favoriteTagContentColor(tag.colorToken)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = CircleShape,
                        color = bg,
                        border = if (selected) {
                            BorderStroke(1.5.dp, fg.copy(alpha = 0.45f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                selectedIds = if (selected) {
                                    selectedIds - tag.tagId
                                } else {
                                    selectedIds + tag.tagId
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(text = tag.emoji, fontSize = 15.sp)
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = fg,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onConfirm(selectedIds)
                        onDismiss()
                    },
                    shape = CircleShape,
                ) {
                    Text(text = stringResource(R.string.confirm))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoriteTagEditorDialog(
    editingTag: FavoriteTag?,
    onConfirm: (name: String, emoji: String, colorToken: Int) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var name by remember(editingTag) { mutableStateOf(editingTag?.name.orEmpty()) }
    var emoji by remember(editingTag) { mutableStateOf(editingTag?.emoji ?: "🏷️") }
    var colorToken by remember(editingTag) { mutableIntStateOf(editingTag?.colorToken ?: 0) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete && editingTag != null) {
        ParaboxAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(text = stringResource(R.string.favorite_action_delete)) },
            text = { Text(text = stringResource(R.string.favorite_tag_delete_confirm, editingTag.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete?.invoke(editingTag.tagId)
                        confirmDelete = false
                        onDismiss()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.favorite_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
        return
    }

    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        if (editingTag == null) R.string.favorite_new_tag else R.string.favorite_edit_tag
                    ),
                )
                if (editingTag != null && onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.favorite_action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 20) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text(stringResource(R.string.favorite_tag_name_hint)) },
                    leadingIcon = {
                        Text(text = emoji, fontSize = 18.sp)
                    },
                )

                Text(
                    text = stringResource(R.string.favorite_tag_emoji_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FavoriteTagEmojiPresets.forEach { preset ->
                        val selected = emoji == preset
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) favoriteTagContainerColor(colorToken)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { emoji = preset },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = preset, fontSize = 18.sp)
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.favorite_tag_color_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    (0..5).forEach { token ->
                        val selected = colorToken == token
                        val swatch = favoriteTagContainerColor(token)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorToken = token },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = favoriteTagContentColor(token),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    onConfirm(name.trim(), emoji, colorToken)
                    onDismiss()
                },
            ) {
                Text(text = stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
fun FavoriteNoteEditorDialog(
    initialNote: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }
    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialNote.isBlank()) R.string.favorite_action_add_note else R.string.favorite_action_edit_note
                )
            )
        },
        text = {
            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 500) noteText = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(stringResource(R.string.favorite_note_hint)) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(noteText)
                    onDismiss()
                }
            ) {
                Text(text = stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}
