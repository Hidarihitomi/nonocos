package com.xixi.nocos.app.ui.pages

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.ui.components.PageTitle

@Composable
fun SettingsPage(
    mode: ThemeMode,
    onModeChange: (ThemeMode) -> Unit,
    accentId: String,
    onAccentChange: (String) -> Unit,
    glassTopBar: Boolean,
    onGlassTopBarChange: (Boolean) -> Unit,
    showTargets: Boolean,
    onShowTargetsChange: (Boolean) -> Unit,
    detailedDiagnostics: Boolean,
    onDetailedDiagnosticsChange: (Boolean) -> Unit,
    activeScopeCount: Int,
    innerPadding: PaddingValues,
) {
    val colors = CouiPageDefaults.themeColors()
    var subpage by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = subpage != null) { subpage = null }

    AnimatedContent(
        targetState = subpage,
        transitionSpec = {
            val dir = if (targetState != null) 1 else -1
            (slideInHorizontally(tween(320)) { it / 3 * dir } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(320)) { -it / 3 * dir } + fadeOut(tween(200)))
        },
        label = "settings",
    ) { page ->
        Column(Modifier.fillMaxSize()) {
            if (page != null) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = innerPadding.calculateTopPadding() + 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                            .background(colors.summary.copy(alpha = 0.14f))
                            .clickable { subpage = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = colors.title,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    BasicText(
                        text = if (page == "theme") "外观与主题" else "关于 nonocos",
                        style = TextStyle(color = colors.title, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }
            val pagePadding = if (page == null) innerPadding else PaddingValues(bottom = innerPadding.calculateBottomPadding())
            when (page) {
                "theme" -> ThemePage(
                    mode = mode,
                    onModeChange = onModeChange,
                    accentId = accentId,
                    onAccentChange = onAccentChange,
                    glassTopBar = glassTopBar,
                    onGlassTopBarChange = onGlassTopBarChange,
                    showTargets = showTargets,
                    onShowTargetsChange = onShowTargetsChange,
                    detailedDiagnostics = detailedDiagnostics,
                    onDetailedDiagnosticsChange = onDetailedDiagnosticsChange,
                    innerPadding = pagePadding,
                )

                "about" -> AboutPage(
                    detailedDiagnostics = detailedDiagnostics,
                    activeScopeCount = activeScopeCount,
                    innerPadding = pagePadding,
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
                    contentPadding = innerPadding,
                ) {
                    item { PageTitle("设置") }
                    item {
                        Group(colors = colors) {
                            listOf(
                                Triple("theme", "外观与主题", "深浅模式、主题色与界面选项"),
                                Triple("about", "关于 nonocos", "版本信息与开源组件"),
                            ).forEachIndexed { index, (id, title, summary) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable { subpage = id }
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                                            .background(if (id == "theme") Color(0xFFD45BFF) else Color(0xFF3B6BFF)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (id == "theme") Icons.Rounded.Palette else Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(text = title, style = TextStyle(color = colors.title, fontSize = 17.sp, fontWeight = FontWeight.Medium))
                                        Spacer(Modifier.height(3.dp))
                                        BasicText(text = summary, style = TextStyle(color = colors.summary, fontSize = 13.sp))
                                    }
                                    Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.summary, modifier = Modifier.size(22.dp))
                                }
                                if (index == 0) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(start = 74.dp, end = 16.dp).height(0.6.dp).background(colors.summary.copy(alpha = 0.18f)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
