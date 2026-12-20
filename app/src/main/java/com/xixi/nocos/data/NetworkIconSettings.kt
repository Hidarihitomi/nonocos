package com.xixi.nocos.data

import android.content.SharedPreferences
import com.xixi.nocos.common.NetworkConfig

class NetworkIconSettings(private val preferences: SharedPreferences) {

    fun flags(): NetworkConfig.Flags = NetworkConfig.Flags(
        onlyDataSim = get(NetworkConfig.prefsKeyOnlyDataSim),
        internationalDisplay = get(NetworkConfig.prefsKeyInternationalDisplay),
        hideRoaming = get(NetworkConfig.prefsKeyHideRoaming),
        hideActivity = get(NetworkConfig.prefsKeyHideActivity),
        hideDisconnectedBluetooth = get(NetworkConfig.prefsKeyHideDisconnectedBluetooth)
    )

    fun get(key: String): Boolean = preferences.getBoolean(key, false)

    fun set(key: String, value: Boolean): Boolean =
        preferences.edit().putBoolean(key, value).commit()
}
