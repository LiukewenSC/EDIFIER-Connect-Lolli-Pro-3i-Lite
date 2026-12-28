package com.kewen.pureheadphone.ui

import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.DeviceState
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.session.ConnectionState

/** C1 一屏控制台的展示状态（无状态 Composable 的输入）。 */
data class ConsoleUiState(
    val battery: DeviceState? = null,
    val anc: AncMode? = null,
    val eq: EqPreset? = null,
    val ldac: LdacOption? = null,
    val scene: SceneMode? = null,
    val touchValues: Map<String, TouchAction> = emptyMap(),
    val busy: Boolean = false,
    val syncedAtLabel: String? = null,
)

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
