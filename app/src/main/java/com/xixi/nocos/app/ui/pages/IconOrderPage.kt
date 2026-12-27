package com.xixi.nocos.app.ui.pages

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.activation.ActivationRepository
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.ui.components.ActionButton
import com.xixi.nocos.app.ui.components.ExpandableEntry
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.common.OrderRules

private val orderLabels = mapOf(
    "logging" to "日志／调试", "hotspot" to "热点", "data_saver" to "流量节省", "cast" to "投屏",
    "vpn" to "VPN", "nfc" to "NFC", "headset" to "耳机", "alarm_clock" to "闹钟",
    "volume" to "声音模式", "bluetooth" to "蓝牙", "location" to "定位", "rotate" to "旋转锁定",
    "managed_profile" to "工作资料", "mute" to "静音", "network_speed" to "网速",
    "zen" to "勿扰模式", "mobile" to "移动信号", "nosim_all" to "无 SIM 卡", "wifi" to "Wi-Fi",
    "dynamic_info" to "动态信息", "airplane" to "飞行模式",
)

@Composable
internal fun OrderSettingsEntry(visible: Boolean, onClick: () -> Unit) {
    ExpandableEntry(visible, "排序设置", "系统图标（从前到后）", onClick)
}

@Composable
internal fun IconOrderPage(activation: ActivationState) {
    val context = LocalContext.current
    val prefs = remember(activation) {
        if (activation is ActivationState.Active) ActivationRepository.instance.remotePreferences(OrderConfig.remotePrefsGroup)
        else null
    }
    var saved by remember(prefs) { mutableStateOf(OrderRules.parse(prefs?.getString(OrderConfig.prefsKeyOrder, ""))) }
    fun save(order: List<String>): Boolean {
        val ok = prefs?.edit()?.putString(OrderConfig.prefsKeyOrder, OrderRules.encode(order))?.commit() == true
        if (ok) saved = order else Toast.makeText(context, "保存失败，请稍后重试", Toast.LENGTH_SHORT).show()
        return ok
    }
    Group(
        title = "系统图标（从前到后）",
        footer = "长按右侧手柄上下拖动，松手后自动保存。系统界面下次启动时生效。",
    ) {
        OrderRows(saved, enabled = prefs != null, onSave = ::save)
    }
    ActionButton(
        "还原默认顺序", Modifier.fillMaxWidth().padding(16.dp),
        primary = false, enabled = prefs != null,
    ) {
        if (save(OrderConfig.defaultOrder)) Toast.makeText(context, "已保存", Toast.LENGTH_SHORT).show()
    }
}

private fun List<String>.move(from: Int, to: Int): List<String> = toMutableList().apply {
    add(to, removeAt(from))
}

@Composable
internal fun OrderRows(saved: List<String>, enabled: Boolean, onSave: (List<String>) -> Boolean) {
    val scheme = CouiTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val heights = remember { mutableStateMapOf<String, Int>() }
    val save by rememberUpdatedState(onSave)
    var order by remember(saved, enabled) { mutableStateOf(saved) }
    var moving by remember(saved, enabled) { mutableStateOf<String?>(null) }
    var dragTop by remember { mutableFloatStateOf(0f) }
    val measured = order.all { it in heights }
    var nextTop = 0f
    order.forEachIndexed { index, slot ->
        val rowTop = nextTop
        nextTop += heights[slot] ?: 0
        // 让手柄的输入节点随图标移动，跨行时不会因换位被销毁。
        key(slot) {
            val dragging = moving == slot
            val canDrag = enabled && measured && (moving == null || dragging)
            // 按每行的实测高度计算绝对位置，首次测量时直接就位。
            var position by remember(measured) { mutableStateOf(Animatable(rowTop)) }
            LaunchedEffect(position, rowTop, dragging) {
                if (!dragging && position.value != rowTop) {
                    position.animateTo(rowTop, spring(dampingRatio = 0.9f, stiffness = 560f))
                }
            }
            val lift by animateFloatAsState(if (dragging) 1f else 0f, tween(150), label = "orderLift")
            Item(
                modifier = Modifier
                    .onSizeChanged { heights[slot] = it.height }
                    .zIndex(if (dragging) 2f else lift)
                    .graphicsLayer { translationY = (if (dragging) dragTop else position.value) - rowTop }
                    .background(scheme.accent.copy(alpha = 0.14f * lift))
                    .semantics(mergeDescendants = true) {
                        if (enabled) customActions = buildList {
                            if (index > 0) add(CustomAccessibilityAction("上移") { onSave(order.move(index, index - 1)) })
                            if (index < order.lastIndex) add(CustomAccessibilityAction("下移") { onSave(order.move(index, index + 1)) })
                        }
                    },
                contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                title = { Text(text = "${index + 1}. ${orderLabels[slot] ?: slot}", kind = CouiTextKind.ItemTitle) },
                trailing = {
                    Box(
                        Modifier.size(48.dp).pointerInput(slot, canDrag, saved) {
                            if (!canDrag) return@pointerInput
                            fun release(commit: Boolean) {
                                if (moving != slot) return
                                // 松手、取消和保存失败均从手指最后的位置开始归位。
                                position = Animatable(dragTop)
                                if (!commit || (order != saved && !save(order))) order = saved
                                moving = null
                            }
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    moving = slot
                                    dragTop = position.value
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragCancel = { release(commit = false) },
                                onDragEnd = { release(commit = true) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragTop += amount.y
                                    var from = order.indexOf(slot)
                                    var offset = dragTop
                                    for (i in 0 until from) offset -= heights.getValue(order[i])
                                    while (true) {
                                        val direction = if (offset > 0f) 1 else -1
                                        val to = from + direction
                                        val neighbor = order.getOrNull(to) ?: break
                                        val distance = heights[neighbor] ?: break
                                        if (distance <= 0 || offset * direction <= distance / 2f) break
                                        order = order.move(from, to)
                                        offset -= distance * direction
                                        from = to
                                    }
                                },
                            )
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Modifier.size(22.dp), imageVector = CouiIcons.Filled.ListFilter,
                            contentDescription = null, tint = if (enabled) scheme.onSurfaceVariant else scheme.outlineVariant)
                    }
                },
            )
        }
    }
}
