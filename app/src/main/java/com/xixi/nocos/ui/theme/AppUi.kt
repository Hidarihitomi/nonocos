package com.xixi.nocos.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 应用配色及基于 Miuix 的公共组件。
 */
@Composable
fun AppTheme(colors: AppColors, content: @Composable () -> Unit) {
    val appearance = LocalAppearance.current.settings
    val miuixColors = colors.miuixColors ?: remember(colors) {
        val base = if (colors.isDarkTheme) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = colors.accent,
            onPrimary = Color.White,
            primaryVariant = colors.accentAlt,
            onPrimaryVariant = Color.White,
            primaryContainer = colors.accentSurface,
            onPrimaryContainer = colors.accent,
            error = colors.error,
            disabledPrimary = colors.disabled,
            disabledOnPrimary = colors.textTertiary,
            disabledPrimaryButton = colors.disabled,
            disabledOnPrimaryButton = colors.textTertiary,
            disabledPrimarySlider = colors.disabled,
            secondary = colors.track,
            onSecondary = colors.surface,
            secondaryVariant = colors.surfaceVariant,
            onSecondaryVariant = colors.textPrimary,
            disabledSecondary = colors.disabled,
            disabledOnSecondary = colors.textTertiary,
            disabledSecondaryVariant = colors.disabled,
            disabledOnSecondaryVariant = colors.textTertiary,
            background = colors.background,
            onBackground = colors.textPrimary,
            onBackgroundVariant = colors.textSecondary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceSecondary = colors.textSecondary,
            onSurfaceVariantSummary = colors.textSecondary,
            onSurfaceVariantActions = colors.textTertiary,
            disabledOnSurface = colors.textTertiary,
            surfaceContainer = colors.surface,
            onSurfaceContainer = colors.textPrimary,
            onSurfaceContainerVariant = colors.textSecondary,
            surfaceContainerHigh = colors.surfaceVariant,
            onSurfaceContainerHigh = colors.textPrimary,
            surfaceContainerHighest = colors.field,
            onSurfaceContainerHighest = colors.textPrimary,
            outline = colors.divider,
            dividerLine = colors.divider,
            sliderBackground = colors.track,
            sliderKeyPoint = colors.textTertiary,
            sliderKeyPointForeground = Color.White
        )
    }
    val mode = when {
        appearance.monetEnabled && colors.isDarkTheme -> ColorSchemeMode.MonetDark
        appearance.monetEnabled -> ColorSchemeMode.MonetLight
        colors.isDarkTheme -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
    }
    val controller = colors.themeController ?: remember(miuixColors, mode) {
        ThemeController(colorSchemeMode = mode, lightColors = miuixColors, darkColors = miuixColors)
    }
    // Keep Miuix's dynamic-color local as well as its complete color roles.
    MiuixTheme(controller = controller) {
        MiuixTheme(colors = miuixColors) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                GlassSceneHost(surfaceColor = miuixColors.surface, content = content)
            }
        }
    }
}

enum class ServiceStatus {
    WAITING, CONNECTED, ERROR
}

@Composable
fun SolidCard(colors: AppColors, content: @Composable () -> Unit) {
    DesignCard(colors = colors, content = content)
}

@Composable
fun Divider(colors: AppColors) {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
}

@Composable
fun StatusPill(text: String, textColor: Color, containerColor: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(textColor)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
fun ModuleRow(
    colors: AppColors,
    icon: ImageBitmap?,
    fallbackIcon: ImageBitmap?,
    title: String,
    subtitle: String? = null,
    enabled: Boolean?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.divider, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconBadge(icon = icon ?: fallbackIcon, colors = colors, active = enabled == true)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = colors.textTertiary
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun AppIconBadge(icon: ImageBitmap?, colors: AppColors, active: Boolean = true) {
    val grayscale = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant)
            .border(1.dp, colors.divider, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            androidx.compose.foundation.Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)),
                colorFilter = if (active) null else grayscale
            )
        } else {
            Text(
                text = "?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textTertiary
            )
        }
    }
}

@Composable
fun SettingSwitchRow(
    colors: AppColors,
    icon: ImageVector,
    title: String,
    description: String = "",
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showIcon: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) colors.textPrimary else colors.textTertiary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colors.textPrimary else colors.textTertiary
            )
            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    lineHeight = 19.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        DesignSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = colors
        )
    }
}

@Composable
fun SettingSliderRow(
    colors: AppColors,
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colors.textPrimary else colors.textTertiary
            )
            Text(
                text = valueText,
                fontSize = 13.sp,
                color = if (enabled) colors.accent else colors.textTertiary
            )
        }
        Slider(
            modifier = Modifier.fillMaxWidth(),
            value = value,
            // Upstream marks disabled semantics, but its setProgress action still
            // invokes callbacks directly; keep disabled settings read-only.
            onValueChange = { if (enabled) onValueChange(it) },
            onValueChangeFinished = { if (enabled) onValueChangeFinished() },
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.sliderColors(
                thumbColor = colors.onAccent,
                foregroundColor = colors.accent,
                backgroundColor = colors.track,
                disabledForegroundColor = colors.disabled,
                disabledBackgroundColor = colors.divider,
                disabledThumbColor = colors.textTertiary
            )
        )
    }
}

@Composable
fun rememberAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val size = 144
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
fun rememberDrawableIcon(resId: Int): ImageBitmap? {
    val context = LocalContext.current
    return remember(resId) {
        runCatching {
            val drawable = context.getDrawable(resId) ?: return@runCatching null
            val size = 192
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
fun rememberOwnIcon(): ImageBitmap? {
    val context = LocalContext.current
    return remember {
        runCatching {
            val drawable = context.applicationInfo.loadIcon(context.packageManager)
            val size = 144
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}

/** 读取目标应用显示名，读取失败时使用本地字符串。 */
@Composable
fun rememberAppLabel(packageName: String, fallback: String): String {
    val context = LocalContext.current
    return remember(packageName, fallback) {
        runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(fallback)
    }
}

// Legacy color facade for module screens; miuixColors retains every generated theme role.
class AppColors(
    val background: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val field: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val accent: Color,
    val accentAlt: Color,
    val accentSurface: Color,
    val success: Color,
    val successSurface: Color,
    val warning: Color,
    val warningSurface: Color,
    val error: Color,
    val disabled: Color,
    val track: Color,
    val miuixColors: Colors? = null,
    val themeController: ThemeController? = null
) {
    val onAccent: Color get() = miuixColors?.onPrimary ?: Color.White

    companion object {
        val Light = AppColors(
            background = Color(0xFFF6F6F6),
            backgroundTop = Color(0xFFF6F6F6),
            backgroundBottom = Color(0xFFF6F6F6),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF2F2F2),
            field = Color(0xFFF2F2F2),
            textPrimary = Color(0xFF191919),
            textSecondary = Color(0xFF757575),
            textTertiary = Color(0xFF999999),
            divider = Color(0xFFEAEAEA),
            accent = Color(0xFF3482FF),
            accentAlt = Color(0xFF3482FF),
            accentSurface = Color(0xFFEAF2FF),
            success = Color(0xFF22B278),
            successSurface = Color(0xFFE7F8F1),
            warning = Color(0xFFC2681A),
            warningSurface = Color(0xFFFCEBD8),
            error = Color(0xFFFF5A5F),
            disabled = Color(0xFFE5E5E5),
            track = Color(0xFFE5E5E5)
        )

        val Dark = AppColors(
            background = Color(0xFF101010),
            backgroundTop = Color(0xFF101010),
            backgroundBottom = Color(0xFF101010),
            surface = Color(0xFF1C1C1C),
            surfaceVariant = Color(0xFF262626),
            field = Color(0xFF262626),
            textPrimary = Color(0xFFF2F2F2),
            textSecondary = Color(0xFFA3A3A3),
            textTertiary = Color(0xFF777777),
            divider = Color(0xFF333333),
            accent = Color(0xFF3482FF),
            accentAlt = Color(0xFF3482FF),
            accentSurface = Color(0xFF182941),
            success = Color(0xFF3ECD94),
            successSurface = Color(0xFF1A342D),
            warning = Color(0xFFFFB74D),
            warningSurface = Color(0xFF3A2A15),
            error = Color(0xFFFF6B6B),
            disabled = Color(0xFF383838),
            track = Color(0xFF383838)
        )
    }
}
