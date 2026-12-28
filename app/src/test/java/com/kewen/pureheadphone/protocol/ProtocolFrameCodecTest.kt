package com.kewen.pureheadphone.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolFrameCodecTest {
    private val d8ResponseHex =
        "BB EC D8 00 1B C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02 0A"
    private val stateResponseHex = "BB EC F2 00 06 03 64 64 00 03 11 7E"
    private val ancStateHex = "BB EC CC 00 02 22 04 9B"

    @Test
    fun buildRequestMatchesRealGoldenFrames() {
        assertEquals("AA EC D8 00 00 6E", FrameCodec.toHex(FrameCodec.buildRequest(0xD8)))
        assertEquals("AA EC F2 00 00 88", FrameCodec.toHex(FrameCodec.buildRequest(0xF2)))
        assertEquals("AA EC C1 00 02 22 04 7F", FrameCodec.toHex(FrameCodec.buildRequest(0xC1, byteArrayOf(0x22, 0x04))))
        assertEquals("AA EC C4 00 01 00 5B", FrameCodec.toHex(FrameCodec.buildRequest(0xC4, byteArrayOf(0x00))))
        assertEquals("AA EC 92 00 02 0C 01 37", FrameCodec.toHex(FrameCodec.buildRequest(0x92, byteArrayOf(0x0C, 0x01))))
        assertEquals("AA EC F1 00 02 01 08 92", FrameCodec.toHex(FrameCodec.buildRequest(0xF1, byteArrayOf(0x01, 0x08))))
    }

    @Test
    fun parseGoldenD8Response() {
        val result = FrameCodec.parse(FrameCodec.hexToBytes(d8ResponseHex))
        assertEquals(1, result.frames.size)
        assertEquals(0, result.remainder.size)
        val f = result.frames[0]
        assertEquals(0xBB, f.header)
        assertEquals(0xEC, f.appCode)
        assertEquals(0xD8, f.cmdIndex)
        assertEquals(27, f.payload.size)
        assertEquals("C3 01 01 02 01 01 01 01 00 01 01 01 00 1D 01 00 29 E4 00 50 04 20 01 00 00 00 02", FrameCodec.toHex(f.payload))
    }

    @Test
    fun parseStateAndAncFrames() {
        val state = FrameCodec.parse(FrameCodec.hexToBytes(stateResponseHex)).frames.single()
        assertEquals(0xF2, state.cmdIndex)
        assertEquals("03 64 64 00 03 11", FrameCodec.toHex(state.payload))
        val anc = FrameCodec.parse(FrameCodec.hexToBytes(ancStateHex)).frames.single()
        assertEquals(0xCC, anc.cmdIndex)
        assertEquals("22 04", FrameCodec.toHex(anc.payload))
    }

    @Test
    fun corruptChecksumIsDropped() {
        val bad = FrameCodec.hexToBytes("BB EC F2 00 06 03 64 64 00 03 11 7F") // 校验改为 7F
        val result = FrameCodec.parse(bad)
        assertTrue(result.frames.isEmpty())
        assertEquals(0, result.remainder.size)
    }

    @Test
    fun truncatedFrameIsKeptAsRemainderAndCompletedLater() {
        val full = FrameCodec.hexToBytes(stateResponseHex)
        val part1 = full.copyOfRange(0, 7)
        val r1 = FrameCodec.parse(part1)
        assertTrue(r1.frames.isEmpty())
        assertArrayEquals(part1, r1.remainder)

        val joined = r1.remainder + full.copyOfRange(7, full.size)
        val r2 = FrameCodec.parse(joined)
        assertEquals(1, r2.frames.size)
        assertEquals(0xF2, r2.frames[0].cmdIndex)
        assertEquals(0, r2.remainder.size)
    }

    @Test
    fun stickyFramesAreSplitAndGarbageIsSkipped() {
        val a = FrameCodec.hexToBytes(stateResponseHex)
        val b = FrameCodec.hexToBytes(ancStateHex)
        val noise = byteArrayOf(0x00, 0x11, 0x22)
        val stream = noise + a + b
        val result = FrameCodec.parse(stream)
        assertEquals(2, result.frames.size)
        assertEquals(0xF2, result.frames[0].cmdIndex)
        assertEquals(0xCC, result.frames[1].cmdIndex)
        assertEquals(0, result.remainder.size)
    }

    @Test
    fun frameStartingMidBufferUsesFrameLocalChecksum() {
        val payload = byteArrayOf(0x22, 0x02)
        val frame = FrameCodec.buildRequest(0xC1, payload).let { req ->
            // 构造回包帧：BB EC C1 00 02 22 02 sum
            val body = byteArrayOf(0xBB.toByte(), 0xEC.toByte(), 0xC1.toByte(), 0x00, 0x02, 0x22, 0x02)
            body + FrameCodec.checksum(body).toByte()
        }
        val stream = byteArrayOf(0x7F, 0x7F) + frame
        val result = FrameCodec.parse(stream)
        assertEquals(1, result.frames.size)
        assertEquals(0xC1, result.frames[0].cmdIndex)
        assertEquals("22 02", FrameCodec.toHex(result.frames[0].payload))
    }
}
