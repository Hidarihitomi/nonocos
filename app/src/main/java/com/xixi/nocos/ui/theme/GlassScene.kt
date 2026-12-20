// Adapted from Mangi-11/Eta (GPL-3.0): AgentAppTheme.kt and GlassBackdrop.kt.
// Source: https://github.com/Mangi-11/Eta
package com.xixi.nocos.ui.theme

import android.os.Build
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference

// No blur/glass types in this file or its signatures: API 27 never loads their implementation.
@Composable
internal fun GlassSceneHost(surfaceColor: Color, content: @Composable () -> Unit) {
    if (Build.VERSION.SDK_INT >= 33) {
        Api33GlassSceneHost(surfaceColor, content)
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0),
        ) { content() }
    }
}

@Composable
internal fun SceneDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
) {
    if (Build.VERSION.SDK_INT >= 33) {
        Api33SceneDropdownPreference(title, items, selectedIndex, onSelectedIndexChange)
    } else {
        OverlayDropdownPreference(
            title = title,
            items = items,
            selectedIndex = selectedIndex,
            onSelectedIndexChange = onSelectedIndexChange,
        )
    }
}
