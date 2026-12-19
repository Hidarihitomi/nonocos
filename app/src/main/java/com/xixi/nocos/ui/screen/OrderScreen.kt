package com.xixi.nocos.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SimCardAlert
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.xixi.nocos.R
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.CircleBackButton
import com.xixi.nocos.ui.theme.DesignCard
import com.xixi.nocos.ui.theme.DividerLine
import com.xixi.nocos.ui.theme.IconChip
import com.xixi.nocos.ui.theme.NoteLine
import com.xixi.nocos.ui.theme.PillProgressTag
import com.xixi.nocos.ui.theme.ServiceStatus

private val RowHeight = 52.dp

@Composable
fun OrderScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    order: List<String>,
    isSaving: Boolean,
    onReorder: (List<String>) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val editable = serviceStatus == ServiceStatus.CONNECTED && !isSaving
    var localOrder by remember { mutableStateOf(order) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { RowHeight.toPx() }

    LaunchedEffect(order) {
        if (draggingIndex < 0) localOrder = order
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleBackButton(
                colors = colors,
                onClick = onBack,
                contentDescription = stringResource(R.string.module_back)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.order_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = editable, onClick = onReset)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.RestartAlt, null, tint = if (editable) colors.accent else colors.textTertiary, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.order_reset),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (editable) colors.accent else colors.textTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.order_page_subtitle),
            fontSize = 11.sp,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 4.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillProgressTag(
                text = stringResource(R.string.order_count, localOrder.size),
                colors = colors,
                foreground = colors.accent
            )
            PillProgressTag(
                text = stringResource(if (isSaving) R.string.saving else R.string.order_auto_save),
                colors = colors,
                foreground = colors.success
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        DesignCard(colors = colors, radius = 24.dp) {
            Column {
                localOrder.forEachIndexed { index, slot ->
                    OrderRow(
                        colors = colors,
                        index = index,
                        title = stringResource(slotTitle(slot)),
                        icon = slotIcon(slot),
                        tint = slotTint(slot),
                        editable = editable,
                        dragging = draggingIndex == index,
                        dragOffset = if (draggingIndex == index) dragOffset else 0f,
                        onDragStart = {
                            draggingIndex = index
                            dragOffset = 0f
                        },
                        onDrag = { delta ->
                            dragOffset += delta
                            val threshold = rowHeightPx * 0.5f
                            while (dragOffset > threshold && draggingIndex < localOrder.lastIndex) {
                                val from = draggingIndex
                                localOrder = localOrder.toMutableList()
                                    .apply { add(from + 1, removeAt(from)) }
                                draggingIndex = from + 1
                                dragOffset -= rowHeightPx
                            }
                            while (dragOffset < -threshold && draggingIndex > 0) {
                                val from = draggingIndex
                                localOrder = localOrder.toMutableList()
                                    .apply { add(from - 1, removeAt(from)) }
                                draggingIndex = from - 1
                                dragOffset += rowHeightPx
                            }
                        },
                        onDragEnd = {
                            if (draggingIndex >= 0 && localOrder != order) onReorder(localOrder)
                            draggingIndex = -1
                            dragOffset = 0f
                        },
                        onDragCancel = {
                            draggingIndex = -1
                            dragOffset = 0f
                            localOrder = order
                        }
                    )
                    if (index < localOrder.lastIndex) {
                        DividerLine(colors = colors, startPadding = 58.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NoteLine(colors = colors, text = stringResource(R.string.order_drag_hint))
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun OrderRow(
    colors: AppColors,
    index: Int,
    title: String,
    icon: ImageVector,
    tint: Color,
    editable: Boolean,
    dragging: Boolean,
    dragOffset: Float,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val rowShape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .zIndex(if (dragging) 2f else 0f)
            .graphicsLayer {
                translationY = dragOffset
                shadowElevation = if (dragging) 14.dp.toPx() else 0f
                shape = rowShape
                clip = false
            }
            .padding(horizontal = 4.dp)
            .clip(rowShape)
            .background(if (dragging) colors.surface else Color.Transparent)
            .then(
                if (dragging) Modifier.border(1.5.dp, colors.accent, rowShape) else Modifier
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconChip(
            icon = icon,
            tint = tint,
            colors = colors,
            size = 30.dp,
            iconSize = 16.dp,
            radius = 9.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = if (dragging) FontWeight.SemiBold else FontWeight.Normal,
                color = if (dragging) colors.accent else colors.textPrimary
            )
            if (dragging) {
                Text(
                    text = stringResource(R.string.order_dragging, index + 1),
                    fontSize = 9.sp,
                    color = colors.accent
                )
            }
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .pointerInput(editable, index) {
                    if (!editable) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDrag = { change, amount ->
                            change.consume()
                            onDrag(amount.y)
                        },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = stringResource(R.string.order_drag_handle),
                tint = if (dragging) colors.accent else if (editable) colors.textTertiary else colors.disabled,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

fun slotIcon(slot: String): ImageVector = when (slot) {
    "mobile" -> Icons.Rounded.SignalCellularAlt
    "wifi" -> Icons.Rounded.Wifi
    "bluetooth" -> Icons.Rounded.Bluetooth
    "mute" -> Icons.AutoMirrored.Rounded.VolumeOff
    "network_speed" -> Icons.Rounded.Speed
    "airplane" -> Icons.Rounded.AirplanemodeActive
    "hotspot" -> Icons.Rounded.WifiTethering
    "vpn" -> Icons.Rounded.VpnKey
    "volume" -> Icons.Rounded.VolumeUp
    "alarm_clock" -> Icons.Rounded.Alarm
    "location" -> Icons.Rounded.LocationOn
    "rotate" -> Icons.Rounded.ScreenRotation
    "nfc" -> Icons.Rounded.Nfc
    "logging" -> Icons.Rounded.BugReport
    "data_saver" -> Icons.Rounded.DataSaverOn
    "headset" -> Icons.Rounded.Headset
    "managed_profile" -> Icons.Rounded.WorkOutline
    "zen" -> Icons.Rounded.DoNotDisturbOn
    "nosim_all" -> Icons.Rounded.SimCardAlert
    "dynamic_info" -> Icons.Rounded.DynamicFeed
    else -> Icons.Rounded.Cast
}

private fun slotTint(slot: String): Color = when (slot) {
    "mobile", "network_speed", "bluetooth" -> Color(0xFF3B6BFF)
    "wifi", "location" -> Color(0xFF2FA4FF)
    "airplane", "rotate", "headset", "managed_profile" -> Color(0xFF7C5CFF)
    "hotspot", "alarm_clock", "nosim_all" -> Color(0xFFFF9F43)
    "vpn", "nfc", "data_saver" -> Color(0xFF18BFA3)
    "volume", "mute", "zen" -> Color(0xFFFF6B6B)
    "dynamic_info" -> Color(0xFFD45BFF)
    else -> Color(0xFF687080)
}

private fun slotTitle(slot: String): Int = when (slot) {
    "mobile" -> R.string.icon_mobile
    "wifi" -> R.string.icon_wifi
    "bluetooth" -> R.string.icon_bluetooth
    "mute" -> R.string.icon_mute
    "network_speed" -> R.string.icon_network_speed
    "airplane" -> R.string.icon_airplane
    "hotspot" -> R.string.icon_hotspot
    "vpn" -> R.string.icon_vpn
    "volume" -> R.string.icon_volume
    "alarm_clock" -> R.string.icon_alarm
    "location" -> R.string.icon_location
    "rotate" -> R.string.icon_rotate
    "nfc" -> R.string.icon_nfc
    "logging" -> R.string.icon_logging
    "data_saver" -> R.string.icon_data_saver
    "headset" -> R.string.icon_headset
    "managed_profile" -> R.string.icon_work_profile
    "zen" -> R.string.icon_zen
    "nosim_all" -> R.string.icon_no_sim
    "dynamic_info" -> R.string.icon_dynamic_info
    else -> R.string.icon_cast
}
