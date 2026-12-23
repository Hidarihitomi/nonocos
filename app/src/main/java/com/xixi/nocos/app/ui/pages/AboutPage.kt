package com.xixi.nocos.app.ui.pages

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.xixi.nocos.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val REPO_URL = "https://github.com/Hidarihitomi/nonocos"
private const val RELEASES_API = "https://api.github.com/repos/Hidarihitomi/nonocos/releases/latest"

@Composable
fun AboutPage(
    detailedDiagnostics: Boolean,
    activeScopeCount: Int,
    innerPadding: PaddingValues,
) {
    val colors = CouiPageDefaults.themeColors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateSummary by remember { mutableStateOf("从 GitHub 检查最新版本") }

    fun checkUpdate() {
        if (checking) return
        checking = true
        updateSummary = "正在检查…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = URL(RELEASES_API).openConnection() as HttpURLConnection
                    conn.setRequestProperty("Accept", "application/vnd.github+json")
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    val body = conn.inputStream.bufferedReader().readText()
                    val json = JSONObject(body)
                    json.optString("tag_name") to json.optString("html_url")
                }
            }
            checking = false
            result.onSuccess { (tag, url) ->
                val latest = tag.trimStart('v')
                val current = BuildConfig.VERSION_NAME.substringBefore('-')
                if (latest.isNotBlank() && latest != current) {
                    updateSummary = "发现新版本 $tag，点击前往下载"
                    Toast.makeText(context, "发现新版本 $tag", Toast.LENGTH_SHORT).show()
                    if (url.isNotBlank()) openUrl(context, url)
                } else {
                    updateSummary = "已是最新版本"
                    Toast.makeText(context, "已是最新版本", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                updateSummary = "检查失败，点击重试"
                Toast.makeText(context, "检查更新失败，请检查网络", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
        contentPadding = innerPadding,
    ) {
        item { Spacer(Modifier.height(6.dp)) }
        item {
            Group(colors = colors) {
                AboutRow(
                    icon = Icons.Rounded.Info,
                    tint = Color(0xFF3B6BFF),
                    title = "版本号",
                    summary = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    showChevron = false,
                    onClick = null,
                )
                AboutDivider()
                AboutRow(
                    icon = Icons.Rounded.SystemUpdate,
                    tint = Color(0xFF18BFA3),
                    title = "检查更新",
                    summary = updateSummary,
                    showChevron = true,
                    onClick = { checkUpdate() },
                )
                AboutDivider()
                AboutRow(
                    icon = Icons.Rounded.Code,
                    tint = Color(0xFF7C5CFF),
                    title = "GitHub 仓库",
                    summary = "github.com/Hidarihitomi/nonocos",
                    showChevron = true,
                    onClick = { openUrl(context, REPO_URL) },
                )
            }
        }
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    summary: String,
    showChevron: Boolean,
    onClick: (() -> Unit)?,
) {
    val colors = CouiPageDefaults.themeColors()
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(text = title, style = TextStyle(color = colors.title, fontSize = 17.sp, fontWeight = FontWeight.Medium))
            Spacer(Modifier.height(3.dp))
            BasicText(text = summary, style = TextStyle(color = colors.summary, fontSize = 13.sp))
        }
        if (showChevron) {
            Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.summary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun AboutDivider() {
    val colors = CouiPageDefaults.themeColors()
    Box(
        modifier = Modifier.fillMaxWidth().padding(start = 74.dp, end = 16.dp)
            .height(0.6.dp).background(colors.summary.copy(alpha = 0.18f)),
    )
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: Exception) {
    }
}
