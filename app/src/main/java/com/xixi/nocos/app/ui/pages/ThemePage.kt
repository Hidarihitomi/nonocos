package com.xixi.nocos.app.ui.pages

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.R
import com.xixi.nocos.app.theme.AccentPalette
import com.xixi.nocos.app.theme.AccentPalettes
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.theme.onAccentColor
import com.xixi.nocos.app.theme.resolveAccentColor
import com.xixi.nocos.app.ui.components.PreferenceSwitchRow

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
        SegmentedControl(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            labels = ThemeMode.entries.map { it.label },
            selectedIndex = mode.ordinal,
            onSelected = { onModeChange(ThemeMode.entries[it]) },
        )
    }
    Group(title = "主题色", footer = "选择「系统取色」后，主题色会随系统配色变化。") {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
            val columns = if (maxWidth < 260.dp || LocalDensity.current.fontScale > 1.25f) 2 else 4
            FlowRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = columns,
            ) {
                AccentPalettes.forEach { palette ->
                    AccentSwatch(
                        modifier = Modifier.weight(1f),
                        palette = palette,
                        selected = palette.id == accentId,
                        swatchColor = resolveAccentColor(context, palette, dark),
                        selectedColor = scheme.accent,
                        unselectedColor = scheme.onSurfaceVariant,
                        onClick = { onAccentChange(palette.id) },
                    )
                }
            }
        }
    }
    Group(title = "界面", footer = "这些选项只影响 nonocos 界面。") {
        PreferenceSwitchRow(
            title = "顶栏玻璃模糊",
            summary = "滚动时渐进模糊顶栏下方的内容",
            checked = glassTopBar,
            onCheckedChange = onGlassTopBarChange,
        )
        Divider()
        PreferenceSwitchRow(
            title = "显示作用域与运行目标",
            summary = "在主页显示作用域应用数和运行中的目标进程数",
            checked = showTargets,
            onCheckedChange = onShowTargetsChange,
        )
        Divider()
        PreferenceSwitchRow(
            title = "详细诊断信息",
            summary = "在关于页显示进程、构建类型和运行状态",
            checked = detailedDiagnostics,
            onCheckedChange = onDetailedDiagnosticsChange,
        )
    }
}

@Composable
private fun AccentSwatch(
    modifier: Modifier,
    palette: AccentPalette,
    selected: Boolean,
    swatchColor: Color,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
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
                    imageVector = ImageVector.vectorResource(R.drawable.ic_swatch_check),
                    contentDescription = null,
                    tint = onAccentColor(swatchColor),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = palette.label,
            kind = CouiTextKind.GroupFooter,
            color = if (selected) CouiTheme.colorScheme.onSurface else unselectedColor,
            textAlign = TextAlign.Center,
        )
    }
}
