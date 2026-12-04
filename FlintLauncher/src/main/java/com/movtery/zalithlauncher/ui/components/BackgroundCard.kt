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

package com.movtery.zalithlauncher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import com.movtery.zalithlauncher.ui.theme.cardColor
import com.movtery.zalithlauncher.ui.theme.cardTitleColor
import com.movtery.zalithlauncher.ui.theme.flintPalette
import com.movtery.zalithlauncher.ui.theme.onCardColor

/**
 * GPU-cached minimal 3D bevel: crisp top specular highlight + tactile bottom 3D rim.
 */
fun Modifier.flint3dBevel(
    shape: Shape,
    highlightColor: Color,
    bevelColor: Color,
    lipHeightDp: Float = 2.5f
): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val clipPath = Path().apply {
        when (outline) {
            is Outline.Rounded -> addRoundRect(outline.roundRect)
            is Outline.Rectangle -> addRect(outline.rect)
            is Outline.Generic -> addPath(outline.path)
        }
    }
    val lipPx = lipHeightDp.dp.toPx()
    val rimPx = 1.dp.toPx()
    onDrawWithContent {
        drawContent()
        clipPath(clipPath) {
            drawRect(
                color = highlightColor,
                topLeft = Offset.Zero,
                size = Size(size.width, rimPx)
            )
            drawRect(
                color = bevelColor,
                topLeft = Offset(0f, (size.height - lipPx).coerceAtLeast(0f)),
                size = Size(size.width, lipPx)
            )
        }
    }
}

/**
 * 背景卡片组件，
 * 使用方式与原本的[Card]无异，但[BackgroundCard]配置了更舒适的背景颜色
 */
@Composable
fun BackgroundCard(
    modifier: Modifier = Modifier,
    influencedByBackground: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = cardColor(influencedByBackground),
        contentColor = onCardColor()
    ),
    elevation: CardElevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp
    ),
    blur: Int = AllSettings.backgroundBlur.state,
    border: BorderStroke? = BorderStroke(1.dp, flintPalette().border),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = flintPalette()
    val bevelColor = remember(palette.isDark, palette.borderStrong) {
        if (palette.isDark) Color(0xFF0E0B0A) else palette.borderStrong.copy(alpha = 0.9f)
    }
    val highlightColor = remember(palette.isDark) {
        if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
    }

    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .backgroundGlass(blur, colors.containerColor, influencedByBackground)
                .flint3dBevel(shape, highlightColor, bevelColor),
            content = content
        )
    }
}

/**
 * 背景卡片组件，
 * 使用方式与原本的[Card]无异，但[BackgroundCard]配置了更舒适的背景颜色
 */
@Composable
fun BackgroundCard(
    modifier: Modifier = Modifier,
    influencedByBackground: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = cardColor(influencedByBackground),
        contentColor = onCardColor(),
        disabledContainerColor = cardColor(influencedByBackground)
    ),
    elevation: CardElevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp
    ),
    blur: Int = AllSettings.backgroundBlur.state,
    border: BorderStroke? = BorderStroke(1.dp, flintPalette().border),
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable @UiComposable ColumnScope.() -> Unit
) {
    val palette = flintPalette()
    val bevelColor = remember(palette.isDark, palette.borderStrong) {
        if (palette.isDark) Color(0xFF0E0B0A) else palette.borderStrong.copy(alpha = 0.9f)
    }
    val highlightColor = remember(palette.isDark) {
        if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.85f)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressProgress = animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = 80),
        label = "flintCardPress"
    )

    Card(
        modifier = modifier.graphicsLayer {
            val p = pressProgress.value
            if (p > 0f) {
                translationY = p * 1.5.dp.toPx()
                val s = 1f - p * 0.008f
                scaleX = s
                scaleY = s
            }
        },
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource
    ) {
        Column(
            modifier = Modifier
                .backgroundGlass(blur, colors.containerColor, influencedByBackground)
                .flint3dBevel(shape, highlightColor, bevelColor),
            content = content
        )
    }
}

/**
 * 适合在背景卡片组件顶部使用的标题栏Layout
 * @param alpha 组件背景颜色不透明度
 */
@Composable
fun CardTitleLayout(
    modifier: Modifier = Modifier,
    influencedByBackground: Boolean = true,
    alpha: Float = 0.5f,
    color: Color = influencedByBackgroundColor(
        color = cardTitleColor(alpha),
        enabled = influencedByBackground
    ),
    contentColor: Color = onCardColor(),
    blur: Int = AllSettings.backgroundBlur.state,
    content: @Composable @UiComposable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = color,
            contentColor = contentColor,
        ) {
            Column(
                modifier = Modifier.backgroundGlass(blur, color, influencedByBackground),
                content = content
            )
        }
        HorizontalDivider(modifier = Modifier.fillMaxWidth())
    }
}