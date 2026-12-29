package com.kewen.pureheadphone.protocol

enum class AncMode(val value: Int, val label: String) {
    DEEP(0x01, "深度降噪"),
    COMFORT(0x02, "舒适降噪"),
    WIND(0x03, "防风噪"),
    AMBIENT(0x04, "环境声"),
    OFF(0x05, "降噪关");

    companion object {
        fun fromValue(v: Int): AncMode? = entries.firstOrNull { it.value == v }
    }
}

enum class EqPreset(val value: Int, val label: String) {
    CLASSIC(0, "经典"),
    BASS(1, "低音增强"),
    VOCAL(2, "清晰人声"),
    TREBLE(3, "高音增强");

    companion object {
        fun fromValue(v: Int): EqPreset? = entries.firstOrNull { it.value == v }
    }
}

enum class LdacOption(val value: Int, val label: String) {
    OFF(0, "关闭LDAC"),
    KHZ_44_48(1, "44.1/48kHz采样率"),
    KHZ_96(2, "96kHz采样率");

    companion object {
        fun fromValue(v: Int): LdacOption? = entries.firstOrNull { it.value == v }
    }
}

/** 场景模式：官方首页第 3 页（`CommandParserHelper.getSceneModeBean` 索引 6 的 3 个子项）。 */
enum class SceneMode(val value: Int, val label: String) {
    MUSIC(0, "音乐"),
    GAME(1, "游戏"),
    SPACE(2, "空间音效");

    companion object {
        fun fromValue(v: Int): SceneMode? = entries.firstOrNull { it.value == v }
    }
}

/** 左/右耳百分比；充电盒 null 表示离线（payload[3] == 0）。 */
data class DeviceState(val leftPercent: Int, val rightPercent: Int, val casePercent: Int?)

sealed class LolliResult<out T> {
    data class Ok<T>(val value: T) : LolliResult<T>()
    data class Err(val reason: String) : LolliResult<Nothing>()
}

/** Lolli Pro 3i 命令构造与 payload 解析（命令号/payload 均来自官方 App 真机实测，见 docs/lolli-pro-3i-commands.md §10）。 */
object LolliCommands {
    private const val ANC_GROUP = 0x22
    private const val LDAC_GROUP = 0x0C

    fun d8Query(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_DEVICE_FUNCTION_QUERY)

    fun isValidD8Response(frame: Frame): Boolean =
        frame.header == ProtocolConstants.HDR_RESPONSE &&
            frame.appCode == ProtocolConstants.APP_CODE &&
            frame.cmdIndex == ProtocolConstants.CMD_DEVICE_FUNCTION_QUERY &&
            frame.payload.size == ProtocolConstants.D8_PAYLOAD_SIZE

    fun stateQuery(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_DEVICE_STATE_QUERY)

    fun parseState(payload: ByteArray): LolliResult<DeviceState> {
        if (payload.size < 4) return LolliResult.Err("状态回包长度不足: ${payload.size}")
        val left = payload[1].toInt() and 0xFF
        val right = payload[2].toInt() and 0xFF
        val caseRaw = payload[3].toInt() and 0xFF
        if (left > 100 || right > 100) return LolliResult.Err("电量取值非法: L=$left R=$right")
        val case = if (caseRaw == 0) null else if (caseRaw <= 100) caseRaw else return LolliResult.Err("充电盒电量非法: $caseRaw")
        return LolliResult.Ok(DeviceState(left, right, case))
    }

    fun ancQuery(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_ANC_QUERY)

    fun setAnc(mode: AncMode): ByteArray =
        FrameCodec.buildRequest(ProtocolConstants.CMD_ANC_SET, byteArrayOf(ANC_GROUP.toByte(), mode.value.toByte()))

    fun parseAnc(payload: ByteArray): LolliResult<AncMode> {
        if (payload.size < 2) return LolliResult.Err("降噪回包长度不足: ${payload.size}")
        if ((payload[0].toInt() and 0xFF) != ANC_GROUP) return LolliResult.Err("降噪回包组号非法: %02X".format(payload[0]))
        val v = payload[1].toInt() and 0xFF
        val mode = AncMode.fromValue(v) ?: return LolliResult.Err("未知降噪档位: $v")
        return LolliResult.Ok(mode)
    }

    fun eqQuery(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_EQ_QUERY)

    fun setEq(preset: EqPreset): ByteArray =
        FrameCodec.buildRequest(ProtocolConstants.CMD_EQ_SET, byteArrayOf(preset.value.toByte()))

    fun parseEqIndex(payload: ByteArray): LolliResult<EqPreset> {
        if (payload.isEmpty()) return LolliResult.Err("EQ 回包为空")
        val v = payload[0].toInt() and 0xFF
        val preset = EqPreset.fromValue(v) ?: return LolliResult.Err("未知音效索引: $v")
        return LolliResult.Ok(preset)
    }

    fun codecQuery(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_HD_CODEC_QUERY)

    fun setLdac(option: LdacOption): ByteArray =
        FrameCodec.buildRequest(ProtocolConstants.CMD_HD_CODEC_SET, byteArrayOf(LDAC_GROUP.toByte(), option.value.toByte()))

    fun parseCodec(payload: ByteArray): LolliResult<LdacOption> {
        if (payload.size < 2) return LolliResult.Err("解码回包长度不足: ${payload.size}")
        if ((payload[0].toInt() and 0xFF) != LDAC_GROUP) return LolliResult.Err("解码回包组号非法: %02X".format(payload[0]))
        val v = payload[1].toInt() and 0xFF
        val opt = LdacOption.fromValue(v) ?: return LolliResult.Err("未知 LDAC 选项: $v")
        return LolliResult.Ok(opt)
    }

    fun oneToTwoQuery(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_ONE_TO_TWO_QUERY)

    fun gameStateQuery(): ByteArray = FrameCodec.buildRequest(ProtocolConstants.CMD_GAME_STATE_QUERY)

    /**
     * 场景模式切换：命令 9 payload = [目标场景 rr]（官方实测：音乐→游戏 `AA EC 09 00 01 01 A1`，
     * 游戏→空间音效 `AA EC 09 00 01 02 A2`，空间音效→音乐 `AA EC 09 00 01 00 A0`）。
     */
    fun setScene(target: SceneMode): ByteArray =
        FrameCodec.buildRequest(ProtocolConstants.CMD_GAME_STATE_SET, byteArrayOf(target.value.toByte()))

    /** 命令 8 回包 payload = [当前场景 rr, 能力索引 supportIndex]；rr 仅接受 0..2。 */
    fun parseGameState(payload: ByteArray): LolliResult<SceneMode> {
        if (payload.size < 2) return LolliResult.Err("场景模式回包长度不足: ${payload.size}")
        val rr = payload[0].toInt() and 0xFF
        val scene = SceneMode.fromValue(rr) ?: return LolliResult.Err("未知场景模式: $rr")
        return LolliResult.Ok(scene)
    }

    /** 命令 9 回包/上报 payload[0] = 新场景 rr。 */
    fun parseSceneRr(payload: ByteArray): LolliResult<SceneMode> {
        if (payload.isEmpty()) return LolliResult.Err("场景设置回包为空")
        val rr = payload[0].toInt() and 0xFF
        val scene = SceneMode.fromValue(rr) ?: return LolliResult.Err("未知场景模式: $rr")
        return LolliResult.Ok(scene)
    }

    /** 非音乐场景下设备对音效查询返回 0xFF，表示无可用预设（实测游戏/空间音效场景）。 */
    fun isEqUnavailable(payload: ByteArray): Boolean =
        payload.size == 1 && (payload[0].toInt() and 0xFF) == 0xFF

    fun setOneToTwo(value: Int): ByteArray =
        FrameCodec.buildRequest(ProtocolConstants.CMD_ONE_TO_TWO_SET, byteArrayOf((value and 0xFF).toByte()))

    fun tapQuery(index: Int): ByteArray =
        FrameCodec.buildRequest(ProtocolConstants.CMD_TAP_QUERY, byteArrayOf((index and 0xFF).toByte()))

    fun tapSet(combineIndex: Int, childValue: Int): ByteArray =
        FrameCodec.buildRequest(
            ProtocolConstants.CMD_TAP_SET,
            byteArrayOf((combineIndex and 0xFF).toByte(), (childValue and 0xFF).toByte()),
        )

    /**
     * 降噪模式子项写入：241 payload = [combineIndex, 0x07, mask]（官方 8.5.7 实测：
     * 取消降噪关 `AA EC F1 00 03 01 07 03 95`、勾选降噪关 `AA EC F1 00 03 01 07 13 A5`）。
     */
    fun tapSetAncSub(combineIndex: Int, mask: Int): ByteArray =
        FrameCodec.buildRequest(
            ProtocolConstants.CMD_TAP_SET,
            byteArrayOf((combineIndex and 0xFF).toByte(), 0x07, (mask and 0xFF).toByte()),
        )

    /** 240/241 回包解析结果：group=combineIndex，action=顶层动作，subMask=多选子项位图（仅降噪模式）。 */
    data class TapState(val groupIndex: Int, val action: TouchAction, val subMask: Int?)

    /**
     * 解析 240/241 回包 payload = [group, class1, class2?]（官方 `ControlSettingViewModel.updateGroupSelected`）：
     * - group = combineIndex（01/02/03/04/08/09）
     * - class1 = 顶层动作值（01..09）
     * - class2 = 多选子项位图；仅降噪模式（07）存在，如 `01 07 13` 表示已选深度降噪+舒适降噪+降噪关
     * 241 顶层普通动作回包可为 2 字节 `[group, class1]`（无 class2）。
     */
    fun parseTapState(payload: ByteArray): LolliResult<TapState> {
        if (payload.size < 2) return LolliResult.Err("触控回包长度不足: ${payload.size}")
        val group = payload[0].toInt() and 0xFF
        val actionValue = payload[1].toInt() and 0xFF
        val action = TouchAction.fromValue(actionValue) ?: return LolliResult.Err("未知触控动作值: $actionValue")
        val subMask = if (action == TouchAction.ANC_MODE && payload.size >= 3) payload[2].toInt() and 0xFF else null
        return LolliResult.Ok(TapState(group, action, subMask))
    }

    /** 124 双设备查询回包：2 字节为 [index, value]（value==1 支持）；1 字节为 [value]（value∈{2,4} 支持）。 */
    fun isOneToTwoSupported(payload: ByteArray): Boolean = when (payload.size) {
        2 -> (payload[1].toInt() and 0xFF) == 1
        1 -> (payload[0].toInt() and 0xFF).let { it == 2 || it == 4 }
        else -> false
    }

    /** 设备异常帧（命令号 0x16）的可读提示；未知异常码返回通用文案。 */
    fun deviceExceptionMessage(payload: ByteArray): String {
        val code = payload.firstOrNull()?.toInt()?.and(0xFF)
        return when (code) {
            0x06 -> "请将耳机的左右耳放入您的双耳"
            0x07 -> "当前场景模式已是最佳EQ设置，不建议再自行调整。"
            else -> "设备拒绝了该操作（异常码 ${code?.let { "%02X".format(it) } ?: "未知"}）"
        }
    }
}
