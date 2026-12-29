package com.kewen.pureheadphone.ui

import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.DeviceState
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.protocol.TouchMap
import com.kewen.pureheadphone.protocol.TouchSetting
import com.kewen.pureheadphone.session.ConnectionState

/** 就绪态底部的两个平级 Tab（默认「控制」）。 */
enum class ConsoleTab { Control, Touch }

/** 系统返回键在本应用内应执行的动作（按优先级由高到低；ConfirmExit 为顶层最终动作）。 */
enum class ConsoleBackAction { CloseSheet, CloseSettings, GoToControl, ConfirmExit }

/**
 * 统一解析返回键行为：抽屉 > 设置页 > 触控 Tab > 顶层确认退出。
 * 控制台「控制」Tab 根页面与落地页根页面均走 ConfirmExit，由界面弹出退出确认框。
 * 纯函数便于在没有 Activity 的情况下单测。
 */
fun resolveConsoleBack(
    sheetOpen: Boolean,
    settingsOpen: Boolean,
    activeTab: ConsoleTab,
): ConsoleBackAction = when {
    sheetOpen -> ConsoleBackAction.CloseSheet
    settingsOpen -> ConsoleBackAction.CloseSettings
    activeTab == ConsoleTab.Touch -> ConsoleBackAction.GoToControl
    else -> ConsoleBackAction.ConfirmExit
}

/** C1 控制页（「控制」Tab）的展示状态（无状态 Composable 的输入）。 */
data class ConsoleUiState(
    val battery: DeviceState? = null,
    val anc: AncMode? = null,
    val eq: EqPreset? = null,
    val ldac: LdacOption? = null,
    val scene: SceneMode? = null,
    val busy: Boolean = false,
    val syncedAtLabel: String? = null,
)

/** 「触控」Tab 的展示状态：全部来自现有 AppViewModel 的 StateFlow。 */
data class TouchSettingsUiState(
    val values: Map<String, TouchSetting> = emptyMap(),
    val busy: Boolean = false,
    val ready: Boolean = true,
    val syncedAtLabel: String? = null,
)

/** 动作抽屉的所属手势（保存到 rememberSaveable 时用 [key]）。 */
data class TouchActionSheetTarget(val side: EarSide, val gesture: TouchGesture) {
    val key: String get() = TouchMap.key(side, gesture)
}

/** 连接落地页的展示状态。 */
data class LandingUiState(
    val connection: ConnectionState = ConnectionState.Disconnected,
    val permissionDenied: Boolean = false,
    val needsPermission: Boolean = false,
    val reconnecting: Boolean = false,
    val busy: Boolean = false,
    val status: String? = null,
)

/** 设置页的展示状态。 */
data class SettingsUiState(
    val connectionLabel: String = "未连接",
    val connected: Boolean = false,
    val busy: Boolean = false,
    val syncedAtLabel: String? = null,
    val multipointSupported: Boolean? = null,
    val multipointOn: Boolean = false,
)

fun stateLabel(state: ConnectionState): String = when (state) {
    is ConnectionState.Disconnected -> "未连接"
    is ConnectionState.Connecting -> "连接中…"
    is ConnectionState.Handshaking -> "校验中（D8）…"
    is ConnectionState.Ready -> "已连接并就绪"
    is ConnectionState.Failed -> "失败：${state.reason}"
}

/** 触控页固定的 6 个字段顺序：左耳 3 个手势 → 右耳 3 个手势。 */
val TouchFieldOrder: List<Pair<EarSide, TouchGesture>> = EarSide.entries.flatMap { side ->
    TouchGesture.entries.map { gesture -> side to gesture }
}

/** 与设计稿一致的展示用标签（带空格：轻触 2 下 / 轻触 3 下 / 长按）。 */
fun gestureDisplayLabel(gesture: TouchGesture): String = when (gesture) {
    TouchGesture.DOUBLE_TAP -> "轻触 2 下"
    TouchGesture.TRIPLE_TAP -> "轻触 3 下"
    TouchGesture.LONG_PRESS -> "长按"
}

fun touchFieldKey(side: EarSide, gesture: TouchGesture): String = TouchMap.key(side, gesture)

/** 按 [TouchFieldOrder] 返回当前动作为「降噪模式」的手势 key。 */
fun ancGestureKeys(values: Map<String, TouchSetting>): List<String> =
    TouchFieldOrder.map { (side, gesture) -> touchFieldKey(side, gesture) }
        .filter { values[it]?.action == TouchAction.ANC_MODE }

/** 页内「降噪循环」上下文卡的有效手势：优先用户最近选择/点开的，否则回退到第一个降噪手势。 */
fun effectiveAncContextKey(values: Map<String, TouchSetting>, preferred: String?): String? {
    val keys = ancGestureKeys(values)
    return preferred?.takeIf { it in keys } ?: keys.firstOrNull()
}

/** 把 rememberSaveable 中保存的 key 还原为抽屉目标；非法 key 返回 null。 */
fun sheetTargetOf(key: String?): TouchActionSheetTarget? {
    if (key == null) return null
    val pair = TouchFieldOrder.firstOrNull { (side, gesture) -> touchFieldKey(side, gesture) == key } ?: return null
    return TouchActionSheetTarget(pair.first, pair.second)
}
