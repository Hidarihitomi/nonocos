package com.xixi.nocos.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item
import com.itos.coui.shape.CouiShape
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.theme.onAccentColor

private val entryIconSize = 36.dp

@Composable
internal fun ExpandableSection(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(220), expandFrom = Alignment.Top) + fadeIn(tween(160)),
        exit = shrinkVertically(tween(220), shrinkTowards = Alignment.Top) + fadeOut(tween(110)),
        label = "expandableSection",
    ) { content() }
}

@Composable
internal fun ExpandableEntry(visible: Boolean, title: String, summary: String, onClick: () -> Unit) {
    ExpandableSection(visible) {
        Column {
            Divider()
            EntryRow(title, summary, enabled = visible, onClick = onClick)
        }
    }
}

@Composable
fun EntryDivider() {
    Divider(startIndent = CouiPageDefaults.rowPadding + entryIconSize + CouiPageDefaults.iconSpacing)
}

@Composable
fun EntryRow(
    title: String,
    summary: String,
    icon: ImageVector? = null,
    tint: Color = CouiTheme.colorScheme.accent,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    showArrow: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Item(
        modifier = modifier,
        iconSize = entryIconSize,
        icon = if (icon == null) null else ({
            if (tint == Color.Unspecified) {
                // 自带日夜色板的整枚图标直接使用资源中的颜色。
                Icon(Modifier.fillMaxSize(), imageVector = icon, contentDescription = null, tint = tint)
            } else {
                Box(Modifier.fillMaxSize().background(tint, CouiShape(11.dp)), Alignment.Center) {
                    Icon(Modifier.size(22.dp), imageVector = icon, contentDescription = null, tint = onAccentColor(tint))
                }
            }
        }),
        title = { Text(text = title, kind = CouiTextKind.ItemTitle, color = if (enabled) colors.title else colors.disabled) },
        summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = colors.summary) },
        trailing = {
            if (showArrow) Icon(
                modifier = Modifier.padding(start = 12.dp).size(18.dp),
                imageVector = CouiIcons.Filled.Next,
                contentDescription = null,
                tint = colors.disabled,
            )
        },
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
fun InfoRow(title: String, value: String) {
    val measurer = rememberTextMeasurer()
    val titleWidth = measurer.measure(title, rememberCouiTextStyle(CouiTextKind.ItemTitle), maxLines = 1).size.width
    val valueWidth = measurer.measure(value, rememberCouiTextStyle(CouiTextKind.ItemValue), maxLines = 1).size.width
    val gap = 12.dp
    BoxWithConstraints {
        val available = maxWidth - CouiPageDefaults.rowPadding * 2 - gap
        val inlineWidth = with(LocalDensity.current) { (titleWidth + valueWidth).toDp() }
        // ItemValue 的字号固定，放大字体或长值改为随系统缩放的第二行。
        if (LocalDensity.current.fontScale > 1.25f || inlineWidth > available) {
            NoteRow(title, value)
        } else {
            Item(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                title = { Text(text = title, kind = CouiTextKind.ItemTitle) },
                trailing = {
                    Text(
                        modifier = Modifier.padding(start = gap),
                        text = value,
                        kind = CouiTextKind.ItemValue,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }
    }
}

@Composable
fun NoteRow(title: String, summary: String) {
    Item(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        title = { Text(text = title, kind = CouiTextKind.ItemTitle) },
        summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = CouiTheme.colorScheme.onSurfaceVariant) },
    )
}

@Composable
fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = CouiPageDefaults.themeColors()
    val interaction = remember { MutableInteractionSource() }
    val view = LocalView.current
    // 整行仅暴露一个开关语义。拖动交给 COUI，普通点击由整行提交。
    Item(
        modifier = Modifier
            .couiButtonFeedback(interactionSource = interaction, enabled = enabled, list = true)
            .toggleable(checked, interaction, indication = null, enabled = enabled, role = Role.Switch) {
                view.performCouiHapticFeedback(CouiHapticFeedback.Switch)
                onCheckedChange(it)
            },
        title = { Text(text = title, kind = CouiTextKind.ItemTitle, color = if (enabled) colors.title else colors.disabled) },
        summary = if (summary.isBlank()) null else ({
            Text(text = summary, kind = CouiTextKind.ItemSummary, color = if (enabled) colors.summary else colors.disabled)
        }),
        trailing = {
            Switch(
                modifier = Modifier.padding(start = 12.dp),
                checked = checked,
                onCheckedChange = null,
                onDragCheckedChange = onCheckedChange,
                enabled = enabled,
                interactionSource = interaction,
            )
        },
    )
}

@Composable
fun ActionButton(
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        modifier = modifier.heightIn(min = CouiPageDefaults.rowMinHeight),
        enabled = enabled,
        onClick = onClick,
        style = if (primary) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        colors = if (primary) CouiButtonDefaults.primaryColors().copy(content = CouiTheme.colorScheme.onAccent)
            else CouiButtonDefaults.secondaryColors(),
    ) {
        Text(text = label, kind = CouiTextKind.Button)
    }
}
