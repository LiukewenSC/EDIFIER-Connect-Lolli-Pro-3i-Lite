package com.kewen.pureheadphone.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/** SPP 传输抽象（便于 JVM 单测用假传输替换真机 BluetoothSocket）。 */
interface SppTransport {
    suspend fun connect(timeoutMs: Long)
    suspend fun write(bytes: ByteArray)
    suspend fun read(): ByteArray?
    fun close()
}

/** 任务 4.2：经典蓝牙 RFCOMM（SPP）连接实现，UUID 为 Lolli Pro 3i 实测的 edf00000-edfe-dfed-fedf-edfedfedfedf。 */
class BluetoothSppTransport(private val device: BluetoothDevice) : SppTransport {
    /** 当前已建立或正在建立的 socket；创建后立即登记，供 close() / 取消 / 失败路径统一关闭。 */
    @Volatile
    private var socket: BluetoothSocket? = null

    @SuppressLint("MissingPermission")
    override suspend fun connect(timeoutMs: Long): Unit = coroutineScope {
        var job: Job? = null
        try {
            val s = withContext(Dispatchers.IO) {
                device.createRfcommSocketToServiceRecord(SPP_UUID).also { created ->
                    synchronized(this@BluetoothSppTransport) {
                        runCatching { socket?.close() }
                        socket = created
                    }
                }
            }
            val error = AtomicReference<Throwable?>(null)
            job = launch(Dispatchers.IO) {
                try {
                    s.connect()
                } catch (t: Throwable) {
                    error.set(t)
                }
            }
            val finished = withTimeoutOrNull(timeoutMs) {
                job.join()
                true
            } ?: false
            if (!finished) {
                throw IOException("SPP 连接超时（${timeoutMs}ms）")
            }
            error.get()?.let {
                throw IOException("SPP 连接失败: ${it.message ?: it.javaClass.simpleName}", it)
            }
        } catch (t: Throwable) {
            // 超时、连接失败或协程取消（退出应用）都关闭当前 socket 并终止阻塞中的 connect
            job?.cancel()
            closeSocket(socket)
            throw t
        }
    }

    override suspend fun write(bytes: ByteArray) = withContext(Dispatchers.IO) {
        val s = socket ?: throw IOException("SPP 未连接")
        s.outputStream.write(bytes)
        s.outputStream.flush()
    }

    override suspend fun read(): ByteArray? = withContext(Dispatchers.IO) {
        val s = socket ?: return@withContext null
        try {
            val buf = ByteArray(1024)
            val n = s.inputStream.read(buf)
            if (n < 0) null else buf.copyOf(n)
        } catch (e: IOException) {
            null
        }
    }

    override fun close() {
        closeSocket(socket)
    }

    private fun closeSocket(target: BluetoothSocket?) {
        if (target == null) return
        synchronized(this) {
            if (socket === target) socket = null
        }
        runCatching { target.close() }
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("edf00000-edfe-dfed-fedf-edfedfedfedf")
    }
}
