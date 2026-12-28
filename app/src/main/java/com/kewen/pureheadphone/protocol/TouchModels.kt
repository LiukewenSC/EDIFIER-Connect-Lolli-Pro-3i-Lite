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
    VOICE_ASSISTANT(9, "唤醒手机语音助手"),
}

/** 触控 combineIndex 与选项值来自 2026-12-28 官方 App「操控设置」真机抓包（见 docs/lolli-pro-3i-commands.md §11）。 */
object TouchMap {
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

    fun setFrame(side: EarSide, gesture: TouchGesture, action: TouchAction): ByteArray =
        LolliCommands.tapSet(combineIndex(side, gesture), action.value)
}
