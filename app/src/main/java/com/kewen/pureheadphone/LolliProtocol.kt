package com.kewen.pureheadphone

import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Lolli Pro 3i（8.5.7 实测，SPP 通道）protocol v2 明文帧编解码。
 * 帧格式：AA appCode cmdIdx lenHi lenLo payload... checksum(sum & 0xFF)
 * 设备回包：BB appCode cmdIdx lenHi lenLo payload... checksum
 */
object LolliProtocol {
    val SPP_UUID: UUID = UUID.fromString("edf00000-edfe-dfed-fedf-edfedfedfedf")
    const val APP_CODE = 0xEC
    const val CMD_DEVICE_FUNCTION_QUERY = 0xD8   // 216 能力/D8
    const val CMD_DEVICE_STATE_QUERY = 0xF2      // 242 状态/电量
    const val CMD_ANC_QUERY = 0xCC               // 204 降噪状态

    fun checksum(bytes: ByteArray, endExclusive: Int): Int {
        var sum = 0
        for (i in 0 until endExclusive) sum += bytes[i].toInt() and 0xFF
        return sum and 0xFF
    }

    fun buildFrame(cmdIndex: Int, payload: ByteArray = ByteArray(0), appCode: Int = APP_CODE): ByteArray {
        val out = ByteArray(5 + payload.size + 1)
        out[0] = 0xAA.toByte()
        out[1] = appCode.toByte()
        out[2] = cmdIndex.toByte()
        out[3] = ((payload.size shr 8) and 0xFF).toByte()
        out[4] = (payload.size and 0xFF).toByte()
        System.arraycopy(payload, 0, out, 5, payload.size)
        out[out.size - 1] = checksum(out, out.size - 1).toByte()
        return out
    }

    data class Frame(val header: Int, val appCode: Int, val cmdIndex: Int, val payload: ByteArray)

    /** 从 buffer 中解析出设备回包帧（BB 开头），返回 (frames, 剩余未成帧字节)。 */
    fun parseFrames(buffer: ByteArray): Pair<List<Frame>, ByteArray> {
        val frames = ArrayList<Frame>()
        var i = 0
        while (i < buffer.size) {
            val h = buffer[i].toInt() and 0xFF
            if (h != 0xBB && h != 0xCC) { i++; continue }
            if (buffer.size - i < 6) break
            val len = ((buffer[i + 3].toInt() and 0xFF) shl 8) or (buffer[i + 4].toInt() and 0xFF)
            val total = 6 + len
            if (buffer.size - i < total) break
            val expected = checksum(buffer.copyOfRange(i, i + total - 1), total - 1)
            val actual = buffer[i + total - 1].toInt() and 0xFF
            if (expected == actual) {
                val payload = buffer.copyOfRange(i + 5, i + 5 + len)
                frames.add(Frame(h, buffer[i + 1].toInt() and 0xFF, buffer[i + 2].toInt() and 0xFF, payload))
                i += total
            } else {
                i++
            }
        }
        return frames to buffer.copyOfRange(i, buffer.size)
    }

    fun toHex(bytes: ByteArray): String = bytes.joinToString(" ") { "%02X".format(it) }
}
