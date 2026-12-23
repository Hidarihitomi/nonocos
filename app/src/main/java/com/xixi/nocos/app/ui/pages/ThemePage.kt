package com.xixi.nocos.app.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.theme.AccentPalette
import com.xixi.nocos.app.theme.AccentPalettes
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.theme.onAccentColor
import com.xixi.nocos.app.theme.resolveAccentColor
import com.xixi.nocos.app.ui.components.SwitchRow

@Composable
fun ThemePage(
    mode: ThemeMode,
    onModeChange: (ThemeMode) -> Unit,
    accentId: String,
    onAccentChange: (String) -> Unit,
    glassTopBar: Boolean,
    onGlassTopBarChange: (Boolean) -> Unit,
    showTargets: Boolean,
    onShowTargetsChange: (Boolean) -> Unit,
    detailedDiagnostics: Boolean,
    onDetailedDiagnosticsChange: (Boolean) -> Unit,
    innerPadding: PaddingValues,
) {
    val colors = CouiPageDefaults.themeColors()
    val scheme = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
        contentPadding = innerPadding,
    ) {
        item { Spacer(Modifier.height(6.dp)) }
        item {
            Group(
                title = "深浅模式",
                footer = "跟随系统时读取系统的深色模式开关，切换后立即生效。",
                colors = colors,
            ) {
                SegmentedControl(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    labels = ThemeMode.entries.map { it.label },
                    selectedIndex = ThemeMode.entries.indexOf(mode),
                    onSelected = { index -> onModeChange(ThemeMode.entries[index]) },
                )
            }
        }
        item {
            Group(
                title = "主题色",
                footer = "默认使用 COUI 原生 Theme.COUI 蓝色。「系统取色」读取 Android 系统强调色资源，颜色会随系统主题或壁纸变化。",
                colors = colors,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FlowRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 4,
                    ) {
                        AccentPalettes.forEach { palette ->
                            AccentSwatch(
                                palette = palette,
                                selected = palette.id == accentId,
                                swatchColor = resolveAccentColor(context, palette, dark),
                                selectedColor = scheme.accent,
                                unselectedColor = scheme.onSurfaceVariant,
                                onClick = { onAccentChange(palette.id) },
                            )
                        }
                    }
                    Text(
                        text = "当前：${AccentPalettes.firstOrNull { it.id == accentId }?.label ?: "经典蓝"}",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                    )
                }
                Divider()
                SwitchRow(
                    title = "顶栏玻璃模糊",
                    summary = "内容滚入顶栏时显示 COUI 原生渐进模糊",
                    checked = glassTopBar,
                    onCheckedChange = onGlassTopBarChange,
                )
            }
        }
        item {
            Group(
                title = "界面",
                footer = "这些选项只影响本应用界面，与模块 Hook 功能无关。",
                colors = colors,
            ) {
                SwitchRow(
                    title = "显示作用域与运行目标",
                    summary = "在主页的运行状态卡片中展示作用域数量和目标进程数",
                    checked = showTargets,
                    onCheckedChange = onShowTargetsChange,
                )
                Divider()
                SwitchRow(
                    title = "详细诊断信息",
                    summary = "在关于页显示进程、构建类型等调试信息",
                    checked = detailedDiagnostics,
                    onCheckedChange = onDetailedDiagnosticsChange,
                )
            }
        }
        item {
            Footer(text = "主题由 COUI CouiTheme 与 CouiColorScheme 提供，不使用 Material 3 动态色。")
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AccentSwatch(
    palette: AccentPalette,
    selected: Boolean,
    swatchColor: Color,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) selectedColor else unselectedColor.copy(alpha = 0.35f),
                    shape = CircleShape,
                )
                .padding(5.dp)
                .clip(CircleShape)
                .background(swatchColor),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = onAccentColor(swatchColor),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = palette.label,
            kind = CouiTextKind.GroupFooter,
            color = if (selected) selectedColor else unselectedColor,
            maxLines = 1,
        )
    }
}
