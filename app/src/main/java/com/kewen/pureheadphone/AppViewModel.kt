package com.kewen.pureheadphone

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.AncTouchOption
import com.kewen.pureheadphone.protocol.DeviceSnapshot
import com.kewen.pureheadphone.protocol.DeviceSnapshotReducer
import com.kewen.pureheadphone.protocol.DeviceState
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.protocol.TouchMap
import com.kewen.pureheadphone.protocol.TouchSetting
import com.kewen.pureheadphone.protocol.Frame
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.LolliCommands
import com.kewen.pureheadphone.protocol.LolliResult
import com.kewen.pureheadphone.protocol.ProtocolConstants
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.session.CommandResult
import com.kewen.pureheadphone.session.ConnectionState
import com.kewen.pureheadphone.session.HeadphoneSession
import com.kewen.pureheadphone.transport.BluetoothSppTransport
import com.kewen.pureheadphone.transport.TargetDeviceFinder
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 界面 Snackbar 事件：seq 递增确保连续两次相同文案也能再次触发提示。 */
data class StatusEvent(val seq: Long, val text: String)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val adapter = (app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
    private var session: HeadphoneSession? = null
    private var stateJob: Job? = null
    private var eventJob: Job? = null
    private var autoReconnectJob: Job? = null
    private var connectJob: Job? = null
    private var userDisconnected = false
    private var exited = false
    private var statusSeq = 0L

    private val _connection = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connection: StateFlow<ConnectionState> = _connection.asStateFlow()
    val ready: StateFlow<Boolean> = _connection
        .map { it == ConnectionState.Ready }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val _battery = MutableStateFlow<DeviceState?>(null)
    val battery: StateFlow<DeviceState?> = _battery.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()
    private val _statusEvent = MutableStateFlow<StatusEvent?>(null)
    val statusEvent: StateFlow<StatusEvent?> = _statusEvent.asStateFlow()
    private val _syncedAt = MutableStateFlow<Long?>(null)
    val syncedAt: StateFlow<Long?> = _syncedAt.asStateFlow()
    private val _reconnecting = MutableStateFlow(false)
    val reconnecting: StateFlow<Boolean> = _reconnecting.asStateFlow()
    private val _anc = MutableStateFlow<AncMode?>(null)
    val anc: StateFlow<AncMode?> = _anc.asStateFlow()
    private val _eq = MutableStateFlow<EqPreset?>(null)
    val eq: StateFlow<EqPreset?> = _eq.asStateFlow()
    private val _ldac = MutableStateFlow<LdacOption?>(null)
    val ldac: StateFlow<LdacOption?> = _ldac.asStateFlow()
    private val _scene = MutableStateFlow<SceneMode?>(null)
    val scene: StateFlow<SceneMode?> = _scene.asStateFlow()
    private val _multipointSupported = MutableStateFlow<Boolean?>(null)
    val multipointSupported: StateFlow<Boolean?> = _multipointSupported.asStateFlow()
    private val _multipointOn = MutableStateFlow(false)
    val multipointOn: StateFlow<Boolean> = _multipointOn.asStateFlow()
    private val _touchValues = MutableStateFlow<Map<String, TouchSetting>>(emptyMap())
    val touchValues: StateFlow<Map<String, TouchSetting>> = _touchValues.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _permissionDenied = MutableStateFlow(false)
    val permissionDenied: StateFlow<Boolean> = _permissionDenied.asStateFlow()

    init {
        // 进入应用（冷启动 / 新建 Activity + ViewModel）自动尝试连接一次；从后台回到前台不重复触发。
        connect()
    }

    private fun setStatus(text: String) {
        _status.value = text
        statusSeq += 1
        _statusEvent.value = StatusEvent(statusSeq, text)
    }

    private fun snapshot() = DeviceSnapshot(
        battery = _battery.value, anc = _anc.value, eq = _eq.value,
        ldac = _ldac.value, multipointSupported = _multipointSupported.value,
        scene = _scene.value,
    )

    private fun applySnapshot(s: DeviceSnapshot) {
        _battery.value = s.battery
        _anc.value = s.anc
        _eq.value = s.eq
        _ldac.value = s.ldac
        _multipointSupported.value = s.multipointSupported
        _scene.value = s.scene
    }

    fun hasBluetoothPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    fun onPermissionResult(granted: Boolean) {
        _permissionDenied.value = !granted
        if (granted) connect() else setStatus("需要「附近设备」权限才能连接耳机，请点击按钮重试授权")
    }

    private suspend fun newSession(device: BluetoothDevice): HeadphoneSession {
        stateJob?.cancel()
        eventJob?.cancel()
        // 关闭旧会话的 socket/读循环，避免遗留的 RFCOMM 连接干扰新连接
        session?.disconnect()
        val s = HeadphoneSession(BluetoothSppTransport(device), viewModelScope)
        session = s
        stateJob = viewModelScope.launch {
            s.state.collect { st ->
                _connection.value = st
                if (st is ConnectionState.Disconnected) {
                    applySnapshot(DeviceSnapshotReducer.onDisconnected(snapshot()))
                    _touchValues.value = emptyMap()
                    if (!userDisconnected && !_busy.value && session === s) scheduleAutoReconnect()
                }
            }
        }
        eventJob = viewModelScope.launch { s.events.collect { onEvent(it) } }
        return s
    }

    fun connect() {
        if (exited) return
        if (!hasBluetoothPermission()) {
            _permissionDenied.value = true
            setStatus("需要「附近设备」权限才能连接 Lolli Pro 3i")
            return
        }
        _permissionDenied.value = false
        if (_busy.value) return
        if (adapter?.isEnabled != true) {
            setStatus("请先开启系统蓝牙")
            return
        }
        val device = TargetDeviceFinder.findPairedTarget(adapter)
        if (device == null) {
            setStatus("请先在系统蓝牙中配对并连接 Lolli Pro 3i")
            return
        }
        _busy.value = true
        userDisconnected = false
        _syncedAt.value = null
        connectJob = viewModelScope.launch {
            autoReconnectJob?.cancel()
            _reconnecting.value = false
            session?.disconnect()
            applySnapshot(DeviceSnapshot())
            _touchValues.value = emptyMap()
            val s = newSession(device)
            setStatus("正在连接 ${device.name}…")
            val ok = s.connect()
            if (ok) {
                setStatus("已连接并就绪")
                refreshAll(s)
            } else {
                setStatus((s.state.value as? ConnectionState.Failed)?.reason ?: "连接失败")
            }
            _busy.value = false
        }
    }

    fun disconnect() {
        userDisconnected = true
        autoReconnectJob?.cancel()
        _reconnecting.value = false
        viewModelScope.launch {
            session?.disconnect()
            _battery.value = null
            _touchValues.value = emptyMap()
            _syncedAt.value = null
            setStatus("已断开")
        }
    }

    /**
     * 确认退出时的同步清理：断开并关闭当前会话（含连接中的 pending socket），
     * 取消进行中的连接 / 自动重连 / 刷新等全部任务。幂等；在 onCleared 兜底重复调用安全。
     */
    fun shutdown() {
        if (exited) return
        exited = true
        userDisconnected = true
        autoReconnectJob?.cancel()
        autoReconnectJob = null
        _reconnecting.value = false
        connectJob?.cancel()
        connectJob = null
        val s = session
        session = null
        s?.closeNow()
        viewModelScope.cancel()
    }

    override fun onCleared() {
        shutdown()
        super.onCleared()
    }

    /** 设备在 LDAC/A2DP 重协商等场景下会短暂断开 SPP：非用户主动断开时自动重连（有限次）。 */
    private fun scheduleAutoReconnect() {
        if (autoReconnectJob?.isActive == true) return
        autoReconnectJob = viewModelScope.launch {
            _reconnecting.value = true
            try {
                repeat(8) {
                    delay(1800)
                    if (userDisconnected) return@launch
                    val device = TargetDeviceFinder.findPairedTarget(adapter) ?: return@repeat
                    val ns = newSession(device)
                    if (ns.connect()) {
                        setStatus("已自动重连并就绪")
                        refreshAll(ns)
                        return@launch
                    }
                }
                setStatus("连接已断开，可点击「连接耳机」重试")
            } finally {
                _reconnecting.value = false
            }
        }
    }

    fun refresh() {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            refreshAll(s)
            setStatus("已刷新状态")
            _busy.value = false
        }
    }

    private suspend fun refreshAll(s: HeadphoneSession) {
        queryBattery(s)
        queryAnc(s)
        queryEq(s)
        queryCodec(s)
        queryScene(s)
        queryTouch(s)
        probeMultipoint(s)
        _syncedAt.value = System.currentTimeMillis()
    }

    private suspend fun queryBattery(s: HeadphoneSession) {
        when (val r = s.request(ProtocolConstants.CMD_DEVICE_STATE_QUERY, LolliCommands.stateQuery())) {
            is CommandResult.Success -> applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), r.frame))
            is CommandResult.DeviceError -> setStatus(r.message)
            is CommandResult.Timeout -> setStatus("电量查询超时")
            is CommandResult.Error -> setStatus(r.reason)
        }
    }

    private suspend fun queryAnc(s: HeadphoneSession) {
        val r = s.request(ProtocolConstants.CMD_ANC_QUERY, LolliCommands.ancQuery())
        if (r is CommandResult.Success) applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), r.frame))
    }

    private suspend fun queryEq(s: HeadphoneSession) {
        val r = s.request(ProtocolConstants.CMD_EQ_QUERY, LolliCommands.eqQuery())
        if (r is CommandResult.Success) applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), r.frame))
    }

    private suspend fun queryCodec(s: HeadphoneSession) {
        val r = s.request(ProtocolConstants.CMD_HD_CODEC_QUERY, LolliCommands.codecQuery())
        if (r is CommandResult.Success) applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), r.frame))
    }

    private suspend fun queryScene(s: HeadphoneSession) {
        val r = s.request(ProtocolConstants.CMD_GAME_STATE_QUERY, LolliCommands.gameStateQuery())
        if (r is CommandResult.Success) applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), r.frame))
    }

    /**
     * 读取设备当前触控配置：对 6 个 combineIndex 依次发 240，解析 [group, class1, class2?]
     * 填入当前动作与降噪子项位图；未应答/非法回包的组合保持缺省（界面显示「未设置」），不编造值。
     */
    private suspend fun queryTouch(s: HeadphoneSession) {
        val result = LinkedHashMap<String, TouchSetting>()
        TouchMap.allCombineIndexes.forEach { index ->
            val r = s.request(ProtocolConstants.CMD_TAP_QUERY, LolliCommands.tapQuery(index), timeoutMs = 1200)
            if (r is CommandResult.Success) {
                val parsed = (LolliCommands.parseTapState(r.frame.payload) as? LolliResult.Ok)?.value
                if (parsed != null && parsed.groupIndex == index) {
                    TouchMap.sideGestureOf(index)?.let { (side, gesture) ->
                        result[TouchMap.key(side, gesture)] = TouchSetting(parsed.action, parsed.subMask)
                    }
                }
            }
        }
        _touchValues.value = result
    }

    /** 把 240/241 帧 payload 写入当前触控快照（成功回包或缺省上报帧共用）。 */
    private fun applyTouchPayload(payload: ByteArray) {
        val parsed = (LolliCommands.parseTapState(payload) as? LolliResult.Ok)?.value ?: return
        val pair = TouchMap.sideGestureOf(parsed.groupIndex) ?: return
        _touchValues.value = _touchValues.value + (TouchMap.key(pair.first, pair.second) to TouchSetting(parsed.action, parsed.subMask))
    }

    private suspend fun probeMultipoint(s: HeadphoneSession) {
        val r = s.request(ProtocolConstants.CMD_ONE_TO_TWO_QUERY, LolliCommands.oneToTwoQuery(), timeoutMs = 1000)
        _multipointSupported.value = when (r) {
            is CommandResult.Success -> LolliCommands.isOneToTwoSupported(r.frame.payload)
            else -> false
        }
    }

    private fun onEvent(frame: Frame) {
        when (frame.cmdIndex) {
            ProtocolConstants.CMD_ANC_QUERY, ProtocolConstants.CMD_EQ_QUERY,
            ProtocolConstants.CMD_DEVICE_STATE_QUERY, ProtocolConstants.CMD_HD_CODEC_QUERY ->
                applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), frame))
            ProtocolConstants.CMD_GAME_STATE_QUERY, ProtocolConstants.CMD_GAME_STATE_SET -> {
                applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), frame))
                val s = session
                if (s != null && !_busy.value) {
                    viewModelScope.launch { queryEq(s) }
                }
            }
            ProtocolConstants.CMD_TAP_QUERY, ProtocolConstants.CMD_TAP_SET ->
                applyTouchPayload(frame.payload)
            ProtocolConstants.CMD_DEVICE_EXCEPTION ->
                setStatus(LolliCommands.deviceExceptionMessage(frame.payload))
        }
    }

    /** 任务 6.2：切换降噪档位；成功以 204 回读为准，异常帧（如未佩戴 16/06）保持原档位并提示。 */
    fun selectAnc(mode: AncMode) {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            when (val r = s.request(ProtocolConstants.CMD_ANC_SET, LolliCommands.setAnc(mode))) {
                is CommandResult.Success -> {
                    val q = s.request(ProtocolConstants.CMD_ANC_QUERY, LolliCommands.ancQuery())
                    if (q is CommandResult.Success) {
                        applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), q.frame))
                        setStatus("降噪模式：${_anc.value?.label ?: "未知"}")
                    } else {
                        setStatus("设置成功但回读降噪状态失败")
                    }
                }
                is CommandResult.DeviceError -> setStatus(r.message)
                is CommandResult.Timeout -> setStatus("设置降噪超时，已保持原档位")
                is CommandResult.Error -> setStatus(r.reason)
            }
            _busy.value = false
        }
    }

    /**
     * 切换场景模式：命令 9 payload [目标rr]；成功后回读命令 8 确认，并回查音效 213 刷新显示。
     * 重复点选当前已选场景不重复下发命令 9。
     */
    fun selectScene(target: SceneMode) {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                if (_scene.value == target) {
                    setStatus("场景模式：${target.label}")
                    return@launch
                }
                when (val r = s.request(ProtocolConstants.CMD_GAME_STATE_SET, LolliCommands.setScene(target))) {
                    is CommandResult.Success -> {
                        val q = s.request(ProtocolConstants.CMD_GAME_STATE_QUERY, LolliCommands.gameStateQuery())
                        if (q is CommandResult.Success) {
                            applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), q.frame))
                            if (_scene.value == target) {
                                val eqQ = s.request(ProtocolConstants.CMD_EQ_QUERY, LolliCommands.eqQuery())
                                if (eqQ is CommandResult.Success) {
                                    applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), eqQ.frame))
                                }
                                setStatus("场景模式：${target.label}")
                            } else {
                                setStatus("场景切换未生效，当前为 ${_scene.value?.label ?: "未知"}")
                            }
                        } else {
                            setStatus("场景设置成功但回读状态失败")
                        }
                    }
                    is CommandResult.DeviceError -> setStatus(r.message)
                    is CommandResult.Timeout -> setStatus("设置场景模式超时，已保持原模式")
                    is CommandResult.Error -> setStatus(r.reason)
                }
            } finally {
                _busy.value = false
            }
        }
    }

    /** 任务 7.2：切换预设音效；成功后回读 213 确认，失败回滚。 */
    fun selectEq(preset: EqPreset) {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            when (val r = s.request(ProtocolConstants.CMD_EQ_SET, LolliCommands.setEq(preset))) {
                is CommandResult.Success -> {
                    val q = s.request(ProtocolConstants.CMD_EQ_QUERY, LolliCommands.eqQuery())
                    if (q is CommandResult.Success) {
                        applySnapshot(DeviceSnapshotReducer.onFrame(snapshot(), q.frame))
                        setStatus("音效：${_eq.value?.label ?: "未知"}")
                    } else {
                        setStatus("音效设置后回读失败")
                    }
                }
                is CommandResult.DeviceError -> setStatus(r.message)
                is CommandResult.Timeout -> setStatus("设置音效超时，已保持原预设")
                is CommandResult.Error -> setStatus(r.reason)
            }
            _busy.value = false
        }
    }

    /** 确保存在就绪会话（LDAC 重连期间设备可能多次断开）：不就绪则新建会话重连，最多尝试 maxAttempts 次。 */
    private suspend fun ensureReadySession(maxAttempts: Int): HeadphoneSession? {
        val cur = session
        if (cur != null && cur.state.value is ConnectionState.Ready) return cur
        repeat(maxAttempts) {
            delay(700)
            val device = TargetDeviceFinder.findPairedTarget(adapter) ?: return@repeat
            val s = newSession(device)
            if (s.connect()) return s
        }
        return null
    }

    /** 任务 8.2：切换 LDAC；保存后等待设备/系统重连并重新 D8，再回读 145 作为实际状态。 */
    fun selectLdac(option: LdacOption) {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            when (val r = s.request(ProtocolConstants.CMD_HD_CODEC_SET, LolliCommands.setLdac(option))) {
                is CommandResult.Success -> {
                    setStatus("已提交 ${option.label}，等待重连…")
                    var actual: LdacOption? = null
                    for (attempt in 0 until 16) {
                        delay(700)
                        val cur = ensureReadySession(maxAttempts = 1)
                        if (cur != null) {
                            val q = cur.request(ProtocolConstants.CMD_HD_CODEC_QUERY, LolliCommands.codecQuery())
                            if (q is CommandResult.Success) {
                                actual = (LolliCommands.parseCodec(q.frame.payload) as? LolliResult.Ok)?.value
                                if (actual == option) break
                            }
                        }
                    }
                    // 设备在 A2DP 重协商期间可能再次断开：稳定等待后确保会话仍在就绪，再回读/刷新
                    delay(1500)
                    val fin = ensureReadySession(maxAttempts = 8)
                    if (fin != null) {
                        val q = fin.request(ProtocolConstants.CMD_HD_CODEC_QUERY, LolliCommands.codecQuery())
                        if (q is CommandResult.Success) actual = (LolliCommands.parseCodec(q.frame.payload) as? LolliResult.Ok)?.value ?: actual
                        refreshAll(fin)
                    }
                    delay(800)
                    val fin2 = ensureReadySession(maxAttempts = 6)
                    if (fin2 != null && fin2 !== fin) {
                        val q = fin2.request(ProtocolConstants.CMD_HD_CODEC_QUERY, LolliCommands.codecQuery())
                        if (q is CommandResult.Success) actual = (LolliCommands.parseCodec(q.frame.payload) as? LolliResult.Ok)?.value ?: actual
                        refreshAll(fin2)
                    }
                    if (actual != null) {
                        applySnapshot(snapshot().copy(ldac = actual))
                        setStatus(if (actual == option) "LDAC 已生效：${actual.label}" else "切换未生效，当前为 ${actual.label}")
                    } else {
                        setStatus("切换后未能读取解码状态")
                    }
                }
                is CommandResult.DeviceError -> setStatus(r.message)
                is CommandResult.Timeout -> {
                    // 设备可能已应用设置但回包丢失/随后断链：等待重连并回读 145 确认实际状态
                    setStatus("设置回包超时，正在确认设备实际状态…")
                    delay(1500)
                    val fin = ensureReadySession(maxAttempts = 8)
                    var actual: LdacOption? = null
                    if (fin != null) {
                        val q = fin.request(ProtocolConstants.CMD_HD_CODEC_QUERY, LolliCommands.codecQuery())
                        if (q is CommandResult.Success) actual = (LolliCommands.parseCodec(q.frame.payload) as? LolliResult.Ok)?.value
                        refreshAll(fin)
                    }
                    if (actual != null) {
                        applySnapshot(snapshot().copy(ldac = actual))
                        setStatus(if (actual == option) "LDAC 已生效：${actual.label}" else "设置超时，当前为 ${actual.label}")
                    } else {
                        setStatus("LDAC 设置超时，且未能读取当前解码状态")
                    }
                }
                is CommandResult.Error -> setStatus(r.reason)
            }
            _busy.value = false
        }
    }

    /** 设置触控顶层动作（241 [combineIndex, childValue]），成功后按回包记录当前动作与子项位图，失败/超时保持原值。 */
    fun selectTouch(side: EarSide, gesture: TouchGesture, action: TouchAction) {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val key = TouchMap.key(side, gesture)
            when (val r = s.request(ProtocolConstants.CMD_TAP_SET, TouchMap.setFrame(side, gesture, action))) {
                is CommandResult.Success -> {
                    val parsed = (LolliCommands.parseTapState(r.frame.payload) as? LolliResult.Ok)?.value
                    val setting = if (parsed != null && parsed.groupIndex == TouchMap.combineIndex(side, gesture)) {
                        TouchSetting(parsed.action, parsed.subMask)
                    } else {
                        TouchSetting(action, null)
                    }
                    _touchValues.value = _touchValues.value + (key to setting)
                    setStatus("触控：${side.label}·${gesture.label} → ${setting.action.label}")
                }
                is CommandResult.DeviceError -> setStatus(r.message)
                is CommandResult.Timeout -> setStatus("触控设置超时，已保持原值")
                is CommandResult.Error -> setStatus(r.reason)
            }
            _busy.value = false
        }
    }

    /**
     * 切换触控「降噪模式」的降噪子项：241 [combineIndex, 0x07, newMask]。
     * 允许自由勾选 1~5 项（至少保留 1 项，取消最后一项时只提示不下发）；成功后以设备回显更新位图，失败/超时保持原值。
     */
    fun toggleTouchAncSub(side: EarSide, gesture: TouchGesture, option: AncTouchOption) {
        val s = session ?: return
        if (_busy.value) return
        val key = TouchMap.key(side, gesture)
        val current = _touchValues.value[key]
        if (current == null || current.action != TouchAction.ANC_MODE) return
        val newMask = TouchMap.toggleAncMask(current.subMask, option)
        if (!TouchMap.isValidAncMask(newMask)) {
            setStatus("至少选择 1 项")
            return
        }
        _busy.value = true
        viewModelScope.launch {
            when (val r = s.request(ProtocolConstants.CMD_TAP_SET, TouchMap.setAncSubFrame(side, gesture, newMask))) {
                is CommandResult.Success -> {
                    val parsed = (LolliCommands.parseTapState(r.frame.payload) as? LolliResult.Ok)?.value
                    val updated = if (
                        parsed != null &&
                        parsed.groupIndex == TouchMap.combineIndex(side, gesture) &&
                        parsed.action == TouchAction.ANC_MODE
                    ) {
                        TouchSetting(parsed.action, parsed.subMask ?: newMask)
                    } else {
                        TouchSetting(TouchAction.ANC_MODE, newMask)
                    }
                    _touchValues.value = _touchValues.value + (key to updated)
                    setStatus("降噪子项：${TouchMap.ancLabels(updated.subMask).joinToString("/")}")
                }
                is CommandResult.DeviceError -> setStatus(r.message)
                is CommandResult.Timeout -> setStatus("触控设置超时，已保持原值")
                is CommandResult.Error -> setStatus(r.reason)
            }
            _busy.value = false
        }
    }

    /** 任务 9.2：双设备连接开关（仅设备返回支持时界面才会展示）。 */
    fun setMultipoint(on: Boolean) {
        val s = session ?: return
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            when (val r = s.request(ProtocolConstants.CMD_ONE_TO_TWO_SET, LolliCommands.setOneToTwo(if (on) 1 else 0))) {
                is CommandResult.Success -> {
                    _multipointOn.value = on
                    setStatus("双设备连接已${if (on) "开启" else "关闭"}")
                }
                is CommandResult.DeviceError -> setStatus(r.message)
                is CommandResult.Timeout -> setStatus("设置超时，已回滚")
                is CommandResult.Error -> setStatus(r.reason)
            }
            _busy.value = false
        }
    }
}
