package com.kewen.pureheadphone.session

import com.kewen.pureheadphone.protocol.FrameCodec
import com.kewen.pureheadphone.protocol.LolliCommands
import com.kewen.pureheadphone.protocol.LolliResult
import com.kewen.pureheadphone.transport.SppTransport
import com.kewen.pureheadphone.transport.TargetDeviceFinder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class TargetDeviceFinderTest {
    @Test
    fun recognizesOnlyLolliPro3iNames() {
        assertTrue(TargetDeviceFinder.isTargetName("EDIFIER Lolli Pro 3i"))
        assertTrue(TargetDeviceFinder.isTargetName("Lolli Pro 3i"))
        assertTrue(TargetDeviceFinder.isTargetName("  edifier lolli pro 3i "))
        assertFalse(TargetDeviceFinder.isTargetName("EDIFIER Lolli Pro 5"))
        assertFalse(TargetDeviceFinder.isTargetName("EDIFIER Lolli Pro 2"))
        assertFalse(TargetDeviceFinder.isTargetName("FLY BToopouiiii67n8m9m9m8765b5b43"))
        assertFalse(TargetDeviceFinder.isTargetName(null))
        assertFalse(TargetDeviceFinder.isTargetName(""))
    }
}

/** 假 SPP 传输：脚本化回包，用于 JVM 单测连接/握手/请求/断连重连。 */
class FakeSppTransport : SppTransport {
    val written = mutableListOf<ByteArray>()
    var onWrite: ((ByteArray) -> Unit)? = null
    var failConnect = false
    private var channel = Channel<ByteArray>(Channel.UNLIMITED)
    var connectCalls = 0
    var closeCalls = 0
    var connectDelayMs = 0L

    override suspend fun connect(timeoutMs: Long) {
        connectCalls++
        if (failConnect) throw IOException("refused")
        if (connectDelayMs > 0) delay(connectDelayMs)
        if (channel.isClosedForReceive) channel = Channel(Channel.UNLIMITED)
    }

    override suspend fun write(bytes: ByteArray) {
        synchronized(written) { written.add(bytes) }
        onWrite?.invoke(bytes)
    }

    override suspend fun read(): ByteArray? = channel.receiveCatching().getOrNull()

    override fun close() {
        closeCalls++
        channel.close()
    }

    fun push(bytes: ByteArray) {
        channel.trySend(bytes)
    }
}

class HeadphoneSessionTest {
    private val d8PayloadHex =
        "C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02"
    private val statePayloadHex = "03 64 64 00 03 11"

    private fun response(cmdIndex: Int, payload: ByteArray): ByteArray {
        val body = byteArrayOf(
            0xBB.toByte(), 0xEC.toByte(), cmdIndex.toByte(),
            ((payload.size shr 8) and 0xFF).toByte(), (payload.size and 0xFF).toByte(),
        ) + payload
        return body + FrameCodec.checksum(body).toByte()
    }

    private fun d8Response() = response(0xD8, FrameCodec.hexToBytes(d8PayloadHex))
    private fun stateResponse() = response(0xF2, FrameCodec.hexToBytes(statePayloadHex))

    private fun scriptBasic(transport: FakeSppTransport) {
        transport.onWrite = { bytes ->
            when (bytes[2].toInt() and 0xFF) {
                0xD8 -> transport.push(d8Response())
                0xF2 -> transport.push(stateResponse())
            }
        }
    }

    @Test
    fun connectThenStateQueryAndReconnect() = runBlocking {
        val transport = FakeSppTransport()
        scriptBasic(transport)
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 300)
        assertEquals(ConnectionState.Disconnected, session.state.value)

        assertTrue(session.connect())
        assertEquals(ConnectionState.Ready, session.state.value)
        assertEquals("AA EC D8 00 00 6E", FrameCodec.toHex(transport.written.first()))

        val res = session.request(0xF2, LolliCommands.stateQuery())
        assertTrue(res is CommandResult.Success)
        val parsed = LolliCommands.parseState((res as CommandResult.Success).frame.payload)
        assertEquals(LolliResult.Ok(com.kewen.pureheadphone.protocol.DeviceState(100, 100, null)), parsed)

        // 断连 -> Disconnected -> 重连必须重新走 D8
        session.disconnect()
        assertEquals(ConnectionState.Disconnected, session.state.value)
        assertTrue(session.connect())
        assertEquals(ConnectionState.Ready, session.state.value)
        assertEquals(2, transport.connectCalls)
        val res2 = session.request(0xF2, LolliCommands.stateQuery())
        assertTrue(res2 is CommandResult.Success)
        session.disconnect()
    }

    @Test
    fun handshakeTimeoutFails() = runBlocking {
        val transport = FakeSppTransport()
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 100, commandTimeoutMs = 100)
        assertFalse(session.connect())
        val st = session.state.value
        assertTrue(st is ConnectionState.Failed)
        assertTrue((st as ConnectionState.Failed).reason.contains("超时"))
    }

    @Test
    fun handshakeDeviceExceptionFailsWithMappedMessage() = runBlocking {
        val transport = FakeSppTransport()
        transport.onWrite = { bytes ->
            if ((bytes[2].toInt() and 0xFF) == 0xD8) transport.push(response(0x16, byteArrayOf(0x06)))
        }
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 300)
        assertFalse(session.connect())
        val st = session.state.value as ConnectionState.Failed
        assertTrue(st.reason.contains("请将耳机的左右耳放入您的双耳"))
    }

    @Test
    fun corruptHandshakeResponseFails() = runBlocking {
        val transport = FakeSppTransport()
        transport.onWrite = { bytes ->
            if ((bytes[2].toInt() and 0xFF) == 0xD8) {
                transport.push(response(0xD8, FrameCodec.hexToBytes(d8PayloadHex).copyOf(10)))
            }
        }
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 300)
        assertFalse(session.connect())
        assertTrue(session.state.value is ConnectionState.Failed)
    }

    @Test
    fun requestWhenNotReadyReturnsError() = runBlocking {
        val transport = FakeSppTransport()
        val session = HeadphoneSession(transport, this)
        val res = session.request(0xF2, LolliCommands.stateQuery())
        assertTrue(res is CommandResult.Error)
        assertEquals(0, transport.written.size)
    }

    @Test
    fun requestTimesOutWhenNoReply() = runBlocking {
        val transport = FakeSppTransport()
        scriptBasic(transport)
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 100)
        assertTrue(session.connect())
        transport.onWrite = { /* 不再回包 */ }
        val res = session.request(0xF2, LolliCommands.stateQuery(), timeoutMs = 100)
        assertTrue(res is CommandResult.Timeout)
        assertEquals(0xF2, (res as CommandResult.Timeout).cmdIndex)
        assertEquals(ConnectionState.Ready, session.state.value)
        session.disconnect()
    }

    @Test
    fun customRequestTimeoutShorterThanCommandTimeout() = runBlocking {
        val transport = FakeSppTransport()
        scriptBasic(transport)
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 2000)
        assertTrue(session.connect())
        transport.onWrite = { /* 不回包 */ }
        val res = session.request(0x7C, LolliCommands.oneToTwoQuery(), timeoutMs = 120)
        assertTrue(res is CommandResult.Timeout)
        assertEquals(0x7C, (res as CommandResult.Timeout).cmdIndex)
        // 超时后同一命令可再次发送（pending 已清理）
        assertTrue(session.request(0x7C, LolliCommands.oneToTwoQuery(), timeoutMs = 100) is CommandResult.Timeout)
        session.disconnect()
    }

    @Test
    fun disconnectCompletesPendingRequestWithError() = runBlocking {
        val transport = FakeSppTransport()
        scriptBasic(transport)
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 2000)
        assertTrue(session.connect())
        transport.onWrite = { /* 挂起 */ }
        val pending = async { session.request(0xF2, LolliCommands.stateQuery(), 2000) }
        delay(50)
        session.disconnect()
        val res = pending.await()
        assertTrue(res is CommandResult.Error)
        assertEquals("已断开", (res as CommandResult.Error).reason)
        assertEquals(ConnectionState.Disconnected, session.state.value)
    }

    @Test
    fun splitResponseChunksAreReassembled() = runBlocking {
        val transport = FakeSppTransport()
        scriptBasic(transport)
        transport.onWrite = { bytes ->
            if ((bytes[2].toInt() and 0xFF) == 0xD8) {
                transport.push(d8Response().copyOfRange(0, 9))
                transport.push(d8Response().copyOfRange(9, d8Response().size))
            } else if ((bytes[2].toInt() and 0xFF) == 0xF2) {
                val r = stateResponse()
                transport.push(r.copyOfRange(0, 4))
                transport.push(r.copyOfRange(4, r.size))
            }
        }
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 300)
        assertTrue(session.connect())
        val res = session.request(0xF2, LolliCommands.stateQuery())
        assertTrue(res is CommandResult.Success)
        session.disconnect()
    }

    @Test
    fun connectFailureBecomesFailedState() = runBlocking {
        val transport = FakeSppTransport()
        transport.failConnect = true
        val session = HeadphoneSession(transport, this)
        assertFalse(session.connect())
        val st = session.state.value
        assertTrue(st is ConnectionState.Failed)
        assertTrue((st as ConnectionState.Failed).reason.contains("连接失败"))
    }

    @Test
    fun closeNowClosesTransportSynchronouslyAndIsRepeatable() = runBlocking {
        val transport = FakeSppTransport()
        scriptBasic(transport)
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 300)
        assertTrue(session.connect())
        assertEquals(ConnectionState.Ready, session.state.value)

        session.closeNow()
        assertEquals(ConnectionState.Disconnected, session.state.value)
        assertTrue(transport.closeCalls >= 1)
        // 重复关闭不抛异常、状态保持 Disconnected
        session.closeNow()
        assertEquals(ConnectionState.Disconnected, session.state.value)
    }

    @Test
    fun connectCancellationRethrowsAndClosesTransport() = runBlocking {
        val transport = FakeSppTransport()
        transport.connectDelayMs = 10_000
        val session = HeadphoneSession(transport, this, handshakeTimeoutMs = 300, commandTimeoutMs = 300)
        val job = launch { session.connect() }
        delay(50)
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertTrue(transport.closeCalls >= 1)
        assertFalse(session.state.value is ConnectionState.Failed)
        assertEquals(ConnectionState.Disconnected, session.state.value)
    }
}
