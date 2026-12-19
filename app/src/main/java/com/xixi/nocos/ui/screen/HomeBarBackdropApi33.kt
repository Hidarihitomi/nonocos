// Adapted from Mangi-11/Eta (GPL-3.0): TopBarBackdrop.kt and TopBarBackdropLayout.kt.
// Source: https://github.com/Mangi-11/Eta
package com.xixi.nocos.ui.screen

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.glass.glassPanel
import androidx.compose.foundation.shape.CircleShape
import android.os.Build
import android.annotation.TargetApi
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

internal val BarBackdropOverhang = 20.dp

// This factory and every reference to Miuix blur classes live in this API-33-only file.
@TargetApi(33)
@Composable
internal fun rememberApi33HomeBackdrop(backgroundColor: Color): HomeBackdrop? {
    if (Build.VERSION.SDK_INT < 33 || !isRuntimeShaderSupported()) return null
    // rc06's callback is DrawScope underlay, not ContentDrawScope: capture records content itself.
    val layer = rememberLayerBackdrop { drawRect(backgroundColor) }
    return remember(layer) { Api33HomeBackdrop(layer) }
}

@TargetApi(33)
private class Api33HomeBackdrop(private val layer: LayerBackdrop) : HomeBackdrop {
    override val captureModifier: Modifier get() = Modifier.layerBackdrop(layer)

    @Composable
    override fun Top(backgroundColor: Color, fallbackBrush: Brush, modifier: Modifier, content: @Composable () -> Unit) {
        Api33TopBarBackdrop(layer, backgroundColor, fallbackBrush, modifier, content = content)
    }

    @Composable
    override fun Bottom(backgroundColor: Color, fallbackBrush: Brush, modifier: Modifier, content: @Composable () -> Unit) {
        Api33BottomBarBackdrop(layer, backgroundColor, fallbackBrush, modifier, content = content)
    }

    @Composable
    @Suppress("UNUSED_PARAMETER") // glassPanel's rc06 fallback intentionally stays buttonFill; caller fallback is used by HomeScreen when unavailable.
    override fun Panel(modifier: Modifier, isDark: Boolean, fallbackColor: Color): Modifier {
        val pillShape = remember { GlassShape(33.dp) }
        return modifier.glassPanel(
            backdrop = layer,
            shape = pillShape,
            style = GlassDefaults.style(isDark),
            material = GlassTopAppBarDefaults.buttonMaterial(),
            stroke = GlassTopAppBarDefaults.buttonStroke(),
            shadow = GlassShadows.Regular,
            shading = false,
            fallback = Modifier.clip(CircleShape).background(GlassTopAppBarDefaults.buttonFill()),
        )
    }
}

@TargetApi(33)
@Composable
private fun Api33TopBarBackdrop(
    progressiveBackdrop: Backdrop?,
    backgroundColor: Color,
    fallbackBrush: Brush,
    modifier: Modifier = Modifier,
    captureModifier: Modifier = Modifier,
    backdropAlpha: (() -> Float)? = null,
    content: @Composable () -> Unit,
) {
    val alphaModifier = if (backdropAlpha != null) {
        Modifier.graphicsLayer { alpha = backdropAlpha().coerceIn(0f, 1f) }
    } else {
        Modifier
    }
    val background = if (progressiveBackdrop != null) {
        val tint = remember(backgroundColor) { listOf(BlendColorEntry(backgroundColor.copy(alpha = 0.2f))) }
        val scrimBrush = remember(backgroundColor) {
            Brush.verticalGradient(
                0f to backgroundColor.copy(alpha = 0.50f),
                0.25f to backgroundColor.copy(alpha = 0.44f),
                0.5f to backgroundColor.copy(alpha = 0.32f),
                0.75f to backgroundColor.copy(alpha = 0.16f),
                0.9f to backgroundColor.copy(alpha = 0.05f),
                1f to Color.Transparent,
            )
        }
        captureModifier
            .then(alphaModifier)
            .progressiveTextureBlur(
                backdrop = progressiveBackdrop,
                shape = RectangleShape,
                gradient = ProgressiveBlur.Top.copy(curve = 0.25f),
                blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                colors = BlurDefaults.blurColors(blendColors = tint),
            )
            .drawWithContent {
                drawContent()
                drawRect(brush = scrimBrush)
            }
    } else {
        alphaModifier.background(fallbackBrush)
    }
    TopBarBackdropLayout(
        modifier = modifier,
        backgroundHeight = { height ->
            if (progressiveBackdrop != null) height + BarBackdropOverhang.roundToPx()
            else height + GlassTopAppBarDefaults.BandOverhang.roundToPx()
        },
        backgroundModifier = background,
        content = content,
    )
}

@TargetApi(33)
@Composable
private fun Api33BottomBarBackdrop(
    progressiveBackdrop: Backdrop?,
    backgroundColor: Color,
    fallbackBrush: Brush,
    modifier: Modifier = Modifier,
    captureModifier: Modifier = Modifier,
    backdropAlpha: (() -> Float)? = null,
    content: @Composable () -> Unit,
) {
    val alphaModifier = if (backdropAlpha != null) {
        Modifier.graphicsLayer { alpha = backdropAlpha().coerceIn(0f, 1f) }
    } else {
        Modifier
    }
    val background = if (progressiveBackdrop != null) {
        val tint = remember(backgroundColor) { listOf(BlendColorEntry(backgroundColor.copy(alpha = 0.2f))) }
        val scrimBrush = remember(backgroundColor) {
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.1f to backgroundColor.copy(alpha = 0.05f),
                0.25f to backgroundColor.copy(alpha = 0.16f),
                0.5f to backgroundColor.copy(alpha = 0.32f),
                0.75f to backgroundColor.copy(alpha = 0.44f),
                1f to backgroundColor.copy(alpha = 0.50f),
            )
        }
        captureModifier
            .then(alphaModifier)
            .progressiveTextureBlur(
                backdrop = progressiveBackdrop,
                shape = RectangleShape,
                gradient = ProgressiveBlur.Bottom.copy(curve = 0.25f),
                blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                colors = BlurDefaults.blurColors(blendColors = tint),
            )
            .drawWithContent {
                drawContent()
                drawRect(brush = scrimBrush)
            }
    } else {
        alphaModifier.background(fallbackBrush)
    }
    BottomBarBackdropLayout(
        modifier = modifier,
        backgroundHeight = { height ->
            if (progressiveBackdrop != null) height + BarBackdropOverhang.roundToPx()
            else height + GlassTopAppBarDefaults.BandOverhang.roundToPx()
        },
        backgroundModifier = background,
        content = content,
    )
}

