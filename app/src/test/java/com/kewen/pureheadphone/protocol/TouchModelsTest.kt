package com.kewen.pureheadphone.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchModelsTest {
    private fun hex(side: EarSide, gesture: TouchGesture, action: TouchAction) =
        FrameCodec.toHex(TouchMap.setFrame(side, gesture, action))

    @Test
    fun combineIndexesMatchCapturedFrames() {
        assertEquals(1, TouchMap.combineIndex(EarSide.LEFT, TouchGesture.DOUBLE_TAP))
        assertEquals(3, TouchMap.combineIndex(EarSide.LEFT, TouchGesture.TRIPLE_TAP))
        assertEquals(8, TouchMap.combineIndex(EarSide.LEFT, TouchGesture.LONG_PRESS))
        assertEquals(2, TouchMap.combineIndex(EarSide.RIGHT, TouchGesture.DOUBLE_TAP))
        assertEquals(4, TouchMap.combineIndex(EarSide.RIGHT, TouchGesture.TRIPLE_TAP))
        assertEquals(9, TouchMap.combineIndex(EarSide.RIGHT, TouchGesture.LONG_PRESS))
    }

    @Test
    fun actionValuesMatchCapturedFrames() {
        assertEquals("AA EC F1 00 02 01 01 8B", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.NONE))
        assertEquals("AA EC F1 00 02 01 02 8C", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.PLAY_PAUSE))
        assertEquals("AA EC F1 00 02 01 03 8D", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.PREV))
        assertEquals("AA EC F1 00 02 01 04 8E", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.NEXT))
        assertEquals("AA EC F1 00 02 01 05 8F", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.VOL_UP))
        assertEquals("AA EC F1 00 02 01 06 90", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.VOL_DOWN))
        assertEquals("AA EC F1 00 02 01 07 91", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.ANC_MODE))
        assertEquals("AA EC F1 00 02 01 08 92", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.SCENE_MODE))
        assertEquals("AA EC F1 00 02 01 09 93", hex(EarSide.LEFT, TouchGesture.DOUBLE_TAP, TouchAction.VOICE_ASSISTANT))
    }

    @Test
    fun earGestureCombinationFrames() {
        assertEquals("AA EC F1 00 02 03 01 8D", hex(EarSide.LEFT, TouchGesture.TRIPLE_TAP, TouchAction.NONE))
        assertEquals("AA EC F1 00 02 08 01 92", hex(EarSide.LEFT, TouchGesture.LONG_PRESS, TouchAction.NONE))
        assertEquals("AA EC F1 00 02 02 01 8C", hex(EarSide.RIGHT, TouchGesture.DOUBLE_TAP, TouchAction.NONE))
        assertEquals("AA EC F1 00 02 04 01 8E", hex(EarSide.RIGHT, TouchGesture.TRIPLE_TAP, TouchAction.NONE))
        assertEquals("AA EC F1 00 02 09 01 93", hex(EarSide.RIGHT, TouchGesture.LONG_PRESS, TouchAction.NONE))
    }

    @Test
    fun sideGestureRoundTripsAllCombineIndexes() {
        assertEquals(listOf(1, 2, 3, 4, 8, 9), TouchMap.allCombineIndexes)
        TouchMap.allCombineIndexes.forEach { ci ->
            val pair = TouchMap.sideGestureOf(ci)
            assertEquals(ci, TouchMap.combineIndex(pair!!.first, pair.second))
        }
        assertEquals(null, TouchMap.sideGestureOf(5))
        assertEquals(null, TouchMap.sideGestureOf(0))
    }

    @Test
    fun actionValuesRoundTrip() {
        TouchAction.entries.forEach { action ->
            assertEquals(action, TouchAction.fromValue(action.value))
        }
        assertEquals(null, TouchAction.fromValue(0))
        assertEquals(null, TouchAction.fromValue(10))
    }

    @Test
    fun ancSubOptionsMatchCapturedBitOrderAndLabels() {
        assertEquals(listOf("深度降噪", "舒适降噪", "防风噪", "环境声", "降噪关"), AncTouchOption.entries.map { it.label })
        assertEquals(listOf(0, 1, 2, 3, 4), AncTouchOption.entries.map { it.bit })
        assertEquals(AncMode.entries.toList(), AncTouchOption.entries.map { it.ancMode })
    }

    @Test
    fun ancMaskDecodingMatchesOfficialUi() {
        // 0x13 = bit0 深度降噪 + bit1 舒适降噪 + bit4 降噪关（2026-12-28 官方操控设置实测）
        assertEquals(listOf("深度降噪", "舒适降噪", "降噪关"), TouchMap.ancLabels(0x13))
        assertEquals(3, TouchMap.ancSelectedCount(0x13))
        assertTrue(TouchMap.ancSelected(0x13, AncTouchOption.DEEP))
        assertTrue(TouchMap.ancSelected(0x13, AncTouchOption.COMFORT))
        assertTrue(!TouchMap.ancSelected(0x13, AncTouchOption.WIND))
        assertTrue(!TouchMap.ancSelected(0x13, AncTouchOption.AMBIENT))
        assertTrue(TouchMap.ancSelected(0x13, AncTouchOption.OFF))
        // 0x19 = 深度降噪 + 环境声 + 降噪关（docs §10/§11 历史回显）
        assertEquals(listOf("深度降噪", "环境声", "降噪关"), TouchMap.ancLabels(0x19))
        assertEquals(0, TouchMap.ancSelectedCount(null))
        assertEquals(emptyList<String>(), TouchMap.ancLabels(null))
    }

    @Test
    fun ancToggleValidationAllowsOneToFive() {
        assertEquals(1, TouchMap.ANC_SUB_MIN)
        assertEquals(5, TouchMap.ANC_SUB_MAX)
        // 3 选中可继续勾选到 4、5 项（解除官方 2~3 限制）
        assertEquals(0x17, TouchMap.toggleAncMask(0x13, AncTouchOption.WIND))
        assertTrue(TouchMap.isValidAncMask(0x17))
        assertEquals(0x1F, TouchMap.toggleAncMask(0x17, AncTouchOption.AMBIENT))
        assertTrue(TouchMap.isValidAncMask(0x1F))
        assertEquals(5, TouchMap.ancSelectedCount(0x1F))
        assertEquals(
            listOf("深度降噪", "舒适降噪", "防风噪", "环境声", "降噪关"),
            TouchMap.ancLabels(0x1F),
        )
        // 全选后取消任一项仍合法（4 项），可回到 3、2、1 项
        assertEquals(0x1E, TouchMap.toggleAncMask(0x1F, AncTouchOption.DEEP))
        assertTrue(TouchMap.isValidAncMask(0x1E))
        assertTrue(TouchMap.isValidAncMask(0x13))
        assertTrue(TouchMap.isValidAncMask(0x11))
        assertTrue(TouchMap.isValidAncMask(0x01))
        // 取消最后一项（0 项）非法；未知状态可勾选第一项
        assertTrue(!TouchMap.isValidAncMask(0x00))
        assertEquals(0x00, TouchMap.toggleAncMask(0x01, AncTouchOption.DEEP))
        assertTrue(TouchMap.isValidAncMask(TouchMap.toggleAncMask(null, AncTouchOption.DEEP)))
    }

    @Test
    fun ancSubWriteFramesMatchLiveCapture() {
        assertEquals(
            "AA EC F1 00 03 01 07 13 A5",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.LEFT, TouchGesture.DOUBLE_TAP, 0x13)),
        )
        assertEquals(
            "AA EC F1 00 03 01 07 11 A3",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.LEFT, TouchGesture.DOUBLE_TAP, 0x11)),
        )
        assertEquals(
            "AA EC F1 00 03 01 07 03 95",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.LEFT, TouchGesture.DOUBLE_TAP, 0x03)),
        )
        assertEquals(
            "AA EC F1 00 03 09 07 19 B3",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.RIGHT, TouchGesture.LONG_PRESS, 0x19)),
        )
        // 全选 5 项：mask=0x1F，checksum = (AA+EC+F1+00+03+01+07+1F) & 0xFF = 0xB1
        assertEquals(
            "AA EC F1 00 03 01 07 1F B1",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.LEFT, TouchGesture.DOUBLE_TAP, 0x1F)),
        )
        // 全选过程中的 4 项（0x0F）与 3 项（0x07）掩码帧
        assertEquals(
            "AA EC F1 00 03 01 07 0F A1",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.LEFT, TouchGesture.DOUBLE_TAP, 0x0F)),
        )
        assertEquals(
            "AA EC F1 00 03 01 07 07 99",
            FrameCodec.toHex(TouchMap.setAncSubFrame(EarSide.LEFT, TouchGesture.DOUBLE_TAP, 0x07)),
        )
    }
}
