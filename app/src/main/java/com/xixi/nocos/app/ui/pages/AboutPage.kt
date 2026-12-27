package com.xixi.nocos.app.ui.pages

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.BuildConfig
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.ui.components.EntryDivider
import com.xixi.nocos.app.ui.components.EntryRow
import com.xixi.nocos.app.ui.components.InfoRow
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val REPO_URL = "https://github.com/Hidarihitomi/nonocos"
private const val RELEASES_API = "https://api.github.com/repos/Hidarihitomi/nonocos/releases/latest"

@Composable
fun AboutPage(detailedDiagnostics: Boolean, active: ActivationState.Active?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateSummary by rememberSaveable { mutableStateOf("从 GitHub 检查最新版本") }
    var showRelease by rememberSaveable { mutableStateOf(false) }
    val dark = CouiTheme.isDark
    Group {
        InfoRow("版本号", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Divider()
        EntryRow(
            title = "检查更新",
            summary = if (checking) "正在检查…" else updateSummary,
            icon = CouiIcons.Filled.AppUpdate,
            tint = Color.Unspecified,
            enabled = !checking,
            showArrow = false,
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
                if (checking) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        ) {
            if (!checking) {
                checking = true
                scope.launch {
                    val tag = withContext(Dispatchers.IO) { runCatching { latestTag() }.getOrNull() }
                    checking = false
                    updateSummary = when {
                        tag.isNullOrBlank() -> "检查失败，点击重试"
                        tag.trimStart('v', 'V') == BuildConfig.VERSION_NAME.substringBefore('-') -> "已是最新版本"
                        else -> {
                            showRelease = true
                            "GitHub 最新版本为 $tag"
                        }
                    }
                }
            }
        }
    }
    Group(title = "开源项目") {
        EntryRow("GitHub 仓库", "Hidarihitomi/nonocos", CouiIcons.Filled.BookOpen,
            if (dark) CouiColor.Night.GREEN else CouiColor.Day.GREEN) { openUrl(context, REPO_URL) }
        EntryDivider()
        EntryRow("COUI-Kit", "ItosEO · 界面组件与图标", CouiIcons.Filled.Grid) {
            openUrl(context, "https://github.com/ItosEO/COUI-Kit")
        }
    }
    if (detailedDiagnostics) {
        Group(title = "详细诊断信息") {
            InfoRow("应用进程", Application.getProcessName())
            Divider()
            InfoRow("构建类型", BuildConfig.BUILD_TYPE)
            Divider()
            InfoRow("系统版本", "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}")
            Divider()
            InfoRow("作用域应用", active?.let { "${it.scope.size} 个" } ?: "未连接")
            Divider()
            InfoRow("运行中的目标", active?.let { "${it.runningTargets} 个进程" } ?: "未连接")
        }
    }
    // 关闭时保留窗口与上一条版本说明，交由 COUI 播放退场动画。
    Dialog(
        visible = showRelease,
        title = "查看发布版本",
        message = "$updateSummary，当前版本为 ${BuildConfig.VERSION_NAME}。",
        onDismissRequest = { showRelease = false },
        dismissAction = CouiDialogAction("取消", { showRelease = false }),
        confirmAction = CouiDialogAction(
            text = "前往 GitHub",
            onClick = {
                showRelease = false
                openUrl(context, "$REPO_URL/releases/latest")
            },
            style = CouiButtonStyle.Primary,
            colors = CouiButtonDefaults.primaryColors().copy(content = CouiTheme.colorScheme.onAccent),
        ),
    )
}

private fun latestTag(): String {
    val connection = URL(RELEASES_API).openConnection() as HttpURLConnection
    return try {
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        JSONObject(body).getString("tag_name")
    } finally {
        connection.disconnect()
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "无法打开链接，请检查浏览器设置", Toast.LENGTH_SHORT).show() }
}
