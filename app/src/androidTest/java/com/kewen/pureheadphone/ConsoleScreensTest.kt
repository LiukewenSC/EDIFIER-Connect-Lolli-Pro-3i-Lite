package com.kewen.pureheadphone

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import com.kewen.pureheadphone.session.ConnectionState
import com.kewen.pureheadphone.ui.ConsoleScreen
import com.kewen.pureheadphone.ui.ConsoleUiState
import com.kewen.pureheadphone.ui.ExitConfirmDialog
import com.kewen.pureheadphone.ui.LandingScreen
import com.kewen.pureheadphone.ui.LandingUiState
import com.kewen.pureheadphone.ui.SettingsScreen
import com.kewen.pureheadphone.ui.SettingsUiState
import com.kewen.pureheadphone.ui.TouchActionSheet
import com.kewen.pureheadphone.ui.TouchActionSheetOverlay
import com.kewen.pureheadphone.ui.TouchActionSheetTarget
import com.kewen.pureheadphone.ui.TouchSettingsScreen
import com.kewen.pureheadphone.ui.TouchSettingsUiState
import com.kewen.pureheadphone.ui.theme.ConsoleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConsoleScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTouchValues = mapOf(
        "${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.ANC_MODE, 0x13),
        "${EarSide.LEFT}:${TouchGesture.TRIPLE_TAP}" to TouchSetting(TouchAction.PLAY_PAUSE),
        "${EarSide.LEFT}:${TouchGesture.LONG_PRESS}" to TouchSetting(TouchAction.NEXT),
        "${EarSide.RIGHT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.PLAY_PAUSE),
        "${EarSide.RIGHT}:${TouchGesture.TRIPLE_TAP}" to TouchSetting(TouchAction.VOICE_ASSISTANT),
        "${EarSide.RIGHT}:${TouchGesture.LONG_PRESS}" to TouchSetting(TouchAction.SCENE_MODE),
    )

    private val readyState = ConsoleUiState(
        battery = DeviceState(100, 100, null),
        anc = AncMode.DEEP,
        eq = EqPreset.CLASSIC,
        ldac = LdacOption.OFF,
        scene = SceneMode.MUSIC,
        busy = false,
        syncedAtLabel = "12:30",
    )

    private fun setConsole(
        state: ConsoleUiState = readyState,
        onAnc: (AncMode) -> Unit = {},
        onEq: (EqPreset) -> Unit = {},
        onScene: (SceneMode) -> Unit = {},
        onLdac: (LdacOption) -> Unit = {},
        onOpenSettings: () -> Unit = {},
    ) {
        composeRule.setContent {
            ConsoleTheme {
                ConsoleScreen(
                    state = state,
                    onAnc = onAnc,
                    onEq = onEq,
                    onScene = onScene,
                    onLdac = onLdac,
                    onOpenSettings = onOpenSettings,
                )
            }
        }
    }

    // ---------- C1 控制台 ----------

    @Test
    fun console_readyState_showsAllSectionsOnOneScreen() {
        setConsole()
        listOf(
            "console_root", "console_status_pill", "settings_entry", "battery_card",
            "anc_DEEP", "anc_COMFORT", "anc_WIND", "anc_AMBIENT", "anc_OFF",
            "scene_MUSIC", "scene_GAME", "scene_SPACE",
            "eq_CLASSIC", "eq_BASS", "eq_VOCAL", "eq_TREBLE",
            "ldac_OFF", "ldac_KHZ_44_48", "ldac_KHZ_96",
            "sync_label",
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).assertExists()
        }
        // 控制页不再包含触控摘要卡与编辑入口（旧标签已随旧页删除，这里按文案验证）
        composeRule.onAllNodesWithText("触控").assertCountEquals(0)
        composeRule.onAllNodesWithText("编辑").assertCountEquals(0)
        composeRule.onAllNodesWithText("未设置").assertCountEquals(0)
        composeRule.onNodeWithTag("console_status_pill").assertTextContains("已连接")
        composeRule.onNodeWithTag("scene_MUSIC").assertIsSelected()
        composeRule.onNodeWithTag("scene_GAME").assertIsNotSelected()
        composeRule.onNodeWithTag("scene_SPACE").assertIsNotSelected()
        composeRule.onNodeWithTag("eq_lock_notice").assertDoesNotExist()
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsEnabled()
        composeRule.onNodeWithTag("battery_card").assertTextContains("左耳")
        composeRule.onNodeWithTag("battery_card").assertTextContains("右耳")
        composeRule.onNodeWithTag("battery_card").assertTextContains("100%")
        composeRule.onNodeWithTag("battery_card").assertTextContains("充电盒")
        composeRule.onNodeWithTag("battery_card").assertTextContains("离线")
        composeRule.onNodeWithText("当前 深度降噪").assertExists()
        composeRule.onNodeWithTag("sync_label").assertTextEquals("已同步 12:30")
        composeRule.onNodeWithTag("sync_label").assertHasNoClickAction()
        composeRule.onAllNodesWithText("保存").assertCountEquals(0)
        composeRule.onAllNodesWithText("保存", substring = true).assertCountEquals(0)
    }

    @Test
    fun console_selectedState_uniquePerGroup() {
        setConsole()
        composeRule.onNodeWithTag("anc_DEEP").assertIsSelected()
        composeRule.onNodeWithTag("anc_COMFORT").assertIsNotSelected()
        composeRule.onNodeWithTag("anc_WIND").assertIsNotSelected()
        composeRule.onNodeWithTag("anc_AMBIENT").assertIsNotSelected()
        composeRule.onNodeWithTag("anc_OFF").assertIsNotSelected()

        composeRule.onNodeWithTag("eq_CLASSIC").assertIsSelected()
        composeRule.onNodeWithTag("eq_BASS").assertIsNotSelected()
        composeRule.onNodeWithTag("eq_VOCAL").assertIsNotSelected()
        composeRule.onNodeWithTag("eq_TREBLE").assertIsNotSelected()

        composeRule.onNodeWithTag("ldac_OFF").assertIsSelected()
        composeRule.onNodeWithTag("ldac_KHZ_44_48").assertIsNotSelected()
        composeRule.onNodeWithTag("ldac_KHZ_96").assertIsNotSelected()
    }

    @Test
    fun console_clickDispatch_correctCallbacks() {
        val ancClicks = mutableListOf<AncMode>()
        val eqClicks = mutableListOf<EqPreset>()
        val sceneClicks = mutableListOf<SceneMode>()
        val ldacClicks = mutableListOf<LdacOption>()
        var settingsClicks = 0
        setConsole(
            onAnc = { ancClicks += it },
            onEq = { eqClicks += it },
            onScene = { sceneClicks += it },
            onLdac = { ldacClicks += it },
            onOpenSettings = { settingsClicks++ },
        )

        composeRule.onNodeWithTag("anc_AMBIENT").performClick()
        composeRule.onNodeWithTag("scene_GAME").performClick()
        composeRule.onNodeWithTag("eq_BASS").performClick()
        composeRule.onNodeWithTag("ldac_KHZ_44_48").performClick()
        composeRule.onNodeWithTag("settings_entry").performClick()

        assertEquals(listOf(AncMode.AMBIENT), ancClicks)
        assertEquals(listOf(SceneMode.GAME), sceneClicks)
        assertEquals(listOf(EqPreset.BASS), eqClicks)
        assertEquals(listOf(LdacOption.KHZ_44_48), ldacClicks)
        assertEquals(1, settingsClicks)
    }

    @Test
    fun console_unknownValues_showPlaceholdersAndNoSelection() {
        setConsole(
            ConsoleUiState(
                battery = null, anc = null, eq = null, ldac = null, scene = null,
                busy = false, syncedAtLabel = null,
            ),
        )
        composeRule.onNodeWithTag("battery_card").assertTextContains("—")
        composeRule.onAllNodesWithText("当前 未读取").assertCountEquals(4)
        composeRule.onNodeWithTag("scene_MUSIC").assertIsNotSelected()
        composeRule.onNodeWithTag("scene_SPACE").assertIsNotSelected()
        // 场景未读取时音效仍可点击，不显示锁定提示
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsEnabled()
        composeRule.onNodeWithTag("eq_lock_notice").assertDoesNotExist()
        // 控制页不再展示触控占位
        composeRule.onAllNodesWithText("未设置").assertCountEquals(0)
        composeRule.onNodeWithTag("sync_label").assertTextEquals("尚未同步")

        composeRule.onNodeWithTag("anc_DEEP").assertIsNotSelected()
        composeRule.onNodeWithTag("anc_OFF").assertIsNotSelected()
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsNotSelected()
        composeRule.onNodeWithTag("eq_TREBLE").assertIsNotSelected()
        composeRule.onNodeWithTag("ldac_OFF").assertIsNotSelected()
        composeRule.onNodeWithTag("ldac_KHZ_96").assertIsNotSelected()
    }

    @Test
    fun console_busy_disablesControlsAndBlocksCallbacks() {
        val ancClicks = mutableListOf<AncMode>()
        val eqClicks = mutableListOf<EqPreset>()
        val ldacClicks = mutableListOf<LdacOption>()
        setConsole(
            state = readyState.copy(busy = true),
            onAnc = { ancClicks += it },
            onEq = { eqClicks += it },
            onLdac = { ldacClicks += it },
        )
        composeRule.onNodeWithTag("anc_AMBIENT").assertIsNotEnabled()
        composeRule.onNodeWithTag("scene_GAME").assertIsNotEnabled()
        composeRule.onNodeWithTag("eq_BASS").assertIsNotEnabled()
        composeRule.onNodeWithTag("ldac_KHZ_96").assertIsNotEnabled()

        composeRule.onNodeWithTag("anc_AMBIENT").performClick()
        composeRule.onNodeWithTag("scene_GAME").performClick()
        composeRule.onNodeWithTag("eq_BASS").performClick()
        composeRule.onNodeWithTag("ldac_KHZ_96").performClick()
        assertTrue(ancClicks.isEmpty())
        assertTrue(eqClicks.isEmpty())
        assertTrue(ldacClicks.isEmpty())
    }

    @Test
    fun console_gameScene_locksEqWithOfficialNotice() {
        val eqClicks = mutableListOf<EqPreset>()
        setConsole(state = readyState.copy(scene = SceneMode.GAME), onEq = { eqClicks += it })
        composeRule.onNodeWithTag("scene_GAME").assertIsSelected()
        composeRule.onNodeWithTag("scene_MUSIC").assertIsNotSelected()
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsNotEnabled().assertIsNotSelected()
        composeRule.onNodeWithTag("eq_BASS").assertIsNotEnabled()
        composeRule.onNodeWithTag("eq_VOCAL").assertIsNotEnabled()
        composeRule.onNodeWithTag("eq_TREBLE").assertIsNotEnabled()
        composeRule.onNodeWithTag("eq_BASS").performClick()
        assertTrue(eqClicks.isEmpty())
        composeRule.onNodeWithText("当前 不可用").assertExists()
        composeRule.onNodeWithTag("eq_lock_notice").assertExists()
        composeRule.onNodeWithText("当前场景模式已是最佳EQ设置，不建议再自行调整。").assertExists()
    }

    @Test
    fun console_spaceScene_locksEqWithOfficialNotice() {
        val eqClicks = mutableListOf<EqPreset>()
        setConsole(state = readyState.copy(scene = SceneMode.SPACE, eq = null), onEq = { eqClicks += it })
        composeRule.onNodeWithTag("scene_SPACE").assertIsSelected()
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsNotEnabled().assertIsNotSelected()
        composeRule.onNodeWithTag("eq_CLASSIC").performClick()
        assertTrue(eqClicks.isEmpty())
        composeRule.onNodeWithText("当前 不可用").assertExists()
        composeRule.onNodeWithTag("eq_lock_notice").assertExists()
    }

    @Test
    fun console_musicScene_eqEnabledWithoutNotice() {
        val eqClicks = mutableListOf<EqPreset>()
        setConsole(state = readyState, onEq = { eqClicks += it })
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("eq_BASS").assertIsEnabled()
        composeRule.onNodeWithTag("eq_lock_notice").assertDoesNotExist()
        assertEquals(listOf(EqPreset.CLASSIC), eqClicks)
    }

    // ---------- 触控页（方案 A：双栏 + 降噪循环上下文卡 + 底部抽屉） ----------

    private val touchReadyState = TouchSettingsUiState(
        values = sampleTouchValues,
        busy = false,
        ready = true,
        syncedAtLabel = "12:30",
    )

    private fun setTouchSettings(
        state: TouchSettingsUiState = touchReadyState,
        initialContextKey: String? = null,
        selections: MutableList<String> = mutableListOf(),
        opens: MutableList<Pair<EarSide, TouchGesture>> = mutableListOf(),
        ancSubPicks: MutableList<Triple<EarSide, TouchGesture, AncTouchOption>> = mutableListOf(),
        settingsClicks: MutableList<Boolean> = mutableListOf(),
    ): MutableState<String?> {
        lateinit var contextState: MutableState<String?>
        composeRule.setContent {
            contextState = remember { mutableStateOf(initialContextKey) }
            ConsoleTheme {
                TouchSettingsScreen(
                    state = state,
                    contextKey = contextState.value,
                    onSelectContext = { key ->
                        selections += key
                        contextState.value = key
                    },
                    onOpenSheet = { side, gesture -> opens += side to gesture },
                    onToggleAncSub = { side, gesture, option ->
                        ancSubPicks += Triple(side, gesture, option)
                    },
                    onOpenSettings = { settingsClicks += true },
                )
            }
        }
        return contextState
    }

    @Test
    fun touchSettings_showsDualColumnsReadbackValuesAndContextCard() {
        val opens = mutableListOf<Pair<EarSide, TouchGesture>>()
        val settingsClicks = mutableListOf<Boolean>()
        setTouchSettings(opens = opens, settingsClicks = settingsClicks)

        composeRule.onNodeWithTag("touch_root").assertExists()
        composeRule.onNodeWithTag("settings_entry").assertExists().performClick()
        composeRule.onNodeWithTag("sync_label").assertTextEquals("已同步 12:30")
        composeRule.onNodeWithTag("sync_label").assertHasNoClickAction()
        assertEquals(listOf(true), settingsClicks)

        // 左右耳双栏共 6 个字段，均展示设备回读值
        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP")
            .assertTextContains("降噪模式").assertTextContains("3/5")
        composeRule.onNodeWithTag("touch_field_LEFT_TRIPLE_TAP").assertTextContains("播放/暂停")
        composeRule.onNodeWithTag("touch_field_LEFT_LONG_PRESS").assertTextContains("下一曲")
        composeRule.onNodeWithTag("touch_field_RIGHT_DOUBLE_TAP").assertTextContains("播放/暂停")
        composeRule.onNodeWithTag("touch_field_RIGHT_TRIPLE_TAP").assertTextContains("唤醒手机语音助手")
        composeRule.onNodeWithTag("touch_field_RIGHT_LONG_PRESS").assertTextContains("场景模式")
        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP").performClick()
        assertEquals(listOf(EarSide.LEFT to TouchGesture.DOUBLE_TAP), opens)

        // 页内降噪循环上下文卡：单降噪手势时默认聚焦左耳轻触 2 下，不显示切换器
        composeRule.onNodeWithTag("touch_anc_context").assertExists()
        composeRule.onNodeWithText("左耳 · 轻触 2 下 · 长按时循环").assertExists()
        composeRule.onNodeWithTag("touch_anc_context_count").assertTextEquals("已选 3/5")
        composeRule.onNodeWithTag("touch_anc_context_DEEP").assertIsOn()
        composeRule.onNodeWithTag("touch_anc_context_COMFORT").assertIsOn()
        composeRule.onNodeWithTag("touch_anc_context_WIND").assertIsOff()
        composeRule.onNodeWithTag("touch_anc_context_AMBIENT").assertIsOff()
        composeRule.onNodeWithTag("touch_anc_context_OFF").assertIsOn()
        composeRule.onNodeWithTag("touch_anc_context_switch_LEFT:DOUBLE_TAP").assertDoesNotExist()

        // 触控小贴士
        composeRule.onNodeWithText("触控小贴士").assertExists()
        composeRule.onNodeWithText("点按任一动作字段即可更换，选中后立即写入耳机。").assertExists()
        composeRule.onNodeWithText("降噪循环可自由勾选 1~5 项，取消最后一项会被拦截。").assertExists()
        composeRule.onNodeWithText("修改以耳机回读为准，失败或超时保留原值。").assertExists()
    }

    @Test
    fun touchSettings_ancMaskUnknown_hidesBadgeAndShowsUnreadCount() {
        val values = sampleTouchValues + (
            "${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.ANC_MODE, null)
            )
        setTouchSettings(state = touchReadyState.copy(values = values))

        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP").assertTextEquals("降噪模式")
        composeRule.onNodeWithTag("touch_anc_context_count").assertTextEquals("未读取")
        AncTouchOption.entries.forEach { option ->
            composeRule.onNodeWithTag("touch_anc_context_${option.name}").assertIsOff()
        }
    }

    @Test
    fun touchSettings_unsetField_showsPlaceholderWithoutAffectingOthers() {
        val values = sampleTouchValues - "${EarSide.LEFT}:${TouchGesture.LONG_PRESS}"
        val opens = mutableListOf<Pair<EarSide, TouchGesture>>()
        setTouchSettings(state = touchReadyState.copy(values = values), opens = opens)

        composeRule.onNodeWithTag("touch_field_LEFT_LONG_PRESS")
            .assertTextEquals("未设置")
            .assertIsEnabled()
            .performClick()
        composeRule.onAllNodesWithText("未设置").assertCountEquals(1)
        composeRule.onNodeWithTag("touch_field_LEFT_TRIPLE_TAP").assertTextContains("播放/暂停")
        composeRule.onNodeWithTag("touch_anc_context").assertExists()
        assertEquals(listOf(EarSide.LEFT to TouchGesture.LONG_PRESS), opens)
    }

    @Test
    fun touchSettings_noAncGesture_hidesContextCardAndTipsRemain() {
        val nonAncValues = sampleTouchValues.mapValues { TouchSetting(TouchAction.PLAY_PAUSE) }
        setTouchSettings(state = touchReadyState.copy(values = nonAncValues))

        composeRule.onNodeWithTag("touch_anc_context").assertDoesNotExist()
        composeRule.onAllNodesWithText("未设置").assertCountEquals(0)
        composeRule.onNodeWithText("触控小贴士").assertExists()
        composeRule.onNodeWithTag("touch_anc_context_DEEP").assertDoesNotExist()
    }

    @Test
    fun touchSettings_contextChip_dispatchesCorrectTriple() {
        val ancSubPicks = mutableListOf<Triple<EarSide, TouchGesture, AncTouchOption>>()
        setTouchSettings(ancSubPicks = ancSubPicks)

        composeRule.onNodeWithTag("touch_anc_context_WIND").assertIsOff().assertIsEnabled().performClick()
        composeRule.onNodeWithTag("touch_anc_context_OFF").assertIsOn().performClick()
        assertEquals(
            listOf(
                Triple(EarSide.LEFT, TouchGesture.DOUBLE_TAP, AncTouchOption.WIND),
                Triple(EarSide.LEFT, TouchGesture.DOUBLE_TAP, AncTouchOption.OFF),
            ),
            ancSubPicks,
        )
    }

    @Test
    fun touchSettings_cancelLastAncChip_stillDispatchesForViewModelGuard() {
        val ancSubPicks = mutableListOf<Triple<EarSide, TouchGesture, AncTouchOption>>()
        val values = sampleTouchValues + (
            "${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.ANC_MODE, 0x01)
            )
        setTouchSettings(state = touchReadyState.copy(values = values), ancSubPicks = ancSubPicks)

        composeRule.onNodeWithTag("touch_anc_context_count").assertTextEquals("已选 1/5")
        composeRule.onNodeWithTag("touch_anc_context_DEEP").assertIsOn().performClick()
        assertEquals(
            listOf(Triple(EarSide.LEFT, TouchGesture.DOUBLE_TAP, AncTouchOption.DEEP)),
            ancSubPicks,
        )
    }

    @Test
    fun touchSettings_allFiveAncChipsSelected_supported() {
        val values = sampleTouchValues + (
            "${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchSetting(TouchAction.ANC_MODE, 0x1F)
            )
        setTouchSettings(state = touchReadyState.copy(values = values))

        composeRule.onNodeWithTag("touch_anc_context_count").assertTextEquals("已选 5/5")
        AncTouchOption.entries.forEach { option ->
            composeRule.onNodeWithTag("touch_anc_context_${option.name}").assertIsOn()
        }
    }

    @Test
    fun touchSettings_dualAnc_switcherOnlyChangesContextAndShowsCorrespondingMask() {
        val values = sampleTouchValues + (
            "${EarSide.RIGHT}:${TouchGesture.LONG_PRESS}" to TouchSetting(TouchAction.ANC_MODE, 0x11)
            )
        val selections = mutableListOf<String>()
        val ancSubPicks = mutableListOf<Triple<EarSide, TouchGesture, AncTouchOption>>()
        setTouchSettings(
            state = touchReadyState.copy(values = values),
            selections = selections,
            ancSubPicks = ancSubPicks,
        )

        composeRule.onNodeWithTag("touch_anc_context_switch_LEFT:DOUBLE_TAP").assertIsSelected()
        composeRule.onNodeWithTag("touch_anc_context_switch_RIGHT:LONG_PRESS")
            .assertIsNotSelected()
            .performClick()
        assertEquals(listOf("RIGHT:LONG_PRESS"), selections)
        assertTrue(ancSubPicks.isEmpty())

        composeRule.onNodeWithTag("touch_anc_context_switch_RIGHT:LONG_PRESS").assertIsSelected()
        composeRule.onNodeWithTag("touch_anc_context_count").assertTextEquals("已选 2/5")
        composeRule.onNodeWithTag("touch_anc_context_DEEP").assertIsOn()
        composeRule.onNodeWithTag("touch_anc_context_COMFORT").assertIsOff()
        composeRule.onNodeWithTag("touch_anc_context_WIND").assertIsOff()
        composeRule.onNodeWithTag("touch_anc_context_AMBIENT").assertIsOff()
        composeRule.onNodeWithTag("touch_anc_context_OFF").assertIsOn()
        composeRule.onNodeWithText("右耳 · 长按 · 长按时循环").assertExists()

        // 切换后的 chip 回传右耳长按的三元组
        composeRule.onNodeWithTag("touch_anc_context_COMFORT").performClick()
        assertEquals(
            listOf(Triple(EarSide.RIGHT, TouchGesture.LONG_PRESS, AncTouchOption.COMFORT)),
            ancSubPicks,
        )
    }

    @Test
    fun touchSettings_busy_disablesFieldsChipsAndSwitcherAndBlocksCallbacks() {
        val opens = mutableListOf<Pair<EarSide, TouchGesture>>()
        val selections = mutableListOf<String>()
        val ancSubPicks = mutableListOf<Triple<EarSide, TouchGesture, AncTouchOption>>()
        val dualValues = sampleTouchValues + (
            "${EarSide.RIGHT}:${TouchGesture.LONG_PRESS}" to TouchSetting(TouchAction.ANC_MODE, 0x11)
            )
        setTouchSettings(
            state = touchReadyState.copy(values = dualValues, busy = true),
            selections = selections,
            opens = opens,
            ancSubPicks = ancSubPicks,
        )

        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP").assertIsNotEnabled().performClick()
        composeRule.onNodeWithTag("touch_field_RIGHT_TRIPLE_TAP").assertIsNotEnabled()
        composeRule.onNodeWithTag("touch_anc_context_WIND").assertIsNotEnabled().performClick()
        composeRule.onNodeWithTag("touch_anc_context_switch_RIGHT:LONG_PRESS")
            .assertIsNotEnabled()
            .performClick()
        assertTrue(opens.isEmpty())
        assertTrue(selections.isEmpty())
        assertTrue(ancSubPicks.isEmpty())
    }

    @Test
    fun touchSettings_notReady_disablesFieldsAndChipsAndBlocksCallbacks() {
        val opens = mutableListOf<Pair<EarSide, TouchGesture>>()
        val ancSubPicks = mutableListOf<Triple<EarSide, TouchGesture, AncTouchOption>>()
        setTouchSettings(
            state = touchReadyState.copy(ready = false),
            opens = opens,
            ancSubPicks = ancSubPicks,
        )

        composeRule.onNodeWithTag("touch_field_LEFT_TRIPLE_TAP").assertIsNotEnabled().performClick()
        composeRule.onNodeWithTag("touch_anc_context_DEEP").assertIsNotEnabled().performClick()
        assertTrue(opens.isEmpty())
        assertTrue(ancSubPicks.isEmpty())
    }

    @Test
    fun touchSettings_narrowWidth_keepsLongActionLabelText() {
        composeRule.setContent {
            ConsoleTheme {
                Box(modifier = Modifier.width(360.dp)) {
                    TouchSettingsScreen(
                        state = touchReadyState,
                        contextKey = null,
                        onSelectContext = {},
                        onOpenSheet = { _, _ -> },
                        onToggleAncSub = { _, _, _ -> },
                        onOpenSettings = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("touch_field_RIGHT_TRIPLE_TAP")
            .assertTextContains("唤醒手机语音助手")
        composeRule.onNodeWithTag("touch_field_LEFT_DOUBLE_TAP").assertTextContains("降噪模式")
        composeRule.onNodeWithTag("touch_anc_context").assertExists()
    }

    // ---------- 底部动作抽屉（3×3 九宫格） ----------

    private fun setTouchSheet(
        current: TouchSetting?,
        enabled: Boolean = true,
        target: TouchActionSheetTarget = TouchActionSheetTarget(EarSide.LEFT, TouchGesture.DOUBLE_TAP),
        picks: MutableList<TouchAction> = mutableListOf(),
        ancSubPicks: MutableList<AncTouchOption> = mutableListOf(),
        dismisses: MutableList<Boolean> = mutableListOf(),
    ) {
        composeRule.setContent {
            ConsoleTheme {
                TouchActionSheet(
                    target = target,
                    current = current,
                    enabled = enabled,
                    onPick = { picks += it },
                    onToggleAncSub = { ancSubPicks += it },
                    onDismiss = { dismisses += true },
                )
            }
        }
    }

    @Test
    fun touchSheet_showsNineActionsHighlightsAncAndDispatches() {
        val picks = mutableListOf<TouchAction>()
        val ancSubPicks = mutableListOf<AncTouchOption>()
        setTouchSheet(current = TouchSetting(TouchAction.ANC_MODE, 0x13), picks = picks, ancSubPicks = ancSubPicks)

        composeRule.onNodeWithTag("touch_sheet").assertExists()
        composeRule.onNodeWithTag("touch_sheet_title").assertTextEquals("选择动作")
        TouchAction.entries.forEach { action ->
            composeRule.onNodeWithTag("touch_sheet_action_${action.name}").assertExists()
        }
        composeRule.onNodeWithTag("touch_sheet_action_ANC_MODE").assertIsSelected()
        composeRule.onNodeWithTag("touch_sheet_action_PLAY_PAUSE").assertIsNotSelected()

        // 点未选中动作触发 onPick；点已选中动作不重复触发
        composeRule.onNodeWithTag("touch_sheet_action_PLAY_PAUSE").performClick()
        composeRule.onNodeWithTag("touch_sheet_action_ANC_MODE").performClick()
        assertEquals(listOf(TouchAction.PLAY_PAUSE), picks)

        // 当前为降噪模式：展开子项区，3/5，chips 可点
        composeRule.onNodeWithTag("touch_sheet_anc_panel").assertExists()
        composeRule.onNodeWithTag("touch_sheet_anc_count").assertTextEquals("已选 3/5")
        composeRule.onNodeWithTag("touch_sheet_anc_DEEP").assertIsOn()
        composeRule.onNodeWithTag("touch_sheet_anc_COMFORT").assertIsOn()
        composeRule.onNodeWithTag("touch_sheet_anc_WIND").assertIsOff().performClick()
        composeRule.onNodeWithTag("touch_sheet_anc_AMBIENT").assertIsOff()
        composeRule.onNodeWithTag("touch_sheet_anc_OFF").assertIsOn()
        assertEquals(listOf(AncTouchOption.WIND), ancSubPicks)
    }

    @Test
    fun touchSheet_nonAncCurrent_hidesAncPanel() {
        setTouchSheet(current = TouchSetting(TouchAction.SCENE_MODE))

        composeRule.onNodeWithTag("touch_sheet_action_SCENE_MODE").assertIsSelected()
        composeRule.onNodeWithTag("touch_sheet_anc_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("touch_sheet_anc_DEEP").assertDoesNotExist()
        composeRule.onNodeWithText("降噪循环").assertDoesNotExist()
    }

    @Test
    fun touchSheet_unsetCurrent_hasNoPreselectionAndAllNineActionsClickable() {
        val picks = mutableListOf<TouchAction>()
        setTouchSheet(current = null, picks = picks)

        TouchAction.entries.forEach { action ->
            composeRule.onNodeWithTag("touch_sheet_action_${action.name}")
                .assertIsNotSelected()
                .assertIsEnabled()
        }
        composeRule.onNodeWithTag("touch_sheet_anc_panel").assertDoesNotExist()
        composeRule.onNodeWithTag("touch_sheet_action_NEXT").performClick()
        assertEquals(listOf(TouchAction.NEXT), picks)
    }

    @Test
    fun touchSheet_disabled_disablesActionsAndChipsButAllowsCloseAndDone() {
        val picks = mutableListOf<TouchAction>()
        val ancSubPicks = mutableListOf<AncTouchOption>()
        val dismisses = mutableListOf<Boolean>()
        setTouchSheet(
            current = TouchSetting(TouchAction.ANC_MODE, 0x13),
            enabled = false,
            picks = picks,
            ancSubPicks = ancSubPicks,
            dismisses = dismisses,
        )

        composeRule.onNodeWithTag("touch_sheet_action_PLAY_PAUSE").assertIsNotEnabled().performClick()
        composeRule.onNodeWithTag("touch_sheet_anc_WIND").assertIsNotEnabled().performClick()
        assertTrue(picks.isEmpty())
        assertTrue(ancSubPicks.isEmpty())

        composeRule.onNodeWithTag("touch_sheet_close").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("touch_sheet_done").assertIsEnabled().performClick()
        assertEquals(listOf(true, true), dismisses)
        assertTrue(picks.isEmpty())
        assertTrue(ancSubPicks.isEmpty())
    }

    @Test
    fun touchSheet_closeAndDoneDismissWithoutSendingActions() {
        val picks = mutableListOf<TouchAction>()
        val ancSubPicks = mutableListOf<AncTouchOption>()
        val dismisses = mutableListOf<Boolean>()
        setTouchSheet(
            current = TouchSetting(TouchAction.ANC_MODE, 0x13),
            picks = picks,
            ancSubPicks = ancSubPicks,
            dismisses = dismisses,
        )

        composeRule.onNodeWithTag("touch_sheet_close").performClick()
        composeRule.onNodeWithTag("touch_sheet_done").performClick()
        assertEquals(listOf(true, true), dismisses)
        assertTrue(picks.isEmpty())
        assertTrue(ancSubPicks.isEmpty())
    }

    @Test
    fun touchSheetOverlay_scrimDismissesAndShowsSheet() {
        var dismisses = 0
        composeRule.setContent {
            ConsoleTheme {
                TouchActionSheetOverlay(
                    target = TouchActionSheetTarget(EarSide.LEFT, TouchGesture.LONG_PRESS),
                    current = TouchSetting(TouchAction.NEXT),
                    enabled = true,
                    onPick = {},
                    onToggleAncSub = {},
                    onDismiss = { dismisses++ },
                )
            }
        }

        composeRule.onNodeWithTag("touch_sheet").assertExists()
        composeRule.onNodeWithTag("touch_sheet_scrim").performTouchInput { click(Offset(12f, 12f)) }
        assertEquals(1, dismisses)
    }

    // ---------- 设置页 ----------

    private fun setSettings(
        state: SettingsUiState,
        backs: MutableList<Boolean> = mutableListOf(),
        refreshes: MutableList<Boolean> = mutableListOf(),
        disconnects: MutableList<Boolean> = mutableListOf(),
        connects: MutableList<Boolean> = mutableListOf(),
        multipoints: MutableList<Boolean> = mutableListOf(),
    ) {
        composeRule.setContent {
            ConsoleTheme {
                SettingsScreen(
                    state = state,
                    onBack = { backs += true },
                    onRefresh = { refreshes += true },
                    onDisconnect = { disconnects += true },
                    onConnect = { connects += true },
                    onMultipoint = { multipoints += it },
                )
            }
        }
    }

    @Test
    fun settings_connected_actionsWork_andMultipointHiddenWhenUnsupported() {
        val backs = mutableListOf<Boolean>()
        val refreshes = mutableListOf<Boolean>()
        val disconnects = mutableListOf<Boolean>()
        setSettings(
            state = SettingsUiState(
                connectionLabel = "已连接并就绪",
                connected = true,
                busy = false,
                syncedAtLabel = "12:30",
                multipointSupported = false,
                multipointOn = false,
            ),
            backs = backs, refreshes = refreshes, disconnects = disconnects,
        )
        composeRule.onNodeWithTag("settings_root").assertExists()
        composeRule.onNodeWithText("Lolli Pro 3i").assertExists()
        composeRule.onNodeWithTag("settings_connection_pill").assertTextContains("已连接并就绪")
        composeRule.onNodeWithTag("settings_device_card").assertTextContains("已同步 12:30")
        composeRule.onNodeWithText("EDIFIER Lite · 离线可用").assertExists()
        composeRule.onNodeWithTag("multipoint_toggle").assertDoesNotExist()
        composeRule.onAllNodesWithText("双设备连接").assertCountEquals(0)
        composeRule.onNodeWithTag("settings_connect").assertDoesNotExist()

        composeRule.onNodeWithTag("settings_refresh").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("settings_disconnect").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("back_button").performClick()
        assertEquals(listOf(true), refreshes)
        assertEquals(listOf(true), disconnects)
        assertEquals(listOf(true), backs)

        listOf("社区", "商城", "音乐", "我的", "登录", "注册", "漫翻译", "漫问漫答", "AI", "应用内更新").forEach { forbidden ->
            composeRule.onAllNodesWithText(forbidden, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun settings_disconnected_showsConnectEntry_andRefreshDisabled() {
        val connects = mutableListOf<Boolean>()
        setSettings(
            state = SettingsUiState(
                connectionLabel = "未连接",
                connected = false,
                busy = false,
                syncedAtLabel = null,
                multipointSupported = null,
                multipointOn = false,
            ),
            connects = connects,
        )
        composeRule.onNodeWithTag("settings_connect").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("settings_disconnect").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_refresh").assertIsNotEnabled()
        composeRule.onNodeWithTag("multipoint_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_device_card").assertTextContains("尚未同步")
        composeRule.onNodeWithTag("settings_connection_pill").assertTextContains("未连接")
        assertEquals(listOf(true), connects)
    }

    @Test
    fun settings_multipointSupported_rendersSwitchAndDispatches() {
        val multipoints = mutableListOf<Boolean>()
        setSettings(
            state = SettingsUiState(
                connectionLabel = "已连接并就绪",
                connected = true,
                busy = false,
                syncedAtLabel = "12:30",
                multipointSupported = true,
                multipointOn = false,
            ),
            multipoints = multipoints,
        )
        composeRule.onNodeWithTag("multipoint_toggle").assertExists().performClick()
        assertEquals(listOf(true), multipoints)
    }

    @Test
    fun settings_busy_disablesActionsAndSwitch() {
        setSettings(
            state = SettingsUiState(
                connectionLabel = "已连接并就绪",
                connected = true,
                busy = true,
                syncedAtLabel = "12:30",
                multipointSupported = true,
                multipointOn = true,
            ),
        )
        composeRule.onNodeWithTag("settings_refresh").assertIsNotEnabled()
        composeRule.onNodeWithTag("settings_disconnect").assertIsNotEnabled()
        composeRule.onNodeWithTag("multipoint_toggle").assertIsNotEnabled()
    }

    // ---------- 连接落地页 ----------

    private fun setLanding(
        initial: LandingUiState,
        primaryClicks: MutableList<Boolean> = mutableListOf(),
        permissionClicks: MutableList<Boolean> = mutableListOf(),
        settingsClicks: MutableList<Boolean> = mutableListOf(),
    ): MutableState<LandingUiState> {
        lateinit var stateHolder: MutableState<LandingUiState>
        composeRule.setContent {
            stateHolder = remember { mutableStateOf(initial) }
            ConsoleTheme {
                LandingScreen(
                    state = stateHolder.value,
                    onPrimary = { primaryClicks += true },
                    onRequestPermission = { permissionClicks += true },
                    onOpenSettings = { settingsClicks += true },
                )
            }
        }
        return stateHolder
    }

    @Test
    fun landing_disconnected_showsConnectButtonGuidanceAndSettings() {
        val primary = mutableListOf<Boolean>()
        val settings = mutableListOf<Boolean>()
        setLanding(
            initial = LandingUiState(
                connection = ConnectionState.Disconnected,
                needsPermission = true,
                permissionDenied = false,
                status = "请先在系统蓝牙中配对并连接 Lolli Pro 3i",
            ),
            primaryClicks = primary,
            settingsClicks = settings,
        )
        composeRule.onNodeWithTag("landing_root").assertExists()
        composeRule.onNodeWithText("Lolli Pro 3i").assertExists()
        composeRule.onNodeWithTag("landing_status").assertTextEquals("未连接")
        composeRule.onNodeWithText("请先在系统蓝牙中配对并连接 Lolli Pro 3i").assertExists()
        composeRule.onNodeWithText("连接前请确认").assertExists()
        composeRule.onNodeWithText("已在系统蓝牙中配对并连接 Lolli Pro 3i").assertExists()
        composeRule.onNodeWithTag("landing_primary").assertTextContains("连接耳机").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("settings_entry").assertHasClickAction().performClick()
        assertEquals(listOf(true), primary)
        assertEquals(listOf(true), settings)
    }

    @Test
    fun landing_permissionDenied_showsGrantButton() {
        val primary = mutableListOf<Boolean>()
        val permission = mutableListOf<Boolean>()
        setLanding(
            initial = LandingUiState(
                connection = ConnectionState.Disconnected,
                needsPermission = true,
                permissionDenied = true,
            ),
            primaryClicks = primary,
            permissionClicks = permission,
        )
        composeRule.onNodeWithTag("landing_status").assertTextEquals("需要附近设备权限")
        composeRule.onNodeWithTag("landing_primary").assertTextContains("授予附近设备权限").assertIsEnabled().performClick()
        composeRule.onNodeWithText("需要「附近设备」权限才能连接 Lolli Pro 3i。该权限仅用于查找并连接已配对的 Lolli Pro 3i，不会扫描其他设备。").assertExists()
        assertTrue(primary.isEmpty())
        assertEquals(listOf(true), permission)
    }

    @Test
    fun landing_progressStates_disablePrimaryButton() {
        val primary = mutableListOf<Boolean>()
        val state = setLanding(initial = LandingUiState(connection = ConnectionState.Connecting, needsPermission = false), primaryClicks = primary)

        composeRule.onNodeWithTag("landing_primary").assertTextContains("连接中…").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("正在连接 Lolli Pro 3i…").assertExists()

        composeRule.runOnIdle { state.value = LandingUiState(connection = ConnectionState.Handshaking, needsPermission = false) }
        composeRule.onNodeWithTag("landing_primary").assertTextContains("校验中（D8）…").assertIsNotEnabled().performClick()

        composeRule.runOnIdle { state.value = LandingUiState(connection = ConnectionState.Disconnected, reconnecting = true, needsPermission = false) }
        composeRule.onNodeWithTag("landing_status").assertTextEquals("连接已断开")
        composeRule.onNodeWithTag("landing_primary").assertTextContains("正在自动重连…").assertIsNotEnabled().performClick()
        composeRule.onNodeWithText("连接已断开，正在自动重连…").assertExists()

        composeRule.runOnIdle {
            state.value = LandingUiState(
                connection = ConnectionState.Failed("RFCOMM 连接超时"),
                needsPermission = false,
                status = "RFCOMM 连接超时",
                busy = false,
            )
        }
        composeRule.onNodeWithTag("landing_status").assertTextEquals("连接失败")
        composeRule.onNodeWithText("RFCOMM 连接超时").assertExists()
        composeRule.onNodeWithTag("landing_primary").assertTextContains("重试").assertIsEnabled().performClick()
        assertEquals(listOf(true), primary)
    }

    @Test
    fun landing_disconnectedBusy_showsConnectingProgress() {
        setLanding(
            initial = LandingUiState(
                connection = ConnectionState.Disconnected,
                needsPermission = false,
                busy = true,
            ),
        )
        composeRule.onNodeWithTag("landing_status").assertTextEquals("正在连接")
        composeRule.onNodeWithText("正在连接 Lolli Pro 3i…").assertExists()
        composeRule.onNodeWithTag("landing_primary").assertTextContains("连接中…").assertIsNotEnabled()
    }

    @Test
    fun landing_permissionDenied_takesPriorityOverBusyDisconnected() {
        setLanding(
            initial = LandingUiState(
                connection = ConnectionState.Disconnected,
                needsPermission = true,
                permissionDenied = true,
                busy = true,
            ),
        )
        composeRule.onNodeWithTag("landing_status").assertTextEquals("需要附近设备权限")
        composeRule.onNodeWithTag("landing_primary").assertTextContains("授予附近设备权限")
    }

    @Test
    fun exitConfirmDialog_connected_showsDisconnectHintAndCallbacks() {
        val cancels = mutableListOf<Boolean>()
        val confirms = mutableListOf<Boolean>()
        composeRule.setContent {
            ConsoleTheme {
                ExitConfirmDialog(
                    connected = true,
                    onCancel = { cancels += true },
                    onConfirm = { confirms += true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exit_dialog").assertExists()
        composeRule.onNodeWithText("退出 EDIFIER Lite？").assertExists()
        composeRule.onNodeWithText("退出后将断开与 Lolli Pro 3i 的连接").assertExists()
        composeRule.onNodeWithTag("exit_cancel").assertTextContains("取消").performClick()
        composeRule.onNodeWithTag("exit_confirm").assertTextContains("退出").performClick()
        assertEquals(listOf(true), cancels)
        assertEquals(listOf(true), confirms)
    }

    @Test
    fun exitConfirmDialog_disconnected_showsGenericHint() {
        composeRule.setContent {
            ConsoleTheme {
                ExitConfirmDialog(connected = false, onCancel = {}, onConfirm = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("exit_dialog").assertExists()
        composeRule.onNodeWithText("退出 EDIFIER Lite？").assertExists()
        composeRule.onNodeWithText("确定退出应用？").assertExists()
        composeRule.onNodeWithText("退出后将断开与 Lolli Pro 3i 的连接").assertDoesNotExist()
    }
}
