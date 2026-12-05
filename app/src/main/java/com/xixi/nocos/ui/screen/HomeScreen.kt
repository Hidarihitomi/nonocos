package com.xixi.nocos.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.BuildConfig
import com.xixi.nocos.R
import com.xixi.nocos.common.ModuleId
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.BrandMark
import com.xixi.nocos.ui.theme.CircleBackButton
import com.xixi.nocos.ui.theme.DesignCard
import com.xixi.nocos.ui.theme.HeroChip
import com.xixi.nocos.ui.theme.HorizontalChipRow
import com.xixi.nocos.ui.theme.IconChip
import com.xixi.nocos.ui.theme.ProgressRing
import com.xixi.nocos.ui.theme.SectionLabel
import com.xixi.nocos.ui.theme.ServiceStatus

private data class HomeModule(
    val id: ModuleId,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val enabled: Boolean?
)

@Composable
fun HomeScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    screenshotEnabled: Boolean?,
    launcherMenuEnabled: Boolean?,
    themeVipEnabled: Boolean?,
    gameStartAnimationEnabled: Boolean?,
    keyboardEnabled: Boolean?,
    permissionEnabled: Boolean?,
    multiAppEnabled: Boolean?,
    systemUiEnabled: Boolean?,
    onOpenModule: (ModuleId) -> Unit
) {
    val modules = listOf(
        HomeModule(
            ModuleId.STATUS_BAR, R.string.module_systemui_title, R.string.desc_systemui,
            Icons.Rounded.Tune, Color(0xFF3B6BFF), systemUiEnabled
        ),
        HomeModule(
            ModuleId.SCREENSHOT_FIX, R.string.module_screenshot_title, R.string.desc_screenshot,
            Icons.Rounded.CropFree, Color(0xFFFF9F43), screenshotEnabled
        ),
        HomeModule(
            ModuleId.LAUNCHER_MENU, R.string.module_launcher_title, R.string.desc_launcher,
            Icons.Rounded.GridView, Color(0xFF4E8CFF), launcherMenuEnabled
        ),
        HomeModule(
            ModuleId.THEME_VIP, R.string.module_theme_title, R.string.desc_theme,
            Icons.Rounded.Palette, Color(0xFFD45BFF), themeVipEnabled
        ),
        HomeModule(
            ModuleId.GAME_START_ANIMATION, R.string.module_game_start_animation_title, R.string.desc_game,
            Icons.Rounded.SportsEsports, Color(0xFF7C5CFF), gameStartAnimationEnabled
        ),
        HomeModule(
            ModuleId.KEYBOARD, R.string.module_keyboard_title, R.string.desc_keyboard,
            Icons.Rounded.Keyboard, Color(0xFF18BFA3), keyboardEnabled
        ),
        HomeModule(
            ModuleId.PERMISSION_MANAGER, R.string.module_permission_title, R.string.desc_permission,
            Icons.Rounded.VerifiedUser, Color(0xFFFF6B6B), permissionEnabled
        ),
        HomeModule(
            ModuleId.MULTI_APP, R.string.module_multi_app_title, R.string.desc_multi_app,
            Icons.Rounded.ContentCopy, Color(0xFF2FA4FF), multiAppEnabled
        )
    )
    val activated = serviceStatus == ServiceStatus.CONNECTED
    val enabledModules = modules.filter { it.enabled == true }
    val enabledCount = enabledModules.size
    val progress = enabledCount / modules.size.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(colors = colors)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                fontSize = 10.sp,
                color = colors.textTertiary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.app_name),
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.home_subtitle),
            fontSize = 12.sp,
            color = colors.textSecondary
        )

        Spacer(modifier = Modifier.height(18.dp))

        HomeHero(
            colors = colors,
            activated = activated,
            enabledCount = enabledCount,
            total = modules.size,
            progress = progress,
            enabledModules = enabledModules
        )

        Spacer(modifier = Modifier.height(20.dp))

        SectionLabel(
            colors = colors,
            text = stringResource(R.string.home_all_modules),
            trailing = stringResource(R.string.home_module_count, modules.size)
        )

        modules.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { module ->
                    ModuleTile(
                        colors = colors,
                        module = module,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModule(module.id) }
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun HomeHero(
    colors: AppColors,
    activated: Boolean,
    enabledCount: Int,
    total: Int,
    progress: Float,
    enabledModules: List<HomeModule>
) {
    val heroBrush = Brush.linearGradient(listOf(Color(0xFF3B5DF5), Color(0xFF8257F2)))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(heroBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ringStroke = Stroke(width = 1.dp.toPx())
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.height * 0.62f,
                center = Offset(size.width * 0.94f, size.height * 0.78f),
                style = ringStroke
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.92f,
                center = Offset(size.width * 0.94f, size.height * 0.78f),
                style = ringStroke
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.height * 1.18f,
                center = Offset(size.width * 0.94f, size.height * 0.78f),
                style = ringStroke
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (activated) Color.White.copy(alpha = 0.97f)
                            else Color(0xFFFFE9C2).copy(alpha = 0.97f)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (activated) Icons.Rounded.VerifiedUser else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (activated) Color(0xFF16A34A) else Color(0xFFB45309),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(
                            if (activated) R.string.activation_state_active else R.string.activation_state_inactive
                        ),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (activated) Color(0xFF16A34A) else Color(0xFFB45309)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = if (activated) {
                        stringResource(R.string.home_enabled_count, enabledCount)
                    } else {
                        stringResource(R.string.home_service_offline)
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalChipRow {
                    when {
                        !activated -> HeroChip(
                            text = stringResource(R.string.home_service_offline_chip),
                            icon = Icons.Rounded.CloudOff
                        )
                        enabledModules.isEmpty() -> HeroChip(
                            text = stringResource(R.string.home_no_enabled)
                        )
                        else -> enabledModules.take(3).forEach { module ->
                            HeroChip(
                                text = stringResource(module.titleRes),
                                icon = module.icon
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            ProgressRing(
                progress = progress,
                label = "$enabledCount/$total"
            )
        }
    }
}

@Composable
private fun ModuleTile(
    colors: AppColors,
    module: HomeModule,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    DesignCard(
        colors = colors,
        modifier = modifier
            .height(112.dp)
            .clickable(onClick = onClick),
        radius = 20.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(14.dp)) {
                IconChip(
                    icon = module.icon,
                    tint = module.tint,
                    colors = colors,
                    size = 40.dp,
                    iconSize = 21.dp,
                    radius = 13.dp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(module.titleRes),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(module.descRes),
                    fontSize = 10.sp,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (module.enabled == true) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.success)
                )
            }
        }
    }
}

/** 详情页顶栏：返回 + 模块名。 */
@Composable
fun ModuleDetailHeader(
    colors: AppColors,
    title: String,
    packageName: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleBackButton(
            colors = colors,
            onClick = onBack,
            contentDescription = stringResource(R.string.module_back)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
    }
}
