package com.xixi.nocos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.itos.coui.theme.CouiTheme

private val entryIconSize = 36.dp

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
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Item(
        iconSize = entryIconSize,
        icon = if (icon == null) null else ({
            Box(
                Modifier.fillMaxSize().background(tint, CouiShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Modifier.size(22.dp), imageVector = icon, contentDescription = null, tint = Color.White)
            }
        }),
        title = { Text(text = title, kind = CouiTextKind.ItemTitle, color = if (enabled) colors.title else colors.disabled) },
        summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = colors.summary) },
        trailing = {
            Icon(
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
    Item(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        title = { Text(text = title, kind = CouiTextKind.ItemTitle) },
        trailing = {
            // 限制右侧长版本号和进程名占用的宽度，给标题保留空间。
            Text(
                modifier = Modifier.fillMaxWidth(0.58f),
                text = value,
                kind = CouiTextKind.ItemValue,
                textAlign = TextAlign.End,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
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
    icon: ImageVector? = null,
    tint: Color = Color(0xFF3B6BFF),
) {
    val colors = CouiPageDefaults.themeColors()
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = alpha)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = TextStyle(color = colors.title.copy(alpha = alpha), fontSize = 16.sp, fontWeight = FontWeight.Medium),
            )
            if (summary.isNotBlank()) {
                Spacer(Modifier.size(2.dp))
                BasicText(
                    text = summary,
                    style = TextStyle(color = colors.summary.copy(alpha = alpha), fontSize = 13.sp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
fun PreferenceSwitchRow(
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
        summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = if (enabled) colors.summary else colors.disabled) },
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
        modifier = modifier,
        enabled = enabled,
        onClick = onClick,
        style = if (primary) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        colors = if (primary) CouiButtonDefaults.primaryColors().copy(content = CouiTheme.colorScheme.onAccent)
            else CouiButtonDefaults.secondaryColors(),
    ) {
        Text(text = label, kind = CouiTextKind.Button)
    }
}
