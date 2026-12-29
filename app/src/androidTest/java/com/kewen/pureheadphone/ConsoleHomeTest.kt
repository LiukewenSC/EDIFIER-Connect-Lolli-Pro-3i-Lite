package com.kewen.pureheadphone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.AncTouchOption
import com.kewen.pureheadphone.protocol.DeviceState
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.protocol.TouchSetting
import com.kewen.pureheadphone.ui.ConsoleHome
import com.kewen.pureheadphone.ui.ConsoleTab
import com.kewen.pureheadphone.ui.ConsoleUiState
import com.kewen.pureheadphone.ui.TouchSettingsUiState
import com.kewen.pureheadphone.ui.components.ConsoleTabBar
import com.kewen.pureheadphone.ui.theme.ConsoleTheme
import com.kewen.pureheadphone.ui.touchFieldKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConsoleHomeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val touchValues = mapOf(
        "${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.ANC_MODE, 0x13),
        "${EarSide.LEFT}:${TouchGesture.TRIPLE_TAP}" to TouchSetting(TouchAction.PLAY_PAUSE),
        "${EarSide.LEFT}:${TouchGesture.LONG_PRESS}" to TouchSetting(TouchAction.NEXT),
        "${EarSide.RIGHT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.PLAY_PAUSE),
        "${EarSide.RIGHT}:${TouchGesture.TRIPLE_TAP}" to TouchSetting(TouchAction.VOICE_ASSISTANT),
        "${EarSide.RIGHT}:${TouchGesture.LONG_PRESS}" to TouchSetting(TouchAction.SCENE_MODE),
    )

    private val controlState = ConsoleUiState(
        battery = DeviceState(73, 66, null),
        anc = AncMode.DEEP,
        eq = EqPreset.CLASSIC,
        ldac = LdacOption.OFF,
        scene = SceneMode.MUSIC,
        busy = false,
        syncedAtLabel = "17:00",
    )

    private val touchState = TouchSettingsUiState(
        values = touchValues,
        busy = false,
        ready = true,
        syncedAtLabel = "17:00",
    )

    private fun setHome(
        initialTab: ConsoleTab = ConsoleTab.Control,
        initialSheetKey: String? = null,
        state: TouchSettingsUiState = touchState,
        tabs: MutableList<ConsoleTab> = mutableListOf(),
        opens: MutableList<Pair<EarSide, TouchGesture>> = mutableListOf(),
        dismisses: MutableList<Boolean> = mutableListOf(),
        picks: MutableList<Triple<EarSide, TouchGesture, TouchAction>> = mutableListOf(),
        ancSubPicks: MutableList<Triple<EarSide, TouchGesture, AncTouchOption>> = mutableListOf(),
        ancClicks: MutableList<AncMode> = mutableListOf(),
    ) {
        composeRule.setContent {
            var tab by remember { mutableStateOf(initialTab) }
            var sheetKey by remember { mutableStateOf(initialSheetKey) }
            var contextKey by remember { mutableStateOf<String?>(null) }
            ConsoleTheme {
                ConsoleHome(
                    activeTab = tab,
                    controlState = controlState,
                    touchState = state,
                    contextKey = contextKey,
                    sheetKey = sheetKey,
                    onTab = { tab = it; tabs += it },
                    onOpenSettings = {},
                    onAnc = { ancClicks += it },
                    onScene = {},
                    onEq = {},
                    onLdac = {},
                    onOpenSheet = { side, gesture ->
                        opens += side to gesture
                        val key = touchFieldKey(side, gesture)
                        sheetKey = key
                        contextKey = key
                    },
                    onDismissSheet = {
                        dismisses += true
                        sheetKey = null
                    },
                    onSelectContext = { contextKey = it },
                    onPick = { side, gesture, action -> picks += Triple(side, gesture, action) },
                    onToggleAncSub = { side, gesture, option -> ancSubPicks += Triple(side, gesture, option) },
                )
            }
        }
    }

    @Test
    fun home_defaultsToControlTab_andSwitchesToTouchWithoutControlCallbacks() {
        val tabs = mutableListOf<ConsoleTab>()
        val ancClicks = mutableListOf<AncMode>()
        setHome(tabs = tabs, ancClicks = ancClicks)

        composeRule.onNodeWithTag("console_root").assertExists()
        composeRule.onNodeWithTag("touch_root").assertDoesNotExist()
        composeRule.onNodeWithTag("console_tabbar").assertExists()
        composeRule.onNodeWithTag("console_tab_control")
            .assertIsSelected()
            .assertHeightIsAtLeast(60.dp)
            .assertWidthIsAtLeast(48.dp)
        composeRule.onNodeWithTag("console_tab_touch")
            .assertIsNotSelected()
            .assertHeightIsAtLeast(60.dp)
            .assertWidthIsAtLeast(48.dp)

        composeRule.onNodeWithTag("console_tab_touch").performClick()
        composeRule.onNodeWithTag("touch_root").assertExists()
        composeRule.onNodeWithTag("console_root").assertDoesNotExist()
        composeRule.onNodeWithTag("console_tab_touch").assertIsSelected()
        composeRule.onNodeWithTag("console_tab_control").assertIsNotSelected()
        assertEquals(listOf(ConsoleTab.Touch), tabs)
        assertTrue(ancClicks.isEmpty())

        composeRule.onNodeWithTag("console_tab_control").performClick()
        composeRule.onNodeWithTag("console_root").assertExists()
        composeRule.onNodeWithTag("touch_root").assertDoesNotExist()
        composeRule.onNodeWithTag("console_tab_control").assertIsSelected()
        assertEquals(listOf(ConsoleTab.Touch, ConsoleTab.Control), tabs)
        assertTrue(ancClicks.isEmpty())
    }

    @Test
    fun home_touchFieldOpensSheet_andCloseDoneScrimDismissWithoutPicks() {
        val opens = mutableListOf<Pair<EarSide, TouchGesture>>()
        val dismisses = mutableListOf<Boolean>()
        val picks = mutableListOf<Triple<EarSide, TouchGesture, TouchAction>>()
        setHome(
            initialTab = ConsoleTab.Touch,
            opens = opens,
            dismisses = dismisses,
            picks = picks,
        )

        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP").performClick()
        assertEquals(listOf(EarSide.LEFT to TouchGesture.DOUBLE_TAP), opens)
        composeRule.onNodeWithTag("touch_sheet").assertExists()
        composeRule.onNodeWithTag("touch_sheet_action_ANC_MODE").assertIsSelected()
        composeRule.onNodeWithTag("touch_sheet_action_PLAY_PAUSE").performClick()
        assertEquals(
            listOf(Triple(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.PLAY_PAUSE)),
            picks,
        )

        // 关闭按钮
        composeRule.onNodeWithTag("touch_sheet_close").performClick()
        composeRule.onNodeWithTag("touch_sheet").assertDoesNotExist()
        assertEquals(listOf(true), dismisses)

        // 完成按钮
        composeRule.onNodeWithTag("touch_field_LEFT_TRIPLE_TAP").performClick()
        composeRule.onNodeWithTag("touch_sheet").assertExists()
        composeRule.onNodeWithTag("touch_sheet_done").performClick()
        composeRule.onNodeWithTag("touch_sheet").assertDoesNotExist()
        assertEquals(listOf(true, true), dismisses)

        // 点空白处（遮罩）
        composeRule.onNodeWithTag("touch_field_RIGHT_LONG_PRESS").performClick()
        composeRule.onNodeWithTag("touch_sheet").assertExists()
        composeRule.onNodeWithTag("touch_sheet_scrim").performTouchInput { click(Offset(12f, 12f)) }
        composeRule.onNodeWithTag("touch_sheet").assertDoesNotExist()
        assertEquals(listOf(true, true, true), dismisses)
        // 关闭类操作不产生新的动作写入
        assertEquals(1, picks.size)
    }

    @Test
    fun home_busy_disablesFieldsAndSheetActionsButKeepsCloseAvailable() {
        val opens = mutableListOf<Pair<EarSide, TouchGesture>>()
        val dismisses = mutableListOf<Boolean>()
        val picks = mutableListOf<Triple<EarSide, TouchGesture, TouchAction>>()
        val ancSubPicks = mutableListOf<Triple<EarSide, TouchGesture, AncTouchOption>>()
        setHome(
            initialTab = ConsoleTab.Touch,
            initialSheetKey = touchFieldKey(EarSide.LEFT, TouchGesture.DOUBLE_TAP),
            state = touchState.copy(busy = true),
            opens = opens,
            dismisses = dismisses,
            picks = picks,
            ancSubPicks = ancSubPicks,
        )

        // 抽屉打开时 busy：动作与子项禁用，关闭仍可用
        composeRule.onNodeWithTag("touch_sheet").assertExists()
        composeRule.onNodeWithTag("touch_sheet_action_PLAY_PAUSE").assertIsNotEnabled().performClick()
        composeRule.onNodeWithTag("touch_sheet_anc_WIND").assertIsNotEnabled().performClick()
        assertTrue(picks.isEmpty())
        assertTrue(ancSubPicks.isEmpty())
        composeRule.onNodeWithTag("touch_sheet_close").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("touch_sheet").assertDoesNotExist()
        assertEquals(listOf(true), dismisses)

        // 抽屉关闭后 busy：字段禁用且点击不打开抽屉
        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP").assertIsNotEnabled().performClick()
        assertTrue(opens.isEmpty())
        composeRule.onNodeWithTag("touch_sheet").assertDoesNotExist()
    }

    @Test
    fun tabBar_rendersBothLabelsAndDispatchesSelection() {
        val selections = mutableListOf<ConsoleTab>()
        composeRule.setContent {
            ConsoleTheme {
                ConsoleTabBar(
                    selectedTab = ConsoleTab.Touch,
                    onSelect = { selections += it },
                )
            }
        }

        composeRule.onNodeWithText("控制").assertExists()
        composeRule.onNodeWithText("触控").assertExists()
        composeRule.onNodeWithTag("console_tab_touch")
            .assertIsSelected()
            .assertHeightIsAtLeast(60.dp)
        composeRule.onNodeWithTag("console_tab_control")
            .assertIsNotSelected()
            .assertHeightIsAtLeast(60.dp)
            .performClick()
        composeRule.onNodeWithTag("console_tab_touch").assertIsSelected()
        assertEquals(listOf(ConsoleTab.Control), selections)
    }
}
