package com.xixi.nocos.data

import android.content.SharedPreferences
import com.xixi.nocos.common.GameBrightnessConfig

class GameBrightnessSettings(private val preferences: SharedPreferences) {

    fun isEnabled(): Boolean {
        return preferences.getBoolean(
            GameBrightnessConfig.prefsKeyEnabled,
            GameBrightnessConfig.defaultEnabled
        )
    }

    fun setEnabled(value: Boolean): Boolean {
        return preferences.edit()
            .putBoolean(GameBrightnessConfig.prefsKeyEnabled, value)
            .commit()
    }
}
