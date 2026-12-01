/*
 * Flint Launcher
 * Floating Small Navigation Bar with Curved Edges
 */

package com.movtery.zalithlauncher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R

/**
 * Floating Small Navigation Bar positioned on the left side with curved edges.
 * Optimized, sleek, and responsive.
 */
@Composable
fun FloatingLeftNavBar(
    modifier: Modifier = Modifier,
    inLauncherScreen: Boolean,
    inVersionsScreen: Boolean,
    inMultiplayerScreen: Boolean,
    inDownloadScreen: Boolean,
    inSettingsScreen: Boolean,
    hasActiveTasks: Boolean,
    isTasksExpanded: Boolean,
    toMainScreen: () -> Unit,
    toVersionsScreen: () -> Unit,
    toMultiplayerScreen: () -> Unit,
    toDownloadScreen: () -> Unit,
    toSettingsScreen: () -> Unit,
    openFileManager: () -> Unit,
    toggleTasks: () -> Unit,
) {
    val navShape = RoundedCornerShape(26.dp)

    Surface(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = navShape,
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape = navShape
            ),
        shape = navShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Home / Launcher
            FloatingNavItem(
                selected = inLauncherScreen,
                painter = painterResource(R.drawable.ic_home_filled),
                contentDescription = stringResource(R.string.generic_main_menu),
                onClick = toMainScreen
            )

            // Versions Manager
            FloatingNavItem(
                selected = inVersionsScreen,
                painter = painterResource(R.drawable.ic_sports_esports_filled),
                contentDescription = stringResource(R.string.page_title_version_manage),
                onClick = toVersionsScreen
            )

            // Multiplayer
            FloatingNavItem(
                selected = inMultiplayerScreen,
                painter = painterResource(R.drawable.ic_group_filled),
                contentDescription = stringResource(R.string.terracotta),
                onClick = toMultiplayerScreen
            )

            // Download
            FloatingNavItem(
                selected = inDownloadScreen,
                painter = painterResource(R.drawable.ic_download_2_filled),
                contentDescription = stringResource(R.string.generic_download),
                onClick = toDownloadScreen
            )

            // Settings
            FloatingNavItem(
                selected = inSettingsScreen,
                painter = painterResource(R.drawable.ic_settings_filled),
                contentDescription = stringResource(R.string.generic_setting),
                onClick = toSettingsScreen
            )

            // Divider
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(1.dp)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                        shape = CircleShape
                    )
            )

            // File Manager
            FloatingNavItem(
                selected = false,
                painter = painterResource(R.drawable.ic_folder_filled),
                contentDescription = "File Manager",
                onClick = openFileManager
            )

            // Tasks / Activity
            FloatingNavItem(
                selected = isTasksExpanded,
                painter = painterResource(R.drawable.ic_assignment_filled),
                contentDescription = stringResource(R.string.main_task_menu),
                hasBadge = hasActiveTasks,
                onClick = toggleTasks
            )
        }
    }
}

@Composable
private fun FloatingNavItem(
    selected: Boolean,
    painter: Painter,
    contentDescription: String,
    hasBadge: Boolean = false,
    onClick: () -> Unit
) {
    val itemShape = RoundedCornerShape(18.dp)

    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "navItemBg"
    )

    val iconColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "navItemIcon"
    )

    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "navItemScale"
    )

    Box(
        modifier = Modifier
            .size(38.dp)
            .scale(scale)
            .clip(itemShape)
            .background(bgColor, shape = itemShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = painter,
            contentDescription = contentDescription,
            tint = iconColor
        )

        if (hasBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(6.dp)
                    .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
            )
        }
    }
}
