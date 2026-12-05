package com.xixi.nocos.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.R
import com.xixi.nocos.common.NetworkConfig
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.ui.theme.ActivationBadge
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.DesignCard
import com.xixi.nocos.ui.theme.DevicePreviewBar
import com.xixi.nocos.ui.theme.GradientIconChip
import com.xixi.nocos.ui.theme.LinkRow
import com.xixi.nocos.ui.theme.NoteLine
import com.xixi.nocos.ui.theme.SectionLabel
import com.xixi.nocos.ui.theme.ServiceBanner
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.StatusTag
import com.xixi.nocos.ui.theme.ToggleRow
import com.xixi.nocos.ui.theme.rememberAppLabel

private data class NetworkToggle(
    val key: String,
    val titleRes: Int,
    val shortRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val checked: (NetworkConfig.Flags) -> Boolean
)

private val networkToggles = listOf(
    NetworkToggle(
        NetworkConfig.prefsKeyOnlyDataSim,
        R.string.network_only_data_sim_title,
        R.string.network_short_only_data_sim,
        Icons.Rounded.SignalCellularAlt,
        Color(0xFF3B6BFF)
    ) { it.onlyDataSim },
    NetworkToggle(
        NetworkConfig.prefsKeyInternationalDisplay,
        R.string.network_international_title,
        R.string.network_short_international,
        Icons.Rounded.Public,
        Color(0xFF7C5CFF)
    ) { it.internationalDisplay },
    NetworkToggle(
        NetworkConfig.prefsKeyHideRoaming,
        R.string.network_hide_roaming_title,
        R.string.network_short_roaming,
        Icons.Rounded.Language,
        Color(0xFFFF9F43)
    ) { it.hideRoaming },
    NetworkToggle(
        NetworkConfig.prefsKeyHideActivity,
        R.string.network_hide_activity_title,
        R.string.network_short_activity,
        Icons.Rounded.ShowChart,
        Color(0xFF18BFA3)
    ) { it.hideActivity },
    NetworkToggle(
        NetworkConfig.prefsKeyHideDisconnectedBluetooth,
        R.string.network_hide_bluetooth_title,
        R.string.network_short_bluetooth,
        Icons.Rounded.Bluetooth,
        Color(0xFF4E8CFF)
    ) { it.hideDisconnectedBluetooth }
)

@Composable
fun StatusBarScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    enabled: Boolean,
    flags: NetworkConfig.Flags,
    order: List<String>,
    isSaving: Boolean,
    onToggleOrder: (Boolean) -> Unit,
    onOpenOrder: () -> Unit,
    onToggleNetwork: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val isServiceConnected = serviceStatus == ServiceStatus.CONNECTED
    val editable = isServiceConnected && !isSaving
    val title = rememberAppLabel(OrderConfig.targetPackageName, stringResource(R.string.app_name))
    val orderCount = order.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        ModuleDetailHeader(
            colors = colors,
            title = title,
            packageName = OrderConfig.targetPackageName,
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (!isServiceConnected) {
            ServiceBanner(colors = colors, text = stringResource(R.string.service_unavailable_tip))
            Spacer(modifier = Modifier.height(12.dp))
        }

        SectionLabel(colors = colors, text = stringResource(R.string.order_section_title))
        DesignCard(colors = colors) {
            Column {
                ToggleRow(
                    colors = colors,
                    icon = Icons.Rounded.Tune,
                    tint = Color(0xFF3B6BFF),
                    title = stringResource(R.string.order_enable_title),
                    subtitle = stringResource(R.string.status_order_desc),
                    checked = enabled,
                    enabled = editable,
                    onCheckedChange = onToggleOrder,
                    showDivider = enabled
                )
                if (enabled) {
                    LinkRow(
                        colors = colors,
                        icon = Icons.Rounded.Reorder,
                        tint = Color(0xFF7C5CFF),
                        title = stringResource(R.string.order_entry_title),
                        subtitle = stringResource(R.string.order_drag_short),
                        value = stringResource(R.string.order_count, orderCount),
                        enabled = editable,
                        onClick = onOpenOrder
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        SectionLabel(colors = colors, text = stringResource(R.string.network_section_title))
        DesignCard(colors = colors) {
            Column {
                networkToggles.forEachIndexed { index, toggle ->
                    ToggleRow(
                        colors = colors,
                        icon = toggle.icon,
                        tint = toggle.tint,
                        title = stringResource(toggle.titleRes),
                        subtitle = stringResource(toggle.shortRes),
                        checked = toggle.checked(flags),
                        enabled = editable,
                        onCheckedChange = { onToggleNetwork(toggle.key, it) },
                        showDivider = index < networkToggles.lastIndex
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        NoteLine(colors = colors, text = stringResource(R.string.statusbar_note))
        Spacer(modifier = Modifier.height(40.dp))
    }
}
