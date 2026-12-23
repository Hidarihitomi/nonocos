package com.xixi.nocos.app.data

import android.content.Context
import com.xixi.nocos.app.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 小型配置仓库，演示 COUI 开关与持久化。 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val mutableGlassTopBar = MutableStateFlow(prefs.getBoolean(KEY_GLASS_TOP_BAR, true))
    val glassTopBar: StateFlow<Boolean> = mutableGlassTopBar.asStateFlow()

    private val mutableShowTargets = MutableStateFlow(prefs.getBoolean(KEY_SHOW_TARGETS, true))
    val showTargets: StateFlow<Boolean> = mutableShowTargets.asStateFlow()

    private val mutableSampleFeature = MutableStateFlow(prefs.getBoolean(KEY_SAMPLE_FEATURE, false))
    val sampleFeature: StateFlow<Boolean> = mutableSampleFeature.asStateFlow()

    private val mutableDetailedDiagnostics = MutableStateFlow(prefs.getBoolean(KEY_DETAILED_DIAGNOSTICS, false))
    val detailedDiagnostics: StateFlow<Boolean> = mutableDetailedDiagnostics.asStateFlow()

    private val mutableThemeMode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, null)))
    val themeMode: StateFlow<ThemeMode> = mutableThemeMode.asStateFlow()

    private val mutableAccentId = MutableStateFlow(prefs.getString(KEY_ACCENT_ID, null).orEmpty().ifBlank { "coui" })
    val accentId: StateFlow<String> = mutableAccentId.asStateFlow()

    fun setGlassTopBar(value: Boolean) {
        mutableGlassTopBar.value = value
        prefs.edit().putBoolean(KEY_GLASS_TOP_BAR, value).apply()
    }

    fun setShowTargets(value: Boolean) {
        mutableShowTargets.value = value
        prefs.edit().putBoolean(KEY_SHOW_TARGETS, value).apply()
    }

    fun setSampleFeature(value: Boolean) {
        mutableSampleFeature.value = value
        prefs.edit().putBoolean(KEY_SAMPLE_FEATURE, value).apply()
    }

    fun setDetailedDiagnostics(value: Boolean) {
        mutableDetailedDiagnostics.value = value
        prefs.edit().putBoolean(KEY_DETAILED_DIAGNOSTICS, value).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        mutableThemeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun setAccentId(id: String) {
        mutableAccentId.value = id
        prefs.edit().putString(KEY_ACCENT_ID, id).apply()
    }

    private companion object {
        const val PREFS_NAME = "moduleui_config"
        const val KEY_GLASS_TOP_BAR = "glass_top_bar"
        const val KEY_SHOW_TARGETS = "show_targets"
        const val KEY_SAMPLE_FEATURE = "sample_feature"
        const val KEY_DETAILED_DIAGNOSTICS = "detailed_diagnostics"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ACCENT_ID = "accent_id"
    }
}
