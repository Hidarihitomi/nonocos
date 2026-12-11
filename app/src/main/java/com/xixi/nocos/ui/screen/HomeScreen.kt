// Appearance controls and backdrop integration adapted from Mangi-11/Eta (GPL-3.0).
// Source: https://github.com/Mangi-11/Eta — AppearanceSettingsScreen.kt, GlassBackdrop.kt.
package com.xixi.nocos.ui.screen

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.BuildConfig
import com.xixi.nocos.R
import com.xixi.nocos.common.ModuleId
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.isDarkTheme
import com.xixi.nocos.ui.theme.AppearancePaletteStyle
import com.xixi.nocos.ui.theme.AppearanceAccentColor
import com.xixi.nocos.ui.theme.LocalAppearance
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.ThemeMode

import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import com.xixi.nocos.ui.theme.SceneDropdownPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.SwitchPreference

private data class HomeModule(
    val id: ModuleId,
    val titleRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val enabled: Boolean?
)

@Composable
fun HomeScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    screenshotEnabled: Boolean?,
    launcherMenuEnabled: Boolean?,
    themeVipEnabled: Boolean?,
    gameStartAnimationEnabled: Boolean?,
    keyboardEnabled: Boolean?,
    permissionEnabled: Boolean?,
    multiAppEnabled: Boolean?,
    systemUiEnabled: Boolean?,
    onOpenModule: (ModuleId) -> Unit,
    onOpenAppearance: () -> Unit
) {
    val modules = listOf(
        HomeModule(ModuleId.STATUS_BAR, R.string.module_systemui_title, Icons.Rounded.Tune, Color(0xFF3B6BFF), systemUiEnabled),
        HomeModule(ModuleId.SCREENSHOT_FIX, R.string.module_screenshot_title, Icons.Rounded.CropFree, Color(0xFFFF9F43), screenshotEnabled),
        HomeModule(ModuleId.LAUNCHER_MENU, R.string.module_launcher_title, Icons.Rounded.GridView, Color(0xFF4E8CFF), launcherMenuEnabled),
        HomeModule(ModuleId.THEME_VIP, R.string.module_theme_title, Icons.Rounded.Palette, Color(0xFFD45BFF), themeVipEnabled),
        HomeModule(ModuleId.GAME_START_ANIMATION, R.string.module_game_start_animation_title, Icons.Rounded.SportsEsports, Color(0xFF7C5CFF), gameStartAnimationEnabled),
        HomeModule(ModuleId.KEYBOARD, R.string.module_keyboard_title, Icons.Rounded.Keyboard, Color(0xFF18BFA3), keyboardEnabled),
        HomeModule(ModuleId.PERMISSION_MANAGER, R.string.module_permission_title, Icons.Rounded.VerifiedUser, Color(0xFFFF6B6B), permissionEnabled),
        HomeModule(ModuleId.MULTI_APP, R.string.module_multi_app_title, Icons.Rounded.ContentCopy, Color(0xFF2FA4FF), multiAppEnabled)
    )
    val pagerState = rememberPagerState(pageCount = { 3 })
    val selectedTab = pagerState.currentPage
    val coroutineScope = rememberCoroutineScope()
    val tabs = listOf("首页", "功能", "设置")
    val tabIcons = listOf(Icons.Rounded.Home, Icons.Rounded.GridView, Icons.Rounded.Settings)

    // Record only page content. Bars sample this layer; their labels never enter the blur pass.
    val progressiveBackdrop = rememberHomeBackdrop(colors.background)
    val homeScroll = rememberScrollState()
    val modulesScroll = rememberScrollState()
    val settingsScroll = rememberScrollState()
    val currentScroll = when (selectedTab) {
        1 -> modulesScroll
        2 -> settingsScroll
        else -> homeScroll
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // Each real tab has its own scroll position; content clears the floating navigation.
        HorizontalPager(
            state = pagerState,
            key = { it },
            modifier = Modifier.fillMaxSize().then(
                progressiveBackdrop?.captureModifier ?: Modifier
            ),
        ) { tab ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(when (tab) {
                        1 -> modulesScroll
                        2 -> settingsScroll
                        else -> homeScroll
                    })
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(80.dp))
                when (tab) {
                    0 -> HomeOverview(colors, serviceStatus, modules)
                    1 -> modules.forEach { module ->
                        ModuleListCard(colors, module) { onOpenModule(module.id) }
                        Spacer(Modifier.height(12.dp))
                    }
                    2 -> HomeSettings(colors, onOpenAppearance)
                }
                Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(112.dp))
            }
        }
        TopBarBackdrop(
            progressiveBackdrop = progressiveBackdrop.takeIf { currentScroll.value > 0 },
            backgroundColor = colors.background,
            fallbackBrush = Brush.verticalGradient(listOf(colors.background, colors.background, Color.Transparent)),
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        ) {
            Box(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(64.dp).padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (selectedTab == 0) stringResource(R.string.app_name) else tabs[selectedTab],
                    color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BottomBarBackdrop(
            progressiveBackdrop = progressiveBackdrop,
            backgroundColor = colors.background,
            fallbackBrush = Brush.verticalGradient(listOf(Color.Transparent, colors.background, colors.background)),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 20.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Row(
                    modifier = Modifier
                        .width(244.dp)
                        .then(
                            if (Build.VERSION.SDK_INT >= 33 && progressiveBackdrop != null) {
                                progressiveBackdrop.Panel(Modifier, isDark = colors.surface.luminance() < 0.5f, fallbackColor = colors.surface)
                            } else {
                                Modifier.clip(RoundedCornerShape(50)).background(colors.surface)
                            }
                        )
                        .selectableGroup()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, label ->
                        val selected = selectedTab == index
                        val tint by animateColorAsState(
                            if (selected) colors.textPrimary.copy(alpha = 0.88f) else colors.textSecondary,
                            animationSpec = tween(250), label = "tabTint"
                        )
                        val iconScale by animateFloatAsState(
                            if (selected) 1.08f else 1f,
                            animationSpec = tween(250), label = "tabScale"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = {
                                        if (pagerState.currentPage != index || pagerState.currentPageOffsetFraction != 0f) {
                                            coroutineScope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                    }
                                )
                                .padding(vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(tabIcons[index], contentDescription = null, tint = tint, modifier = Modifier.size(24.dp).scale(iconScale))
                            Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeOverview(colors: AppColors, serviceStatus: ServiceStatus, modules: List<HomeModule>) {
    val connected = serviceStatus == ServiceStatus.CONNECTED
    val statusText = when (serviceStatus) {
        ServiceStatus.CONNECTED -> "已连接"
        ServiceStatus.WAITING -> "等待连接"
        ServiceStatus.ERROR -> "连接异常"
    }
    val statusColor = if (connected) colors.success else colors.warning
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (connected) colors.successSurface else colors.warningSurface)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = if (connected) Icons.Rounded.VerifiedUser else Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = stringResource(if (connected) R.string.activation_state_active else R.string.activation_state_inactive),
            color = colors.textPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (connected) "已启用 ${modules.count { it.enabled == true }} / ${modules.size} 个模块" else "请在 LSPosed 中确认模块启用与服务连接状态",
            color = colors.textSecondary,
            fontSize = 14.sp
        )
    }
    Spacer(Modifier.height(20.dp))
    HomeGroup(colors) {
        HomeInfoRow(colors, "应用版本", "v${BuildConfig.VERSION_NAME}")
        HomeInfoRow(colors, "LSPosed 服务", statusText, valueColor = statusColor)
    }
    HomeSectionTitle(colors, "设备信息")
    HomeGroup(colors) {
        HomeInfoRow(colors, "设备型号", "${Build.MANUFACTURER} ${Build.MODEL}")
        HomeInfoRow(colors, "Android 版本", "${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
        HomeInfoRow(colors, "系统版本", Build.DISPLAY)
        HomeInfoRow(colors, "安全更新", Build.VERSION.SECURITY_PATCH.ifBlank { "未知" })
    }
}

@Composable
private fun ModuleListCard(colors: AppColors, module: HomeModule, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .heightIn(min = 88.dp)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = module.icon,
            contentDescription = null,
            tint = module.tint,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(20.dp))
        Text(
            text = stringResource(module.titleRes),
            color = colors.textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun HomeSettings(colors: AppColors, onOpenAppearance: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    HomeSectionTitle(colors, "通用")
    HomeGroup(colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAppearance)
                .heightIn(min = 58.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("外观与主题", color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(22.dp))
            }
        }
    }

    HomeSectionTitle(colors, "关于应用")
    HomeGroup(colors) {
        HomeInfoRow(colors, "应用版本", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { uriHandler.openUri("https://github.com/Hidarihitomi/nonocos") }
                .heightIn(min = 58.dp)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("GitHub 仓库", color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text("Hidarihitomi/nonocos", color = colors.textSecondary, fontSize = 13.sp)
        }
    }
}

@Composable
fun AppearanceSettingsScreen(colors: AppColors, onBack: () -> Unit) {
    val appearance = LocalAppearance.current
    val settings = appearance.settings
    val isBlurSupported = Build.VERSION.SDK_INT >= 33 && isRuntimeShaderSupported()
    val paletteStyles = AppearancePaletteStyle.entries
    val paletteLabels = listOf(
        "色调点缀（TonalSpot）", "中性（Neutral）", "鲜艳（Vibrant）", "表现力（Expressive）",
        "彩虹（Rainbow）", "水果沙拉（FruitSalad）", "单色（Monochrome）", "保真（Fidelity）", "内容（Content）", "CMF",
    )
    val accentColors = AppearanceAccentColor.entries
    val accentLabels = listOf("系统取色", "蓝色", "紫色", "粉色", "红色", "橙色", "黄色", "绿色", "青色")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(8.dp))
        ModuleDetailHeader(colors, "外观与主题", "", onBack)

        Card(
            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
        ) {
            SceneDropdownPreference(
                title = "主题模式",
                items = listOf("跟随系统", "浅色", "深色"),
                selectedIndex = settings.themeMode.ordinal,
                onSelectedIndexChange = { index ->
                    ThemeMode.entries.getOrNull(index)?.let(appearance::setThemeMode)
                },
            )
            SwitchPreference(
                title = "Monet 取色",
                checked = settings.monetEnabled,
                onCheckedChange = appearance::setMonetEnabled,
            )
            AnimatedVisibility(visible = settings.monetEnabled) {
                Column {
                    SceneDropdownPreference(
                        title = "调色板风格",
                        items = paletteLabels,
                        selectedIndex = settings.paletteStyle.ordinal,
                        onSelectedIndexChange = { index -> paletteStyles.getOrNull(index)?.let(appearance::setPaletteStyle) },
                    )
                    SceneDropdownPreference(
                        title = "强调色",
                        items = accentLabels,
                        selectedIndex = settings.accentColor.ordinal,
                        onSelectedIndexChange = { index -> accentColors.getOrNull(index)?.let(appearance::setAccentColor) },
                    )
                    SwitchPreference(
                        title = "纯黑背景",
                        summary = "在深色模式下使用纯黑背景",
                        checked = settings.pureBlackEnabled,
                        onCheckedChange = appearance::setPureBlackEnabled,
                    )
                }
            }
        }

        SmallTitle(text = "界面与效果")
        Card(
            modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
        ) {
            SwitchPreference(
                title = "全屏侧滑返回",
                summary = "任意位置右滑返回上一页",
                checked = settings.swipeDismissEnabled,
                onCheckedChange = appearance::setSwipeDismissEnabled,
            )
            SwitchPreference(
                title = "预测性返回手势",
                summary = "启用预测性返回动画",
                checked = settings.predictiveBackEnabled,
                onCheckedChange = appearance::setPredictiveBackEnabled,
            )
            SwitchPreference(
                title = "渐进模糊",
                summary = if (isBlurSupported) "关闭可提升流畅度" else "当前系统不支持运行时着色器",
                checked = settings.progressiveBlurEnabled && isBlurSupported,
                enabled = isBlurSupported,
                onCheckedChange = appearance::setProgressiveBlurEnabled,
            )
        }
        Spacer(Modifier.windowInsetsPadding(WindowInsets.navigationBars).height(24.dp))
    }
}

@Composable
private fun HomeSectionTitle(colors: AppColors, title: String) {
    Text(title, color = colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 4.dp, top = 28.dp, bottom = 12.dp))
}

@Composable
private fun HomeGroup(colors: AppColors, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(colors.surface)
    ) { content() }
}

@Composable
private fun HomeInfoRow(colors: AppColors, label: String, value: String, valueColor: Color = colors.textSecondary) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(label, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(0.9f))
        Text(value, color = valueColor, fontSize = 14.sp, textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f))
    }
}

/** Centered detail title, with equal space on either side. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ModuleDetailHeader(
    colors: AppColors,
    title: String,
    packageName: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(48.dp).clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.module_back),
                tint = colors.textPrimary, modifier = Modifier.size(24.dp))
        }
        Text(title, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f))
        Spacer(Modifier.width(48.dp))
    }
}
