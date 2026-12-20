package com.xixi.nocos.data

import android.content.SharedPreferences
import com.xixi.nocos.common.ScreenshotFixConfig
import com.xixi.nocos.common.ScreenRecorderConfig

class ScreenshotFixSettings(private val preferences: SharedPreferences) {

    fun isRecorderEnabled(): Boolean = preferences.getBoolean(
        ScreenRecorderConfig.prefsKeyEnabled, ScreenRecorderConfig.defaultEnabled
    )

    fun setRecorderEnabled(value: Boolean): Boolean = preferences.edit()
        .putBoolean(ScreenRecorderConfig.prefsKeyEnabled, value)
        .commit()

    fun isEnabled(): Boolean {
        return preferences.getBoolean(ScreenshotFixConfig.prefsKeyEnabled, ScreenshotFixConfig.defaultEnabled)
    }

    fun setEnabled(value: Boolean): Boolean {
        return preferences.edit()
            .putBoolean(ScreenshotFixConfig.prefsKeyEnabled, value)
            .commit()
    }
}
