package com.xixi.nocos.app.ui.pages

import android.content.SharedPreferences
import android.widget.Toast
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Footer
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.xixi.nocos.common.GameBrightnessConfig
import com.xixi.nocos.common.GameStartAnimationConfig
import com.xixi.nocos.common.KeyboardConfig
import com.xixi.nocos.common.LauncherMenuConfig
import com.xixi.nocos.common.MultiAppConfig
import com.xixi.nocos.common.NetworkConfig
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.common.OrderRules
import com.xixi.nocos.common.PermissionManagerConfig
import com.xixi.nocos.common.ScreenshotFixConfig
import com.xixi.nocos.common.ScreenRecorderConfig
import com.xixi.nocos.common.SpoofConfig
import com.xixi.nocos.common.ThemeVipConfig
import com.xixi.nocos.app.activation.ActivationRepository
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.ui.components.PageTitle
import com.xixi.nocos.app.ui.components.NoteRow
import com.xixi.nocos.app.ui.components.SwitchRow

private data class BoolItem(
    val group: String,
    val key: String,
    val title: String,
    val summary: String,
    val savedTip: String? = "已保存",
)

// 文案与保存提示逐字取自原项目 strings.xml
private val screenshotItems = listOf(
    BoolItem(ScreenshotFixConfig.remotePrefsGroup, ScreenshotFixConfig.prefsKeyEnabled, "三指截屏增强", "修改官方的三指截屏逻辑，使其更高效", "已保存，下次区域截屏时生效。"),
    BoolItem(ScreenshotFixConfig.remotePrefsGroup, ScreenRecorderConfig.prefsKeyEnabled, "录屏功能增强", "录屏流体云控制方式增加悬浮窗按钮", "已保存"),
)
private val launcherItems = listOf(
    BoolItem(LauncherMenuConfig.remotePrefsGroup, LauncherMenuConfig.prefsKeyEnabled, "二级菜单平铺", "长按图标时，把「更多功能」里的项目直接展开到一级菜单。", "已保存，下次打开长按菜单时生效。"),
    BoolItem(LauncherMenuConfig.remotePrefsGroup, LauncherMenuConfig.prefsKeyHideClearAll, "隐藏清理按键", "最近任务底部的「清理」按键不再显示，内存信息保留。", "已保存，下次打开最近任务时生效。"),
)
private val themeItems = listOf(
    BoolItem(ThemeVipConfig.remotePrefsGroup, ThemeVipConfig.prefsKeyEnabled, "解锁部分 VIP 功能", "解锁客户端部分会员功能并保留试用资源，实际效果因资源而异。", "已保存，下次查询功能或打开页面时生效。"),
)
private val gameItems = listOf(
    BoolItem(GameStartAnimationConfig.remotePrefsGroup, GameStartAnimationConfig.prefsKeyEnabled, "屏蔽风驰启动动画", "启动游戏时不再显示「一加风驰游戏内核」启动动画。修改后在下次启动游戏的相应查询时生效。", "已保存，下次启动游戏时生效。"),
    BoolItem(SpoofConfig.remotePrefsGroup, SpoofConfig.prefsKeyEnabled, "游戏云控伪装", "伪装系统机型代码，让云控按指定机型下发配置。", "已保存，下次查询机型代码时生效。"),
    BoolItem(GameBrightnessConfig.remotePrefsGroup, GameBrightnessConfig.prefsKeyEnabled, "游戏独立亮度", "恢复官方去掉的游戏独立亮度，需要打开游戏内亮度锁定", "已保存，下次进入游戏时生效。"),
)
private val keyboardBoolItems = listOf(
    BoolItem(KeyboardConfig.remotePrefsGroup, KeyboardConfig.prefsKeyMonet, "键盘莫奈配色", "采用系统壁纸取色，为键盘、按键和工具栏统一配色。", "已保存，下次弹出键盘时生效。"),
    BoolItem(KeyboardConfig.remotePrefsGroup, KeyboardConfig.prefsKeyMaterialUnlock, "解锁更多应用的键盘材质", "允许更多应用使用键盘原生模糊材质。", "已保存，下次弹出键盘时生效。"),
)
private val permissionItems = listOf(
    BoolItem(PermissionManagerConfig.remotePrefsGroup, PermissionManagerConfig.prefsKeyOldStartDialog, "旧版应用启动弹窗", "使用系统旧版的「允许应用启动」确认弹窗。", "已保存，下次打开启动弹窗时生效。"),
    BoolItem(PermissionManagerConfig.remotePrefsGroup, PermissionManagerConfig.prefsKeyAlwaysAllow, "始终允许应用启动", "把启动弹窗里的「允许 30 天」替换为「始终允许」。", "已保存，下次打开启动弹窗时生效。"),
    BoolItem(PermissionManagerConfig.remotePrefsGroup, PermissionManagerConfig.prefsKeyUnlockRestricted, "自动解除受限设置", "打开应用的权限管理页时，自动清除该应用的「受限设置」限制。", "已保存，下次打开权限页面时生效。"),
    BoolItem(PermissionManagerConfig.remotePrefsGroup, PermissionManagerConfig.prefsKeyDisableMalicious, "跳过恶意应用拦截", "跳过系统对「恶意应用」的启动拦截，仍保留正常的启动确认与权限检查。修改后需重启系统。", "已保存，重启手机后生效。"),
)
private val multiAppItems = listOf(
    BoolItem(MultiAppConfig.remotePrefsGroup, MultiAppConfig.prefsKeyUnlockApps, "解除分身应用限制", "允许为任意已安装应用创建分身，不再受系统白名单限制。修改后需重启系统。", "已保存，下次打开分身页面时生效；系统限制需重启手机后生效。"),
    BoolItem(MultiAppConfig.remotePrefsGroup, MultiAppConfig.prefsKeyExtendedSlots, "分身数量上限", "把每个应用可分身的数量上限提高到 10 个。", "已保存，重启手机后生效。"),
)
private val networkItems = listOf(
    BoolItem(OrderConfig.remotePrefsGroup, NetworkConfig.prefsKeyOnlyDataSim, "仅显示数据卡信号", "双卡仅显示数据卡信号"),
    BoolItem(OrderConfig.remotePrefsGroup, NetworkConfig.prefsKeyInternationalDisplay, "国际版网络显示规范", "使用国际版网络显示规范"),
    BoolItem(OrderConfig.remotePrefsGroup, NetworkConfig.prefsKeyHideRoaming, "隐藏移动信号漫游指示标", "隐藏信号旁的漫游标"),
    BoolItem(OrderConfig.remotePrefsGroup, NetworkConfig.prefsKeyHideActivity, "隐藏网络活动指示标", "隐藏上传下载指示标"),
    BoolItem(OrderConfig.remotePrefsGroup, NetworkConfig.prefsKeyHideDisconnectedBluetooth, "未连接蓝牙时隐藏蓝牙图标", "仅在连接后显示蓝牙图标"),
)
// 原版排序开关保存成功不弹提示
private val orderItem = BoolItem(OrderConfig.remotePrefsGroup, OrderConfig.prefsKeyEnabled, "状态栏图标排序", "打开后可自定义图标顺序", savedTip = null)

private val orderLabels = mapOf(
    "logging" to "日志／调试", "hotspot" to "热点", "data_saver" to "流量节省", "cast" to "投屏",
    "vpn" to "VPN", "nfc" to "NFC", "headset" to "耳机", "alarm_clock" to "闹钟",
    "volume" to "声音模式", "bluetooth" to "蓝牙", "location" to "定位", "rotate" to "旋转锁定",
    "managed_profile" to "工作资料", "mute" to "静音", "network_speed" to "网速",
    "zen" to "勿扰模式", "mobile" to "移动信号", "nosim_all" to "无 SIM 卡", "wifi" to "Wi-Fi",
    "dynamic_info" to "动态信息", "airplane" to "飞行模式",
)

private data class Category(val id: String, val title: String, val targetPackage: String, val icon: ImageVector, val tint: Color)

private val categories = listOf(
    Category("systemui", "系统界面", OrderConfig.targetPackageName, Icons.Rounded.Tune, Color(0xFF3B6BFF)),
    Category("screenshot", "截屏&录屏", ScreenshotFixConfig.targetPackageName + " · " + ScreenRecorderConfig.targetPackageName, Icons.Rounded.CropFree, Color(0xFFFF9F43)),
    Category("launcher", "桌面", LauncherMenuConfig.targetPackageName, Icons.Rounded.GridView, Color(0xFF4E8CFF)),
    Category("theme", "主题商店", ThemeVipConfig.targetPackageName, Icons.Rounded.Palette, Color(0xFFD45BFF)),
    Category("game", "游戏助手", GameStartAnimationConfig.targetPackageName, Icons.Rounded.SportsEsports, Color(0xFF7C5CFF)),
    Category("keyboard", "小布输入法", KeyboardConfig.targetPackageName, Icons.Rounded.Keyboard, Color(0xFF18BFA3)),
    Category("permission", "权限管理", PermissionManagerConfig.securityPermissionPackage, Icons.Rounded.VerifiedUser, Color(0xFFFF6B6B)),
    Category("multiapp", "应用分身", MultiAppConfig.targetPackageName, Icons.Rounded.ContentCopy, Color(0xFF2FA4FF)),
)

@Composable
fun FeaturesPage(innerPadding: PaddingValues) {
    val context = LocalContext.current
    val repository = ActivationRepository.instance
    val activation by repository.state.collectAsState()
    val connected = activation is ActivationState.Active
    val colors = CouiPageDefaults.themeColors()
    val bools = remember { mutableStateMapOf<String, Boolean>() }
    var spoofInput by remember { mutableStateOf(SpoofConfig.defaultFakePrjname) }
    var spoofSynced by remember { mutableStateOf(SpoofConfig.defaultFakePrjname) }
    var order by remember { mutableStateOf(OrderConfig.defaultOrder) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var subpage by rememberSaveable { mutableStateOf<String?>(null) }

    fun prefs(group: String): SharedPreferences? = repository.remotePreferences(group)
    fun id(item: BoolItem) = item.group + "/" + item.key
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    LaunchedEffect(activation) {
        (screenshotItems + launcherItems + themeItems + gameItems + keyboardBoolItems +
            permissionItems + multiAppItems + networkItems + orderItem).forEach { item ->
            bools[id(item)] = prefs(item.group)?.getBoolean(item.key, false) ?: false
        }
        val savedSpoof = prefs(SpoofConfig.remotePrefsGroup)
            ?.getString(SpoofConfig.prefsKeyFakePrjname, null)?.takeIf { it.isNotBlank() }
            ?: SpoofConfig.defaultFakePrjname
        // 原版：重连时保留未保存编辑，仅当输入为空或等于上次同步值才覆盖
        if (spoofInput.isBlank() || spoofInput == spoofSynced) spoofInput = savedSpoof
        spoofSynced = savedSpoof
        order = OrderRules.parse(prefs(OrderConfig.remotePrefsGroup)?.getString(OrderConfig.prefsKeyOrder, ""))
    }

    BackHandler(enabled = subpage != null) { subpage = null }
    BackHandler(enabled = subpage == null && category != null) { category = null }

    @Composable
    fun BoolGroup(title: String, items: List<BoolItem>, footer: String? = null) {
        Group(title = title, footer = footer, colors = colors) {
            items.forEach { item ->
                val oldDialog = bools[id(permissionItems[0])] == true
                val isAlwaysAllow = item.key == PermissionManagerConfig.prefsKeyAlwaysAllow
                SwitchRow(
                    icon = categories.firstOrNull { it.id == category }?.icon,
                    tint = categories.firstOrNull { it.id == category }?.tint ?: Color(0xFF3B6BFF),
                    title = item.title,
                    summary = if (isAlwaysAllow && oldDialog) "旧版弹窗本身已包含「始终允许」，此开关暂不生效。" else item.summary,
                    checked = bools[id(item)] ?: false,
                    enabled = connected && !(isAlwaysAllow && oldDialog),
                    onCheckedChange = { value ->
                        val p = prefs(item.group)
                        if (p == null) {
                            toast("Xposed Service 未连接，暂时无法保存")
                        } else if (p.edit().putBoolean(item.key, value).commit()) {
                            bools[id(item)] = value
                            item.savedTip?.let { toast(it) }
                        } else {
                            toast("保存失败，请稍后重试")
                        }
                    },
                )
            }
        }
    }

    @Composable
    fun EntryRow(title: String, summary: String, onClick: () -> Unit) {
        Item(
            onClick = onClick,
            title = { Text(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
            summary = { Text(text = summary, kind = CouiTextKind.ItemSummary, color = colors.summary) },
            trailing = { Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.summary, modifier = Modifier.size(22.dp)) },
        )
    }

    AnimatedContent(
        targetState = category to subpage,
        transitionSpec = {
            fun depth(state: Pair<String?, String?>) = when {
                state.second != null -> 2
                state.first != null -> 1
                else -> 0
            }
            val dir = if (depth(targetState) >= depth(initialState)) 1 else -1
            (slideInHorizontally(tween(320)) { it / 3 * dir } + fadeIn(tween(320))) togetherWith
                (slideOutHorizontally(tween(320)) { -it / 3 * dir } + fadeOut(tween(200)))
        },
        label = "features",
    ) { (pageCategory, pageSubpage) ->
    LazyColumn(
        modifier = Modifier.fillMaxSize().consumeWindowInsets(innerPadding),
        contentPadding = innerPadding,
    ) {
        if (pageCategory == null) {
            item { PageTitle("功能") }
        }
        if (!connected) {
            item {
                Group(title = "状态", colors = colors) {
                    if (activation is ActivationState.Checking) {
                        NoteRow(title = "等待连接", summary = "正在连接 Xposed Service…")
                    } else {
                        NoteRow(title = "模块未激活", summary = "Xposed Service 未连接，暂时无法修改")
                    }
                }
            }
        }
        if (pageCategory == null) {
            item {
                Group(colors = colors) {
                    categories.forEachIndexed { index, cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { category = cat.id }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(cat.tint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = cat.title,
                                    style = TextStyle(color = colors.title, fontSize = 17.sp, fontWeight = FontWeight.Medium),
                                )
                                Spacer(Modifier.height(3.dp))
                                BasicText(
                                    text = cat.targetPackage,
                                    style = TextStyle(color = colors.summary, fontSize = 13.sp),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.summary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (index < categories.lastIndex) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(start = 74.dp, end = 16.dp)
                                    .height(0.6.dp).background(colors.summary.copy(alpha = 0.18f)),
                            )
                        }
                    }
                }
            }
        } else {
            val cat = categories.first { it.id == pageCategory }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape)
                            .background(colors.summary.copy(alpha = 0.14f))
                            .clickable { if (pageSubpage != null) subpage = null else category = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = colors.title,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    }
                    Spacer(Modifier.height(14.dp))
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        BasicText(
                            text = when (pageSubpage) {
                                "spoof" -> "游戏云控伪装"
                                "order" -> "图标排序"
                                else -> cat.title
                            },
                            style = TextStyle(color = colors.title, fontSize = 30.sp, fontWeight = FontWeight.Bold),
                        )
                        BasicText(
                            text = when (pageSubpage) {
                                "spoof" -> SpoofConfig.targetPackageName
                                "order" -> "长按右侧手柄拖动，松手自动保存"
                                else -> cat.targetPackage
                            },
                            style = TextStyle(color = colors.summary, fontSize = 13.sp),
                        )
                    }
                }
            }
        }
        if (pageSubpage == "spoof") item {
            Group(title = "游戏云控伪装", colors = colors) {
                NoteRow(title = "伪装系统机型代码", summary = "让云控按指定机型下发配置。")
                NoteRow(title = "当前生效：$spoofSynced", summary = "输入机型代码")
                Item(
                    title = { Text(text = "机型代码", kind = CouiTextKind.ItemTitle, color = colors.title) },
                    summary = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        ) {
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(colors.summary.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                if (spoofInput.isEmpty()) {
                                    Text(text = "输入机型代码", kind = CouiTextKind.ItemSummary, color = colors.summary)
                                }
                                BasicTextField(
                                    value = spoofInput,
                                    onValueChange = { spoofInput = it },
                                    enabled = connected,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TextStyle(color = colors.title, fontSize = 16.sp),
                                    cursorBrush = SolidColor(colors.title),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Text(
                                text = "保存并应用",
                                kind = CouiTextKind.ItemTitle,
                                color = colors.title.copy(alpha = if (connected) 1f else 0.4f),
                                modifier = Modifier.clickable(enabled = connected) {
                                    val p = prefs(SpoofConfig.remotePrefsGroup)
                                    if (p == null) {
                                        toast("Xposed Service 未连接，暂时无法保存")
                                    } else {
                                        val v = spoofInput.trim()
                                        val ok = if (v.isEmpty()) p.edit().remove(SpoofConfig.prefsKeyFakePrjname).commit()
                                        else p.edit().putString(SpoofConfig.prefsKeyFakePrjname, v).commit()
                                        if (ok) {
                                            val effective = v.ifEmpty { SpoofConfig.defaultFakePrjname }
                                            spoofInput = effective
                                            spoofSynced = effective
                                            toast("已保存，下次查询机型代码时生效。")
                                        } else {
                                            toast("保存失败，请稍后重试")
                                        }
                                    }
                                }.padding(8.dp),
                            )
                        }
                    },
                )
            }
            Footer(text = "输入设备型号代码。配置变化只更新后续机型查询；已有云控缓存不会自动清除或重新下载")
            Group(title = "关于此功能", colors = colors) {
                NoteRow(title = "不影响系统运行", summary = "仅改动机型标识，不修改系统文件")
                NoteRow(title = "随时可恢复", summary = "清空输入并保存即可还原默认机型")
            }
        }
        if (pageSubpage == "order") item {
            val rowHeight = 52.dp
            val rowHeightPx = with(LocalDensity.current) { rowHeight.toPx() }
            var draggingSlot by remember { mutableStateOf<String?>(null) }
            var dragOffset by remember { mutableFloatStateOf(0f) }
            var orderAtDragStart by remember { mutableStateOf<List<String>>(emptyList()) }
            Group(title = "系统图标（从前到后）", footer = "长按右侧手柄并上下拖动即可调整顺序，松手后自动保存。", colors = colors) {
                order.forEachIndexed { index, slot ->
                    val dragging = draggingSlot == slot
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().height(rowHeight)
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (dragging) dragOffset else 0f
                                alpha = if (dragging) 0.85f else 1f
                            }
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = "${index + 1}. ${orderLabels[slot] ?: slot}",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "≡",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.summary.copy(alpha = if (connected) 1f else 0.4f),
                            modifier = Modifier
                                .alpha(if (connected) 1f else 0.4f)
                                .pointerInput(slot, connected) {
                                    if (!connected) return@pointerInput
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingSlot = slot
                                            dragOffset = 0f
                                            orderAtDragStart = order
                                        },
                                        onDragEnd = {
                                            val changed = order != orderAtDragStart
                                            draggingSlot = null
                                            dragOffset = 0f
                                            if (changed) {
                                                val ok = prefs(OrderConfig.remotePrefsGroup)?.edit()
                                                    ?.putString(OrderConfig.prefsKeyOrder, OrderRules.encode(order))?.commit() == true
                                                if (!ok) {
                                                    order = orderAtDragStart
                                                    toast("保存失败，请稍后重试")
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            order = orderAtDragStart
                                            draggingSlot = null
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount.y
                                            var idx = order.indexOf(slot)
                                            while (dragOffset > rowHeightPx && idx < order.lastIndex) {
                                                order = order.toMutableList().also {
                                                    val tmp = it[idx]; it[idx] = it[idx + 1]; it[idx + 1] = tmp
                                                }
                                                idx++
                                                dragOffset -= rowHeightPx
                                            }
                                            while (dragOffset < -rowHeightPx && idx > 0) {
                                                order = order.toMutableList().also {
                                                    val tmp = it[idx]; it[idx] = it[idx - 1]; it[idx - 1] = tmp
                                                }
                                                idx--
                                                dragOffset += rowHeightPx
                                            }
                                        },
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
                Item(
                    onClick = if (connected) ({
                        val ok = prefs(OrderConfig.remotePrefsGroup)?.edit()
                            ?.putString(OrderConfig.prefsKeyOrder, OrderRules.encode(OrderConfig.defaultOrder))?.commit() == true
                        if (ok) {
                            order = OrderConfig.defaultOrder
                            toast("已保存")
                        } else {
                            toast("保存失败，请稍后重试")
                        }
                    }) else null,
                    title = {
                        Text(
                            text = "还原默认顺序",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title.copy(alpha = if (connected) 1f else 0.4f),
                        )
                    },
                )
            }
            Footer(text = "排序作用于状态栏左侧的系统图标分组。修改后会在系统界面下次启动时生效，不会重启手机。")
        }
        if (pageSubpage == null && pageCategory == "screenshot") item { BoolGroup("区域截屏", screenshotItems.take(1)); BoolGroup("录屏", screenshotItems.drop(1)) }
        if (pageSubpage == null && pageCategory == "launcher") item { BoolGroup("桌面菜单", launcherItems.take(1)); BoolGroup("最近任务", launcherItems.drop(1)) }
        if (pageSubpage == null && pageCategory == "theme") item { BoolGroup("会员功能", themeItems) }
        if (pageSubpage == null && pageCategory == "game") item {
            BoolGroup("风驰启动动画", gameItems.take(1))
            Group(title = "游戏云控伪装", colors = colors) {
                val spoofItem = gameItems[1]
                SwitchRow(
                    title = spoofItem.title,
                    summary = spoofItem.summary,
                    checked = bools[id(spoofItem)] ?: false,
                    enabled = connected,
                    onCheckedChange = { value ->
                        val p = prefs(spoofItem.group)
                        if (p == null) toast("Xposed Service 未连接，暂时无法保存")
                        else if (p.edit().putBoolean(spoofItem.key, value).commit()) {
                            bools[id(spoofItem)] = value
                            toast("已保存，下次查询机型代码时生效。")
                        } else toast("保存失败，请稍后重试")
                    },
                )
                if (bools[id(spoofItem)] == true) {
                    EntryRow("云控伪装设置", "输入机型代码") { subpage = "spoof" }
                }
            }
            BoolGroup("游戏独立亮度", gameItems.drop(2))
            Footer(text = "已保存，下次进入游戏时生效。")
        }
        if (pageSubpage == null && pageCategory == "keyboard") item {
            BoolGroup("键盘配色", keyboardBoolItems.take(1)); BoolGroup("键盘材质", keyboardBoolItems.drop(1))
            Footer(text = "配置变化时更新缓存；下次弹出键盘仅在配置或主题环境变化时刷新。")
        }
        if (pageSubpage == null && pageCategory == "permission") item { BoolGroup("启动弹窗", permissionItems.take(1)); BoolGroup("启动授权", permissionItems.subList(1, 2)); BoolGroup("受限设置", permissionItems.subList(2, 3)); BoolGroup("安全拦截", permissionItems.drop(3)) }
        if (pageSubpage == null && pageCategory == "multiapp") item { BoolGroup("分身限制", multiAppItems.take(1)); BoolGroup("分身数量", multiAppItems.drop(1)) }
        if (pageSubpage == null && pageCategory == "systemui") item {
            Group(title = "图标排列", colors = colors) {
                SwitchRow(
                    title = orderItem.title,
                    summary = orderItem.summary,
                    checked = bools[id(orderItem)] ?: false,
                    enabled = connected,
                    onCheckedChange = { value ->
                        val p = prefs(orderItem.group)
                        if (p == null) toast("Xposed Service 未连接，暂时无法保存")
                        else if (p.edit().putBoolean(orderItem.key, value).commit()) {
                            bools[id(orderItem)] = value
                        } else toast("保存失败，请稍后重试")
                    },
                )
                if (bools[id(orderItem)] == true) {
                    EntryRow("排序设置", "系统图标（从前到后）") { subpage = "order" }
                }
            }
            BoolGroup("网络图标", networkItems)
            Footer(text = "开关在系统界面启动时读取，修改后下次启动生效，不会重启手机。")
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
    }
