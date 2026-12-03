/*
 * Flint Launcher
 * Left Sidebar Navigation Dock
 */

package com.movtery.zalithlauncher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.theme.flintPalette

@Composable
fun FlintLeftSidebar(
    modifier: Modifier = Modifier,
    currentScreenKey: TitledNavKey?,
    toHomeScreen: () -> Unit,
    toInstancesScreen: () -> Unit,
    toAssetsScreen: () -> Unit,
    toDownloadsScreen: () -> Unit,
    toMultiplayerScreen: () -> Unit,
    toSettingsScreen: () -> Unit,
    openFileManager: () -> Unit
) {
    val palette = flintPalette()
    val isHomeSelected = currentScreenKey == null || currentScreenKey is NormalNavKey.LauncherMain
    val isInstancesSelected = currentScreenKey is NormalNavKey.VersionsManager || currentScreenKey is NestedNavKey.VersionSettings || currentScreenKey is NestedNavKey.VersionExport
    val isAssetsSelected = currentScreenKey is NestedNavKey.Download || currentScreenKey is NestedNavKey.AssetInfo
    val isDownloadsSelected = currentScreenKey is NormalNavKey.InstalledDownloads
    val isMultiplayerSelected = currentScreenKey is NormalNavKey.Multiplayer
    val isSettingsSelected = currentScreenKey is NestedNavKey.Settings || currentScreenKey is NormalNavKey.Settings

    Surface(
        modifier = modifier
            .width(160.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardBg,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 1. Home
                SidebarNavItem(
                    selected = isHomeSelected,
                    icon = painterResource(R.drawable.ic_home_filled),
                    title = "Home",
                    onClick = toHomeScreen
                )

                // 2. Instances (renamed from Games)
                SidebarNavItem(
                    selected = isInstancesSelected,
                    icon = painterResource(R.drawable.ic_package_2_outlined),
                    title = "Instances",
                    onClick = toInstancesScreen
                )

                // 3. Assets (download mods, shaders, resource packs, etc.)
                SidebarNavItem(
                    selected = isAssetsSelected,
                    icon = painterResource(R.drawable.ic_extension_outlined),
                    title = "Assets",
                    onClick = toAssetsScreen
                )

                // 4. Downloads (shows how many mods, shaders, resource packs installed)
                SidebarNavItem(
                    selected = isDownloadsSelected,
                    icon = painterResource(R.drawable.ic_download_2_filled),
                    title = "Downloads",
                    onClick = toDownloadsScreen
                )

                // 5. Friends (Multiplayer)
                SidebarNavItem(
                    selected = isMultiplayerSelected,
                    icon = painterResource(R.drawable.ic_group_filled),
                    title = "Friends",
                    onClick = toMultiplayerScreen
                )

                // 6. Settings
                SidebarNavItem(
                    selected = isSettingsSelected,
                    icon = painterResource(R.drawable.ic_settings_filled),
                    title = "Settings",
                    onClick = toSettingsScreen
                )

                // 7. Folders (File Manager)
                SidebarNavItem(
                    selected = false,
                    icon = painterResource(R.drawable.ic_folder_filled),
                    title = "Folders",
                    onClick = openFileManager
                )
            }

            Spacer(Modifier.height(4.dp))

            // Manage Instances Bottom Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardMutedBg,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = toInstancesScreen)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(palette.amberTintBg, shape = RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_assignment_filled),
                            contentDescription = null,
                            tint = palette.amberTint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            lineHeight = 11.sp
                        )
                        Text(
                            text = "Instances",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            lineHeight = 11.sp
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right_rounded),
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    selected: Boolean,
    icon: Painter,
    title: String,
    onClick: () -> Unit
) {
    val palette = flintPalette()
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.accent else Color.Transparent,
        animationSpec = tween(220),
        label = "navBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else palette.textSecondary,
        animationSpec = tween(220),
        label = "navContent"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 3.5.dp else 0.dp,
        animationSpec = tween(220),
        label = "navIndicatorW"
    )
    val indicatorGap by animateDpAsState(
        targetValue = if (selected) 5.dp else 0.dp,
        animationSpec = tween(220),
        label = "navIndicatorGap"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (selected) 36.dp else 34.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indicatorWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .width(indicatorWidth)
                    .height(22.dp)
                    .background(palette.accent, shape = RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(indicatorGap))
        }
        Surface(
            shape = RoundedCornerShape(if (selected) 16.dp else 14.dp),
            color = containerColor,
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    color = contentColor,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
