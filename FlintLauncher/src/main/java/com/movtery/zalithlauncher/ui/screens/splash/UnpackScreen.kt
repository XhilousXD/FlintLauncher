/*
 * Zalith Launcher 2
 * Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.splash

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.nonInteractiveScrollbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.components.InstallableItem
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.components.BackgroundCard
import com.movtery.zalithlauncher.ui.components.MarqueeText
import com.movtery.zalithlauncher.ui.components.ScalingActionButton
import com.movtery.zalithlauncher.ui.components.flint3dBevel
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.theme.FlintSurfacePalette
import com.movtery.zalithlauncher.ui.theme.flintPalette
import com.movtery.zalithlauncher.ui.theme.itemColor
import com.movtery.zalithlauncher.ui.theme.onItemColor
import com.movtery.zalithlauncher.utils.animation.flintSlideX
import com.movtery.zalithlauncher.utils.animation.flintSlideY
import com.movtery.zalithlauncher.utils.animation.getAnimateTween
import com.movtery.zalithlauncher.utils.animation.swapAnimateDpAsState
import com.movtery.zalithlauncher.viewmodel.SplashBackStackViewModel

@Immutable
private data class QuickGuideTip(
    val title: String,
    val detail: String
)

@Immutable
private data class QuickGuideStep(
    val shortTab: String,
    val title: String,
    val subtitle: String,
    @param:DrawableRes val iconRes: Int,
    val tips: List<QuickGuideTip>
)

private val QUICK_GUIDE_STEPS = listOf(
    QuickGuideStep(
        shortTab = "1. Setup",
        title = "Automatic Setup & Runtimes",
        subtitle = "Everything needed for Minecraft Java is extracted in one step.",
        iconRes = R.drawable.ic_rocket_launch_filled,
        tips = listOf(
            QuickGuideTip(
                title = "Bundled Java Runtimes",
                detail = "Flint unpacks JRE 8, 17, 21, and 25 automatically so older and newer Minecraft versions run smoothly."
            ),
            QuickGuideTip(
                title = "Inbuilt MobileGlues Renderer",
                detail = "OpenGL 4.x graphics support is built directly into the APK — no separate renderer app is required."
            ),
            QuickGuideTip(
                title = "One-Time Extraction",
                detail = "Tap Install on the left. Once extraction completes, Flint automatically opens the Home screen."
            )
        )
    ),
    QuickGuideStep(
        shortTab = "2. Account",
        title = "Sign In or Create Profile",
        subtitle = "Add a player account before launching Minecraft.",
        iconRes = R.drawable.ic_person_outlined,
        tips = listOf(
            QuickGuideTip(
                title = "Open Accounts Tab",
                detail = "On the Home screen, tap Accounts in the left navigation dock to manage your profiles."
            ),
            QuickGuideTip(
                title = "Microsoft or Offline Mode",
                detail = "Sign in with Microsoft for online servers & Realms, or create an Offline profile for local singleplayer."
            ),
            QuickGuideTip(
                title = "Quick Profile Switch",
                detail = "You can store multiple accounts and switch between them anytime before pressing Play."
            )
        )
    ),
    QuickGuideStep(
        shortTab = "3. Play MC",
        title = "Download & Launch Minecraft",
        subtitle = "Install a game version, add mods or shaders, and start playing.",
        iconRes = R.drawable.ic_download_2_filled,
        tips = listOf(
            QuickGuideTip(
                title = "Download Game Version",
                detail = "Go to Download -> Game to install Vanilla Minecraft or modloaders like Fabric, Forge, and NeoForge."
            ),
            QuickGuideTip(
                title = "Mods, Shaders & Resource Packs",
                detail = "Browse Modrinth mods, modpacks, shaders, and texture packs directly inside the Download tab."
            ),
            QuickGuideTip(
                title = "Press Play to Launch",
                detail = "Pick your installed game instance on the Home screen and tap Play to start Minecraft Java."
            )
        )
    ),
    QuickGuideStep(
        shortTab = "4. Controls",
        title = "Touch Controls, FPS & Multiplayer",
        subtitle = "Tune controls and performance to match your phone.",
        iconRes = R.drawable.ic_sports_esports_filled,
        tips = listOf(
            QuickGuideTip(
                title = "Customize Touch Buttons",
                detail = "Open Control Editor from the menu to move, resize, or bind custom keys on your screen."
            ),
            QuickGuideTip(
                title = "Boost FPS & RAM",
                detail = "Visit Settings -> Game / Video to adjust allocated RAM, resolution scale, and MobileGlues options."
            ),
            QuickGuideTip(
                title = "Play with Friends",
                detail = "Use the Multiplayer tab in the dock to host or join LAN worlds over the internet."
            )
        )
    )
)

private fun FlintSurfacePalette.cardHighlightColor(): Color =
    if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)

private fun FlintSurfacePalette.cardBevelColor(): Color =
    if (isDark) Color.Black.copy(alpha = 0.40f) else borderStrong.copy(alpha = 0.55f)

@Composable
fun UnpackScreen(
    items: List<InstallableItem>,
    screenViewModel: SplashBackStackViewModel,
    onAgreeClick: () -> Unit = {}
) {
    BaseScreen(
        screenKey = NormalNavKey.UnpackDeps,
        currentKey = screenViewModel.splashScreen.currentKey
    ) { isVisible ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SetupTasksColumn(
                isVisible = isVisible,
                items = items,
                modifier = Modifier
                    .weight(4.3f)
                    .fillMaxHeight(),
                onAgreeClick = onAgreeClick
            )

            FlintQuickStartGuide(
                isVisible = isVisible,
                modifier = Modifier
                    .weight(5.7f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun SetupTasksColumn(
    isVisible: Boolean,
    items: List<InstallableItem>,
    modifier: Modifier = Modifier,
    onAgreeClick: () -> Unit = {}
) {
    val palette = flintPalette()
    var installing by remember { mutableStateOf(false) }

    val yState = swapAnimateDpAsState(
        targetValue = (-24).dp,
        swapIn = isVisible
    )

    Column(
        modifier = modifier.flintSlideY(yState),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BackgroundCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            influencedByBackground = false,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Setup Components",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${items.size} items",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val scrollState = rememberLazyListState()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nonInteractiveScrollbar(
                            state = scrollState.scrollIndicatorState!!,
                            orientation = Orientation.Vertical,
                        ),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    state = scrollState,
                ) {
                    items(items) { item ->
                        TaskItem(item = item)
                    }
                }
            }
        }

        val footerShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(footerShape)
                .background(palette.cardSubtleBg)
                .flint3dBevel(
                    shape = footerShape,
                    highlightColor = palette.cardHighlightColor(),
                    bevelColor = palette.cardBevelColor(),
                    lipHeightDp = 2f
                )
                .border(1.dp, palette.border, footerShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = if (installing) {
                    stringResource(R.string.splash_screen_installing)
                } else {
                    stringResource(R.string.splash_screen_unpack_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            ScalingActionButton(
                enabled = !installing,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    installing = true
                    onAgreeClick()
                }
            ) {
                MarqueeText(text = stringResource(R.string.splash_screen_agree))
            }
        }
    }
}

@Composable
private fun FlintQuickStartGuide(
    isVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = flintPalette()
    var selectedStepIndex by remember { mutableIntStateOf(0) }
    val currentStep = QUICK_GUIDE_STEPS[selectedStepIndex]

    val xState = swapAnimateDpAsState(
        targetValue = 28.dp,
        swapIn = isVisible,
        isHorizontal = true
    )

    val cardShape = RoundedCornerShape(20.dp)
    val badgeShape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .flintSlideX(xState)
            .clip(cardShape)
            .background(palette.cardBg)
            .flint3dBevel(
                shape = cardShape,
                highlightColor = palette.cardHighlightColor(),
                bevelColor = palette.cardBevelColor(),
                lipHeightDp = 2.5f
            )
            .border(1.dp, palette.border, cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "QUICK START GUIDE",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "How Flint & Minecraft Work",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
            }

            Box(
                modifier = Modifier
                    .clip(badgeShape)
                    .background(palette.cardMutedBg)
                    .flint3dBevel(
                        shape = badgeShape,
                        highlightColor = palette.cardHighlightColor(),
                        bevelColor = palette.cardBevelColor(),
                        lipHeightDp = 1.5f
                    )
                    .border(1.dp, palette.border, badgeShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Step ${selectedStepIndex + 1} / ${QUICK_GUIDE_STEPS.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
            }
        }

        // Step Selector Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QUICK_GUIDE_STEPS.forEachIndexed { index, step ->
                val selected = index == selectedStepIndex
                val tabShape = RoundedCornerShape(11.dp)
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            if (isPressed) {
                                translationY = 1.dp.toPx()
                                scaleX = 0.985f
                                scaleY = 0.985f
                            }
                        }
                        .clip(tabShape)
                        .background(if (selected) palette.accent else palette.cardSubtleBg)
                        .flint3dBevel(
                            shape = tabShape,
                            highlightColor = if (selected) Color.White.copy(alpha = 0.28f) else palette.cardHighlightColor(),
                            bevelColor = if (selected) Color.Black.copy(alpha = 0.28f) else palette.cardBevelColor(),
                            lipHeightDp = if (isPressed) 0.5f else 2f
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) palette.accent else palette.border,
                            shape = tabShape
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { selectedStepIndex = index }
                        )
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = step.shortTab,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Active Step Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.cardSubtleBg)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                },
                label = "QuickGuideStepContent"
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(palette.orangeTintBg)
                                .border(
                                    1.dp,
                                    palette.accent.copy(alpha = 0.35f),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(step.iconRes),
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = step.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        step.tips.forEach { tip ->
                            QuickGuideTipRow(tip = tip)
                        }
                    }
                }
            }
        }

        // Footer Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Explore this guide while setup runs",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GuideNavButton(
                    label = "Prev",
                    enabled = selectedStepIndex > 0,
                    highlighted = false,
                    onClick = { if (selectedStepIndex > 0) selectedStepIndex-- }
                )
                GuideNavButton(
                    label = if (selectedStepIndex < QUICK_GUIDE_STEPS.lastIndex) "Next" else "Restart",
                    enabled = true,
                    highlighted = true,
                    onClick = {
                        selectedStepIndex = if (selectedStepIndex < QUICK_GUIDE_STEPS.lastIndex) {
                            selectedStepIndex + 1
                        } else {
                            0
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickGuideTipRow(tip: QuickGuideTip) {
    val palette = flintPalette()
    val rowShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(palette.cardBg)
            .border(1.dp, palette.border, rowShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(palette.accent)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = tip.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = tip.detail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun GuideNavButton(
    label: String,
    enabled: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val palette = flintPalette()
    val btnShape = RoundedCornerShape(10.dp)
    val bgColor = when {
        !enabled -> palette.disabledBg
        highlighted -> palette.accent
        else -> palette.cardSubtleBg
    }
    val textColor = when {
        !enabled -> palette.disabledText
        highlighted -> Color.White
        else -> palette.textPrimary
    }

    Box(
        modifier = Modifier
            .clip(btnShape)
            .background(bgColor)
            .flint3dBevel(
                shape = btnShape,
                highlightColor = if (highlighted && enabled) Color.White.copy(alpha = 0.25f) else palette.cardHighlightColor(),
                bevelColor = if (highlighted && enabled) Color.Black.copy(alpha = 0.28f) else palette.cardBevelColor(),
                lipHeightDp = if (enabled) 2f else 0f
            )
            .border(
                1.dp,
                if (highlighted && enabled) palette.accent else palette.border,
                btnShape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun TaskItem(
    item: InstallableItem,
    modifier: Modifier = Modifier
) {
    val state by item.state.collectAsStateWithLifecycle()
    val message by item.task.taskMessage.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = itemColor(),
        contentColor = onItemColor(),
    ) {
        Row {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                    .animateContentSize(animationSpec = getAnimateTween())
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelMedium
                )
                item.summary?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (state == InstallableItem.State.RUNNING) {
                    message?.let { taskMessage ->
                        Text(
                            text = taskMessage,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }

            val iconModifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(PaddingValues(horizontal = 12.dp, vertical = 8.dp))
                .size(18.dp)
            when (state) {
                InstallableItem.State.NOT_STARTED -> {
                    Icon(
                        modifier = iconModifier,
                        painter = painterResource(R.drawable.ic_folder_zip_outlined),
                        contentDescription = null
                    )
                }
                InstallableItem.State.PENDING -> {
                    Icon(
                        modifier = iconModifier,
                        painter = painterResource(R.drawable.ic_update),
                        contentDescription = null
                    )
                }
                InstallableItem.State.RUNNING -> {
                    CircularProgressIndicator(
                        modifier = iconModifier,
                        strokeWidth = 2.dp
                    )
                }
                InstallableItem.State.FINISHED -> {
                    Icon(
                        modifier = iconModifier,
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null
                    )
                }
                else -> {}
            }
        }
    }
}
