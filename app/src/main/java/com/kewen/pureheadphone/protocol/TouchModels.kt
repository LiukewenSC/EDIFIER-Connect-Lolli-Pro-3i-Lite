package com.kewen.pureheadphone.protocol

enum class EarSide(val label: String) { LEFT("左耳"), RIGHT("右耳") }

enum class TouchGesture(val label: String) { DOUBLE_TAP("轻触2下"), TRIPLE_TAP("轻触3下"), LONG_PRESS("长按") }

enum class TouchAction(val value: Int, val label: String) {
    NONE(1, "无功能"),
    PLAY_PAUSE(2, "播放/暂停"),
    PREV(3, "上一曲"),
    NEXT(4, "下一曲"),
    VOL_UP(5, "音量加"),
    VOL_DOWN(6, "音量减"),
    ANC_MODE(7, "降噪模式"),
    SCENE_MODE(8, "场景模式"),
    VOICE_ASSISTANT(9, "唤醒手机语音助手");

    companion object {
        fun fromValue(v: Int): TouchAction? = entries.firstOrNull { it.value == v }
    }
}

/**
 * 触控「降噪模式」可循环的 5 个降噪子项；枚举顺序即固件位图 bit 顺序
 * （bit0=深度降噪、bit1=舒适降噪、bit2=防风噪、bit3=环境声、bit4=降噪关，
 * 2026-12-28 官方 App 8.5.7「操控设置」实测，见 docs/lolli-pro-3i-commands.md §11）。
 */
enum class AncTouchOption(val bit: Int, val ancMode: AncMode, val label: String) {
    DEEP(0, AncMode.DEEP, "深度降噪"),
    COMFORT(1, AncMode.COMFORT, "舒适降噪"),
    WIND(2, AncMode.WIND, "防风噪"),
    AMBIENT(3, AncMode.AMBIENT, "环境声"),
    OFF(4, AncMode.OFF, "降噪关"),
}

/** 某个手势的当前触控配置：顶层动作 + 多选子项位图（仅降噪模式有子项）。 */
data class TouchSetting(val action: TouchAction, val subMask: Int? = null)

/** 触控 combineIndex 与选项值来自 2026-12-28 官方 App「操控设置」真机抓包（见 docs/lolli-pro-3i-commands.md §11）。 */
object TouchMap {
    /**
     * 降噪子项选择数量限制。官方客户端为 2~3 项，此处按用户要求解除该限制：
     * 允许自由勾选 1~5 项（至少保留 1 项；是否被固件接受以设备回显为准）。
     */
    const val ANC_SUB_MIN = 1
    const val ANC_SUB_MAX = 5
    const val ANC_SUB_MASK = 0x1F

    /** 全部 6 个 combineIndex（左/右耳 × 轻触2下/轻触3下/长按）。 */
    val allCombineIndexes: List<Int> = listOf(1, 2, 3, 4, 8, 9)

    fun combineIndex(side: EarSide, gesture: TouchGesture): Int = when (side) {
        EarSide.LEFT -> when (gesture) {
            TouchGesture.DOUBLE_TAP -> 1
            TouchGesture.TRIPLE_TAP -> 3
            TouchGesture.LONG_PRESS -> 8
        }
        EarSide.RIGHT -> when (gesture) {
            TouchGesture.DOUBLE_TAP -> 2
            TouchGesture.TRIPLE_TAP -> 4
            TouchGesture.LONG_PRESS -> 9
        }
    }

    /** combineIndex 反查（1/2/3/4/8/9 → 耳侧 + 手势），未知索引返回 null。 */
    fun sideGestureOf(combineIndex: Int): Pair<EarSide, TouchGesture>? = when (combineIndex) {
        1 -> EarSide.LEFT to TouchGesture.DOUBLE_TAP
        3 -> EarSide.LEFT to TouchGesture.TRIPLE_TAP
        8 -> EarSide.LEFT to TouchGesture.LONG_PRESS
        2 -> EarSide.RIGHT to TouchGesture.DOUBLE_TAP
        4 -> EarSide.RIGHT to TouchGesture.TRIPLE_TAP
        9 -> EarSide.RIGHT to TouchGesture.LONG_PRESS
        else -> null
    }

    fun key(side: EarSide, gesture: TouchGesture): String = "$side:$gesture"

    /** 顶层动作写入：241 [combineIndex, actionValue]。 */
    fun setFrame(side: EarSide, gesture: TouchGesture, action: TouchAction): ByteArray =
        LolliCommands.tapSet(combineIndex(side, gesture), action.value)

    /** 降噪模式子项写入：241 [combineIndex, 0x07, mask]。 */
    fun setAncSubFrame(side: EarSide, gesture: TouchGesture, mask: Int): ByteArray =
        LolliCommands.tapSetAncSub(combineIndex(side, gesture), mask)

    fun ancSelected(mask: Int?, option: AncTouchOption): Boolean =
        mask != null && ((mask shr option.bit) and 1) == 1

    fun ancSelectedCount(mask: Int?): Int = if (mask == null) 0 else Integer.bitCount(mask and ANC_SUB_MASK)

    fun ancLabels(mask: Int?): List<String> =
        AncTouchOption.entries.filter { ancSelected(mask, it) }.map { it.label }

    fun toggleAncMask(mask: Int?, option: AncTouchOption): Int =
        (mask ?: 0) xor (1 shl option.bit)

    /** 解除官方 2~3 项限制：新位图计数在 1~5 之间即允许（5 位位图上限为 5，唯一非法情况是取消到 0 项）。 */
    fun isValidAncMask(newMask: Int): Boolean {
        val newCount = ancSelectedCount(newMask)
        return newCount in ANC_SUB_MIN..ANC_SUB_MAX
    }
}
