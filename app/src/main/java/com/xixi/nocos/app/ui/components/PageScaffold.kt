package com.xixi.nocos.app.ui.components

import android.os.Build
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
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
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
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
import kotlinx.coroutines.launch

private val PageWidth = 720.dp
private val CompactHeight = 480.dp

@Composable
fun TabScaffold(
    glass: Boolean,
    home: @Composable () -> Unit,
    features: @Composable (PaddingValues, Boolean) -> Unit,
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
    // 点击和手势都以同一个分页状态为准。快速改选时由 Pager 取消上一次滚动。
    val pager = rememberPagerState { items.size }
    val scope = rememberCoroutineScope()
    val select: (Int) -> Unit = { index ->
        if (pager.currentPage != index || pager.isScrollInProgress) {
            scope.launch { pager.animateScrollToPage(index, animationSpec = tween(300)) }
        }
    }
    val window = LocalWindowInfo.current.containerDpSize
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    // 这里只计算可用宽度，水平安全区由最外层 Scaffold 统一消费。
    val sideInsets = with(density) { (safe.getLeft(this, direction) + safe.getRight(this, direction)).toDp() }
    // COUI 胶囊固定预留两侧配件和间距，剩余空间需容纳三个 48dp 触控区。
    val compact = window.height < CompactHeight
    val fitsFloatingBar = window.width - sideInsets >= 352.dp && !compact
    val renderer = if (Build.VERSION.SDK_INT >= 34 && fitsFloatingBar && LocalView.current.isHardwareAccelerated) {
        remember { runCatching { CouiFloatingRenderer() }.getOrNull() }
    } else null
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            val selected = pager.targetPage
            if (Build.VERSION.SDK_INT >= 34 && renderer != null) {
                NavigationBar(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom)),
                    items = items, renderer = renderer, selectedIndex = selected, onSelection = select,
                )
            } else {
                SolidTabBar(items, selected, compact, select)
            }
        },
    ) { padding ->
        // 玻璃底栏覆盖正文，纯色底栏占用独立空间。各页顶栏随内容一起滑动。
        val bottom = PaddingValues(bottom = padding.calculateBottomPadding())
        val reserved = if (renderer == null) bottom else PaddingValues()
        val tabPadding = if (renderer == null) PaddingValues() else bottom
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize().padding(reserved).consumeWindowInsets(reserved).testTag("main-pager"),
        ) { index ->
            if (index == 1) {
                features(tabPadding, pager.currentPage == index)
            } else {
                TabPage(if (index == 0) "nonocos" else items[index].title, glass, tabPadding) {
                    if (index == 0) home() else settings()
                }
            }
        }
    }
}

@Composable
private fun TabPage(title: String, glass: Boolean, tabPadding: PaddingValues, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    val behavior = if (LocalWindowInfo.current.containerDpSize.height < CompactHeight) null
        else CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(scroll)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { PageHeader(title, glass, behavior) },
    ) { padding ->
        val insets = PaddingValues(top = padding.calculateTopPadding(), bottom = tabPadding.calculateBottomPadding())
        ScrollBody(insets, scroll, behavior, content)
    }
}

@Composable
private fun SolidTabBar(items: List<CouiNavigationItem>, selected: Int, compact: Boolean, onSelect: (Int) -> Unit) {
    val bottom = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)
    Box(
        Modifier.fillMaxWidth().background(CouiTheme.colorScheme.background)
            .windowInsetsPadding(bottom).padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        SegmentedControl(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth().height(48.dp),
            commitOnRelease = true,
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
    val behavior = if (onBack == null && LocalWindowInfo.current.containerDpSize.height >= CompactHeight) {
        CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(list)
    } else null
    val ime = rememberCouiImeInsets()
    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(ime),
        topBar = { PageHeader(title, glass, behavior, onBack) },
    ) { padding ->
        // 键盘覆盖浮动底栏时只保留尚未被遮住的部分。
        val bottom = (tabPadding.calculateBottomPadding() - ime.asPaddingValues().calculateBottomPadding()).coerceAtLeast(0.dp)
        val insets = PaddingValues(top = padding.calculateTopPadding(), bottom = bottom)
        BoxWithConstraints(Modifier.fillMaxSize().consumeWindowInsets(insets)) {
            val gutter = ((maxWidth - PageWidth) / 2).coerceAtLeast(0.dp)
            val margins = PaddingValues(start = gutter, end = gutter, top = insets.calculateTopPadding(), bottom = bottom)
            LazyColumn(
                modifier = Modifier.fillMaxSize()
                    .then(if (behavior == null) Modifier else Modifier.nestedScroll(behavior.nestedScrollConnection)),
                state = list,
                overscrollEffect = rememberCouiOverscrollEffect(),
                contentPadding = behavior?.state?.contentPadding(margins, LocalDensity.current) ?: margins,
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
    // 保持整个视口可滚动，平板上仅限制内容列的宽度。
    Column(
        Modifier.fillMaxSize().consumeWindowInsets(padding)
            .then(if (behavior == null) Modifier else Modifier.nestedScroll(behavior.nestedScrollConnection))
            .couiVerticalScroll(scroll).padding(bodyPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = PageWidth).fillMaxWidth()) {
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
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 只收窄顶栏的内容区，背景与渐进模糊仍覆盖整个宽度。
        val gutter = ((maxWidth - PageWidth) / 2).coerceAtLeast(0.dp)
        val insets = CouiTopAppBarDefaults.windowInsets.add(WindowInsets(left = gutter, right = gutter))
        PageHeaderContent(title, glass, behavior, onBack, insets)
    }
}

@Composable
private fun PageHeaderContent(
    title: String,
    glass: Boolean,
    behavior: CouiTopAppBarScrollBehavior?,
    onBack: (() -> Unit)?,
    insets: WindowInsets,
) {
    // useCouiBlur 只切换模糊后端。关闭模糊时跳过整个采样表面。
    if (!glass || !LocalView.current.isHardwareAccelerated) {
        val fraction = behavior?.state?.collapsedFraction ?: 1f
        val height = lerp(CouiTopAppBarDefaults.expandedHeight, CouiTopAppBarDefaults.height, fraction)
        Row(
            Modifier.fillMaxWidth().background(CouiTheme.colorScheme.background)
                .windowInsetsPadding(insets).height(height).padding(horizontal = 16.dp),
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
            windowInsets = insets,
            title = {
                // 大标题的收起缩放由顶栏提供的动态样式控制。
                BasicText(title, style = LocalCouiTextStyle.current, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            scrollBehavior = behavior,
            useCouiBlur = true,
        )
    } else {
        TopAppBar(
            windowInsets = insets,
            title = { BasicText(title, style = LocalCouiTextStyle.current, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
    Button(Modifier.size(48.dp), onClick = onBack, contentPadding = PaddingValues(0.dp)) { arrow() }
}
