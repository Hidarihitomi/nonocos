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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xixi.nocos.R
import com.xixi.nocos.ui.theme.AppColors
import com.xixi.nocos.ui.theme.DesignCard
import com.xixi.nocos.ui.theme.GradientButton
import com.xixi.nocos.ui.theme.NoteLine
import com.xixi.nocos.ui.theme.SectionLabel
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.isDarkTheme

@Composable
fun GameSpoofScreen(
    colors: AppColors,
    serviceStatus: ServiceStatus,
    currentValue: String,
    inputValue: String,
    onInputValueChange: (String) -> Unit,
    onSave: () -> Unit,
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
            title = stringResource(R.string.module_cosa_title),
            packageName = "com.oplus.games",
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 渐变头图
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF4B49F0), Color(0xFF9B5CF6))))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 1.dp.toPx())
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.height * 0.34f,
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    style = stroke
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.height * 0.52f,
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    style = stroke
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.height * 0.70f,
                    center = Offset(size.width * 0.88f, size.height * 0.86f),
                    style = stroke
                )
            }

            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (isServiceConnected) Color(0xFF8CF5C8) else Color.White.copy(alpha = 0.6f))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(
                                if (isServiceConnected) R.string.service_connected else R.string.service_disconnected
                            ),
                            fontSize = 9.5.sp,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.module_cosa_title),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = stringResource(R.string.spoof_enable_desc),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        DesignCard(colors = colors, radius = 24.dp) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(colors.success)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.spoof_prjname_effective, currentValue),
                        fontSize = 10.5.sp,
                        color = colors.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.spoof_prjname_title),
                    fontSize = 11.sp,
                    color = colors.textTertiary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.field)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputValue.isEmpty()) {
                        Text(
                            text = stringResource(R.string.spoof_prjname_title),
                            color = colors.textTertiary,
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = inputValue,
                        onValueChange = onInputValueChange,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = isServiceConnected,
                        modifier = Modifier.fillMaxWidth(),
                        cursorBrush = SolidColor(colors.accent)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.spoof_input_hint),
                    fontSize = 9.5.sp,
                    color = colors.textTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        GradientButton(
            text = stringResource(R.string.spoof_save_apply),
            colors = colors,
            enabled = isServiceConnected,
            onClick = onSave
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.accent.copy(alpha = if (colors.isDarkTheme) 0.12f else 0.08f))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.spoof_enable_saved_tip),
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                color = colors.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        SectionLabel(colors = colors, text = stringResource(R.string.spoof_about_title))
        DesignCard(colors = colors) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                AboutRow(
                    colors = colors,
                    title = stringResource(R.string.spoof_about_1_title),
                    desc = stringResource(R.string.spoof_about_1_desc)
                )
                AboutRow(
                    colors = colors,
                    title = stringResource(R.string.spoof_about_2_title),
                    desc = stringResource(R.string.spoof_about_2_desc)
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun AboutRow(colors: AppColors, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = colors.success,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = desc, fontSize = 10.sp, color = colors.textTertiary)
        }
    }
}
