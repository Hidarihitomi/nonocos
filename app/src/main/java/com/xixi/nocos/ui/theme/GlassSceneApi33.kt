// Adapted from Mangi-11/Eta (GPL-3.0): AgentAppTheme.kt, AppearanceThemeLocals.kt,
// GlassBackdrop.kt and the scene/page backdrop contract in ScaffoldPage.kt.
// Source: https://github.com/Mangi-11/Eta
package com.xixi.nocos.ui.theme

import android.annotation.TargetApi
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost

private val LocalGlassSceneBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@TargetApi(33)
@Composable
internal fun Api33GlassSceneHost(surfaceColor: Color, content: @Composable () -> Unit) {
    // rc06 records content itself; unlike Eta's rc05 callback this is a DrawScope underlay.
    val delegate = if (isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = surfaceColor)
    } else null
    val sceneBackdrop = remember(delegate) {
        delegate?.let { DemandSceneBackdrop(it, fallbackColor = surfaceColor) }
    }
    var hasActivePopup by remember { mutableStateOf(false) }
    val captureActive = hasActivePopup || sceneBackdrop?.isActive == true
    if (sceneBackdrop != null) {
        SideEffect {
            sceneBackdrop.fallbackColor = surfaceColor
            sceneBackdrop.setDelegateAttached(captureActive)
        }
        LaunchedEffect(sceneBackdrop.isActive, hasActivePopup) {
            if (!sceneBackdrop.isActive || hasActivePopup) return@LaunchedEffect
            while (sceneBackdrop.isActive && !hasActivePopup) {
                delay(250L)
                sceneBackdrop.refreshIdleState()
            }
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        popupHost = {
            // Host stays mounted through the exit animation; capture stops only after it is empty.
            Box(Modifier.onSizeChanged { hasActivePopup = it.width > 0 && it.height > 0 }) {
                MiuixPopupHost()
            }
        },
    ) {
        CompositionLocalProvider(LocalGlassSceneBackdrop provides sceneBackdrop) {
            // Capture only Scaffold content. The sibling popup host is never part of this layer.
            // Full-window origin and LayerBackdrop coordinates align anchors after scrolling/insets.
            Box(
                Modifier.fillMaxSize().then(
                    if (captureActive && delegate != null) Modifier.layerBackdrop(delegate) else Modifier,
                ),
            ) { content() }
        }
    }
}

@Composable
private fun currentGlassOverlayBackdrop(): Backdrop? = LocalGlassSceneBackdrop.current

@TargetApi(33)
@Composable
internal fun Api33SceneDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
) {
    // Same params/default sizing, visuals, selected checkmark and root anchor as Eta.
    // Do not key this by appearance: its mounted/expanded state survives live Monet/theme changes.
    GlassDropdownPreference(
        title = title,
        items = items,
        selectedIndex = selectedIndex,
        backdrop = currentGlassOverlayBackdrop(),
        onSelectedIndexChange = onSelectedIndexChange,
    )
}

@TargetApi(33)
@Stable
internal class DemandSceneBackdrop(
    private val delegate: LayerBackdrop,
    @Volatile
    var fallbackColor: Color = Color.Transparent,
) : Backdrop {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var lastSampledNanos: Long = 0L

    @Volatile
    private var delegateAttached: Boolean = false

    var isActive by mutableStateOf(false)
        private set

    override val isCoordinatesDependent: Boolean
        get() = delegate.isCoordinatesDependent

    override val offsetResidualX: Float
        get() = delegate.offsetResidualX

    override val offsetResidualY: Float
        get() = delegate.offsetResidualY

    override val backdropCoordinates: LayoutCoordinates?
        get() = delegate.backdropCoordinates

    fun setDelegateAttached(attached: Boolean) {
        delegateAttached = attached
    }

    fun refreshIdleState(nowNanos: Long = System.nanoTime()) {
        if (isActive && nowNanos - lastSampledNanos > IDLE_TIMEOUT_NANOS) {
            isActive = false
        }
    }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Float,
    ) {
        lastSampledNanos = System.nanoTime()
        if (!isActive) {
            mainHandler.post {
                if (!isActive) isActive = true
            }
        }
        if (!delegateAttached) {
            if (fallbackColor.alpha > 0f) {
                drawRect(fallbackColor)
            }
            return
        }
        with(delegate) {
            drawBackdrop(density, coordinates, layerBlock, downscaleFactor)
        }
    }

    private companion object {
        const val IDLE_TIMEOUT_NANOS = 350_000_000L
    }
}

