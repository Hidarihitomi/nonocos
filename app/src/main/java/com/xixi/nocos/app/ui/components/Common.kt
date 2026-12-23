package com.xixi.nocos.app.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Item
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text

/** 普通信息行：左侧标题，右侧值（设计稿右对齐）。 */
@Composable
fun InfoRow(
    title: String,
    value: String,
    valueColor: Color? = null,
) {
    val colors = CouiPageDefaults.themeColors()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = title,
            style = TextStyle(color = colors.title, fontSize = 16.sp),
            modifier = Modifier.weight(1f),
        )
        BasicText(
            text = value,
            style = TextStyle(color = valueColor ?: colors.summary, fontSize = 15.sp),
        )
    }
}

/** 只有标题和说明的说明行，用于步骤、提示。 */
@Composable
fun NoteRow(
    title: String,
    summary: String,
) {
    val colors = CouiPageDefaults.themeColors()
    Item(
        title = {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
            )
        },
        summary = {
            Text(
                text = summary,
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
            )
        },
    )
}

/** 整行开关：彩色图标底 + 标题/说明 + 开关（设计稿）。 */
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

/** 可点击的链接行，带一个外部链接图标。 */
@Composable
fun LinkRow(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Item(
        onClick = onClick,
        title = {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
            )
        },
        summary = {
            Text(
                text = summary,
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
            )
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    modifier = Modifier.width(20.dp),
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.summary,
                )
            }
        },
    )
}

/** 页面大标题（设计稿：左对齐大字）。 */
@Composable
fun PageTitle(title: String) {
    val colors = CouiPageDefaults.themeColors()
    BasicText(
        text = title,
        style = TextStyle(color = colors.title, fontSize = 32.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 10.dp),
    )
}
