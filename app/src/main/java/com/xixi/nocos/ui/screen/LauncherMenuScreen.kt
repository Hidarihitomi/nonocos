package com.xixi.nocos.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.R
import com.xixi.nocos.common.LauncherMenuConfig
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.SectionLabel
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.SettingSwitchRow
import com.xixi.nocos.ui.theme.SolidCard

@Composable
fun LauncherMenuScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    enabled: Boolean,
    hideClearAll: Boolean,
    isSaving: Boolean,
    isSavingHideClearAll: Boolean,
    onToggle: (Boolean) -> Unit,
    onToggleHideClearAll: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val isServiceConnected = serviceStatus == ServiceStatus.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        ModuleDetailHeader(
            colors = colors,
            title = stringResource(R.string.module_launcher_title),
            packageName = LauncherMenuConfig.targetPackageName,
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (!isServiceConnected) {
            Text(
                text = stringResource(R.string.launcher_menu_unavailable_tip),
                fontSize = 13.sp,
                color = colors.error
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        SectionLabel(colors = colors, text = stringResource(R.string.launcher_section_menu))
        SolidCard(colors) {
            Column(modifier = Modifier.padding(20.dp)) {
                SettingSwitchRow(
                    colors = colors,
                    icon = Icons.Rounded.Apps,
                    title = stringResource(R.string.launcher_menu_enable_title),
                    description = stringResource(R.string.launcher_menu_enable_desc),
                    checked = enabled,
                    enabled = isServiceConnected && !isSaving,
                    onCheckedChange = onToggle
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SectionLabel(colors = colors, text = stringResource(R.string.launcher_section_recents))
        SolidCard(colors) {
            Column(modifier = Modifier.padding(20.dp)) {
                SettingSwitchRow(
                    colors = colors,
                    icon = Icons.Rounded.DeleteOutline,
                    title = stringResource(R.string.launcher_hide_clear_all_title),
                    description = stringResource(R.string.launcher_hide_clear_all_desc),
                    checked = hideClearAll,
                    enabled = isServiceConnected && !isSavingHideClearAll,
                    onCheckedChange = onToggleHideClearAll
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}
