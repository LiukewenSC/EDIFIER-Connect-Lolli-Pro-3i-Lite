package com.kewen.pureheadphone.protocol

/** 任务 5.2/5.3：界面状态快照 + 归约（把主动上报/推送帧还原为界面状态）。 */
data class DeviceSnapshot(
    val battery: DeviceState? = null,
    val anc: AncMode? = null,
    val eq: EqPreset? = null,
    val ldac: LdacOption? = null,
    val multipointSupported: Boolean? = null,
    val scene: SceneMode? = null,
)

object DeviceSnapshotReducer {
    fun onDisconnected(snapshot: DeviceSnapshot): DeviceSnapshot = snapshot.copy(battery = null)

    fun onFrame(snapshot: DeviceSnapshot, frame: Frame): DeviceSnapshot = when (frame.cmdIndex) {
        ProtocolConstants.CMD_ANC_QUERY ->
            (LolliCommands.parseAnc(frame.payload) as? LolliResult.Ok)?.let { snapshot.copy(anc = it.value) } ?: snapshot
        ProtocolConstants.CMD_EQ_QUERY -> when {
            LolliCommands.isEqUnavailable(frame.payload) -> snapshot.copy(eq = null)
            else -> (LolliCommands.parseEqIndex(frame.payload) as? LolliResult.Ok)?.let { snapshot.copy(eq = it.value) } ?: snapshot
        }
        ProtocolConstants.CMD_DEVICE_STATE_QUERY ->
            (LolliCommands.parseState(frame.payload) as? LolliResult.Ok)?.let { snapshot.copy(battery = it.value) } ?: snapshot
        ProtocolConstants.CMD_HD_CODEC_QUERY ->
            (LolliCommands.parseCodec(frame.payload) as? LolliResult.Ok)?.let { snapshot.copy(ldac = it.value) } ?: snapshot
        ProtocolConstants.CMD_GAME_STATE_QUERY ->
            (LolliCommands.parseGameState(frame.payload) as? LolliResult.Ok)?.let { snapshot.copy(scene = it.value) } ?: snapshot
        ProtocolConstants.CMD_GAME_STATE_SET ->
            (LolliCommands.parseSceneRr(frame.payload) as? LolliResult.Ok)?.let { snapshot.copy(scene = it.value) } ?: snapshot
        else -> snapshot
    }
}

/** 任务 7.3：Lolli Pro 3i 只暴露 4 个预设音效，不提供自定义 EQ 入口。 */
object SoundEffectUiModel {
    val presets: List<EqPreset> = EqPreset.entries
    val supportsCustomEq: Boolean = false
    val customEqVisible: Boolean get() = supportsCustomEq
}
