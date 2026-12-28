package com.kewen.pureheadphone.protocol

enum class SessionState { DISCONNECTED, CONNECTING, HANDSHAKING, READY, FAILED }

/**
 * 任务 3.3：SPP 连接状态机。
 * 连接 -> 发 D8 校验（握手）-> 就绪（才允许业务命令）；超时/拒绝/损坏回包 -> 失败；断连清理并支持重连重新 D8。
 */
class LolliSessionStateMachine(private val handshakeTimeoutMs: Long = 3000) {
    var state: SessionState = SessionState.DISCONNECTED
        private set
    var failureReason: String? = null
        private set
    private var handshakeDeadlineMs: Long = 0
    private var handshakeAttempts: Int = 0

    fun onConnectStarted() {
        state = SessionState.CONNECTING
        failureReason = null
    }

    /** SPP socket 建立后调用；返回必须发送的 D8 校验帧。 */
    fun onTransportConnected(nowMs: Long): ByteArray {
        require(state == SessionState.CONNECTING) { "unexpected state $state" }
        state = SessionState.HANDSHAKING
        handshakeAttempts++
        handshakeDeadlineMs = nowMs + handshakeTimeoutMs
        return LolliCommands.d8Query()
    }

    /** 处理收到的回包帧；返回处理后的状态。 */
    fun onFrame(frame: Frame): SessionState {
        if (state != SessionState.HANDSHAKING) return state
        when {
            frame.cmdIndex == ProtocolConstants.CMD_DEVICE_EXCEPTION -> {
                failureReason = "握手阶段设备返回异常: ${LolliCommands.deviceExceptionMessage(frame.payload)}"
                state = SessionState.FAILED
            }
            frame.cmdIndex == ProtocolConstants.CMD_DEVICE_FUNCTION_QUERY -> {
                if (LolliCommands.isValidD8Response(frame)) {
                    failureReason = null
                    state = SessionState.READY
                } else {
                    failureReason = "D8 回包非法（长度 ${frame.payload.size} 或头/appCode 不符）"
                    state = SessionState.FAILED
                }
            }
            else -> Unit // 握手阶段忽略其它帧
        }
        return state
    }

    fun onTick(nowMs: Long): SessionState {
        if (state == SessionState.HANDSHAKING && nowMs >= handshakeDeadlineMs) {
            failureReason = "D8 校验超时（${handshakeTimeoutMs}ms）"
            state = SessionState.FAILED
        }
        return state
    }

    fun canSendBusiness(): Boolean = state == SessionState.READY

    fun onDisconnected() {
        state = SessionState.DISCONNECTED
        failureReason = null
        handshakeDeadlineMs = 0
    }

    val attempts: Int get() = handshakeAttempts

    /** 失败后可重试：重新进入连接中并清空原因。 */
    fun retry() {
        onConnectStarted()
    }
}

sealed class CommandOutcome {
    /** 匹配到等待中的命令回包（正常应答，含 ack 与状态回包）。 */
    data class Matched(val frame: Frame) : CommandOutcome()
    /** 设备异常帧（0x16）结束最早等待中的命令。 */
    data class DeviceError(val cmdIndex: Int, val code: Int, val message: String) : CommandOutcome()
    /** 没有对应的等待命令：主动上报/事件帧（如降噪状态推送、eq_query 回查提示）。 */
    data class Event(val frame: Frame) : CommandOutcome()
}

/**
 * 任务 3.2：串行请求-响应匹配器。
 * 同一时刻只允许一条等待中的业务命令（与官方 SPP 串行队列一致）；异常帧结束最早的等待命令。
 */
class PendingCommands(private val timeoutMs: Long = 3000) {
    private data class Pending(val cmdIndex: Int, val sentAtMs: Long)

    private val queue = ArrayDeque<Pending>()

    val pendingCount: Int get() = queue.size

    fun register(cmdIndex: Int, nowMs: Long): Boolean {
        if (queue.any { it.cmdIndex == cmdIndex }) return false
        queue.addLast(Pending(cmdIndex, nowMs))
        return true
    }

    fun onFrame(frame: Frame, nowMs: Long): CommandOutcome {
        // 先清理已超时的等待项
        timedOut(nowMs)
        if (frame.cmdIndex == ProtocolConstants.CMD_DEVICE_EXCEPTION) {
            val oldest = queue.removeFirstOrNull() ?: return CommandOutcome.Event(frame)
            val code = frame.payload.firstOrNull()?.toInt()?.and(0xFF) ?: -1
            return CommandOutcome.DeviceError(oldest.cmdIndex, code, LolliCommands.deviceExceptionMessage(frame.payload))
        }
        val idx = queue.indexOfFirst { it.cmdIndex == frame.cmdIndex }
        if (idx >= 0) {
            queue.removeAt(idx)
            return CommandOutcome.Matched(frame)
        }
        return CommandOutcome.Event(frame)
    }

    fun timedOut(nowMs: Long): List<Int> {
        val expired = ArrayList<Int>()
        val it = queue.iterator()
        while (it.hasNext()) {
            val p = it.next()
            if (nowMs - p.sentAtMs >= timeoutMs) {
                expired.add(p.cmdIndex)
                it.remove()
            }
        }
        return expired
    }

    fun clear() = queue.clear()

    fun remove(cmdIndex: Int): Boolean {
        val idx = queue.indexOfFirst { it.cmdIndex == cmdIndex }
        if (idx < 0) return false
        queue.removeAt(idx)
        return true
    }
}
