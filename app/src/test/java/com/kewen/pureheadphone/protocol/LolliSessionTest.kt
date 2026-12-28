package com.kewen.pureheadphone.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LolliSessionStateMachineTest {
    private val d8Payload = FrameCodec.hexToBytes(
        "C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02",
    )
    private val d8Frame = Frame(0xBB, 0xEC, 0xD8, d8Payload)

    @Test
    fun handshakeSuccessBecomesReady() {
        val sm = LolliSessionStateMachine(handshakeTimeoutMs = 3000)
        assertEquals(SessionState.DISCONNECTED, sm.state)
        assertFalse(sm.canSendBusiness())
        sm.onConnectStarted()
        assertEquals(SessionState.CONNECTING, sm.state)
        val frame = sm.onTransportConnected(nowMs = 1000)
        assertEquals("AA EC D8 00 00 6E", FrameCodec.toHex(frame))
        assertEquals(SessionState.HANDSHAKING, sm.state)
        assertFalse(sm.canSendBusiness())
        assertEquals(SessionState.READY, sm.onFrame(d8Frame))
        assertTrue(sm.canSendBusiness())
        assertEquals(1, sm.attempts)
    }

    @Test
    fun handshakeTimeoutFails() {
        val sm = LolliSessionStateMachine(handshakeTimeoutMs = 3000)
        sm.onConnectStarted()
        sm.onTransportConnected(nowMs = 1000)
        assertEquals(SessionState.HANDSHAKING, sm.onTick(3999))
        assertEquals(SessionState.FAILED, sm.onTick(4000))
        assertTrue(sm.failureReason!!.contains("超时"))
        assertFalse(sm.canSendBusiness())
    }

    @Test
    fun corruptedD8ResponseFails() {
        val sm = LolliSessionStateMachine()
        sm.onConnectStarted()
        sm.onTransportConnected(0)
        val bad = Frame(0xBB, 0xEC, 0xD8, d8Payload.copyOf(d8Payload.size - 1))
        assertEquals(SessionState.FAILED, sm.onFrame(bad))
        assertFalse(sm.canSendBusiness())
    }

    @Test
    fun nonD8FrameDuringHandshakeIsIgnoredThenValidD8Readies() {
        val sm = LolliSessionStateMachine()
        sm.onConnectStarted()
        sm.onTransportConnected(0)
        assertEquals(SessionState.HANDSHAKING, sm.onFrame(Frame(0xBB, 0xEC, 0xF2, byteArrayOf(0x03, 0x64, 0x64, 0x00))))
        assertEquals(SessionState.READY, sm.onFrame(d8Frame))
    }

    @Test
    fun wrongAppCodeD8FrameFailsHandshake() {
        val sm = LolliSessionStateMachine()
        sm.onConnectStarted()
        sm.onTransportConnected(0)
        assertEquals(SessionState.FAILED, sm.onFrame(Frame(0xBB, 0x00, 0xD8, d8Payload)))
        assertFalse(sm.canSendBusiness())
    }

    @Test
    fun deviceExceptionDuringHandshakeFailsWithMappedMessage() {
        val sm = LolliSessionStateMachine()
        sm.onConnectStarted()
        sm.onTransportConnected(0)
        val ex = Frame(0xBB, 0xEC, 0x16, byteArrayOf(0x06))
        assertEquals(SessionState.FAILED, sm.onFrame(ex))
        assertTrue(sm.failureReason!!.contains("请将耳机的左右耳放入您的双耳"))
    }

    @Test
    fun failedCanRetryAndDisconnectResets() {
        val sm = LolliSessionStateMachine()
        sm.onConnectStarted()
        sm.onTransportConnected(0)
        sm.onFrame(d8Frame)
        assertTrue(sm.canSendBusiness())
        sm.onDisconnected()
        assertEquals(SessionState.DISCONNECTED, sm.state)
        assertFalse(sm.canSendBusiness())

        sm.onConnectStarted()
        sm.onTransportConnected(10)
        assertEquals(SessionState.HANDSHAKING, sm.state)
        assertFalse(sm.canSendBusiness())
        assertEquals(SessionState.READY, sm.onFrame(d8Frame))
        assertEquals(2, sm.attempts)

        sm.onDisconnected()
        sm.retry()
        assertEquals(SessionState.CONNECTING, sm.state)
        assertNotEquals(SessionState.FAILED, sm.state)
    }
}

class PendingCommandsTest {
    private fun frame(cmd: Int, vararg payload: Int) = Frame(0xBB, 0xEC, cmd, payload.map { it.toByte() }.toByteArray())

    @Test
    fun normalReplyMatchesAndRemovesPending() {
        val pending = PendingCommands(timeoutMs = 3000)
        assertTrue(pending.register(0xF2, nowMs = 100))
        assertEquals(1, pending.pendingCount)
        val outcome = pending.onFrame(frame(0xF2, 0x03, 0x64, 0x64, 0x00), nowMs = 200)
        assertTrue(outcome is CommandOutcome.Matched)
        assertEquals(0xF2, (outcome as CommandOutcome.Matched).frame.cmdIndex)
        assertEquals(0, pending.pendingCount)
    }

    @Test
    fun duplicateRegisterRejected() {
        val pending = PendingCommands()
        assertTrue(pending.register(0xC4, 0))
        assertFalse(pending.register(0xC4, 10))
    }

    @Test
    fun timeoutExpiresPendingAndLateFrameBecomesEvent() {
        val pending = PendingCommands(timeoutMs = 3000)
        pending.register(0xF2, nowMs = 0)
        assertTrue(pending.timedOut(2999).isEmpty())
        assertEquals(listOf(0xF2), pending.timedOut(3000))
        assertEquals(0, pending.pendingCount)
        val late = pending.onFrame(frame(0xF2, 0x03, 0x64, 0x64, 0x00), nowMs = 3100)
        assertTrue(late is CommandOutcome.Event)

        // onFrame 也会清理已超时的等待项
        pending.register(0xCC, nowMs = 4000)
        val expiredOutcome = pending.onFrame(frame(0xCC, 0x22, 0x04), nowMs = 7000)
        assertTrue(expiredOutcome is CommandOutcome.Event)
    }

    @Test
    fun deviceExceptionEndsOldestPendingWithMappedMessage() {
        val pending = PendingCommands()
        pending.register(0xC1, nowMs = 0)
        val outcome = pending.onFrame(frame(0x16, 0x06), nowMs = 100)
        assertTrue(outcome is CommandOutcome.DeviceError)
        outcome as CommandOutcome.DeviceError
        assertEquals(0xC1, outcome.cmdIndex)
        assertEquals(0x06, outcome.code)
        assertEquals("请将耳机的左右耳放入您的双耳", outcome.message)
        assertEquals(0, pending.pendingCount)
    }

    @Test
    fun deviceExceptionWithoutPendingIsEvent() {
        val pending = PendingCommands()
        val outcome = pending.onFrame(frame(0x16, 0x06), nowMs = 100)
        assertTrue(outcome is CommandOutcome.Event)
    }

    @Test
    fun outOfOrderReplyStillMatchesCorrectCommand() {
        val pending = PendingCommands()
        pending.register(0xD5, nowMs = 0)
        // 先收到无关的主动上报（如 CC 状态），再收到 D5 回包
        val event = pending.onFrame(frame(0xCC, 0x22, 0x04), nowMs = 50)
        assertTrue(event is CommandOutcome.Event)
        val matched = pending.onFrame(frame(0xD5, 0x01), nowMs = 100)
        assertTrue(matched is CommandOutcome.Matched)
        assertEquals(0xD5, (matched as CommandOutcome.Matched).frame.cmdIndex)
        assertEquals(listOf<Byte>(0x01), matched.frame.payload.toList())
    }

    @Test
    fun activePushWhileIdleIsEvent() {
        val pending = PendingCommands()
        val outcome = pending.onFrame(frame(0xCC, 0x22, 0x05), nowMs = 0)
        assertTrue(outcome is CommandOutcome.Event)
        assertEquals(0xCC, (outcome as CommandOutcome.Event).frame.cmdIndex)
    }
}
