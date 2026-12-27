package com.xixi.nocos.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import com.itos.coui.navigation3.CouiBackPreset
import com.itos.coui.navigation3.PredictiveBackNavDisplay
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.activation.ActivationRepository
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.data.SettingsStore
import com.xixi.nocos.app.theme.AccentPalettes
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.theme.resolveAccentColor
import com.xixi.nocos.app.theme.withAccent
import com.xixi.nocos.app.ui.components.DetailScaffold
import com.xixi.nocos.app.ui.components.TabScaffold
import com.xixi.nocos.app.ui.pages.AboutPage
import com.xixi.nocos.app.ui.pages.FeaturesPage
import com.xixi.nocos.app.ui.pages.HomePage
import com.xixi.nocos.app.ui.pages.SettingsPage
import com.xixi.nocos.app.ui.pages.ThemePage
import kotlinx.coroutines.delay

internal enum class Page(val title: String) {
    Tabs("nonocos"),
    Appearance("外观与主题"),
    About("关于 nonocos"),
    ;

    val path: List<Page> get() = if (this == Tabs) listOf(Tabs) else listOf(Tabs, this)
}

@Composable
fun ModuleUiRoot() {
    val context = LocalContext.current
    val repository = ActivationRepository.instance
    val activation by repository.state.collectAsStateWithLifecycle()
    val settings = remember { SettingsStore(context) }
    val glassTopBar by settings.glassTopBar.collectAsStateWithLifecycle()
    val showTargets by settings.showTargets.collectAsStateWithLifecycle()
    val detailedDiagnostics by settings.detailedDiagnostics.collectAsStateWithLifecycle()
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val accentId by settings.accentId.collectAsStateWithLifecycle()
    var current by rememberSaveable { mutableStateOf(Page.Tabs) }
    // 切到设置并打开详情后，Pager 可能被移出组合树。保留功能页的路径和滚动位置。
    val featureState = rememberSaveableStateHolder()

    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val preset = if (dark) CouiPresets.Dark else CouiPresets.Light
    val palette by rememberUpdatedState(AccentPalettes.firstOrNull { it.id == accentId } ?: AccentPalettes.first())
    val customColor = palette.id != "coui"
    val accent by animateColorAsState(
        targetValue = resolveAccentColor(context, palette, dark),
        animationSpec = tween(180),
        label = "themeAccent",
    )
    // 切回经典蓝后恢复 COUI 原生色板，保留深色模式下专用的前景色。
    val colors = if (customColor || accent != preset.accent) preset.withAccent(accent) else preset
    val window = LocalActivity.current?.window
    val view = LocalView.current
    SideEffect {
        if (window != null) WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    LaunchedEffect(Unit) {
        delay(1400)
        repository.finishInitialCheckIfNeeded()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && repository.state.value !is ActivationState.Checking) {
                repository.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CouiTheme(darkTheme = dark, colorScheme = colors, materialTint = if (customColor) colors.accent else Color.Transparent) {
        val entries = rememberDecoratedNavEntries(
            backStack = current.path,
            entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator<Page>()),
        ) { page ->
            NavEntry(page, contentKey = page.name) {
                val open: (Page) -> Unit = { if (current == page) current = it }
                if (page == Page.Tabs) {
                    TabScaffold(
                        glass = glassTopBar,
                        home = { HomePage(activation, showTargets, repository::refresh) { openLsposedManager(context) } },
                        features = { padding, active ->
                            featureState.SaveableStateProvider("features") {
                                FeaturesPage(padding, glassTopBar, active && current == Page.Tabs)
                            }
                        },
                        settings = { SettingsPage(open) },
                    )
                } else {
                    DetailScaffold(page.title, glassTopBar, onBack = { open(Page.Tabs) }) {
                        when (page) {
                            Page.Appearance -> ThemePage(
                                mode = themeMode,
                                onModeChange = settings::setThemeMode,
                                accentId = palette.id,
                                onAccentChange = settings::setAccentId,
                                glassTopBar = glassTopBar,
                                onGlassTopBarChange = settings::setGlassTopBar,
                                showTargets = showTargets,
                                onShowTargetsChange = settings::setShowTargets,
                                detailedDiagnostics = detailedDiagnostics,
                                onDetailedDiagnosticsChange = settings::setDetailedDiagnostics,
                            )
                            Page.About -> AboutPage(detailedDiagnostics, activation as? ActivationState.Active)
                            Page.Tabs -> Unit
                        }
                    }
                }
            }
        }
        PredictiveBackNavDisplay(
            entries = entries,
            preset = CouiBackPreset.AOSP,
            onBack = { current = Page.Tabs },
        )
    }
}

private fun openLsposedManager(context: Context) {
    val candidates = listOf(
        "org.lsposed.manager",
        "de.robv.android.xposed.installer",
    )
    val launched = candidates.any { pkg ->
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return@any false
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }
    if (!launched) {
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/LSPosed/LSPosed"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
            // 设备上没有可处理网页 Intent 的浏览器时保持当前页面。
        }
    }
}
