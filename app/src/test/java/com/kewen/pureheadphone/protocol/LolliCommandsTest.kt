package com.kewen.pureheadphone.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LolliCommandsTest {
    @Test
    fun d8QueryAndValidation() {
        assertEquals("AA EC D8 00 00 6E", FrameCodec.toHex(LolliCommands.d8Query()))
        val payload = FrameCodec.hexToBytes("C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02")
        val ok = Frame(0xBB, 0xEC, 0xD8, payload)
        assertTrue(LolliCommands.isValidD8Response(ok))
        val wrongLen = Frame(0xBB, 0xEC, 0xD8, payload.copyOf(payload.size - 1))
        assertTrue(!LolliCommands.isValidD8Response(wrongLen))
        val wrongApp = Frame(0xBB, 0x00, 0xD8, payload)
        assertTrue(!LolliCommands.isValidD8Response(wrongApp))
    }

    @Test
    fun parseDeviceStateSamples() {
        assertEquals(
            LolliResult.Ok(DeviceState(100, 100, null)),
            LolliCommands.parseState(FrameCodec.hexToBytes("03 64 64 00 03 11")),
        )
        assertEquals(
            LolliResult.Ok(DeviceState(89, 88, null)),
            LolliCommands.parseState(FrameCodec.hexToBytes("03 59 58 00 03 11")),
        )
        assertEquals(
            LolliResult.Ok(DeviceState(100, 99, 80)),
            LolliCommands.parseState(FrameCodec.hexToBytes("03 64 63 50 03 11")),
        )
        assertTrue(LolliCommands.parseState(byteArrayOf(0x03, 0x64)) is LolliResult.Err)
        assertTrue(LolliCommands.parseState(FrameCodec.hexToBytes("03 99 64 00 03 11")) is LolliResult.Err)
        assertTrue(LolliCommands.parseState(FrameCodec.hexToBytes("03 64 64 C8 03 11")) is LolliResult.Err)
    }

    @Test
    fun ancGoldensAndParsing() {
        assertEquals("AA EC C1 00 02 22 01 7C", FrameCodec.toHex(LolliCommands.setAnc(AncMode.DEEP)))
        assertEquals("AA EC C1 00 02 22 02 7D", FrameCodec.toHex(LolliCommands.setAnc(AncMode.COMFORT)))
        assertEquals("AA EC C1 00 02 22 03 7E", FrameCodec.toHex(LolliCommands.setAnc(AncMode.WIND)))
        assertEquals("AA EC C1 00 02 22 04 7F", FrameCodec.toHex(LolliCommands.setAnc(AncMode.AMBIENT)))
        assertEquals("AA EC C1 00 02 22 05 80", FrameCodec.toHex(LolliCommands.setAnc(AncMode.OFF)))
        assertEquals("AA EC CC 00 00 62", FrameCodec.toHex(LolliCommands.ancQuery()))

        AncMode.entries.forEach { mode ->
            assertEquals(LolliResult.Ok(mode), LolliCommands.parseAnc(byteArrayOf(0x22, mode.value.toByte())))
        }
        assertTrue(LolliCommands.parseAnc(byteArrayOf(0x22)) is LolliResult.Err)
        assertTrue(LolliCommands.parseAnc(byteArrayOf(0x21, 0x01)) is LolliResult.Err)
        assertTrue(LolliCommands.parseAnc(byteArrayOf(0x22, 0x06)) is LolliResult.Err)
    }

    @Test
    fun eqGoldensAndParsing() {
        assertEquals("AA EC C4 00 01 00 5B", FrameCodec.toHex(LolliCommands.setEq(EqPreset.CLASSIC)))
        assertEquals("AA EC C4 00 01 01 5C", FrameCodec.toHex(LolliCommands.setEq(EqPreset.BASS)))
        assertEquals("AA EC D5 00 00 6B", FrameCodec.toHex(LolliCommands.eqQuery()))
        EqPreset.entries.forEach { p ->
            assertEquals(LolliResult.Ok(p), LolliCommands.parseEqIndex(byteArrayOf(p.value.toByte())))
        }
        assertTrue(LolliCommands.parseEqIndex(byteArrayOf()) is LolliResult.Err)
        assertTrue(LolliCommands.parseEqIndex(byteArrayOf(0x09)) is LolliResult.Err)
    }

    @Test
    fun codecGoldensAndParsing() {
        assertEquals("AA EC 91 00 00 27", FrameCodec.toHex(LolliCommands.codecQuery()))
        assertEquals("AA EC 92 00 02 0C 00 36", FrameCodec.toHex(LolliCommands.setLdac(LdacOption.OFF)))
        assertEquals("AA EC 92 00 02 0C 01 37", FrameCodec.toHex(LolliCommands.setLdac(LdacOption.KHZ_44_48)))
        assertEquals("AA EC 92 00 02 0C 02 38", FrameCodec.toHex(LolliCommands.setLdac(LdacOption.KHZ_96)))
        assertEquals(LolliResult.Ok(LdacOption.OFF), LolliCommands.parseCodec(FrameCodec.hexToBytes("0C 00")))
        assertEquals(LolliResult.Ok(LdacOption.KHZ_44_48), LolliCommands.parseCodec(FrameCodec.hexToBytes("0C 01")))
        assertEquals(LolliResult.Ok(LdacOption.KHZ_96), LolliCommands.parseCodec(FrameCodec.hexToBytes("0C 02")))
        assertTrue(LolliCommands.parseCodec(byteArrayOf(0x0C)) is LolliResult.Err)
        assertTrue(LolliCommands.parseCodec(FrameCodec.hexToBytes("0B 01")) is LolliResult.Err)
        assertTrue(LolliCommands.parseCodec(FrameCodec.hexToBytes("0C 09")) is LolliResult.Err)
    }

    @Test
    fun oneToTwoAndTapGoldens() {
        assertEquals("AA EC 7C 00 00 12", FrameCodec.toHex(LolliCommands.oneToTwoQuery()))
        assertEquals("AA EC F0 00 01 01 88", FrameCodec.toHex(LolliCommands.tapQuery(1)))
        assertEquals("AA EC F0 00 01 04 8B", FrameCodec.toHex(LolliCommands.tapQuery(4)))
        assertEquals("AA EC F1 00 02 01 07 91", FrameCodec.toHex(LolliCommands.tapSet(1, 7)))
        assertEquals("AA EC F1 00 02 01 08 92", FrameCodec.toHex(LolliCommands.tapSet(1, 8)))
        // 降噪子项写入：241 [combineIndex, 0x07, mask]，checksum 来自官方 App 真机抓帧
        assertEquals("AA EC F1 00 03 01 07 13 A5", FrameCodec.toHex(LolliCommands.tapSetAncSub(1, 0x13)))
        assertEquals("AA EC F1 00 03 01 07 11 A3", FrameCodec.toHex(LolliCommands.tapSetAncSub(1, 0x11)))
        assertEquals("AA EC F1 00 03 01 07 03 95", FrameCodec.toHex(LolliCommands.tapSetAncSub(1, 0x03)))
    }

    @Test
    fun parseTapStateFromCapturedFrames() {
        // 240 查询回包 [group, class1, class2]：右耳双击/三击/长按 = 无功能(01)，class2=00
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(2, TouchAction.NONE, null)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("02 01 00")),
        )
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(4, TouchAction.NONE, null)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("04 01 00")),
        )
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(9, TouchAction.NONE, null)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("09 01 00")),
        )
        // 241 降噪子项回显 / 240 上报：[01, 07, 13] = 左耳双击 降噪模式，mask 0x13
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(1, TouchAction.ANC_MODE, 0x13)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("01 07 13")),
        )
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(1, TouchAction.ANC_MODE, 0x03)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("01 07 03")),
        )
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(1, TouchAction.ANC_MODE, 0x11)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("01 07 11")),
        )
        // 241 顶层普通动作回包 2 字节 [02, 08] = 右耳双击 场景模式（无子项）
        assertEquals(
            LolliResult.Ok(LolliCommands.TapState(2, TouchAction.SCENE_MODE, null)),
            LolliCommands.parseTapState(FrameCodec.hexToBytes("02 08")),
        )
        assertTrue(LolliCommands.parseTapState(byteArrayOf()) is LolliResult.Err)
        assertTrue(LolliCommands.parseTapState(byteArrayOf(0x01)) is LolliResult.Err)
        assertTrue(LolliCommands.parseTapState(FrameCodec.hexToBytes("01 00")) is LolliResult.Err)
        assertTrue(LolliCommands.parseTapState(FrameCodec.hexToBytes("01 0A")) is LolliResult.Err)
    }

    @Test
    fun sceneModeGoldensAndParsing() {
        assertEquals("AA EC 08 00 00 9E", FrameCodec.toHex(LolliCommands.gameStateQuery()))
        assertEquals("AA EC 09 00 01 01 A1", FrameCodec.toHex(LolliCommands.setScene(SceneMode.GAME)))
        assertEquals("AA EC 09 00 01 02 A2", FrameCodec.toHex(LolliCommands.setScene(SceneMode.SPACE)))
        assertEquals("AA EC 09 00 01 00 A0", FrameCodec.toHex(LolliCommands.setScene(SceneMode.MUSIC)))
        assertEquals(LolliResult.Ok(SceneMode.MUSIC), LolliCommands.parseGameState(FrameCodec.hexToBytes("00 06")))
        assertEquals(LolliResult.Ok(SceneMode.GAME), LolliCommands.parseGameState(FrameCodec.hexToBytes("01 06")))
        assertEquals(LolliResult.Ok(SceneMode.SPACE), LolliCommands.parseGameState(FrameCodec.hexToBytes("02 06")))
        assertTrue(LolliCommands.parseGameState(byteArrayOf(0x00)) is LolliResult.Err)
        assertTrue(LolliCommands.parseGameState(FrameCodec.hexToBytes("03 06")) is LolliResult.Err)
        assertEquals(LolliResult.Ok(SceneMode.GAME), LolliCommands.parseSceneRr(byteArrayOf(0x01)))
        assertTrue(LolliCommands.parseSceneRr(byteArrayOf()) is LolliResult.Err)
        assertTrue(LolliCommands.parseSceneRr(byteArrayOf(0x07)) is LolliResult.Err)
    }

    @Test
    fun deviceExceptionMessages() {
        assertEquals("请将耳机的左右耳放入您的双耳", LolliCommands.deviceExceptionMessage(byteArrayOf(0x06)))
        assertEquals(
            "当前场景模式已是最佳EQ设置，不建议再自行调整。",
            LolliCommands.deviceExceptionMessage(byteArrayOf(0x07)),
        )
        val unknown = LolliCommands.deviceExceptionMessage(byteArrayOf(0x09))
        assertTrue(unknown.contains("09"))
        assertTrue(LolliCommands.deviceExceptionMessage(byteArrayOf()).contains("未知"))
    }
}
