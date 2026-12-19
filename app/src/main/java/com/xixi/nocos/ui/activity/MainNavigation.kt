package com.xixi.nocos.ui.activity

import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.xixi.nocos.common.ModuleId
import com.xixi.nocos.ui.theme.LocalAppearance
import org.lsposed.hiddenapibypass.HiddenApiBypass
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

internal enum class ModuleSubpage { STATUS_BAR_ORDER, GAME_SPOOF }

// In-memory NavKey: MainActivity persists the small stack in its instance-state Bundle.
// No serialization plugin or reflection-based route serializer is needed.
internal data class MainRoute(
    val module: ModuleId? = null,
    val appearance: Boolean = false,
    val subpage: ModuleSubpage? = null,
) : NavKey

@Composable
internal fun MainNavigation(
    backStack: NavBackStack,
    onBack: () -> Unit,
    content: @Composable (MainRoute) -> Unit,
) {
    val swipeEnabled = LocalAppearance.current.settings.swipeDismissEnabled
    val swipeDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        NavSwipeDirection.RightToLeft
    } else {
        NavSwipeDirection.LeftToRight
    }
    // rc06 owns direction/slop arbitration, predictive event sessions, commit velocity,
    // cancellation and settling. Keep both screens live for a real parent-page preview.
    NavDisplay(
        backStack = backStack,
        onBack = onBack,
        effects = NavDisplayEffects(cornerClipRadius = rememberNavSystemCornerRadius()),
    ) {
        entry<MainRoute>(
            swipeDismiss = if (swipeEnabled) swipeDirection else NavSwipeDirection.None,
        ) { route ->
            // Each moving route must own an opaque full-window surface. The root
            // theme background is stationary and cannot occlude the parent route.
            Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background)) {
                content(route)
            }
        }
    }
    // NavDisplay only installs gestures when stack.size > 1. Home's horizontal pager
    // therefore never competes with a root-level full-screen back detector.
}

// Adapted from Eta's PredictiveBackController (GPL-3.0).
// The platform captures this flag when attaching the window; changes require recreation.
internal object PredictiveBackController {
    fun apply(applicationInfo: ApplicationInfo, enabled: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return runCatching {
            HiddenApiBypass.addHiddenApiExemptions(
                "Landroid/content/pm/ApplicationInfo;->setEnableOnBackInvokedCallback",
            )
            ApplicationInfo::class.java.getDeclaredMethod(
                "setEnableOnBackInvokedCallback", Boolean::class.javaPrimitiveType,
            ).apply {
                isAccessible = true
                invoke(applicationInfo, enabled)
            }
        }.fold(
            onSuccess = { true },
            onFailure = {
                Log.w("noCosNavigation", "Could not apply platform predictive back setting", it)
                false
            },
        )
    }
}
