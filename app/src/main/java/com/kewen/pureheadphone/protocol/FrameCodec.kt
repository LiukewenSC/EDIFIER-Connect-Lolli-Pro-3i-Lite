package com.kewen.pureheadphone.protocol

/** Lolli Pro 3i（官方 8.5.7 实测，SPP 通道）protocol v2 明文帧常量。 */
object ProtocolConstants {
    const val APP_CODE = 0xEC
    const val HDR_REQUEST = 0xAA
    const val HDR_RESPONSE = 0xBB
    const val HDR_EVENT = 0xCC

    const val CMD_GAME_STATE_QUERY = 0x08          // 8   场景模式查询
    const val CMD_GAME_STATE_SET = 0x09            // 9   场景模式设置
    const val CMD_DEVICE_EXCEPTION = 0x16          // 22  设备异常
    const val CMD_ONE_TO_TWO_QUERY = 0x7C          // 124 双设备查询
    const val CMD_ONE_TO_TWO_SET = 0x7D            // 125 双设备设置
    const val CMD_HD_CODEC_QUERY = 0x91            // 145 高清解码查询
    const val CMD_HD_CODEC_SET = 0x92              // 146 高清解码设置
    const val CMD_ANC_SET = 0xC1                   // 193 降噪设置
    const val CMD_A2DP_QUERY = 0xC3                // 195 a2dp 查询
    const val CMD_EQ_SET = 0xC4                    // 196 音效/EQ 设置
    const val CMD_VERSION_QUERY = 0xC6             // 198 版本查询
    const val CMD_ANC_QUERY = 0xCC                 // 204 降噪状态查询
    const val CMD_EQ_QUERY = 0xD5                  // 213 音效/EQ 当前索引查询
    const val CMD_DEVICE_FUNCTION_QUERY = 0xD8     // 216 能力/D8 查询（握手校验）
    const val CMD_TAP_QUERY = 0xF0                 // 240 触控功能查询
    const val CMD_TAP_SET = 0xF1                   // 241 触控功能设置
    const val CMD_DEVICE_STATE_QUERY = 0xF2        // 242 设备状态/电量查询

    const val MAX_PAYLOAD = 65535
    const val D8_PAYLOAD_SIZE = 27
}

class Frame(val header: Int, val appCode: Int, val cmdIndex: Int, val payload: ByteArray) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Frame) return false
        return header == other.header && appCode == other.appCode &&
            cmdIndex == other.cmdIndex && payload.contentEquals(other.payload)
    }

    override fun hashCode(): Int {
        var result = header
        result = 31 * result + appCode
        result = 31 * result + cmdIndex
        result = 31 * result + payload.contentHashCode()
        return result
    }

    override fun toString(): String =
        "Frame(header=%02X, appCode=%02X, cmd=%02X, payload=%s)".format(header, appCode, cmdIndex, FrameCodec.toHex(payload))
}

data class ParseResult(val frames: List<Frame>, val remainder: ByteArray)

object FrameCodec {
    fun checksum(bytes: ByteArray, endExclusive: Int = bytes.size): Int {
        var sum = 0
        for (i in 0 until endExclusive) sum += bytes[i].toInt() and 0xFF
        return sum and 0xFF
    }

    /** 请求帧：AA appCode cmdIndex lenHi lenLo payload… sum */
    fun buildRequest(
        cmdIndex: Int,
        payload: ByteArray = ByteArray(0),
        appCode: Int = ProtocolConstants.APP_CODE,
    ): ByteArray {
        require(payload.size <= ProtocolConstants.MAX_PAYLOAD) { "payload too large" }
        val out = ByteArray(6 + payload.size)
        out[0] = ProtocolConstants.HDR_REQUEST.toByte()
        out[1] = appCode.toByte()
        out[2] = (cmdIndex and 0xFF).toByte()
        out[3] = ((payload.size shr 8) and 0xFF).toByte()
        out[4] = (payload.size and 0xFF).toByte()
        payload.copyInto(out, 5)
        out[out.size - 1] = checksum(out, out.size - 1).toByte()
        return out
    }

    /**
     * 从字节流中解析设备回包帧（BB 或 CC 开头），校验长度与累加和。
     * 校验失败的起始字节会被跳过并继续向后同步；半包留在 remainder 等下次拼接。
     */
    fun parse(buffer: ByteArray): ParseResult {
        val frames = ArrayList<Frame>()
        var i = 0
        while (i < buffer.size) {
            val header = buffer[i].toInt() and 0xFF
            if (header != ProtocolConstants.HDR_RESPONSE && header != ProtocolConstants.HDR_EVENT) {
                i++
                continue
            }
            if (buffer.size - i < 6) break
            val len = ((buffer[i + 3].toInt() and 0xFF) shl 8) or (buffer[i + 4].toInt() and 0xFF)
            val total = 6 + len
            if (buffer.size - i < total) break
            var sum = 0
            for (k in i until i + total - 1) sum += buffer[k].toInt() and 0xFF
            val expected = sum and 0xFF
            val actual = buffer[i + total - 1].toInt() and 0xFF
            if (expected == actual) {
                frames.add(
                    Frame(
                        header = header,
                        appCode = buffer[i + 1].toInt() and 0xFF,
                        cmdIndex = buffer[i + 2].toInt() and 0xFF,
                        payload = buffer.copyOfRange(i + 5, i + 5 + len),
                    ),
                )
                i += total
            } else {
                i++
            }
        }
        return ParseResult(frames, buffer.copyOfRange(i, buffer.size))
    }

    fun toHex(bytes: ByteArray): String = bytes.joinToString(" ") { "%02X".format(it) }

    fun hexToBytes(hex: String): ByteArray {
        val clean = hex.filterNot { it.isWhitespace() }
        require(clean.length % 2 == 0) { "odd hex length" }
        return ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }
}
