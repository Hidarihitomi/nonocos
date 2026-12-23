package com.xixi.nocos.app.ui.pages

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.BuildConfig
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.ui.components.InfoRow
import com.xixi.nocos.app.ui.components.NoteRow
import com.xixi.nocos.app.ui.components.PageTitle
import androidx.compose.foundation.layout.PaddingValues

@Composable
fun HomePage(
    state: ActivationState,
    showTargets: Boolean,
    onRefresh: () -> Unit,
    onOpenLsposed: () -> Unit,
    innerPadding: PaddingValues,
) {
    val colors = CouiPageDefaults.themeColors()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .consumeWindowInsets(innerPadding),
        contentPadding = innerPadding,
    ) {
        item {
            PageTitle("nonocos")
            ActivationHero(state = state)
        }
        if (state !is ActivationState.Active) item {
            ActionRow(
                active = state is ActivationState.Active,
                onRefresh = onRefresh,
                onOpenLsposed = onOpenLsposed,
            )
        }
        if (state !is ActivationState.Active) {
            item {
                Group(
                    title = "启用步骤",
                    footer = "以 LSPosed 服务连接作为激活依据。",
                    colors = colors,
                ) {
                    NoteRow(
                        title = "1 · 启用模块",
                        summary = "在 LSPosed 的模块列表中找到「nonocos」并打开开关，然后重启本应用。",
                    )
                    Divider()
                    NoteRow(
                        title = "2 · 勾选作用域",
                        summary = "作用域为静态推荐列表，启用时按推荐勾选即可。",
                    )
                    Divider()
                    NoteRow(
                        title = "3 · 重新打开",
                        summary = "模块启用后强制停止本应用再打开，框架服务会重新下发连接。",
                    )
                }
            }
        }
        item {
            StatusGroup(state = state, showTargets = showTargets)
        }
        if (state is ActivationState.Active && state.scope.isEmpty()) {
            item {
                Group(title = "作用域提醒", colors = colors) {
                    NoteRow(
                        title = "还没有选择目标应用",
                        summary = "在 LSPosed 中为「nonocos」勾选推荐作用域后，这里会显示作用域与运行中的目标进程。",
                    )
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ActivationHero(state: ActivationState) {
    val dark = CouiTheme.isDark
    val scheme = CouiTheme.colorScheme
    val checking = state is ActivationState.Checking
    val active = state is ActivationState.Active
    val targetColor = when {
        checking -> if (dark) CouiColor.Night.ORANGE else CouiColor.Day.ORANGE
        active -> if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN
        else -> if (dark) CouiColor.Night.RED else CouiColor.Day.RED
    }
    val accent by animateColorAsState(targetValue = targetColor, animationSpec = tween(420), label = "statusAccent")
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), scheme.card)))
            .border(1.dp, accent.copy(alpha = 0.32f), shape)
            .padding(horizontal = 22.dp, vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape).background(scheme.card),
            contentAlignment = Alignment.Center,
        ) {
            when {
                checking -> {
                    val transition = rememberInfiniteTransition(label = "checking")
                    val angle by transition.animateFloat(
                        initialValue = 0f, targetValue = 360f,
                        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                        label = "checkingAngle",
                    )
                    Icon(modifier = Modifier.size(34.dp).rotate(angle), imageVector = Icons.Rounded.Refresh, contentDescription = null, tint = accent)
                }
                active -> Icon(modifier = Modifier.size(36.dp), imageVector = Icons.Rounded.CheckCircle, contentDescription = null, tint = accent)
                else -> Icon(modifier = Modifier.size(36.dp), imageVector = Icons.Rounded.Warning, contentDescription = null, tint = accent)
            }
        }
        Spacer(Modifier.size(18.dp))
        Column {
            androidx.compose.foundation.text.BasicText(
                text = when (state) {
                    ActivationState.Checking -> "正在检测"
                    ActivationState.Inactive -> "模块未激活"
                    is ActivationState.Active -> "模块已激活"
                },
                style = androidx.compose.ui.text.TextStyle(
                    color = scheme.onSurface,
                    fontSize = 25.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                ),
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
                Text(
                    text = when (state) {
                        ActivationState.Checking -> "正在连接 LSPosed 服务…"
                        ActivationState.Inactive -> "尚未连接到 Xposed 框架"
                        is ActivationState.Active -> "${state.frameworkName} 已连接"
                    },
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.clip(CouiCapsuleShape).background(scheme.card).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(modifier = Modifier.size(14.dp), imageVector = Icons.Rounded.CheckCircle, contentDescription = null, tint = accent)
                Text(
                    text = when (state) {
                        ActivationState.Checking -> "正在检测框架服务"
                        ActivationState.Inactive -> "等待框架连接"
                        is ActivationState.Active -> "框架服务已连接"
                    },
                    kind = CouiTextKind.ItemSummary,
                    color = scheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    active: Boolean,
    onRefresh: () -> Unit,
    onOpenLsposed: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            modifier = Modifier.weight(1f),
            onClick = onRefresh,
            style = if (active) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
        ) {
            Icon(
                modifier = Modifier.size(18.dp),
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
            )
            Spacer(Modifier.size(6.dp))
            Text(text = "重新检测", kind = CouiTextKind.Button, maxLines = 1)
        }
        if (!active) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = onOpenLsposed,
                style = CouiButtonStyle.Primary,
            ) {
                Text(text = "打开 LSPosed", kind = CouiTextKind.Button, maxLines = 1)
            }
        }
    }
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
        footer = if (active == null) {
            "如果已在 LSPosed 中启用模块仍看到未激活，请强制停止本应用后重试。"
        } else {
            "作用域中的目标应用下次启动时会加载模块入口。"
        },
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

