package com.xixi.nocos.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.itos.coui.layout.Scaffold
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.TopAppBar
import com.xixi.nocos.app.activation.ActivationRepository
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.data.SettingsStore
import com.xixi.nocos.app.theme.AccentPalettes
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.theme.resolveAccentColor
import com.xixi.nocos.app.theme.withAccent
import com.xixi.nocos.app.ui.pages.FeaturesPage
import com.xixi.nocos.app.ui.pages.HomePage
import com.xixi.nocos.app.ui.pages.SettingsPage
import kotlinx.coroutines.delay

private data class Tab(
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val tabs = listOf(
    Tab("主页", Icons.Outlined.Home, Icons.Rounded.Home),
    Tab("功能", Icons.Outlined.GridView, Icons.Rounded.GridView),
    Tab("设置", Icons.Outlined.Settings, Icons.Rounded.Settings),
)

@Composable
fun ModuleUiRoot() {
    val context = LocalContext.current
    val view = LocalView.current
    val repository = ActivationRepository.instance
    val activation by repository.state.collectAsState()
    val settings = remember { SettingsStore(context) }
    val glassTopBar by settings.glassTopBar.collectAsState()
    val showTargets by settings.showTargets.collectAsState()
    val sampleFeature by settings.sampleFeature.collectAsState()
    val detailedDiagnostics by settings.detailedDiagnostics.collectAsState()
    val themeMode by settings.themeMode.collectAsState()
    val accentId by settings.accentId.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // 深浅模式：跟随系统 / 强制浅色 / 强制深色。
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // 主题色：默认直接使用 COUI 预设；其他强调色在预设之上替换强调色角色。
    val preset = if (dark) CouiPresets.Dark else CouiPresets.Light
    val palette = AccentPalettes.firstOrNull { it.id == accentId } ?: AccentPalettes.first()
    val colorScheme = if (palette.id == "coui") {
        preset
    } else {
        preset.withAccent(resolveAccentColor(context, palette, dark))
    }

    // 手动切换深浅模式时同步状态栏/导航栏图标颜色（enableEdgeToEdge 默认只看系统深浅）。
    SideEffect {
        val window = context.findActivity()?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    // 首次启动给框架服务一点绑定时间；若仍未收到 Binder，则显示未激活而不是一直“检测中”。
    LaunchedEffect(Unit) {
        delay(1400)
        repository.finishInitialCheckIfNeeded()
    }

    // 从 LSPosed 管理器返回本应用时重新读取一次服务状态。
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                repository.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navItems = remember {
        tabs.map { tab ->
            CouiNavigationItem(
                title = tab.title,
                icon = tab.icon,
                selectedIcon = tab.selectedIcon,
            )
        }
    }

    CouiTheme(darkTheme = dark, colorScheme = colorScheme) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CouiTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab,
                    onSelection = { selectedTab = it },
                )
            },
        ) { innerPadding ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(300)) { it / 4 * dir } + fadeIn(tween(300))) togetherWith
                        (slideOutHorizontally(tween(300)) { -it / 4 * dir } + fadeOut(tween(200)))
                },
                label = "tab",
            ) { tab ->
            when (tab) {
                0 -> HomePage(
                    state = activation,
                    showTargets = showTargets,
                    onRefresh = repository::refresh,
                    onOpenLsposed = { openLsposedManager(context) },
                    innerPadding = innerPadding,
                )

                1 -> FeaturesPage(innerPadding = innerPadding)

                else -> SettingsPage(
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
                    activeScopeCount = (activation as? ActivationState.Active)?.scope?.size ?: 0,
                    innerPadding = innerPadding,
                )
            }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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
