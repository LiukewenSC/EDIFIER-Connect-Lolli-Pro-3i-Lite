package com.kewen.pureheadphone.session

import com.kewen.pureheadphone.protocol.CommandOutcome
import com.kewen.pureheadphone.protocol.Frame
import com.kewen.pureheadphone.protocol.FrameCodec
import com.kewen.pureheadphone.protocol.LolliSessionStateMachine
import com.kewen.pureheadphone.protocol.PendingCommands
import com.kewen.pureheadphone.protocol.ProtocolConstants
import com.kewen.pureheadphone.protocol.SessionState
import com.kewen.pureheadphone.transport.SppTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data object Handshaking : ConnectionState()
    data object Ready : ConnectionState()
    data class Failed(val reason: String) : ConnectionState()
}

sealed class CommandResult {
    data class Success(val frame: Frame) : CommandResult()
    data class DeviceError(val code: Int, val message: String) : CommandResult()
    data class Timeout(val cmdIndex: Int) : CommandResult()
    data class Error(val reason: String) : CommandResult()
}

/**
 * 任务 4.3：把 SppTransport + 帧解析 + D8 握手状态机 + 串行请求匹配组装成可用的耳机会话。
 * 连接流程：connect() -> transport.connect -> 发 D8 -> 校验回包 -> Ready；请求超时/设备异常/断连统一处理。
 */
class HeadphoneSession(
    private val transport: SppTransport,
    private val scope: CoroutineScope,
    private val handshakeTimeoutMs: Long = 3000,
    private val commandTimeoutMs: Long = 3000,
) {
    private val stateMachine = LolliSessionStateMachine(handshakeTimeoutMs)
    private val pending = PendingCommands(commandTimeoutMs)
    private val lock = Mutex()
    private val waiters = HashMap<Int, CompletableDeferred<CommandResult>>()

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state

    private val _events = MutableSharedFlow<Frame>(extraBufferCapacity = 64)
    val events: SharedFlow<Frame> = _events

    private var readJob: Job? = null
    private var pendingBytes = ByteArray(0)
    @Volatile
    private var closedByUser = false

    private fun nowMs(): Long = System.nanoTime() / 1_000_000

    suspend fun connect(): Boolean {
        if (_state.value == ConnectionState.Ready) return true
        closedByUser = false
        _state.value = ConnectionState.Connecting
        stateMachine.onConnectStarted()
        try {
            transport.connect(10_000)
        } catch (e: CancellationException) {
            // 取消（退出应用 / 主动中止）不是连接失败：关闭传输并向上传递取消
            runCatching { transport.close() }
            _state.value = ConnectionState.Disconnected
            stateMachine.onDisconnected()
            throw e
        } catch (e: Exception) {
            _state.value = ConnectionState.Failed("连接失败: ${e.message ?: e.javaClass.simpleName}")
            return false
        }
        _state.value = ConnectionState.Handshaking
        val d8 = stateMachine.onTransportConnected(nowMs())
        pendingBytes = ByteArray(0)
        startReadLoop()
        return when (val result = sendAndAwait(ProtocolConstants.CMD_DEVICE_FUNCTION_QUERY, d8, handshakeTimeoutMs)) {
            is CommandResult.Success -> {
                val st = stateMachine.onFrame(result.frame)
                if (st == SessionState.READY) {
                    _state.value = ConnectionState.Ready
                    true
                } else {
                    fail(stateMachine.failureReason ?: "握手失败")
                    false
                }
            }
            is CommandResult.DeviceError -> {
                stateMachine.onFrame(
                    Frame(
                        ProtocolConstants.HDR_RESPONSE,
                        ProtocolConstants.APP_CODE,
                        ProtocolConstants.CMD_DEVICE_EXCEPTION,
                        byteArrayOf(result.code.toByte()),
                    ),
                )
                fail(stateMachine.failureReason ?: result.message)
                false
            }
            is CommandResult.Timeout -> {
                fail("D8 校验超时（${handshakeTimeoutMs}ms）")
                false
            }
            is CommandResult.Error -> {
                fail(result.reason)
                false
            }
        }
    }

    suspend fun request(cmdIndex: Int, frame: ByteArray, timeoutMs: Long = commandTimeoutMs): CommandResult {
        if (_state.value != ConnectionState.Ready) return CommandResult.Error("会话未就绪")
        return sendAndAwait(cmdIndex, frame, timeoutMs)
    }

    suspend fun disconnect() {
        closeNow()
        failWaiters("已断开")
    }

    /**
     * 同步关闭会话（供退出清理使用）：立即关闭 socket（含正在建立的）、停止读循环、清空待处理命令并复位状态；
     * 不依赖调用方协程作用域，可重复调用。等待中的请求协程由调用方取消其作用域结束。
     */
    fun closeNow() {
        closedByUser = true
        readJob?.cancel()
        readJob = null
        runCatching { transport.close() }
        pending.clear()
        if (_state.value !is ConnectionState.Failed) _state.value = ConnectionState.Disconnected
        stateMachine.onDisconnected()
    }

    private suspend fun fail(reason: String) {
        _state.value = ConnectionState.Failed(reason)
        readJob?.cancel()
        readJob = null
        transport.close()
        failWaiters(reason)
    }

    private suspend fun failWaiters(reason: String) {
        val list = lock.withLock {
            pending.clear()
            waiters.values.toList().also { waiters.clear() }
        }
        list.forEach { it.complete(CommandResult.Error(reason)) }
    }

    private suspend fun sendAndAwait(cmdIndex: Int, frame: ByteArray, timeoutMs: Long): CommandResult {
        val deferred = CompletableDeferred<CommandResult>()
        val duplicate = lock.withLock {
            if (!pending.register(cmdIndex, nowMs())) {
                true
            } else {
                waiters[cmdIndex] = deferred
                false
            }
        }
        if (duplicate) return CommandResult.Error("命令 %02X 已在等待中".format(cmdIndex))
        try {
            transport.write(frame)
        } catch (e: Exception) {
            lock.withLock {
                pending.remove(cmdIndex)
                waiters.remove(cmdIndex)
            }
            return CommandResult.Error("发送失败: ${e.message ?: e.javaClass.simpleName}")
        }
        val timeoutJob = scope.launch {
            delay(timeoutMs)
            var timedOutWaiter: CompletableDeferred<CommandResult>? = null
            var expiredPairs: List<Pair<Int, CompletableDeferred<CommandResult>>> = emptyList()
            lock.withLock {
                val expired = pending.timedOut(nowMs())
                expiredPairs = expired.mapNotNull { idx -> waiters.remove(idx)?.let { idx to it } }
                if (waiters.remove(cmdIndex) != null) {
                    pending.remove(cmdIndex)
                    timedOutWaiter = deferred
                }
            }
            expiredPairs.forEach { (idx, d) -> d.complete(CommandResult.Timeout(idx)) }
            timedOutWaiter?.complete(CommandResult.Timeout(cmdIndex))
        }
        val result = deferred.await()
        timeoutJob.cancel()
        return result
    }

    private fun startReadLoop() {
        readJob?.cancel()
        readJob = scope.launch(Dispatchers.IO) {
            try {
                while (isActive) {
                    val chunk = transport.read() ?: break
                    pendingBytes += chunk
                    val (frames, rest) = FrameCodec.parse(pendingBytes)
                    pendingBytes = rest
                    frames.forEach { handleFrame(it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 落到下方断连处理
            }
            if (!closedByUser && _state.value !is ConnectionState.Failed) {
                onConnectionLost("连接已断开")
            }
        }
    }

    private suspend fun handleFrame(frame: Frame) {
        var completed: Pair<CompletableDeferred<CommandResult>, CommandResult>? = null
        var expiredPairs: List<Pair<Int, CompletableDeferred<CommandResult>>> = emptyList()
        var eventFrame: Frame? = null
        lock.withLock {
            val expired = pending.timedOut(nowMs())
            expiredPairs = expired.mapNotNull { idx -> waiters.remove(idx)?.let { idx to it } }
            when (val outcome = pending.onFrame(frame, nowMs())) {
                is CommandOutcome.Matched ->
                    waiters.remove(outcome.frame.cmdIndex)?.let { completed = it to CommandResult.Success(outcome.frame) }
                is CommandOutcome.DeviceError ->
                    waiters.remove(outcome.cmdIndex)?.let { completed = it to CommandResult.DeviceError(outcome.code, outcome.message) }
                is CommandOutcome.Event -> eventFrame = outcome.frame
            }
        }
        expiredPairs.forEach { (idx, d) -> d.complete(CommandResult.Timeout(idx)) }
        completed?.let { (d, r) -> d.complete(r) }
        eventFrame?.let { _events.tryEmit(it) }
    }

    private suspend fun onConnectionLost(reason: String) {
        runCatching { transport.close() }
        if (_state.value == ConnectionState.Disconnected) return
        _state.value = ConnectionState.Disconnected
        stateMachine.onDisconnected()
        failWaiters(reason)
    }
}
