package com.xixi.nocos.app.ui.pages

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.BuildConfig
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.ui.components.ActionButton
import com.xixi.nocos.app.ui.components.InfoRow
import com.xixi.nocos.app.ui.components.NoteRow

@Composable
fun HomePage(
    state: ActivationState,
    showTargets: Boolean,
    onRefresh: () -> Unit,
    onOpenLsposed: () -> Unit,
) {
    Group {
        ActivationStatus(state)
        if (state == ActivationState.Inactive || state is ActivationState.Active && state.scope.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionButton("重新检测", Modifier.weight(1f), primary = false, onClick = onRefresh)
                ActionButton("打开 LSPosed", Modifier.weight(1f), onClick = onOpenLsposed)
            }
        }
    }
    if (state == ActivationState.Inactive) {
        Group(title = "启用步骤") {
            NoteRow("1 · 启用模块", "在 LSPosed 的模块列表中打开「nonocos」开关。")
            Divider()
            NoteRow("2 · 勾选作用域", "根据需要勾选推荐的目标应用。")
            Divider()
            NoteRow("3 · 重新打开", "强制停止 nonocos 后再次打开，等待框架服务连接。")
        }
    } else if (state is ActivationState.Active && state.scope.isEmpty()) {
        Group(title = "作用域提醒") {
            NoteRow("还没有选择目标应用", "在 LSPosed 中为「nonocos」勾选推荐作用域。")
        }
    }
    StatusGroup(state, showTargets)
}

@Composable
private fun ActivationStatus(state: ActivationState) {
    val dark = CouiTheme.isDark
    val accent by animateColorAsState(
        when (state) {
            ActivationState.Checking -> CouiTheme.colorScheme.accent
            ActivationState.Inactive -> if (dark) CouiColor.Night.ORANGE else CouiColor.Day.ORANGE
            is ActivationState.Active -> if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
        },
        label = "activation",
    )
    val icon = when (state) {
        ActivationState.Checking -> CouiIcons.Filled.Radar
        ActivationState.Inactive -> CouiIcons.Filled.Info
        is ActivationState.Active -> CouiIcons.Filled.ShieldCheck
    }
    val title = when (state) {
        ActivationState.Checking -> "正在检测"
        ActivationState.Inactive -> "模块未激活"
        is ActivationState.Active -> "模块已激活"
    }
    val summary = when (state) {
        ActivationState.Checking -> "正在连接 LSPosed 服务…"
        ActivationState.Inactive -> "尚未连接到 Xposed 框架"
        is ActivationState.Active -> "${state.frameworkName} 已连接"
    }
    Item(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        contentPadding = PaddingValues(20.dp),
        iconSize = 52.dp,
        icon = {
            Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.13f), CircleShape), Alignment.Center) {
                Icon(Modifier.size(30.dp), imageVector = icon, contentDescription = null, tint = accent)
            }
        },
        title = { Text(text = title, kind = CouiTextKind.TopBar) },
        summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = CouiTheme.colorScheme.onSurfaceVariant) },
    )
}

@Composable
private fun StatusGroup(
    state: ActivationState,
    showTargets: Boolean,
) {
    val colors = CouiPageDefaults.themeColors()
    val active = state as? ActivationState.Active

    Group(
        title = "运行状态",
        footer = if (active != null) "作用域中的目标应用下次启动时会加载模块入口。" else null,
        colors = colors,
    ) {
        InfoRow(
            title = "框架",
            value = active?.frameworkName ?: if (state is ActivationState.Checking) "检测中…" else "未连接",
        )
        Divider()
        InfoRow(
            title = "框架版本",
            value = active?.let { listOf(it.frameworkVersion, "API ${it.apiVersion}").filter(String::isNotBlank).joinToString(" · ") }
                ?: "—",
        )
        if (showTargets) {
            Divider()
            InfoRow(
                title = "作用域应用",
                value = active?.let { "${it.scope.size} 个" } ?: "—",
            )
            Divider()
            InfoRow(
                title = "运行中的目标",
                value = active?.let { "${it.runningTargets} 个进程" } ?: "—",
            )
        }
        Divider()
        InfoRow(
            title = "设备系统",
            value = "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}",
        )
        Divider()
        InfoRow(
            title = "模块版本",
            value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        )
    }
}
