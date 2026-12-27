package com.xixi.nocos.app.ui.components

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.itos.coui.button.Button
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiTopAppBarScrollBehavior
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.TopAppBar
import com.itos.coui.topappbar.TopAppBarButton
import com.xixi.nocos.app.R

@Composable
fun TabScaffold(
    selected: Int,
    onSelect: (Int) -> Unit,
    glass: Boolean,
    home: @Composable () -> Unit,
    features: @Composable (PaddingValues) -> Unit,
    settings: @Composable () -> Unit,
) {
    val items = listOf(
        CouiNavigationItem(
            "主页",
            ImageVector.vectorResource(R.drawable.ic_tab_home),
            ImageVector.vectorResource(R.drawable.ic_tab_home_selected),
        ),
        CouiNavigationItem("功能", CouiIcons.Filled.Grid),
        CouiNavigationItem("设置", CouiIcons.Outlined.Setting, CouiIcons.Filled.Setting),
    )
    // 主页和设置各自保留滚动位置，功能页由独立列表管理。
    val homeScroll = rememberScrollState()
    val settingsScroll = rememberScrollState()
    val homeBar = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(homeScroll)
    val settingsBar = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(settingsScroll)
    val renderer = if (Build.VERSION.SDK_INT >= 34 && LocalView.current.isHardwareAccelerated) {
        remember { runCatching { CouiFloatingRenderer() }.getOrNull() }
    } else null
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (selected != 1) {
                val title = if (selected == 0) "nonocos" else items[selected].title
                PageHeader(title, glass, behavior = if (selected == 0) homeBar else settingsBar)
            }
        },
        bottomBar = {
            if (Build.VERSION.SDK_INT >= 34 && renderer != null) {
                NavigationBar(items = items, renderer = renderer, selectedIndex = selected, onSelection = onSelect)
            } else {
                SolidTabBar(items, selected, onSelect)
            }
        },
    ) { padding ->
        // 玻璃底栏从正文取样。纯色底栏独占底部空间，滚动与焦点定位都以可见区域为准。
        val reserved = if (renderer != null) PaddingValues() else PaddingValues(bottom = padding.calculateBottomPadding())
        val bodyPadding = if (renderer != null) padding else PaddingValues(top = padding.calculateTopPadding())
        Crossfade(selected, Modifier.padding(reserved).consumeWindowInsets(reserved), label = "tab") { index ->
            // 功能页自行处理标题、返回和 LazyColumn 滚动，避免嵌套垂直滚动。
            if (index == 1) {
                features(bodyPadding)
            } else if (index == 0) {
                ScrollBody(bodyPadding, homeScroll, homeBar, home)
            } else {
                ScrollBody(bodyPadding, settingsScroll, settingsBar, settings)
            }
        }
    }
}

@Composable
private fun SolidTabBar(items: List<CouiNavigationItem>, selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier.fillMaxWidth().background(CouiTheme.colorScheme.background).navigationBarsPadding().padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        SegmentedControl(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            labels = items.map { it.title },
            selectedIndex = selected,
            onSelected = onSelect,
        )
    }
}

@Composable
internal fun FeatureScaffold(
    title: String,
    glass: Boolean,
    tabPadding: PaddingValues,
    onBack: (() -> Unit)?,
    content: LazyListScope.() -> Unit,
) {
    val list = rememberLazyListState()
    val behavior = if (onBack == null) CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(list) else null
    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(rememberCouiImeInsets()),
        topBar = { PageHeader(title, glass, behavior, onBack) },
    ) { padding ->
        // 顶栏由当前页绘制，底栏占用的空间由外层标签页提供。
        val insets = PaddingValues(top = padding.calculateTopPadding(), bottom = tabPadding.calculateBottomPadding())
        val body = behavior?.state?.contentPadding(insets, LocalDensity.current) ?: insets
        Box(Modifier.fillMaxSize().consumeWindowInsets(insets), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()
                    .then(if (behavior == null) Modifier else Modifier.nestedScroll(behavior.nestedScrollConnection)),
                state = list,
                contentPadding = body,
                content = content,
            )
        }
    }
}

@Composable
fun DetailScaffold(title: String, glass: Boolean, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(rememberCouiImeInsets()),
        topBar = { PageHeader(title, glass, onBack = onBack) },
    ) { padding ->
        ScrollBody(padding, rememberScrollState(), content = content)
    }
}

@Composable
private fun ScrollBody(
    padding: PaddingValues,
    scroll: ScrollState,
    behavior: CouiTopAppBarScrollBehavior? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val bodyPadding = remember(behavior, padding, density) {
        behavior?.state?.contentPadding(padding, density) ?: padding
    }
    Box(
        Modifier.fillMaxSize().consumeWindowInsets(padding)
            .then(if (behavior == null) Modifier else Modifier.nestedScroll(behavior.nestedScrollConnection)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 720.dp).fillMaxSize()
                .couiVerticalScroll(scroll).padding(bodyPadding),
        ) {
            content()
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PageHeader(
    title: String,
    glass: Boolean,
    behavior: CouiTopAppBarScrollBehavior? = null,
    onBack: (() -> Unit)? = null,
) {
    // useCouiBlur 只切换模糊后端。关闭模糊时跳过整个采样表面。
    if (!glass || !LocalView.current.isHardwareAccelerated) {
        val fraction = behavior?.state?.collapsedFraction ?: 1f
        val height = lerp(CouiTopAppBarDefaults.expandedHeight, CouiTopAppBarDefaults.height, fraction)
        Row(
            Modifier.fillMaxWidth().background(CouiTheme.colorScheme.background)
                .windowInsetsPadding(CouiTopAppBarDefaults.windowInsets).height(height).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                BackButton(onBack, glass = false)
                Spacer(Modifier.size(8.dp))
            }
            val style = if (behavior == null) CouiTopAppBarDefaults.titleTextStyle() else {
                val defaults = CouiCollapsingAppBarDefaults
                val size = lerp(defaults.expandedTitleSize, defaults.collapsedTitleSize, fraction)
                rememberCouiTextStyle(CouiTextKind.HomeTitle).copy(fontSize = with(LocalDensity.current) { size.toSp() })
            }
            BasicText(
                title, Modifier.semantics { heading() }, style.copy(color = CouiTheme.colorScheme.onSurface),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    } else if (behavior != null) {
        LargeTopAppBar(
            title = {
                // 大标题的收起缩放由顶栏提供的动态样式控制。
                BasicText(title, style = LocalCouiTextStyle.current, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            scrollBehavior = behavior,
            useCouiBlur = true,
        )
    } else {
        TopAppBar(
            title = { Text(text = title, kind = CouiTextKind.TopBar, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { if (onBack != null) BackButton(onBack, glass = true) },
            useCouiBlur = true,
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, glass: Boolean) {
    val arrow: @Composable () -> Unit = {
        Icon(Modifier.size(24.dp), imageVector = CouiIcons.Filled.Back, contentDescription = "返回")
    }
    if (glass && Build.VERSION.SDK_INT >= 34) {
        val renderer = remember { runCatching { CouiFloatingRenderer.standalone() }.getOrNull() }
        if (renderer != null) {
            TopAppBarButton(onClick = onBack, renderer = renderer) { arrow() }
            return
        }
    }
    Button(Modifier.size(44.dp), onClick = onBack, contentPadding = PaddingValues(0.dp)) { arrow() }
}
