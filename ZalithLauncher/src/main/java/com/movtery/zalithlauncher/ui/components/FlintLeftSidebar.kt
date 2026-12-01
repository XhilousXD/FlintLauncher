/*
 * Flint Launcher
 * Left Sidebar Navigation Dock
 */

package com.movtery.zalithlauncher.ui.components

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
        color = Color.White,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, Color(0xFFF0EFEB))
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
                color = Color(0xFFF7F5F2),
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
                            .background(Color(0xFFEFECE6), shape = RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_assignment_filled),
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937),
                            lineHeight = 11.sp
                        )
                        Text(
                            text = "Instances",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F2937),
                            lineHeight = 11.sp
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_right_rounded),
                        contentDescription = null,
                        tint = Color(0xFF9CA3AF),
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
    if (selected) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(22.dp)
                    .background(Color(0xFFE04F26), shape = RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(5.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFE04F26),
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
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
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
                    tint = Color(0xFF4B5563),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    color = Color(0xFF374151),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
