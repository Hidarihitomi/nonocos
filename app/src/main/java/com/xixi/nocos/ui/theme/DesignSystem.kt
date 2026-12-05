package com.xixi.nocos.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 新版界面的公共组件：渐变、圆角卡片、彩色图标、胶囊标签。 */

val AppColors.isDarkTheme: Boolean
    get() = background.luminance() < 0.35f

private fun Color.luminance(): Float =
    0.299f * red + 0.587f * green + 0.114f * blue

@Composable
fun DesignCard(
    colors: AppColors,
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDarkTheme) 10.dp else 8.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider, shape)
    ) {
        content()
    }
}

@Composable
fun IconChip(
    icon: ImageVector,
    tint: Color,
    colors: AppColors,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 21.dp,
    radius: Dp = 13.dp,
    solidBackground: Color? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(solidBackground ?: tint.copy(alpha = if (colors.isDarkTheme) 0.18f else 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GradientIconChip(
    icon: ImageVector,
    colors: AppColors,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 23.dp,
    radius: Dp = 14.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(listOf(colors.accent, colors.accentAlt))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun BrandMark(colors: AppColors, size: Dp = 24.dp, iconSize: Dp = 12.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.34f))
            .background(Brush.linearGradient(listOf(colors.accent, colors.accentAlt))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun DesignSwitch(
    checked: Boolean,
    enabled: Boolean,
    colors: AppColors,
    onCheckedChange: (Boolean) -> Unit
) {
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = tween(180),
        label = "switch_knob"
    )
    val trackShape = CircleShape
    val trackBrush = if (checked) {
        Brush.linearGradient(listOf(colors.accent, colors.accentAlt))
    } else {
        Brush.linearGradient(listOf(colors.disabled, colors.disabled))
    }
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(28.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(trackShape)
            .background(trackBrush)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

@Composable
fun DividerLine(colors: AppColors, startPadding: Dp = 60.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = 16.dp)
            .height(1.dp)
            .background(colors.divider)
    )
}

@Composable
fun ToggleRow(
    colors: AppColors,
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = false
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChip(icon = icon, tint = tint, colors = colors, size = 32.dp, iconSize = 17.dp, radius = 10.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) colors.textPrimary else colors.textTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = colors.textTertiary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            DesignSwitch(checked = checked, enabled = enabled, colors = colors, onCheckedChange = onCheckedChange)
        }
        if (showDivider) DividerLine(colors)
    }
}

@Composable
fun LinkRow(
    colors: AppColors,
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    enabled: Boolean = true,
    showDivider: Boolean = false,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChip(icon = icon, tint = tint, colors = colors, size = 32.dp, iconSize = 17.dp, radius = 10.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) colors.textPrimary else colors.textTertiary
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = subtitle, fontSize = 11.sp, color = colors.textTertiary)
                }
            }
            if (value != null) {
                Text(text = value, fontSize = 11.5.sp, color = colors.textTertiary)
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
        if (showDivider) DividerLine(colors)
    }
}

@Composable
fun SectionLabel(colors: AppColors, text: String, trailing: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(text = trailing, fontSize = 11.sp, color = colors.textTertiary)
        }
    }
}

@Composable
fun StatusTag(
    text: String,
    textColor: Color,
    containerColor: Color,
    dot: Boolean = true
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(text = text, fontSize = 9.5.sp, color = textColor, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun HeroChip(
    text: String,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(text = text, fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.94f))
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = Color.White.copy(alpha = 0.20f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun PillProgressTag(text: String, colors: AppColors, foreground: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(foreground.copy(alpha = if (colors.isDarkTheme) 0.16f else 0.10f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, fontSize = 9.5.sp, color = foreground, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun NoteLine(colors: AppColors, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(10.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 10.5.sp,
            lineHeight = 16.sp,
            color = colors.textSecondary
        )
    }
}

@Composable
fun ServiceBanner(colors: AppColors, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.warningSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.warning)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, fontSize = 11.5.sp, color = colors.warning, lineHeight = 16.sp)
    }
}

@Composable
fun GradientButton(
    text: String,
    colors: AppColors,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) {
                    Brush.linearGradient(listOf(colors.accent, colors.accentAlt))
                } else {
                    Brush.linearGradient(listOf(colors.disabled, colors.disabled))
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) Color.White else colors.textTertiary
        )
    }
}

@Composable
fun DevicePreviewBar(
    colors: AppColors,
    modifier: Modifier = Modifier,
    icons: List<ImageVector> = listOf(
        Icons.Rounded.Bluetooth,
        Icons.Rounded.Alarm,
        Icons.Rounded.SignalCellularAlt,
        Icons.Rounded.Wifi
    )
) {
    val time = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val barColor = if (colors.isDarkTheme) Color(0xFF080A10) else Color(0xFF1B1F2C)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(barColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = time, fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            icons.forEach { vector ->
                Icon(vector, null, tint = Color.White, modifier = Modifier.size(12.5.dp))
            }
            Icon(Icons.Rounded.BatteryFull, null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

/** 更醒目的激活状态徽标：实心绿色底 + 白色文字，未激活时用琥珀色。 */
@Composable
fun ActivationBadge(active: Boolean, colors: AppColors) {
    val container = if (active) colors.success else colors.warningSurface
    val content = if (active) Color.White else colors.warning
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .then(
                if (active) Modifier
                else Modifier.border(1.dp, colors.warning.copy(alpha = 0.35f), CircleShape)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(
                if (active) R.string.activation_state_active else R.string.activation_state_inactive
            ),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = content
        )
    }
}

@Composable
fun CircleBackButton(colors: AppColors, onClick: () -> Unit, contentDescription: String? = null) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.ArrowBack,
            contentDescription = contentDescription,
            tint = colors.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun HorizontalChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}
