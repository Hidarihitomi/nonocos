// Adapted from Mangi-11/Eta (GPL-3.0): TopBarBackdrop.kt and TopBarBackdropLayout.kt.
// Source: https://github.com/Mangi-11/Eta
package com.xixi.nocos.ui.screen

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.xixi.nocos.ui.theme.LocalAppearance

// Deliberately contains no Miuix blur/glass types, including in public signatures.
internal interface HomeBackdrop {
    val captureModifier: Modifier
    @Composable
    fun Top(backgroundColor: Color, fallbackBrush: Brush, modifier: Modifier, content: @Composable () -> Unit)
    @Composable
    fun Bottom(backgroundColor: Color, fallbackBrush: Brush, modifier: Modifier, content: @Composable () -> Unit)
    @Composable
    fun Panel(modifier: Modifier, isDark: Boolean, fallbackColor: Color): Modifier
}

@Composable
internal fun rememberHomeBackdrop(backgroundColor: Color): HomeBackdrop? {
    if (Build.VERSION.SDK_INT < 33 || !LocalAppearance.current.settings.progressiveBlurEnabled) return null
    return rememberApi33HomeBackdrop(backgroundColor)
}

@Composable
internal fun TopBarBackdrop(
    progressiveBackdrop: HomeBackdrop?, backgroundColor: Color, fallbackBrush: Brush,
    modifier: Modifier = Modifier, content: @Composable () -> Unit,
) {
    if (Build.VERSION.SDK_INT >= 33 && progressiveBackdrop != null) {
        progressiveBackdrop.Top(backgroundColor, fallbackBrush, modifier, content)
    } else {
        TopBarBackdropLayout(
            backgroundHeight = { it }, modifier = modifier,
            backgroundModifier = Modifier.background(fallbackBrush), content = content,
        )
    }
}

@Composable
internal fun BottomBarBackdrop(
    progressiveBackdrop: HomeBackdrop?, backgroundColor: Color, fallbackBrush: Brush,
    modifier: Modifier = Modifier, content: @Composable () -> Unit,
) {
    if (Build.VERSION.SDK_INT >= 33 && progressiveBackdrop != null) {
        progressiveBackdrop.Bottom(backgroundColor, fallbackBrush, modifier, content)
    } else {
        BottomBarBackdropLayout(
            backgroundHeight = { it }, modifier = modifier,
            backgroundModifier = Modifier.background(fallbackBrush), content = content,
        )
    }
}

@Composable
internal fun TopBarBackdropLayout(
    backgroundHeight: Density.(barHeight: Int) -> Int,
    modifier: Modifier = Modifier,
    backgroundModifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(modifier = backgroundModifier, content = background)
            Box { content() }
        },
    ) { (backgroundMeasurable, contentMeasurable), constraints ->
        val foreground = contentMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(foreground.width)
        val height = constraints.constrainHeight(foreground.height)
        val backdrop = backgroundMeasurable.measure(Constraints.fixed(width, backgroundHeight(height)))
        // 向下延伸的背景只占绘制空间，列表避让量由顶栏内容决定。
        layout(width, height) {
            backdrop.placeRelative(0, 0)
            foreground.placeRelative(0, 0)
        }
    }
}

@Composable
internal fun BottomBarBackdropLayout(
    backgroundHeight: Density.(barHeight: Int) -> Int,
    modifier: Modifier = Modifier,
    backgroundModifier: Modifier = Modifier,
    background: @Composable BoxScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(modifier = backgroundModifier, content = background)
            Box { content() }
        },
    ) { (backgroundMeasurable, contentMeasurable), constraints ->
        val foreground = contentMeasurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(foreground.width)
        val height = constraints.constrainHeight(foreground.height)
        val bgHeight = backgroundHeight(height).coerceAtLeast(height)
        val backdrop = backgroundMeasurable.measure(Constraints.fixed(width, bgHeight))
        // 向上延伸的背景只占绘制空间，列表避让量由底栏内容决定。
        layout(width, height) {
            backdrop.placeRelative(0, height - bgHeight)
            foreground.placeRelative(0, 0)
        }
    }
}
