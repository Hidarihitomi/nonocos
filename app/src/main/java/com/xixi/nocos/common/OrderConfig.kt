package com.xixi.nocos.common

/** 状态栏图标排序的配置常量与排序规则。 */
object OrderConfig {

    const val targetPackageName: String = "com.android.systemui"

    const val remotePrefsGroup: String = "statusbar_order"
    const val prefsKeyEnabled: String = "enabled"
    const val prefsKeyOrder: String = "order"

    const val defaultEnabled: Boolean = false

    /**
     * 与 ColorOS 17 原生顺序一致。界面与 Hook 共用同一份列表，
     * 未识别的新图标不会因为升级被移动。
     */
    val defaultOrder: List<String> = listOf(
        "logging",
        "hotspot",
        "data_saver",
        "cast",
        "vpn",
        "nfc",
        "headset",
        "alarm_clock",
        "volume",
        "bluetooth",
        "location",
        "rotate",
        "managed_profile",
        "mute",
        "network_speed",
        "zen",
        "mobile",
        "nosim_all",
        "wifi",
        "dynamic_info",
        "airplane"
    )
}

object OrderRules {

    fun group(slot: String): String? = when (slot) {
        "stacked_mobile", "mobile", "mobile2" -> "mobile"
        else -> slot.takeIf { it in OrderConfig.defaultOrder }
    }

    fun normalize(order: List<String>): List<String> {
        val known = order.filter { it in OrderConfig.defaultOrder }.distinct()
        return if (known.isEmpty()) OrderConfig.defaultOrder
        else known + OrderConfig.defaultOrder.filterNot { it in known }
    }

    fun parse(raw: String?): List<String> =
        normalize(raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() })

    fun encode(order: List<String>): String = normalize(order).joinToString(",")

    /** 只重排已知分组，未知 slot 和 SIM 子槽位保持原位。 */
    fun reorder(slots: List<String>, order: List<String>): List<String> {
        val ranks = normalize(order).withIndex().associate { it.value to it.index }
        val sorted = slots.filter { group(it) != null }
            .sortedBy { ranks[group(it)] ?: Int.MAX_VALUE }
            .iterator()
        return slots.map { if (group(it) == null) it else sorted.next() }
    }
}
