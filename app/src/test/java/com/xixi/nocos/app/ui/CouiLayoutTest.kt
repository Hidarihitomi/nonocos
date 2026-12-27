package com.xixi.nocos.app.ui

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.MainActivity
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.theme.ThemeMode
import com.xixi.nocos.app.ui.components.InfoRow
import com.xixi.nocos.app.ui.components.SwitchRow
import com.xixi.nocos.app.ui.pages.HomePage
import com.xixi.nocos.app.ui.pages.ThemePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class CouiLayoutTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun panel(scale: Float = 1f, content: @Composable () -> Unit) {
        ui.runOnUiThread {
            ui.activity.setContent {
                val density = Density(LocalDensity.current.density, scale)
                CompositionLocalProvider(LocalDensity provides density) {
                    CouiTheme {
                        Column(Modifier.width(268.dp).verticalScroll(rememberScrollState())) { content() }
                    }
                }
            }
        }
    }

    @Test
    fun largeTextStacksHomeActionsWithUsableTouchTargets() {
        panel(1.6f) { HomePage(ActivationState.Inactive, true, {}, {}) }
        val refresh = ui.onNodeWithText("重新检测").assertIsDisplayed().getUnclippedBoundsInRoot()
        val open = ui.onNodeWithText("打开 LSPosed").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("Buttons $refresh, $open", open.top > refresh.bottom)
        assertTrue(refresh.bottom - refresh.top >= 48.dp && open.bottom - open.top >= 48.dp)
        assertEquals(refresh.left, open.left)
        assertEquals(refresh.right, open.right)
    }

    @Test
    fun largeTextUsesRadioRowsAndKeepsPaletteAndLastSwitchReachable() {
        panel(1.6f) {
            var mode by remember { mutableStateOf(ThemeMode.SYSTEM) }
            var accent by remember { mutableStateOf("coui") }
            var diagnostics by remember { mutableStateOf(false) }
            ThemePage(
                mode, { mode = it }, accent, { accent = it },
                glassTopBar = true, onGlassTopBarChange = {},
                showTargets = true, onShowTargetsChange = {},
                detailedDiagnostics = diagnostics, onDetailedDiagnosticsChange = { diagnostics = it },
            )
        }
        val dark = ui.onNodeWithText("深色").performScrollTo()
        dark.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        dark.performClick().assertIsSelected()
        ui.onNodeWithText("罗兰紫").performScrollTo().performClick().assertIsSelected()
        ui.onNodeWithText("详细诊断信息").performScrollTo().assertIsOff().performClick().assertIsOn()
    }

    @Test
    fun longValuesWrapBelowTitleButShortValuesStayInline() {
        // LEGACY 渲染器每个字符的宽度只有 1 px，使用超过内容区宽度的长进程名。
        val name = "com.example." + "longsegment.".repeat(18) + "worker"
        panel {
            Group {
                InfoRow("版本号", "1.2")
                InfoRow("应用进程", name)
            }
        }
        fun bounds(text: String) = ui.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(bounds("1.2").left > bounds("版本号").right)
        assertTrue(bounds(name).top >= bounds("应用进程").bottom)
        assertTrue(bounds(name).right <= 268.dp)
    }

    @Test
    fun largeTextScalesEvenAShortValueOnItsOwnLine() {
        panel(1.6f) { Group { InfoRow("应用进程", "com.example.worker") } }
        val title = ui.onNodeWithText("应用进程", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val value = ui.onNodeWithText("com.example.worker", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(value.top >= title.bottom)
        assertEquals(title.left, value.left)
    }

    @Test
    fun switchHasOneActionAndIgnoresTouchesWhenDisabled() {
        var writes = 0
        panel {
            var checked by remember { mutableStateOf(false) }
            SwitchRow("测试开关", "", checked, { checked = it; writes++ }, enabled = !checked)
        }
        ui.onAllNodes(isToggleable(), useUnmergedTree = true).assertCountEquals(1)
        val row = ui.onNode(hasText("测试开关") and isToggleable())
        row.assertIsOff().performTouchInput { click() }
        row.assertIsOn().assertIsNotEnabled().performTouchInput { click() }
        assertEquals(1, writes)
    }

    @Test
    fun switchDragCommitsOnceAndCancellationDoesNotCommit() {
        val writes = mutableListOf<Boolean>()
        panel {
            var checked by remember { mutableStateOf(false) }
            SwitchRow("拖动开关", "", checked, { checked = it; writes += it })
        }
        val row = ui.onNodeWithText("拖动开关")
        fun drag(abort: Boolean) {
            row.performTouchInput {
                val right = width - CouiPageDefaults.rowPadding.toPx()
                down(Offset(right - CouiSwitchDefaults.width.toPx() + 8.dp.toPx(), centerY))
                moveTo(Offset(right - 18.dp.toPx(), centerY), delayMillis = 32)
                moveTo(Offset(right - 4.dp.toPx(), centerY), delayMillis = 32)
            }
            // COUI 跟手和吸附弹簧由 Android 帧时钟驱动。先让滑块跟到手指位置，再松手。
            shadowOf(Looper.getMainLooper()).idleFor(400, TimeUnit.MILLISECONDS)
            row.performTouchInput { if (abort) cancel() else up() }
            shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS)
            ui.waitForIdle()
        }
        drag(abort = true)
        row.assertIsOff()
        assertTrue(writes.isEmpty())
        drag(abort = false)
        row.assertIsOn()
        assertEquals(listOf(true), writes)
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land")
    fun compactLandscapeCanScrollToLastFeatureAndReturn() {
        val header = ui.onNodeWithText("nonocos").getUnclippedBoundsInRoot()
        assertTrue("Compact title is too low: $header", header.bottom <= 96.dp)
        ui.onNodeWithText("功能").performClick()
        ui.onNodeWithText("应用分身").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("系统界面").performScrollTo().performClick()
        ui.onNodeWithText("状态栏图标排序").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithContentDescription("返回").performClick()
        ui.onNodeWithText("系统界面").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land")
    fun tabletHeaderAndBodyShareTheCenteredColumn() {
        val start = (1024.dp - 720.dp) / 2
        val title = ui.onNodeWithText("nonocos").getUnclippedBoundsInRoot()
        assertTrue("Title outside column: $title", title.left >= start && title.left < start + 48.dp)
        ui.onNodeWithText("设置").performClick()
        val row = ui.onNodeWithText("外观与主题").getUnclippedBoundsInRoot()
        assertTrue("Item outside column: $row", row.left >= start && row.right <= 1024.dp - start)
        ui.onNodeWithText("外观与主题").performClick()
        val back = ui.onNodeWithContentDescription("返回").getUnclippedBoundsInRoot()
        assertTrue("Back outside column: $back", back.left >= start && back.left < start + 48.dp)
    }
}
