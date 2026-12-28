package com.kewen.pureheadphone.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceSnapshotReducerTest {
    private fun frame(cmd: Int, vararg payload: Int) =
        Frame(0xBB, 0xEC, cmd, payload.map { it.toByte() }.toByteArray())

    @Test
    fun ancReportUpdatesAncMode() {
        val s0 = DeviceSnapshot(anc = AncMode.DEEP)
        val s1 = DeviceSnapshotReducer.onFrame(s0, frame(0xCC, 0x22, 0x05))
        assertEquals(AncMode.OFF, s1.anc)
        val bad = DeviceSnapshotReducer.onFrame(s1, frame(0xCC, 0x22, 0x09))
        assertEquals(AncMode.OFF, bad.anc)
    }

    @Test
    fun eqPushUpdatesEqPreset() {
        val s1 = DeviceSnapshotReducer.onFrame(DeviceSnapshot(), frame(0xD5, 0x01))
        assertEquals(EqPreset.BASS, s1.eq)
        val bad = DeviceSnapshotReducer.onFrame(s1, frame(0xD5))
        assertEquals(EqPreset.BASS, bad.eq)
        // 非音乐场景设备回报 0xFF，表示无可用音效预设
        val none = DeviceSnapshotReducer.onFrame(s1, frame(0xD5, 0xFF))
        assertEquals(null, none.eq)
        assertTrue(LolliCommands.isEqUnavailable(byteArrayOf(0xFF.toByte())))
        assertFalse(LolliCommands.isEqUnavailable(byteArrayOf(0x00)))
    }

    @Test
    fun stateFrameUpdatesBatteryAndDisconnectClearsIt() {
        val s1 = DeviceSnapshotReducer.onFrame(DeviceSnapshot(), frame(0xF2, 0x03, 0x64, 0x63, 0x50, 0x03, 0x11))
        assertEquals(DeviceState(100, 99, 80), s1.battery)
        val s2 = DeviceSnapshotReducer.onDisconnected(s1)
        assertEquals(null, s2.battery)
        assertEquals(AncMode.DEEP, DeviceSnapshotReducer.onDisconnected(DeviceSnapshot(anc = AncMode.DEEP)).anc?.let { AncMode.DEEP })
    }

    @Test
    fun codecAndUnknownFrames() {
        val s1 = DeviceSnapshotReducer.onFrame(DeviceSnapshot(), frame(0x91, 0x0C, 0x01))
        assertEquals(LdacOption.KHZ_44_48, s1.ldac)
        val s2 = DeviceSnapshotReducer.onFrame(s1, frame(0x10, 0x11, 0x22))
        assertEquals(s1, s2)
    }

    @Test
    fun sceneFramesUpdateSceneMode() {
        val s1 = DeviceSnapshotReducer.onFrame(DeviceSnapshot(), frame(0x08, 0x00, 0x06))
        assertEquals(SceneMode.MUSIC, s1.scene)
        val s2 = DeviceSnapshotReducer.onFrame(s1, frame(0x09, 0x01, 0x00))
        assertEquals(SceneMode.GAME, s2.scene)
        val bad = DeviceSnapshotReducer.onFrame(s2, frame(0x08, 0x05, 0x06))
        assertEquals(SceneMode.GAME, bad.scene)
        val bad2 = DeviceSnapshotReducer.onFrame(s2, frame(0x09))
        assertEquals(SceneMode.GAME, bad2.scene)
        val disconnected = DeviceSnapshotReducer.onDisconnected(s2)
        assertEquals(SceneMode.GAME, disconnected.scene)
    }

    @Test
    fun soundEffectsExposeFourPresetsWithoutCustomEq() {
        assertEquals(4, SoundEffectUiModel.presets.size)
        assertEquals(listOf("经典", "低音增强", "清晰人声", "高音增强"), SoundEffectUiModel.presets.map { it.label })
        assertFalse(SoundEffectUiModel.supportsCustomEq)
        assertFalse(SoundEffectUiModel.customEqVisible)
    }

    @Test
    fun oneToTwoSupportParsing() {
        assertTrue(LolliCommands.isOneToTwoSupported(byteArrayOf(0x00, 0x01)))
        assertFalse(LolliCommands.isOneToTwoSupported(byteArrayOf(0x00, 0x00)))
        assertTrue(LolliCommands.isOneToTwoSupported(byteArrayOf(0x02)))
        assertTrue(LolliCommands.isOneToTwoSupported(byteArrayOf(0x04)))
        assertFalse(LolliCommands.isOneToTwoSupported(byteArrayOf(0x01)))
        assertFalse(LolliCommands.isOneToTwoSupported(byteArrayOf()))
        assertEquals("AA EC 7D 00 01 01 15", FrameCodec.toHex(LolliCommands.setOneToTwo(1)))
    }
}
