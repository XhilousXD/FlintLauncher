/*
 * Flint Launcher
 * Installed Downloads & Content Screen
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.theme.flintPalette
import com.movtery.zalithlauncher.utils.file.formatFileSize
import com.movtery.zalithlauncher.viewmodel.EventViewModel
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import java.io.File

enum class ContentCategory {
    ALL, MODS, RESOURCE_PACKS, SHADERS
}

data class InstalledContentItem(
    val file: File,
    val category: ContentCategory,
    val isEnabled: Boolean = true
)

@Composable
fun InstalledDownloadsScreen(
    backScreenViewModel: ScreenBackStackViewModel,
    eventViewModel: EventViewModel,
    toAssetsScreen: () -> Unit
) {
    val currentVersion by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(ContentCategory.ALL) }
    var itemToDelete by remember { mutableStateOf<InstalledContentItem?>(null) }

    val gameDir = remember(currentVersion, refreshTrigger) {
        currentVersion?.getGameDir()
    }

    val modsList = remember(gameDir, refreshTrigger) {
        if (gameDir != null) {
            val modsFolder = VersionFolders.MOD.getDir(gameDir)
            if (modsFolder.exists() && modsFolder.isDirectory) {
                modsFolder.listFiles()?.filter {
                    it.isFile && (it.extension.equals("jar", true) || it.name.endsWith(".disabled", true))
                }?.map {
                    InstalledContentItem(
                        file = it,
                        category = ContentCategory.MODS,
                        isEnabled = !it.name.endsWith(".disabled", true)
                    )
                } ?: emptyList()
            } else emptyList()
        } else emptyList()
    }

    val resourcePacksList = remember(gameDir, refreshTrigger) {
        if (gameDir != null) {
            val resFolder = VersionFolders.RESOURCE_PACK.getDir(gameDir)
            if (resFolder.exists() && resFolder.isDirectory) {
                resFolder.listFiles()?.filter {
                    (it.isFile && it.extension.equals("zip", true)) || (it.isDirectory && it.name != ".temp")
                }?.map {
                    InstalledContentItem(file = it, category = ContentCategory.RESOURCE_PACKS)
                } ?: emptyList()
            } else emptyList()
        } else emptyList()
    }

    val shadersList = remember(gameDir, refreshTrigger) {
        if (gameDir != null) {
            val shadersFolder = VersionFolders.SHADERS.getDir(gameDir)
            if (shadersFolder.exists() && shadersFolder.isDirectory) {
                shadersFolder.listFiles()?.filter {
                    (it.isFile && it.extension.equals("zip", true)) || (it.isDirectory && it.name != ".temp")
                }?.map {
                    InstalledContentItem(file = it, category = ContentCategory.SHADERS)
                } ?: emptyList()
            } else emptyList()
        } else emptyList()
    }

    val displayedItems = remember(selectedCategory, modsList, resourcePacksList, shadersList) {
        when (selectedCategory) {
            ContentCategory.ALL -> modsList + resourcePacksList + shadersList
            ContentCategory.MODS -> modsList
            ContentCategory.RESOURCE_PACKS -> resourcePacksList
            ContentCategory.SHADERS -> shadersList
        }
    }

    val palette = flintPalette()

    BaseScreen(
        screenKey = NormalNavKey.InstalledDownloads,
        currentKey = backScreenViewModel.mainScreen.currentKey
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.cardBg,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download_2_filled),
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Installed Downloads & Content",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = if (currentVersion != null) {
                                "Instance: " + currentVersion!!.getVersionName()
                            } else "No instance selected",
                            fontSize = 11.5.sp,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Refresh button
                        IconButton(
                            onClick = { refreshTrigger++ },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = "Refresh",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Open Folder button
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.chipBg,
                            modifier = Modifier.clickable {
                                gameDir?.let { dir ->
                                    eventViewModel.sendEvent(
                                        EventViewModel.Event.OpenFileManager(rootPath = dir.absolutePath)
                                    )
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_folder_filled),
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Open Folder",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                            }
                        }

                        // Get More in Assets button
                        Button(
                            onClick = toAssetsScreen,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_extension_outlined),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Get More in Assets ↗",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 3 Top Summary Stat Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Mods Card
                    StatOverviewCard(
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_extension_outlined,
                        iconTint = palette.indigoTint,
                        cardBg = palette.indigoTintBg,
                        borderColor = palette.indigoBorder,
                        count = modsList.size,
                        title = "Mods Installed",
                        subtitle = "JAR Mods loaded"
                    )

                    // Resource Packs Card
                    StatOverviewCard(
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_format_paint_outlined,
                        iconTint = palette.emeraldTint,
                        cardBg = palette.emeraldTintBg,
                        borderColor = palette.emeraldBorder,
                        count = resourcePacksList.size,
                        title = "Resource Packs",
                        subtitle = "Texture & Sound packs"
                    )

                    // Shaders Card
                    StatOverviewCard(
                        modifier = Modifier.weight(1f),
                        icon = R.drawable.ic_lightbulb,
                        iconTint = palette.amberTint,
                        cardBg = palette.amberTintBg,
                        borderColor = palette.amberBorder,
                        count = shadersList.size,
                        title = "Shaders Installed",
                        subtitle = "Visual & Lighting packs"
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Filter Tabs Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterTabChip(
                        title = "All (${modsList.size + resourcePacksList.size + shadersList.size})",
                        selected = selectedCategory == ContentCategory.ALL,
                        onClick = { selectedCategory = ContentCategory.ALL }
                    )
                    FilterTabChip(
                        title = "Mods (${modsList.size})",
                        selected = selectedCategory == ContentCategory.MODS,
                        onClick = { selectedCategory = ContentCategory.MODS }
                    )
                    FilterTabChip(
                        title = "Resource Packs (${resourcePacksList.size})",
                        selected = selectedCategory == ContentCategory.RESOURCE_PACKS,
                        onClick = { selectedCategory = ContentCategory.RESOURCE_PACKS }
                    )
                    FilterTabChip(
                        title = "Shaders (${shadersList.size})",
                        selected = selectedCategory == ContentCategory.SHADERS,
                        onClick = { selectedCategory = ContentCategory.SHADERS }
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Installed Items List
                if (displayedItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download_2_outlined),
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "No items installed in this category yet",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "Explore and download mods, shaders, and resource packs from the Assets store!",
                                fontSize = 11.5.sp,
                                color = palette.textMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = toAssetsScreen,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Browse in Assets Store ➔", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(displayedItems, key = { it.file.absolutePath }) { item ->
                            InstalledItemRow(
                                item = item,
                                onToggleEnabled = {
                                    if (item.category == ContentCategory.MODS) {
                                        val parent = item.file.parentFile ?: return@InstalledItemRow
                                        val newName = if (item.isEnabled) {
                                            "${item.file.name}.disabled"
                                        } else {
                                            item.file.name.removeSuffix(".disabled")
                                        }
                                        item.file.renameTo(File(parent, newName))
                                        refreshTrigger++
                                    }
                                },
                                onDelete = { itemToDelete = item },
                                onOpenFileDir = {
                                    item.file.parentFile?.let { dir ->
                                        eventViewModel.sendEvent(
                                            EventViewModel.Event.OpenFileManager(rootPath = dir.absolutePath)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Delete Confirmation Dialog
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = {
                Text(
                    text = "Delete ${item.file.name}?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this file from your instance? This action cannot be undone.",
                    fontSize = 13.sp,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        item.file.delete()
                        itemToDelete = null
                        refreshTrigger++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StatOverviewCard(
    modifier: Modifier = Modifier,
    icon: Int,
    iconTint: Color,
    cardBg: Color,
    borderColor: Color,
    count: Int,
    title: String,
    subtitle: String
) {
    val palette = flintPalette()
    Surface(
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(palette.cardBg, shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$count",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    lineHeight = 22.sp
                )
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary,
                    lineHeight = 13.sp
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    color = palette.textMuted,
                    lineHeight = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FilterTabChip(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = flintPalette()
    val chipColor by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.chipBg,
        animationSpec = tween(220),
        label = "chipColor"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else palette.textSecondary,
        animationSpec = tween(220),
        label = "chipTextColor"
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = chipColor,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun InstalledItemRow(
    item: InstalledContentItem,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit,
    onOpenFileDir: () -> Unit
) {
    val palette = flintPalette()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.cardSubtleBg,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconRes = when (item.category) {
                ContentCategory.MODS -> R.drawable.ic_extension_outlined
                ContentCategory.RESOURCE_PACKS -> R.drawable.ic_format_paint_outlined
                ContentCategory.SHADERS -> R.drawable.ic_lightbulb
                else -> R.drawable.ic_download_2_filled
            }
            val iconTint = when (item.category) {
                ContentCategory.MODS -> palette.indigoTint
                ContentCategory.RESOURCE_PACKS -> palette.emeraldTint
                ContentCategory.SHADERS -> palette.amberTint
                else -> palette.accent
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(iconTint.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.file.name,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formatFileSize(item.file.length()),
                        fontSize = 10.sp,
                        color = palette.textMuted
                    )
                    if (item.category == ContentCategory.MODS) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (item.isEnabled) palette.enabledBg else palette.disabledBg,
                            modifier = Modifier.clickable(onClick = onToggleEnabled)
                        ) {
                            Text(
                                text = if (item.isEnabled) "Enabled" else "Disabled",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isEnabled) palette.enabledText else palette.disabledText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Folder open button
            IconButton(
                onClick = onOpenFileDir,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_folder_filled),
                    contentDescription = "Folder",
                    tint = palette.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }

            // Delete button
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete_filled),
                    contentDescription = "Delete",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
