package com.kewen.pureheadphone

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.DeviceState
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.session.ConnectionState
import com.kewen.pureheadphone.ui.ConsoleScreen
import com.kewen.pureheadphone.ui.ConsoleUiState
import com.kewen.pureheadphone.ui.LandingScreen
import com.kewen.pureheadphone.ui.LandingUiState
import com.kewen.pureheadphone.ui.SettingsScreen
import com.kewen.pureheadphone.ui.SettingsUiState
import com.kewen.pureheadphone.ui.TouchEditScreen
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
        "${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchAction.PLAY_PAUSE,
        "${EarSide.LEFT}:${TouchGesture.TRIPLE_TAP}" to TouchAction.NEXT,
        "${EarSide.LEFT}:${TouchGesture.LONG_PRESS}" to TouchAction.ANC_MODE,
        "${EarSide.RIGHT}:${TouchGesture.DOUBLE_TAP}" to TouchAction.PLAY_PAUSE,
        "${EarSide.RIGHT}:${TouchGesture.TRIPLE_TAP}" to TouchAction.NEXT,
        "${EarSide.RIGHT}:${TouchGesture.LONG_PRESS}" to TouchAction.VOICE_ASSISTANT,
    )

    private val readyState = ConsoleUiState(
        battery = DeviceState(100, 100, null),
        anc = AncMode.DEEP,
        eq = EqPreset.CLASSIC,
        ldac = LdacOption.OFF,
        scene = SceneMode.MUSIC,
        touchValues = sampleTouchValues,
        busy = false,
        syncedAtLabel = "12:30",
    )

    private fun setConsole(
        state: ConsoleUiState = readyState,
        onAnc: (AncMode) -> Unit = {},
        onEq: (EqPreset) -> Unit = {},
        onScene: (SceneMode) -> Unit = {},
        onLdac: (LdacOption) -> Unit = {},
        onEditTouch: () -> Unit = {},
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
                    onEditTouch = onEditTouch,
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
            "touch_summary", "touch_edit_entry", "sync_label",
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).assertExists()
        }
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
        composeRule.onNodeWithText("触控").assertExists()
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
        var editClicks = 0
        var settingsClicks = 0
        setConsole(
            onAnc = { ancClicks += it },
            onEq = { eqClicks += it },
            onScene = { sceneClicks += it },
            onLdac = { ldacClicks += it },
            onEditTouch = { editClicks++ },
            onOpenSettings = { settingsClicks++ },
        )

        composeRule.onNodeWithTag("anc_AMBIENT").performClick()
        composeRule.onNodeWithTag("scene_GAME").performClick()
        composeRule.onNodeWithTag("eq_BASS").performClick()
        composeRule.onNodeWithTag("ldac_KHZ_44_48").performClick()
        composeRule.onNodeWithTag("touch_edit_entry").performClick()
        composeRule.onNodeWithTag("settings_entry").performClick()

        assertEquals(listOf(AncMode.AMBIENT), ancClicks)
        assertEquals(listOf(SceneMode.GAME), sceneClicks)
        assertEquals(listOf(EqPreset.BASS), eqClicks)
        assertEquals(listOf(LdacOption.KHZ_44_48), ldacClicks)
        assertEquals(1, editClicks)
        assertEquals(1, settingsClicks)

        // 触控摘要卡只读：不触发任何修改回调
        composeRule.onNodeWithTag("touch_summary").assertHasNoClickAction()
        composeRule.onNodeWithTag("touch_summary_LEFT").assertTextContains("轻触 2 下")
        composeRule.onNodeWithTag("touch_summary_RIGHT").assertTextContains("唤醒手机语音助手")
        assertEquals(1, editClicks)
    }

    @Test
    fun console_unknownValues_showPlaceholdersAndNoSelection() {
        setConsole(
            ConsoleUiState(
                battery = null, anc = null, eq = null, ldac = null, scene = null,
                touchValues = emptyMap(), busy = false, syncedAtLabel = null,
            ),
        )
        composeRule.onNodeWithTag("battery_card").assertTextContains("—")
        composeRule.onAllNodesWithText("当前 未读取").assertCountEquals(4)
        composeRule.onNodeWithTag("scene_MUSIC").assertIsNotSelected()
        composeRule.onNodeWithTag("scene_SPACE").assertIsNotSelected()
        // 场景未读取时音效仍可点击，不显示锁定提示
        composeRule.onNodeWithTag("eq_CLASSIC").assertIsEnabled()
        composeRule.onNodeWithTag("eq_lock_notice").assertDoesNotExist()
        // 触控摘要左右两列（合并语义）各 3 行均显示「未设置」
        composeRule.onAllNodesWithText("未设置").assertCountEquals(2)
        composeRule.onNodeWithTag("touch_summary_LEFT").assertTextContains("未设置")
        composeRule.onNodeWithTag("touch_summary_RIGHT").assertTextContains("未设置")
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

    // ---------- 触控编辑页 ----------

    private fun setTouchEdit(
        initialSide: EarSide = EarSide.LEFT,
        values: Map<String, TouchAction> = emptyMap(),
        busy: Boolean = false,
        ready: Boolean = true,
        picks: MutableList<Triple<EarSide, TouchGesture, TouchAction>> = mutableListOf(),
        backs: MutableList<Boolean> = mutableListOf(),
    ): MutableState<EarSide> {
        lateinit var sideState: MutableState<EarSide>
        composeRule.setContent {
            sideState = remember { mutableStateOf(initialSide) }
            ConsoleTheme {
                TouchEditScreen(
                    side = sideState.value,
                    values = values,
                    busy = busy,
                    ready = ready,
                    onSide = { sideState.value = it },
                    onPick = { s, g, a -> picks += Triple(s, g, a) },
                    onBack = { backs += true },
                )
            }
        }
        return sideState
    }

    @Test
    fun touchEdit_showsNineActionsPerGesture_andSwitchesSide() {
        val picks = mutableListOf<Triple<EarSide, TouchGesture, TouchAction>>()
        val backs = mutableListOf<Boolean>()
        setTouchEdit(picks = picks, backs = backs)

        composeRule.onNodeWithTag("touch_side_LEFT").assertIsSelected()
        composeRule.onNodeWithTag("touch_side_RIGHT").assertIsNotSelected()
        composeRule.onNodeWithTag("touch_side_RIGHT").performClick()
        composeRule.onNodeWithTag("touch_side_RIGHT").assertIsSelected()

        // 切换耳侧不触发动作修改
        assertTrue(picks.isEmpty())

        TouchGesture.entries.forEach { gesture ->
            assertEquals(9, TouchAction.entries.size)
            TouchAction.entries.forEach { action ->
                composeRule.onNodeWithTag("touch_option_RIGHT_${gesture.name}_${action.name}").assertExists()
            }
            composeRule.onNodeWithTag("touch_group_${gesture.name}").assertExists()
        }
        // 每个动作文案在 3 个手势分组中各出现 1 次
        TouchAction.entries.forEach { action ->
            composeRule.onAllNodesWithText(action.label).assertCountEquals(3)
        }
        composeRule.onAllNodesWithText("当前 未设置").assertCountEquals(3)
        composeRule.onNodeWithText("降噪模式 / 场景模式仅切换顶层动作，子项设置首版不提供。").assertExists()

        composeRule.onNodeWithTag("back_button").performClick()
        assertEquals(listOf(true), backs)
    }

    @Test
    fun touchEdit_selectionDispatchesTriple_andBusyOrNotReadyDisables() {
        val picks = mutableListOf<Triple<EarSide, TouchGesture, TouchAction>>()
        setTouchEdit(
            values = mapOf("${EarSide.LEFT}:${TouchGesture.DOUBLE_TAP}" to TouchAction.NONE),
            picks = picks,
        )
        composeRule.onNodeWithTag("touch_option_LEFT_DOUBLE_TAP_NONE").assertIsSelected()
        composeRule.onNodeWithTag("touch_option_LEFT_DOUBLE_TAP_PLAY_PAUSE").performClick()
        assertEquals(
            listOf(Triple(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.PLAY_PAUSE)),
            picks,
        )
    }

    @Test
    fun touchEdit_busy_disablesOptionsButAllowsBack() {
        val picks = mutableListOf<Triple<EarSide, TouchGesture, TouchAction>>()
        val backs = mutableListOf<Boolean>()
        setTouchEdit(busy = true, picks = picks, backs = backs)
        composeRule.onNodeWithTag("touch_option_LEFT_DOUBLE_TAP_PLAY_PAUSE").assertIsNotEnabled()
        composeRule.onNodeWithTag("touch_option_LEFT_DOUBLE_TAP_PLAY_PAUSE").performClick()
        composeRule.onNodeWithTag("touch_side_RIGHT").assertIsNotEnabled()
        assertTrue(picks.isEmpty())
        composeRule.onNodeWithTag("back_button").performClick()
        assertEquals(listOf(true), backs)
    }

    @Test
    fun touchEdit_notReady_disablesOptions() {
        val picks = mutableListOf<Triple<EarSide, TouchGesture, TouchAction>>()
        setTouchEdit(ready = false, picks = picks)
        composeRule.onNodeWithTag("touch_option_LEFT_TRIPLE_TAP_NEXT").assertIsNotEnabled()
        composeRule.onNodeWithTag("touch_option_LEFT_TRIPLE_TAP_NEXT").performClick()
        assertTrue(picks.isEmpty())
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
    fun landing_disconnectedBusy_disablesPrimary() {
        setLanding(
            initial = LandingUiState(
                connection = ConnectionState.Disconnected,
                needsPermission = false,
                busy = true,
            ),
        )
        composeRule.onNodeWithTag("landing_primary").assertTextContains("连接耳机").assertIsNotEnabled()
    }
}
