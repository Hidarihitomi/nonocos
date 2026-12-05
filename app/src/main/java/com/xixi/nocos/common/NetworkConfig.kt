package com.xixi.nocos.common

/** 网络图标相关开关的配置键。 */
object NetworkConfig {

    const val prefsKeyOnlyDataSim: String = "systemui_only_data_sim_signal"
    const val prefsKeyInternationalDisplay: String = "systemui_international_network_display"
    const val prefsKeyHideRoaming: String = "systemui_hide_mobile_roaming_indicator"
    const val prefsKeyHideActivity: String = "systemui_hide_network_activity_indicator"
    const val prefsKeyHideDisconnectedBluetooth: String = "systemui_hide_disconnected_bluetooth"

    data class Flags(
        val onlyDataSim: Boolean = false,
        val internationalDisplay: Boolean = false,
        val hideRoaming: Boolean = false,
        val hideActivity: Boolean = false,
        val hideDisconnectedBluetooth: Boolean = false
    ) {
        val any: Boolean
            get() = onlyDataSim || internationalDisplay || hideRoaming || hideActivity ||
                hideDisconnectedBluetooth
    }
}
