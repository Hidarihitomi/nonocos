package com.xixi.nocos.app.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiPresets

/** 深浅模式。 */
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * 主题强调色。
 *
 * COUI 没有壁纸取色的原生实现（[CouiPresets] 固定为 Theme.COUI 蓝色），
 * 这里在 `CouiColorScheme` 之上替换强调色角色；[dynamic] 表示读取系统强调色资源。
 */
data class AccentPalette(
    val id: String,
    val label: String,
    val light: Color,
    val dark: Color,
    val dynamic: Boolean = false,
)

val AccentPalettes: List<AccentPalette> = listOf(
    AccentPalette(
        id = "coui",
        label = "经典蓝",
        light = CouiPresets.Light.accent,
        dark = CouiPresets.Dark.accent,
    ),
    AccentPalette("green", "青翠绿", CouiColor.Day.GREEN, CouiColor.Night.GREEN),
    AccentPalette("orange", "暖阳橙", CouiColor.Day.ORANGE, CouiColor.Night.ORANGE),
    AccentPalette("yellow", "琥珀黄", CouiColor.Day.YELLOW, CouiColor.Night.YELLOW),
    AccentPalette("red", "绯红", CouiColor.Day.RED, CouiColor.Night.RED),
    AccentPalette("cyan", "湖光青", CouiColor.Day.CYAN_BLUE, CouiColor.Night.CYAN_BLUE),
    AccentPalette("purple", "罗兰紫", Color(0xFF7C4DFF), Color(0xFFB388FF)),
    AccentPalette(
        id = "system",
        label = "系统取色",
        light = Color.Transparent,
        dark = Color.Transparent,
        dynamic = true,
    ),
)

/** 解析实际强调色；系统取色读取 Android 12+ 的系统强调色资源。 */
fun resolveAccentColor(context: Context, palette: AccentPalette, dark: Boolean): Color {
    if (palette.dynamic) {
        val res = if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_500
        return Color(context.getColor(res))
    }
    return if (dark) palette.dark else palette.light
}

/** 与强调色搭配的前景内容色。 */
fun onAccentColor(accent: Color): Color =
    if (accent.luminance() > 0.55f) Color(0xFF1A1A1A) else Color.White

/**
 * 只替换强调色相关角色，保留 COUI 预设的表面、文字与卡片色。
 *
 * 预设的 `controlAccentOverride` 仍是 Unspecified，因此 [CouiColorScheme.controlAccent]
 * 会自动跟随新的 accent；`checkboxAccent` 等原本在构造时已固化为默认蓝色的字段需要逐一覆盖。
 */
fun CouiColorScheme.withAccent(accent: Color): CouiColorScheme = copy(
    accent = accent,
    onAccent = onAccentColor(accent),
    accentOnSurface = accent,
    checkboxAccent = accent,
    menuCheckboxAccent = accent,
)
