package com.xixi.nocos.app.ui

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.MainActivity
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.data.SettingsStore
import com.xixi.nocos.app.ui.pages.HomePage
import com.xixi.nocos.app.ui.pages.OrderRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
class ModuleUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun click(text: String) = ui.onNodeWithText(text).performClick()
    private fun back() = ui.onNodeWithContentDescription("返回").performClick()

    @Test
    fun featureListScrollsAndReturnsToTabs() {
        click("功能")
        ui.onNodeWithText("系统界面").performScrollTo().performClick()
        ui.onNodeWithText("状态栏图标排序").assertExists()
        back()
        ui.onNodeWithText("应用分身").performScrollTo().assertExists()
        click("设置")
        ui.onNodeWithText("外观与主题").assertExists()
    }

    @Test
    fun appearanceAndDiagnosticsFollowStoredPreferences() {
        click("设置")
        click("关于 nonocos")
        ui.onNodeWithText("构建类型").assertDoesNotExist()
        back()
        click("外观与主题")
        click("深色")
        click("罗兰紫")
        ui.waitForIdle()
        assertEquals("purple", SettingsStore(ui.activity).accentId.value)
        ui.onNodeWithText("罗兰紫").assertIsSelected()
        ui.onNodeWithText("顶栏玻璃模糊").assertIsOn().performClick().assertIsOff()
        ui.onNodeWithText("显示作用域与运行目标").performClick()
        ui.onNodeWithText("详细诊断信息").performScrollTo().performClick().assertIsOn()
        back()
        click("关于 nonocos")
        ui.onNodeWithText("构建类型").assertExists()
        back()
        click("主页")
        ui.onNodeWithText("作用域应用").assertDoesNotExist()
        val restored = SettingsStore(ui.activity)
        assertEquals("dark", restored.themeMode.value.key)
        assertEquals("purple", restored.accentId.value)
        assertFalse(restored.glassTopBar.value)
        assertFalse(restored.showTargets.value)
        assertTrue(restored.detailedDiagnostics.value)
    }

    @Test
    fun homeReflectsFrameworkStateAndTargetCounts() {
        val state = mutableStateOf<ActivationState>(ActivationState.Checking)
        ui.runOnUiThread {
            ui.activity.setContent {
                CouiTheme {
                    Column { HomePage(state.value, showTargets = true, onRefresh = {}, onOpenLsposed = {}) }
                }
            }
        }
        ui.onNodeWithText("正在检测").assertExists()
        ui.runOnIdle { state.value = ActivationState.Inactive }
        ui.onNodeWithText("模块未激活").assertExists()
        ui.runOnIdle {
            state.value = ActivationState.Active("Test", "1.0", 102, listOf("one", "two"), 3)
        }
        ui.onNodeWithText("模块已激活").assertExists()
        ui.onNodeWithText("Test 已连接").assertExists()
        ui.onNodeWithText("2 个").assertExists()
        ui.onNodeWithText("3 个进程").assertExists()
        ui.onNodeWithText("重新检测").assertDoesNotExist()
    }

    @Test
    fun orderDragCommitsOnceAndRollsBackOnFailure() {
        val commits = mutableListOf<List<String>>()
        ui.runOnUiThread {
            ui.activity.setContent {
                var saved by remember { mutableStateOf(listOf("wifi", "vpn", "nfc")) }
                CouiTheme {
                    Column {
                        OrderRows(saved, enabled = true) { order ->
                            commits += order
                            val success = commits.size == 1
                            if (success) saved = order
                            success
                        }
                    }
                }
            }
        }
        fun moveDown(title: String) {
            ui.onNodeWithText(title).performTouchInput {
                val handle = Offset(width - 26f, centerY)
                down(handle)
                moveTo(handle, delayMillis = 650)
                moveBy(Offset(0f, height.toFloat()))
                up()
            }
            ui.waitForIdle()
        }
        moveDown("1. Wi-Fi")
        assertEquals(listOf(listOf("vpn", "wifi", "nfc")), commits)
        moveDown("2. Wi-Fi")
        assertEquals(2, commits.size)
        ui.onNodeWithText("2. Wi-Fi").assertExists()
        ui.onNodeWithText("3. NFC").assertExists()
    }
}
