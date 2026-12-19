// Appearance model and theme resolution adapted from Mangi-11/Eta (GPL-3.0).
// Source: https://github.com/Mangi-11/Eta — AppearanceSettings.kt and AgentAppTheme.kt.
package com.xixi.nocos.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.platformDynamicColors

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AccentTheme { BLUE, GREEN, PURPLE, DYNAMIC }

enum class AppearancePaletteStyle(val persistedValue: String) {
    TONAL_SPOT("tonal_spot"), NEUTRAL("neutral"), VIBRANT("vibrant"),
    EXPRESSIVE("expressive"), RAINBOW("rainbow"), FRUIT_SALAD("fruit_salad"),
    MONOCHROME("monochrome"), FIDELITY("fidelity"), CONTENT("content"), CMF("cmf")
}
enum class AppearanceAccentColor(val persistedValue: String) {
    SYSTEM("system"), BLUE("blue"), PURPLE("purple"), PINK("pink"), RED("red"),
    ORANGE("orange"), YELLOW("yellow"), GREEN("green"), TEAL("teal")
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val monetEnabled: Boolean = false,
    val paletteStyle: AppearancePaletteStyle = AppearancePaletteStyle.TONAL_SPOT,
    val accentColor: AppearanceAccentColor = AppearanceAccentColor.SYSTEM,
    val pureBlackEnabled: Boolean = false,
    val progressiveBlurEnabled: Boolean = true,
    val swipeDismissEnabled: Boolean = true,
    val predictiveBackEnabled: Boolean = true,
) {
    // Read compatibility for earlier noCos callers; new UI uses accentColor + monetEnabled.
    val accent: AccentTheme get() = when {
        !monetEnabled -> AccentTheme.BLUE
        accentColor == AppearanceAccentColor.GREEN -> AccentTheme.GREEN
        accentColor == AppearanceAccentColor.PURPLE -> AccentTheme.PURPLE
        accentColor == AppearanceAccentColor.SYSTEM -> AccentTheme.DYNAMIC
        else -> AccentTheme.BLUE
    }
}

/** App-only preferences, independent of the Xposed service and module settings. */
class AppearanceController(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private var currentSettings by mutableStateOf(readSettings())
    val settings: AppearanceSettings get() = currentSettings

    fun setThemeMode(value: ThemeMode) = edit { putString("theme_mode", value.name) }
    fun setMonetEnabled(value: Boolean) = edit { putBoolean("monet_enabled", value) }
    fun setPaletteStyle(value: AppearancePaletteStyle) = edit { putString("palette_style", value.persistedValue) }
    fun setAccentColor(value: AppearanceAccentColor) = edit { putString("accent_color", value.persistedValue) }
    fun setPureBlackEnabled(value: Boolean) = edit { putBoolean("pure_black", value) }
    fun setProgressiveBlurEnabled(value: Boolean) = edit { putBoolean("progressive_blur", value) }
    fun setSwipeDismissEnabled(value: Boolean) = edit { putBoolean("swipe_dismiss", value) }
    fun setPredictiveBackEnabled(value: Boolean) = edit { putBoolean("predictive_back", value) }
    fun setAccent(value: AccentTheme) = edit {
        putBoolean("monet_enabled", value != AccentTheme.BLUE)
        putString("accent_color", when (value) {
            AccentTheme.BLUE -> AppearanceAccentColor.BLUE
            AccentTheme.GREEN -> AppearanceAccentColor.GREEN
            AccentTheme.PURPLE -> AppearanceAccentColor.PURPLE
            AccentTheme.DYNAMIC -> AppearanceAccentColor.SYSTEM
        }.persistedValue)
    }

    private fun edit(change: SharedPreferences.Editor.() -> Unit) {
        preferences.edit().apply(change).apply()
        refresh()
    }
    private fun refresh() { currentSettings = readSettings() }
    internal fun observe(): SharedPreferences.OnSharedPreferenceChangeListener {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        refresh()
        return listener
    }
    internal fun stopObserving(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        preferences.unregisterOnSharedPreferenceChangeListener(listener)
    }
    private fun readSettings(): AppearanceSettings {
        val legacy = readEnum("accent_theme", AccentTheme.BLUE)
        val accentFallback = when (legacy) {
            AccentTheme.GREEN -> AppearanceAccentColor.GREEN
            AccentTheme.PURPLE -> AppearanceAccentColor.PURPLE
            AccentTheme.BLUE, AccentTheme.DYNAMIC -> AppearanceAccentColor.SYSTEM
        }
        return AppearanceSettings(
            themeMode = readEnum("theme_mode", ThemeMode.SYSTEM),
            monetEnabled = readBoolean("monet_enabled", legacy != AccentTheme.BLUE),
            paletteStyle = AppearancePaletteStyle.entries.firstOrNull {
                it.persistedValue == readString("palette_style") || it.name == readString("palette_style")
            } ?: AppearancePaletteStyle.TONAL_SPOT,
            accentColor = AppearanceAccentColor.entries.firstOrNull {
                it.persistedValue == readString("accent_color") || it.name == readString("accent_color")
            } ?: accentFallback,
            pureBlackEnabled = readBoolean("pure_black", false),
            progressiveBlurEnabled = readBoolean("progressive_blur", true),
            swipeDismissEnabled = readBoolean("swipe_dismiss", true),
            predictiveBackEnabled = readBoolean("predictive_back", true),
        )
    }
    private fun readString(key: String) = runCatching { preferences.getString(key, null) }.getOrNull()
    private fun readBoolean(key: String, fallback: Boolean) = runCatching { preferences.getBoolean(key, fallback) }.getOrDefault(fallback)
    private inline fun <reified T : Enum<T>> readEnum(key: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == readString(key) } ?: fallback
}

val LocalAppearance = staticCompositionLocalOf<AppearanceController> {
    error("AppearanceController has not been provided")
}

@Composable
fun rememberAppearanceController(): AppearanceController {
    val context = LocalContext.current.applicationContext
    val controller = remember(context) { AppearanceController(context) }
    DisposableEffect(controller) {
        val listener = controller.observe()
        onDispose { controller.stopObserving(listener) }
    }
    return controller
}

@Composable
fun rememberAppearanceColors(settings: AppearanceSettings, isDark: Boolean): AppColors {
    val mode = when {
        settings.monetEnabled && isDark -> ColorSchemeMode.MonetDark
        settings.monetEnabled -> ColorSchemeMode.MonetLight
        isDark -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.Light
    }
    // Eta uses the platform primary as a seed when overriding its palette algorithm.
    val systemSeed = if (settings.monetEnabled && settings.accentColor == AppearanceAccentColor.SYSTEM &&
        settings.paletteStyle != AppearancePaletteStyle.TONAL_SPOT) platformDynamicColors(isDark).primary else null
    val seed = when {
        !settings.monetEnabled -> null
        settings.accentColor == AppearanceAccentColor.SYSTEM -> systemSeed
        else -> settings.accentColor.seedColor()
    }
    val controller = remember(mode, seed, settings.paletteStyle, isDark) {
        ThemeController(
            colorSchemeMode = mode,
            keyColor = seed,
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = settings.paletteStyle.toMiuixPaletteStyle(),
            isDark = isDark,
        )
    }
    val rawColors = controller.currentColors()
    return remember(rawColors, controller, settings.pureBlackEnabled, settings.monetEnabled, isDark) {
        val colors = if (settings.monetEnabled && settings.pureBlackEnabled && isDark) {
            rawColors.copy(background = Color.Black, surface = Color.Black)
        } else rawColors
        colors.toAppColors(isDark, controller)
    }
}

private fun Colors.toAppColors(isDark: Boolean, controller: ThemeController): AppColors {
    val status = if (isDark) AppColors.Dark else AppColors.Light
    return AppColors(
        background = background, backgroundTop = background, backgroundBottom = background,
        surface = surface, surfaceVariant = surfaceVariant, field = surfaceContainerHighest,
        textPrimary = onSurface, textSecondary = onSurfaceVariantSummary,
        textTertiary = onSurfaceVariantActions, divider = dividerLine,
        accent = primary, accentAlt = primaryVariant, accentSurface = primaryContainer,
        success = status.success, successSurface = status.successSurface,
        warning = status.warning, warningSurface = status.warningSurface,
        error = error, disabled = disabledSecondary, track = sliderBackground,
        miuixColors = this,
        themeController = controller,
    )
}

private fun AppearancePaletteStyle.toMiuixPaletteStyle(): ThemePaletteStyle = when (this) {
    AppearancePaletteStyle.TONAL_SPOT -> ThemePaletteStyle.TonalSpot
    AppearancePaletteStyle.NEUTRAL -> ThemePaletteStyle.Neutral
    AppearancePaletteStyle.VIBRANT -> ThemePaletteStyle.Vibrant
    AppearancePaletteStyle.EXPRESSIVE -> ThemePaletteStyle.Expressive
    AppearancePaletteStyle.RAINBOW -> ThemePaletteStyle.Rainbow
    AppearancePaletteStyle.FRUIT_SALAD -> ThemePaletteStyle.FruitSalad
    AppearancePaletteStyle.MONOCHROME -> ThemePaletteStyle.Monochrome
    AppearancePaletteStyle.FIDELITY -> ThemePaletteStyle.Fidelity
    AppearancePaletteStyle.CONTENT -> ThemePaletteStyle.Content
    AppearancePaletteStyle.CMF -> ThemePaletteStyle.Cmf
}

private fun AppearanceAccentColor.seedColor(): Color = when (this) {
    AppearanceAccentColor.SYSTEM, AppearanceAccentColor.BLUE -> Color(0xFF4285F4)
    AppearanceAccentColor.PURPLE -> Color(0xFF7C4DFF)
    AppearanceAccentColor.PINK -> Color(0xFFE91E63)
    AppearanceAccentColor.RED -> Color(0xFFEA4335)
    AppearanceAccentColor.ORANGE -> Color(0xFFFF5722)
    AppearanceAccentColor.YELLOW -> Color(0xFFFBBC04)
    AppearanceAccentColor.GREEN -> Color(0xFF34A853)
    AppearanceAccentColor.TEAL -> Color(0xFF00BCD4)
}
