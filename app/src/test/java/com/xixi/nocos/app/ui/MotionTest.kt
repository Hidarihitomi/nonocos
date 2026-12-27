package com.xixi.nocos.app.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.MainActivity
import com.xixi.nocos.app.activation.ActivationState
import com.xixi.nocos.app.ui.pages.HomePage
import com.xixi.nocos.app.ui.pages.OrderRows
import com.xixi.nocos.app.ui.pages.OrderSettingsEntry
import org.junit.Assert.assertEquals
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
class MotionTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tab(title: String) = ui.onNode(hasText(title) and hasClickAction()).performClick()
    private fun selected(title: String) = ui.onNode(hasText(title) and isSelected()).assertIsDisplayed()

    private fun pausedClock(block: () -> Unit) {
        ui.waitForIdle()
        ui.mainClock.autoAdvance = false
        try {
            block()
        } finally {
            ui.mainClock.autoAdvance = true
        }
        ui.waitForIdle()
    }

    // 手动时钟下先等待 Android 主线程提交状态，再从重组的第一帧计时。
    private fun advanceIntoTransition() {
        ui.waitForIdle()
        ui.mainClock.advanceTimeByFrame()
        ui.waitForIdle()
        ui.mainClock.advanceTimeBy(64)
    }

    @Test
    fun swipesAndTapsUseOneSelection() {
        val pager = ui.onNodeWithTag("main-pager")
        pager.performTouchInput { swipeLeft() }
        selected("功能")
        ui.onNodeWithText("系统界面").assertIsDisplayed()
        pager.performTouchInput { swipeLeft() }
        selected("设置")
        ui.onNodeWithText("外观与主题").assertIsDisplayed()
        pager.performTouchInput { swipeRight() }
        selected("功能")
        tab("主页")
        selected("主页")
        tab("设置")
        selected("设置")
    }

    @Test
    fun featureCallbacksFollowTheSelectedPageAfterSwipeAndReturn() {
        val pager = ui.onNodeWithTag("main-pager")
        pager.performTouchInput { swipeLeft() }
        ui.onNodeWithText("系统界面").performScrollTo().performClick()
        ui.onNodeWithText("状态栏图标排序").assertIsDisplayed()
        tab("设置")
        selected("设置")
        ui.onNodeWithText("外观与主题").performClick()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        selected("设置")
        tab("功能")
        ui.onNodeWithText("状态栏图标排序").assertIsDisplayed()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.onNodeWithText("截屏与录屏").performScrollTo().performClick()
        ui.onNodeWithText("三指截屏增强").assertIsDisplayed()
        tab("主页")
        tab("功能")
        ui.onNodeWithContentDescription("返回").performClick()
        ui.onNodeWithText("系统界面").assertIsDisplayed()
    }

    @Test
    fun switchingTabsPreservesFeatureScrollPosition() {
        tab("功能")
        val last = ui.onNodeWithText("应用分身")
        last.performScrollTo().assertIsDisplayed()
        val top = last.fetchSemanticsNode().positionInRoot.y
        tab("设置")
        selected("设置")
        tab("功能")
        last.assertIsDisplayed()
        assertEquals(top, last.fetchSemanticsNode().positionInRoot.y, 1f)
    }

    @Test
    fun titleMovesWithPagerAndNewTapInterruptsSlide() {
        val title = ui.onNodeWithText("nonocos")
        val start = title.fetchSemanticsNode().positionInRoot.x
        val bottom = ui.onNodeWithText("主页").fetchSemanticsNode().positionInRoot.y
        pausedClock {
            tab("功能")
            ui.mainClock.advanceTimeBy(96)
            val x = title.fetchSemanticsNode().positionInRoot.x
            assertTrue("Home title should slide off screen", x < start)
            assertEquals(bottom, ui.onNodeWithText("主页").fetchSemanticsNode().positionInRoot.y, 1f)
            tab("设置")
        }
        selected("设置")
        ui.onNodeWithText("外观与主题").assertIsDisplayed()
    }

    @Test
    fun cancelledBackKeepsFeatureDetailAndCommitReturnsOnce() {
        tab("功能")
        ui.onNodeWithText("系统界面").performScrollTo().performClick()
        ui.onNodeWithText("状态栏图标排序").assertIsDisplayed()
        fun partialSwipe() {
            ui.runOnIdle {
                ui.activity.onBackPressedDispatcher.apply {
                    dispatchOnBackStarted(BackEventCompat(0f, 300f, 0f, BackEventCompat.EDGE_LEFT))
                    dispatchOnBackProgressed(BackEventCompat(130f, 300f, 0.45f, BackEventCompat.EDGE_LEFT))
                }
            }
            ui.mainClock.advanceTimeBy(64)
        }
        partialSwipe()
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.dispatchOnBackCancelled() }
        ui.waitForIdle()
        ui.onNodeWithText("状态栏图标排序").assertIsDisplayed()
        partialSwipe()
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.waitForIdle()
        selected("功能")
        ui.onNodeWithText("截屏与录屏").assertIsDisplayed()
        ui.onNodeWithText("状态栏图标排序").assertDoesNotExist()
    }

    @Test
    fun fadingActionsDisableImmediately() {
        var taps = 0
        val state = mutableStateOf<ActivationState>(ActivationState.Inactive)
        ui.runOnUiThread {
            ui.activity.setContent {
                CouiTheme { Column { HomePage(state.value, true, { taps++ }, {}) } }
            }
        }
        ui.onNodeWithText("重新检测").assertIsDisplayed()
        pausedClock {
            ui.runOnIdle { state.value = ActivationState.Active("Test", "1", 102, listOf("item"), 1) }
            advanceIntoTransition()
            ui.onNodeWithText("模块已激活").assertExists()
            ui.onNodeWithText("重新检测").assertIsNotEnabled().performTouchInput { click() }
        }
        assertEquals(0, taps)
        ui.onNodeWithText("重新检测").assertDoesNotExist()
        ui.onNodeWithText("模块已激活").assertIsDisplayed()
    }

    @Test
    fun interruptedExpansionKeepsOnlyTheFinalAction() {
        val visible = mutableStateOf(true)
        var taps = 0
        ui.runOnUiThread {
            ui.activity.setContent {
                CouiTheme { Column { OrderSettingsEntry(visible.value) { taps++ } } }
            }
        }
        val entry = ui.onNodeWithText("排序设置")
        entry.assertIsDisplayed()
        pausedClock {
            ui.runOnIdle { visible.value = false }
            advanceIntoTransition()
            entry.assertIsNotEnabled().performTouchInput { click() }
            ui.runOnIdle { visible.value = true }
        }
        entry.assertIsDisplayed().performClick()
        assertEquals(1, taps)
        ui.runOnIdle { visible.value = false }
        entry.assertDoesNotExist()
    }

    @Test
    fun rapidAccentChangesKeepLastSelection() {
        tab("设置")
        ui.onNodeWithText("外观与主题").performClick()
        val green = ui.onNodeWithText("青翠绿")
        val purple = ui.onNodeWithText("罗兰紫")
        pausedClock {
            green.performClick()
            advanceIntoTransition()
            green.assertIsSelected()
            purple.performClick()
        }
        purple.assertIsSelected()
        ui.onNodeWithText("浅色").performClick()
        purple.assertIsSelected()
    }

    @Test
    fun cancellingDragRestoresPositionWithoutWriting() {
        var commits = 0
        ui.runOnUiThread {
            ui.activity.setContent {
                CouiTheme { Column { OrderRows(listOf("wifi", "vpn", "nfc"), true) { commits++; true } } }
            }
        }
        val wifi = ui.onNodeWithText("1. Wi-Fi")
        val start = wifi.fetchSemanticsNode().positionInRoot.y
        wifi.performTouchInput {
            val handle = Offset(width - 26f, centerY)
            down(handle)
            moveTo(handle, delayMillis = 650)
            moveBy(Offset(0f, height.toFloat()))
        }
        ui.onNodeWithText("2. Wi-Fi").assertExists()
        ui.onNodeWithText("2. Wi-Fi").performTouchInput { cancel() }
        ui.waitForIdle()
        assertEquals(0, commits)
        assertEquals(start, wifi.fetchSemanticsNode().positionInRoot.y, 1f)
        ui.onNodeWithText("2. VPN").assertExists()
    }
}
