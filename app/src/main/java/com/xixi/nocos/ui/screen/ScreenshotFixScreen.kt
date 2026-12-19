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
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.R
import com.xixi.nocos.common.ScreenshotFixConfig
import com.xixi.nocos.common.ScreenRecorderConfig
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.SectionLabel
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.SettingSwitchRow
import com.xixi.nocos.ui.theme.SolidCard

@Composable
fun ScreenshotFixScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    enabled: Boolean,
    isSaving: Boolean,
    onToggle: (Boolean) -> Unit,
    recorderEnabled: Boolean,
    isSavingRecorder: Boolean,
    onRecorderToggle: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val isServiceConnected = serviceStatus == ServiceStatus.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        ModuleDetailHeader(
            colors = colors,
            title = stringResource(R.string.module_screenshot_title),
            packageName = ScreenshotFixConfig.targetPackageName + " · " + ScreenRecorderConfig.targetPackageName,
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(24.dp))

        SectionLabel(colors = colors, text = stringResource(R.string.screenshot_section_area))
        SolidCard(colors) {
            Column(modifier = Modifier.padding(20.dp)) {
                SettingSwitchRow(
                    colors = colors,
                    icon = Icons.Rounded.Screenshot,
                    title = stringResource(R.string.screenshot_fix_enable_title),
                    description = stringResource(R.string.screenshot_fix_enable_desc),
                    checked = enabled,
                    enabled = isServiceConnected && !isSaving,
                    onCheckedChange = onToggle
                )

                if (!isServiceConnected) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.screenshot_fix_unavailable_tip),
                        fontSize = 13.sp,
                        color = colors.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        SectionLabel(colors = colors, text = stringResource(R.string.recorder_section))
        SolidCard(colors) {
            Column(modifier = Modifier.padding(20.dp)) {
                SettingSwitchRow(
                    colors = colors,
                    icon = Icons.Rounded.Videocam,
                    title = stringResource(R.string.recorder_enable_title),
                    description = stringResource(R.string.recorder_enable_desc),
                    checked = recorderEnabled,
                    enabled = isServiceConnected && !isSavingRecorder,
                    onCheckedChange = onRecorderToggle
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}
