package com.xixi.nocos.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.R
import com.xixi.nocos.common.GameStartAnimationConfig
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.DesignCard
import com.xixi.nocos.ui.theme.LinkRow
import com.xixi.nocos.ui.theme.NoteLine
import com.xixi.nocos.ui.theme.SectionLabel
import com.xixi.nocos.ui.theme.ServiceBanner
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.ToggleRow

@Composable
fun GameStartAnimationScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    enabled: Boolean,
    isSaving: Boolean,
    onToggle: (Boolean) -> Unit,
    brightnessEnabled: Boolean,
    isSavingBrightness: Boolean,
    onToggleBrightness: (Boolean) -> Unit,
    spoofEnabled: Boolean,
    isSavingSpoof: Boolean,
    onSpoofToggle: (Boolean) -> Unit,
    onOpenSpoof: () -> Unit,
    onBack: () -> Unit
) {
    val isServiceConnected = serviceStatus == ServiceStatus.CONNECTED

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
            title = stringResource(R.string.module_game_start_animation_title),
            packageName = GameStartAnimationConfig.targetPackageName,
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (!isServiceConnected) {
            ServiceBanner(colors = colors, text = stringResource(R.string.game_start_animation_unavailable_tip))
            Spacer(modifier = Modifier.height(12.dp))
        }

        SectionLabel(colors = colors, text = stringResource(R.string.game_helper_section_animation))
        DesignCard(colors = colors) {
            Column {
                ToggleRow(
                    colors = colors,
                    icon = Icons.Rounded.AutoAwesome,
                    tint = Color(0xFF7C5CFF),
                    title = stringResource(R.string.game_start_animation_enable_title),
                    subtitle = stringResource(R.string.game_start_animation_enable_desc),
                    checked = enabled,
                    enabled = isServiceConnected && !isSaving,
                    onCheckedChange = onToggle,
                    showDivider = false
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        SectionLabel(colors = colors, text = stringResource(R.string.game_helper_section_spoof))
        DesignCard(colors = colors) {
            Column {
                ToggleRow(
                    colors = colors,
                    icon = Icons.Rounded.SportsEsports,
                    tint = Color(0xFF3B6BFF),
                    title = stringResource(R.string.module_cosa_title),
                    subtitle = stringResource(R.string.spoof_enable_desc),
                    checked = spoofEnabled,
                    enabled = isServiceConnected && !isSavingSpoof,
                    onCheckedChange = onSpoofToggle,
                    showDivider = spoofEnabled
                )
                if (spoofEnabled) {
                    LinkRow(
                        colors = colors,
                        icon = Icons.Rounded.SportsEsports,
                        tint = Color(0xFFD45BFF),
                        title = stringResource(R.string.spoof_entry_title),
                        subtitle = stringResource(R.string.spoof_prjname_title),
                        onClick = onOpenSpoof
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        SectionLabel(colors = colors, text = stringResource(R.string.game_helper_section_brightness))
        DesignCard(colors = colors) {
            ToggleRow(
                colors = colors,
                icon = Icons.Rounded.AutoAwesome,
                tint = Color(0xFF7C5CFF),
                title = stringResource(R.string.game_brightness_enable_title),
                subtitle = stringResource(R.string.game_brightness_enable_desc),
                checked = brightnessEnabled,
                enabled = isServiceConnected && !isSavingBrightness,
                onCheckedChange = onToggleBrightness,
                showDivider = false
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        NoteLine(colors = colors, text = stringResource(R.string.game_brightness_saved_tip))
        Spacer(modifier = Modifier.height(40.dp))
    }
}
