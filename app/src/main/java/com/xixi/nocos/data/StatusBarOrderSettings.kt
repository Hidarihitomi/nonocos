package com.xixi.nocos.data

import android.content.SharedPreferences
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.common.OrderRules

class StatusBarOrderSettings(private val preferences: SharedPreferences) {

    fun isEnabled(): Boolean =
        preferences.getBoolean(OrderConfig.prefsKeyEnabled, OrderConfig.defaultEnabled)

    fun order(): List<String> =
        OrderRules.parse(preferences.getString(OrderConfig.prefsKeyOrder, ""))

    fun setEnabled(value: Boolean): Boolean =
        preferences.edit().putBoolean(OrderConfig.prefsKeyEnabled, value).commit()

    fun setOrder(order: List<String>): Boolean =
        preferences.edit().putString(OrderConfig.prefsKeyOrder, OrderRules.encode(order)).commit()
}
