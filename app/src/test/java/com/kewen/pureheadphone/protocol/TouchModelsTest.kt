package com.kewen.pureheadphone.protocol

import org.junit.Assert.assertEquals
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
}
