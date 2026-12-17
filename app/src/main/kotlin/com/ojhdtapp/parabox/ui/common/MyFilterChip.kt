package com.ojhdtapp.parabox.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyFilterChip(
    modifier: Modifier = Modifier,
    selected: Boolean,
    label: @Composable () -> Unit,
    enabled: Boolean = true,
    trailingIcon: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    withoutLeadingIcon: Boolean = false,
    onClick: () -> Unit
){
    val motionScheme = MaterialTheme.motionScheme
    val shapeCorner by animateDpAsState(
        targetValue = if (selected) 24.dp else 10.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "filter_chip_corner",
    )
    FilterChip(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        leadingIcon = {
            AnimatedVisibility(
                visible = !withoutLeadingIcon && selected,
                enter = expandHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = shrinkHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Done,
                    contentDescription = "",
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        },
        trailingIcon = trailingIcon,
        label = label,
        shape = RoundedCornerShape(shapeCorner.coerceAtLeast(0.dp)),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = containerColor,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        border = null
    )
}