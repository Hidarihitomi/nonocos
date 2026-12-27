package com.xixi.nocos.app.ui.pages

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.segmentbutton.CouiSegmentedControlDefaults
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.R
import com.xixi.nocos.app.theme.AccentPalette
import com.xixi.nocos.app.theme.AccentPalettes
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.theme.onAccentColor
import com.xixi.nocos.app.theme.resolveAccentColor
import com.xixi.nocos.app.ui.components.SwitchRow

private val swatchSize = 50.dp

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
) {
    val scheme = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    val context = LocalContext.current

    Group(title = "深浅模式") {
        ThemeModeSelector(mode, onModeChange)
    }
    Group(title = "主题色", footer = "选择「系统取色」后，主题色会随系统配色变化。") {
        val measurer = rememberTextMeasurer()
        val style = rememberCouiTextStyle(CouiTextKind.GroupFooter)
        val labelWidth = with(LocalDensity.current) {
            AccentPalettes.maxOf { measurer.measure(it.label, style, maxLines = 1).size.width }.toDp()
        }
        val cellWidth = maxOf(swatchSize, labelWidth + 8.dp)
        val gap = 4.dp
        BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
            val columns = when {
                maxWidth >= cellWidth * 4 + gap * 3 -> 4
                maxWidth >= cellWidth * 2 + gap -> 2
                else -> 1
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = columns,
            ) {
                AccentPalettes.forEach { palette ->
                    AccentSwatch(
                        modifier = Modifier.weight(1f),
                        palette = palette,
                        selected = palette.id == accentId,
                        swatchColor = resolveAccentColor(context, palette, dark),
                        unselectedColor = scheme.onSurfaceVariant,
                        onClick = { onAccentChange(palette.id) },
                    )
                }
            }
        }
    }
    Group(title = "界面", footer = "这些选项只影响 nonocos 界面。") {
        SwitchRow(
            title = "顶栏玻璃模糊",
            summary = "滚动时渐进模糊顶栏下方的内容",
            checked = glassTopBar,
            onCheckedChange = onGlassTopBarChange,
        )
        Divider()
        SwitchRow(
            title = "显示作用域与运行目标",
            summary = "在主页显示作用域应用数和运行中的目标进程数",
            checked = showTargets,
            onCheckedChange = onShowTargetsChange,
        )
        Divider()
        SwitchRow(
            title = "详细诊断信息",
            summary = "在关于页显示进程、构建类型和运行状态",
            checked = detailedDiagnostics,
            onCheckedChange = onDetailedDiagnosticsChange,
        )
    }
}

@Composable
private fun ThemeModeSelector(mode: ThemeMode, onModeChange: (ThemeMode) -> Unit) {
    val labels = ThemeMode.entries.map { it.label }
    val measurer = rememberTextMeasurer()
    val style = CouiSegmentedControlDefaults.textStyle()
    val density = LocalDensity.current
    // COUI 普通分段控件使用 4 dp 外边距，每段至少 52 dp，文字左右各留 12 dp。
    val requiredWidth = with(density) {
        labels.fold(8.dp) { width, label ->
            width + maxOf(52.dp, measurer.measure(label, style, maxLines = 1).size.width.toDp() + 24.dp)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= requiredWidth + 32.dp && density.fontScale <= 1.35f) {
            SegmentedControl(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp),
                labels = labels,
                selectedIndex = mode.ordinal,
                onSelected = { onModeChange(ThemeMode.entries[it]) },
                commitOnRelease = true,
            )
        } else {
            Column(Modifier.fillMaxWidth().selectableGroup()) {
                ThemeMode.entries.forEachIndexed { index, option ->
                    if (index > 0) Divider()
                    val interaction = remember { MutableInteractionSource() }
                    val selected = mode == option
                    Item(
                        modifier = Modifier
                            .couiButtonFeedback(interactionSource = interaction, list = true)
                            .selectable(selected, interaction, indication = null, role = Role.RadioButton) {
                                if (!selected) onModeChange(option)
                            },
                        title = { Text(text = option.label, kind = CouiTextKind.ItemTitle) },
                        trailing = { RadioButton(Modifier.padding(start = 12.dp), selected = selected) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentSwatch(
    modifier: Modifier,
    palette: AccentPalette,
    selected: Boolean,
    swatchColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val borderWidth by animateDpAsState(if (selected) 2.dp else 1.dp, tween(180), label = "swatchBorderWidth")
    val borderColor by animateColorAsState(
        if (selected) swatchColor else unselectedColor.copy(alpha = 0.35f),
        tween(180), label = "swatchBorderColor",
    )
    val labelColor by animateColorAsState(
        if (selected) CouiTheme.colorScheme.onSurface else unselectedColor,
        tween(180), label = "swatchLabel",
    )
    Column(
        modifier = modifier
            .clip(CouiShape(14.dp))
            .couiButtonFeedback(interactionSource = source)
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(swatchSize)
                .clip(CircleShape)
                .border(borderWidth, borderColor, CircleShape)
                .padding(5.dp)
                .clip(CircleShape)
                .background(swatchColor),
            contentAlignment = Alignment.Center,
        ) {
            SwatchCheck(selected, swatchColor)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = palette.label,
            kind = CouiTextKind.GroupFooter,
            color = labelColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SwatchCheck(selected: Boolean, swatchColor: Color) {
    AnimatedVisibility(
        visible = selected,
        enter = fadeIn(tween(120)) + scaleIn(tween(180), initialScale = 0.65f),
        exit = fadeOut(tween(110)) + scaleOut(tween(120), targetScale = 0.75f),
        label = "swatchCheck",
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = ImageVector.vectorResource(R.drawable.ic_swatch_check),
            contentDescription = null,
            tint = onAccentColor(swatchColor),
        )
    }
}
