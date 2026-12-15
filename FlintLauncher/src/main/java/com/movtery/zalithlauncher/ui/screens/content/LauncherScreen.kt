/*
 * Flint Launcher
 * Dashboard Home Screen with 3-Column Modern Layout
 */

package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.renderer.RendererAdvisor
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.navigateTo
import com.movtery.zalithlauncher.ui.theme.flintPalette
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

@Composable
fun LauncherScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit,
    startGuideOnce: (GuideKeys.Keys) -> Unit,
    openFileManager: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        startGuideOnce(GuideKeys.Main)
    }

    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
        val currentVersion by VersionsManager.currentVersion.collectAsStateWithLifecycle()
        val refreshWardrobe by AccountsManager.refreshWardrobe.collectAsStateWithLifecycle()

        val toAccountManageScreen: () -> Unit = {
            backStackViewModel.mainScreen.navigateTo(
                screenKey = NormalNavKey.AccountManager(FirstLoginMenu.NONE)
            )
        }
        val toVersionManageScreen: () -> Unit = {
            backStackViewModel.mainScreen.removeAndNavigateTo(
                remove = NestedNavKey.VersionSettings::class,
                screenKey = NormalNavKey.VersionsManager
            )
        }
        val toMultiplayerScreen: () -> Unit = {
            backStackViewModel.mainScreen.removeAndNavigateTo(
                removes = backStackViewModel.clearBeforeNavKeys,
                screenKey = NormalNavKey.Multiplayer
            )
        }
        val toDownloadScreen: () -> Unit = {
            backStackViewModel.navigateToDownload()
        }
        val toSettingsScreen: () -> Unit = {
            backStackViewModel.mainScreen.removeAndNavigateTo(
                removes = backStackViewModel.clearBeforeNavKeys,
                screenKey = backStackViewModel.settingsScreen
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Center Content Area (Hero Warning Banner + 4 Feature Cards)
            FlintCenterContent(
                modifier = Modifier.weight(1f),
                onOpenLink = onOpenLink,
                toVersionManageScreen = toVersionManageScreen
            )

            // 2. Right User Profile & Launch Card
            FlintRightLaunchDock(
                account = account,
                currentVersion = currentVersion,
                refreshWardrobe = refreshWardrobe,
                onLaunchGame = onLaunchGame,
                toAccountManageScreen = toAccountManageScreen,
                toVersionManageScreen = toVersionManageScreen,
                toVersionSettingsScreen = {
                    currentVersion?.let(navigateToVersions)
                }
            )
        }
    }
}

@Composable
private fun FlintCenterContent(
    modifier: Modifier = Modifier,
    onOpenLink: (String) -> Unit,
    toVersionManageScreen: () -> Unit
) {
    val palette = flintPalette()
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Banner Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, palette.borderStrong)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Background scenic wallpaper
                Image(
                    painter = painterResource(R.drawable.flint_hero_wallpaper),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Dark gradient overlay on the left for text legibility while keeping sunset vivid on right
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE6111318),
                                    Color(0xBF111318),
                                    Color(0x59111318),
                                    Color(0x0D111318)
                                )
                            )
                        )
                )

                // Top-right banner dots
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF7C3AED), shape = CircleShape)
                    )
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color.White.copy(alpha = 0.7f), shape = CircleShape)
                        )
                    }
                }

                // Content inside banner
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_rocket_launch_filled),
                                contentDescription = null,
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = BuildKeys.LAUNCHER_NAME,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Minecraft Java Edition for Android with bundled Java runtimes, inbuilt MobileGlues OpenGL 4.x renderer, and Modrinth mod & shader support.",
                            color = Color(0xFFE4E4E7),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF9333EA), Color(0xFF7C3AED))
                                    )
                                )
                                .clickable {
                                    onOpenLink(BuildKeys.URL_HOME)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_github),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Flint on GitHub",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_right_rounded),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x99111318)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info_filled),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Inbuilt MobileGlues Ready",
                                    color = Color(0xFFE4E4E7),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Row: 4 Feature Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureCard(
                modifier = Modifier.weight(1f),
                icon = painterResource(R.drawable.ic_rocket_launch_filled),
                iconBgColor = palette.orangeTintBg,
                iconTint = palette.orangeTint,
                title = "Easy to Use",
                subtitle = "Launch and play with a single click"
            )
            FeatureCard(
                modifier = Modifier.weight(1f),
                icon = painterResource(R.drawable.ic_box),
                iconBgColor = palette.emeraldTintBg,
                iconTint = palette.emeraldTint,
                title = "Custom Instances",
                subtitle = "Manage your worlds and mods effortlessly",
                onClick = toVersionManageScreen
            )
            FeatureCard(
                modifier = Modifier.weight(1f),
                icon = painterResource(R.drawable.ic_center_focus_strong_filled),
                iconBgColor = palette.purpleTintBg,
                iconTint = palette.purpleTint,
                title = "Safe & Lightweight",
                subtitle = "Built for performance and privacy"
            )
            FeatureCard(
                modifier = Modifier.weight(1f),
                icon = painterResource(R.drawable.ic_favorite_filled),
                iconBgColor = palette.pinkTintBg,
                iconTint = palette.pinkTint,
                title = "Community Driven",
                subtitle = "Made with passion by players, for players"
            )
        }
    }
}

@Composable
private fun FeatureCard(
    modifier: Modifier = Modifier,
    icon: Painter,
    iconBgColor: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit = {}
) {
    val palette = flintPalette()
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = palette.cardBg,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(iconBgColor, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    color = palette.textSecondary,
                    lineHeight = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_right_rounded),
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun FlintRightLaunchDock(
    modifier: Modifier = Modifier,
    account: Account?,
    currentVersion: Version?,
    refreshWardrobe: Boolean = false,
    onLaunchGame: (Version?) -> Unit,
    toAccountManageScreen: () -> Unit,
    toVersionManageScreen: () -> Unit,
    toVersionSettingsScreen: () -> Unit
) {
    val palette = flintPalette()
    Surface(
        modifier = modifier
            .width(220.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardBg,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Online Status Dot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(Color(0xFF22C55E), shape = CircleShape)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Online",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary
                )
            }

            // User Avatar, Name, Status Pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = 2.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFC084FC), Color(0xFF7C3AED))
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (account != null) {
                        PlayerFace(
                            account = account,
                            avatarSize = 64.dp,
                            refreshKey = refreshWardrobe
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.img_flint_cube_logo),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = account?.username ?: "hero",
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                Spacer(Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.chipBg,
                    modifier = Modifier.clickable(onClick = toAccountManageScreen)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(palette.textMuted, shape = CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = account?.let { getAccountTypeName(it) } ?: "Offline",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Bottom Section: Version Selector Card & Big Launch Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Version Selector Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSubtleBg,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = toVersionManageScreen)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_old_grass_block),
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentVersion?.getVersionName() ?: "1.16",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "Minecraft " + (currentVersion?.getVersionName() ?: "1.16"),
                                fontSize = 9.5.sp,
                                color = palette.textMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = toVersionSettingsScreen,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings_filled),
                                contentDescription = "Settings",
                                tint = palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Version-Aware Renderer Suggestion Pill
                if (currentVersion != null) {
                    val context = LocalContext.current
                    var rendererRev by remember(currentVersion) { mutableIntStateOf(0) }
                    val recommendation = remember(currentVersion, rendererRev) {
                        RendererAdvisor.recommendForInstalledVersion(context, currentVersion)
                    }
                    val effectiveRendererId = remember(currentVersion, rendererRev) {
                        currentVersion.getRenderer()
                    }
                    if (recommendation != null) {
                        val matchesRec = effectiveRendererId == recommendation.renderer.getUniqueIdentifier()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (!matchesRec) palette.purpleTintBg else palette.cardSubtleBg,
                            border = BorderStroke(
                                1.dp,
                                if (!matchesRec) palette.accent.copy(alpha = 0.45f) else palette.border
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = if (matchesRec) {
                                            "Optimal: ${recommendation.renderer.getRendererName()}"
                                        } else {
                                            "Suggest: ${recommendation.renderer.getRendererName()}"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (matchesRec) palette.textSecondary else palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = recommendation.category.label,
                                        fontSize = 8.5.sp,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!matchesRec) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.accent,
                                        modifier = Modifier.clickable {
                                            runCatching {
                                                val cfg = currentVersion.getVersionConfig()
                                                cfg.renderer = recommendation.renderer.getUniqueIdentifier()
                                                recommendation.suggestedGraphicsApi?.let { api ->
                                                    cfg.graphicsApi = api
                                                }
                                                cfg.saveWithThrowable()
                                                rendererRev++
                                                Toast.makeText(
                                                    context,
                                                    "Applied ${recommendation.renderer.getRendererName()} for ${currentVersion.getVersionName()}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = "Apply",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Big Purple Gradient Capsule Launch Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF9333EA), Color(0xFF7C3AED))
                            )
                        )
                        .clickable { onLaunchGame(currentVersion) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play_arrow_filled),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Launch",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
