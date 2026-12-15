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

package com.movtery.zalithlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.enums.isLauncherInDarkTheme
import com.movtery.zalithlauncher.ui.components.influencedByBackgroundColor

@Immutable
data class FlintSurfacePalette(
    val isDark: Boolean,
    val cardBg: Color,
    val cardSubtleBg: Color,
    val cardMutedBg: Color,
    val chipBg: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val orangeTintBg: Color,
    val orangeTint: Color,
    val emeraldTintBg: Color,
    val emeraldTint: Color,
    val emeraldBorder: Color,
    val indigoTintBg: Color,
    val indigoTint: Color,
    val indigoBorder: Color,
    val purpleTintBg: Color,
    val purpleTint: Color,
    val pinkTintBg: Color,
    val pinkTint: Color,
    val amberTintBg: Color,
    val amberTint: Color,
    val amberBorder: Color,
    val enabledBg: Color,
    val enabledText: Color,
    val disabledBg: Color,
    val disabledText: Color,
)

val FlintLightSurfacePalette = FlintSurfacePalette(
    isDark = false,
    cardBg = Color(0xFFFFFFFF),
    cardSubtleBg = Color(0xFFF9F8FE),
    cardMutedBg = Color(0xFFF5F3FF),
    chipBg = Color(0xFFF3F4F6),
    border = Color(0xFFECE9F8),
    borderStrong = Color(0xFFE0DAFB),
    textPrimary = Color(0xFF1F2937),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF9CA3AF),
    accent = Color(0xFF7C3AED),
    orangeTintBg = Color(0xFFFFEDD5),
    orangeTint = Color(0xFFEA580C),
    emeraldTintBg = Color(0xFFECFDF5),
    emeraldTint = Color(0xFF16A34A),
    emeraldBorder = Color(0xFFA7F3D0),
    indigoTintBg = Color(0xFFF5F3FF),
    indigoTint = Color(0xFF6366F1),
    indigoBorder = Color(0xFFE0E7FF),
    purpleTintBg = Color(0xFFF3E8FF),
    purpleTint = Color(0xFF7C3AED),
    pinkTintBg = Color(0xFFFCE7F3),
    pinkTint = Color(0xFFDB2777),
    amberTintBg = Color(0xFFFFFBEB),
    amberTint = Color(0xFFD97706),
    amberBorder = Color(0xFFFDE68A),
    enabledBg = Color(0xFFDCFCE7),
    enabledText = Color(0xFF16A34A),
    disabledBg = Color(0xFFFEE2E2),
    disabledText = Color(0xFFDC2626),
)

val FlintDarkSurfacePalette = FlintSurfacePalette(
    isDark = true,
    cardBg = Color(0x8C1E1238),
    cardSubtleBg = Color(0x7328184B),
    cardMutedBg = Color(0x6621143D),
    chipBg = Color(0x8033205E),
    border = Color(0x5CA78BFA),
    borderStrong = Color(0x85C084FC),
    textPrimary = Color(0xFFF8F6FF),
    textSecondary = Color(0xFFD6CFF0),
    textMuted = Color(0xFFA599CC),
    accent = Color(0xFF9333EA),
    orangeTintBg = Color(0x4DEA580C),
    orangeTint = Color(0xFFFB923C),
    emeraldTintBg = Color(0x45059669),
    emeraldTint = Color(0xFF34D399),
    emeraldBorder = Color(0x6634D399),
    indigoTintBg = Color(0x454F46E5),
    indigoTint = Color(0xFF818CF8),
    indigoBorder = Color(0x66818CF8),
    purpleTintBg = Color(0x527C3AED),
    purpleTint = Color(0xFFC084FC),
    pinkTintBg = Color(0x45DB2777),
    pinkTint = Color(0xFFF472B6),
    amberTintBg = Color(0x45D97706),
    amberTint = Color(0xFFFBBF24),
    amberBorder = Color(0x66FBBF24),
    enabledBg = Color(0x4516A34A),
    enabledText = Color(0xFF4ADE80),
    disabledBg = Color(0x45DC2626),
    disabledText = Color(0xFFF87171),
)

/**
 * GPU-cached lightweight frosted rough-glass sheen + subtle micro-grain for dark mode widgets.
 * Zero per-frame allocations and no heavy runtime blur.
 */
fun Modifier.flintDarkGlassTexture(enabled: Boolean): Modifier {
    if (!enabled) return this
    return this.drawWithCache {
        val sheen = Brush.linearGradient(
            colors = listOf(
                Color(0x1FF5F3FF),
                Color(0x0A8B5CF6),
                Color(0x143B0764)
            )
        )
        val step = 14f
        val cols = (size.width / step).toInt().coerceIn(1, 36)
        val rows = (size.height / step).toInt().coerceIn(1, 24)
        val lightDots = ArrayList<Offset>(cols * rows / 2)
        val darkDots = ArrayList<Offset>(cols * rows / 2)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val hash = (r * 73856093) xor (c * 19349663)
                val dx = ((hash and 0x7) - 3.5f) * 0.8f
                val dy = (((hash shr 3) and 0x7) - 3.5f) * 0.8f
                val pt = Offset(
                    x = (c + 0.5f) * (size.width / cols) + dx,
                    y = (r + 0.5f) * (size.height / rows) + dy
                )
                if ((hash and 1) == 0) lightDots.add(pt) else darkDots.add(pt)
            }
        }
        onDrawWithContent {
            drawRect(brush = sheen)
            if (lightDots.isNotEmpty()) {
                drawPoints(
                    points = lightDots,
                    pointMode = PointMode.Points,
                    color = Color(0x14FFFFFF),
                    strokeWidth = 1.3f
                )
            }
            if (darkDots.isNotEmpty()) {
                drawPoints(
                    points = darkDots,
                    pointMode = PointMode.Points,
                    color = Color(0x16090414),
                    strokeWidth = 1.3f
                )
            }
            drawContent()
        }
    }
}

val LocalFlintPalette = staticCompositionLocalOf { FlintLightSurfacePalette }

@Composable
fun flintPalette(): FlintSurfacePalette = LocalFlintPalette.current

/** 应用整体背景的颜色 */
@Composable
fun backgroundColor(): Color = MaterialTheme.colorScheme.surfaceContainer
@Composable
fun onBackgroundColor(): Color = MaterialTheme.colorScheme.onSurfaceVariant

/**
 * 卡片背景颜色
 * [androidx.compose.material3.Card]
 * [com.movtery.zalithlauncher.ui.components.BackgroundCard]
 * [androidx.compose.ui.window.Dialog]
 * @param influencedByBackground 是否受背景内容影响，更改自身不透明度
 */
@Composable
fun cardColor(
    influencedByBackground: Boolean = true
): Color = influencedByBackgroundColor(
    color = MaterialTheme.colorScheme.surfaceBright,
    enabled = influencedByBackground
)
@Composable
fun onCardColor(): Color = MaterialTheme.colorScheme.onSurface
/**
 * 卡片顶部Title的背景颜色，半透明的surface
 */
@Composable
fun cardTitleColor(
    alpha: Float = 0.5f
): Color = MaterialTheme.colorScheme.surface.copy(alpha = alpha)

/**
 * 卡片上的Item的背景颜色
 * @param influencedByBackground 是否受背景内容影响，更改自身不透明度
 */
@Composable
fun itemColor(
    influencedByBackground: Boolean = true,
    isDark: Boolean = isLauncherInDarkTheme()
): Color {
    return influencedByBackgroundColor(
        color = if (isDark) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
        },
        enabled = influencedByBackground
    )
}
@Composable
fun onItemColor() = MaterialTheme.colorScheme.onSurface