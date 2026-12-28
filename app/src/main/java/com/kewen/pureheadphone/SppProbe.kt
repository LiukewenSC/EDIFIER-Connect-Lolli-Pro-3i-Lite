package com.kewen.pureheadphone

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** 真机探针（任务 1.4）：SPP 连接 -> D8 握手校验 -> 读电量。 */
object SppProbe {
    private const val TARGET_NAME = "Lolli Pro 3i"

    @SuppressLint("MissingPermission")
    suspend fun run(context: Context, log: (String) -> Unit): Unit = withContext(Dispatchers.IO) {
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        if (adapter == null || !adapter.isEnabled) {
            log("蓝牙未开启或不可用"); return@withContext
        }
        val device: BluetoothDevice? = adapter.bondedDevices.firstOrNull { it.name?.contains(TARGET_NAME) == true }
        if (device == null) {
            log("未找到已配对的 $TARGET_NAME（已配对: ${adapter.bondedDevices.map { it.name }})"); return@withContext
        }
        log("目标: ${device.name} ${device.address}")
        var socket: BluetoothSocket? = null
        try {
            socket = device.createRfcommSocketToServiceRecord(LolliProtocol.SPP_UUID)
            log("RFCOMM 连接中...")
            socket.connect()
            log("SPP 已连接")
            val input = socket.inputStream
            val output = socket.outputStream

            // 1) D8 能力/D8 查询（等价官方握手确认）
            val d8 = request(input, output, LolliProtocol.CMD_DEVICE_FUNCTION_QUERY, ByteArray(0), log)
            if (d8 == null) { log("D8 查询无响应"); return@withContext }
            log("D8 响应 payload(${d8.size}): ${LolliProtocol.toHex(d8)}")

            // 2) 电量/状态查询 (242 / 0xF2)
            val state = request(input, output, LolliProtocol.CMD_DEVICE_STATE_QUERY, ByteArray(0), log)
            if (state == null) { log("状态查询无响应"); return@withContext }
            log("状态响应 payload(${state.size}): ${LolliProtocol.toHex(state)}")
            if (state.size >= 3) {
                val left = state[1].toInt() and 0xFF
                val right = state[2].toInt() and 0xFF
                val case = if (state.size >= 4) state[3].toInt() and 0xFF else 0
                log("解析: 左耳=$left% 右耳=$right% 充电盒=${if (case == 0) "离线" else "$case%"}")
            }

            // 3) 当前降噪状态查询 (204 / 0xCC)
            val anc = request(input, output, LolliProtocol.CMD_ANC_QUERY, ByteArray(0), log)
            if (anc != null) log("降噪状态 payload: ${LolliProtocol.toHex(anc)}")

            // 4) 双设备连接查询 (124 / 0x7C)：验证 Lolli Pro 3i 是否支持
            val oneToTwo = request(input, output, 0x7C, ByteArray(0), log)
            if (oneToTwo != null) log("双设备查询(124) payload: ${LolliProtocol.toHex(oneToTwo)}（长度 ${oneToTwo.size}）")

            // 5) 高清解码状态查询 (145 / 0x91)
            val codec = request(input, output, 0x91, ByteArray(0), log)
            if (codec != null) log("解码状态(145) payload: ${LolliProtocol.toHex(codec)}")
        } catch (e: Exception) {
            log("异常: ${e.javaClass.simpleName}: ${e.message}")
        } finally {
            try { socket?.close() } catch (_: Exception) {}
        }
    }

    private fun request(
        input: InputStream,
        output: OutputStream,
        cmdIndex: Int,
        payload: ByteArray,
        log: (String) -> Unit,
    ): ByteArray? {
        val frame = LolliProtocol.buildFrame(cmdIndex, payload)
        log("TX: ${LolliProtocol.toHex(frame)}")
        output.write(frame)
        output.flush()
        val deadline = System.currentTimeMillis() + 3000
        var pending = ByteArray(0)
        val buf = ByteArray(1024)
        while (System.currentTimeMillis() < deadline) {
            if (input.available() <= 0) {
                Thread.sleep(20)
                continue
            }
            val n = input.read(buf)
            if (n <= 0) continue
            val joined = ByteArrayOutputStream().apply { write(pending); write(buf, 0, n) }.toByteArray()
            val (frames, rest) = LolliProtocol.parseFrames(joined)
            pending = rest
            frames.forEach { f ->
                log("RX: hdr=${"%02X".format(f.header)} app=${"%02X".format(f.appCode)} cmd=${"%02X".format(f.cmdIndex)} payload=${LolliProtocol.toHex(f.payload)}")
            }
            val hit = frames.firstOrNull { it.cmdIndex == cmdIndex }
            if (hit != null) return hit.payload
        }
        log("（3 秒内无 cmd=${"%02X".format(cmdIndex)} 响应）")
        return null
    }
}
