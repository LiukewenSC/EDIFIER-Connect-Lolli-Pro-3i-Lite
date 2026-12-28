package com.kewen.pureheadphone

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.session.ConnectionState

enum class HeadphoneSection(val title: String, val placeholder: String) {
    CONNECTION("连接/状态", ""),
    NOISE_CONTROL("降噪", ""),
    SOUND_EFFECTS("音效", ""),
    AUDIO_CODEC("解码", ""),
    MULTIPOINT("双设备", ""),
    TOUCH("触控", "触控设置（待接入 240/241 命令）"),
}

@Composable
fun PureHeadphoneApp(viewModel: AppViewModel) {
    val multipointSupported by viewModel.multipointSupported.collectAsState()
    val status by viewModel.status.collectAsState()
    val sections = HeadphoneSection.entries.filter { it != HeadphoneSection.MULTIPOINT || multipointSupported != false }
    var current by rememberSaveable { mutableStateOf(HeadphoneSection.CONNECTION) }
    LaunchedEffect(multipointSupported) {
        if (multipointSupported == false && current == HeadphoneSection.MULTIPOINT) current = HeadphoneSection.CONNECTION
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                sections.forEach { section ->
                    NavigationBarItem(
                        modifier = Modifier.testTag("nav_${section.name}"),
                        selected = current == section,
                        onClick = { current = section },
                        icon = {},
                        label = { Text(section.title, maxLines = 1) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text("纯耳机 · EDIFIER Lolli Pro 3i", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(current.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.testTag("section_title"))
            status?.let { s ->
                Spacer(Modifier.height(4.dp))
                Text(s, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("status_text"))
            }
            Spacer(Modifier.height(12.dp))
            when (current) {
                HeadphoneSection.CONNECTION -> ConnectionPanel(viewModel)
                HeadphoneSection.NOISE_CONTROL -> AncPanel(viewModel)
                HeadphoneSection.SOUND_EFFECTS -> EqPanel(viewModel)
                HeadphoneSection.AUDIO_CODEC -> CodecPanel(viewModel)
                HeadphoneSection.MULTIPOINT -> MultipointPanel(viewModel)
                HeadphoneSection.TOUCH -> TouchPanel(viewModel)
            }
        }
    }
}

private fun stateLabel(state: ConnectionState): String = when (state) {
    is ConnectionState.Disconnected -> "未连接"
    is ConnectionState.Connecting -> "连接中…"
    is ConnectionState.Handshaking -> "校验中（D8）…"
    is ConnectionState.Ready -> "已连接并就绪"
    is ConnectionState.Failed -> "失败：${state.reason}"
}

@Composable
private fun ConnectionPanel(viewModel: AppViewModel) {
    val context = LocalContext.current
    val connection by viewModel.connection.collectAsState()
    val battery by viewModel.battery.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val denied by viewModel.permissionDenied.collectAsState()
    val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> viewModel.onPermissionResult(granted) }

    Text(stateLabel(connection), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("connection_state"))
    Spacer(Modifier.height(8.dp))
    battery?.let { b ->
        Text(
            "左耳 ${b.leftPercent}% · 右耳 ${b.rightPercent}% · 充电盒 ${b.casePercent?.let { "$it%" } ?: "离线"}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("battery_text"),
        )
        Spacer(Modifier.height(8.dp))
    }
    if (denied && !hasPermission) {
        Text("需要「附近设备」权限才能连接耳机，点击下方按钮可重试授权", style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("permission_hint"))
        Spacer(Modifier.height(8.dp))
    }
    Row {
        Button(
            onClick = { if (!hasPermission) launcher.launch(Manifest.permission.BLUETOOTH_CONNECT) else viewModel.connect() },
            enabled = !busy,
            modifier = Modifier.testTag("connect_button"),
        ) { Text(if (hasPermission) "连接耳机" else "授予附近设备权限") }
        if (connection == ConnectionState.Ready) {
            Spacer(Modifier.width(8.dp))
            Button(onClick = { viewModel.refresh() }, enabled = !busy, modifier = Modifier.testTag("refresh_button")) { Text("刷新状态") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { viewModel.disconnect() }, enabled = !busy, modifier = Modifier.testTag("disconnect_button")) { Text("断开") }
        }
    }
}

@Composable
private fun AncPanel(viewModel: AppViewModel) {
    val anc by viewModel.anc.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val ready by viewModel.ready.collectAsState()
    Text("当前档位：${anc?.label ?: "未读取"}", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(8.dp))
    Column {
        AncMode.entries.forEach { mode ->
            FilterChip(
                selected = anc == mode,
                onClick = { viewModel.selectAnc(mode) },
                enabled = ready && !busy,
                label = { Text(mode.label) },
                modifier = Modifier.testTag("anc_${mode.name}"),
            )
        }
    }
}

@Composable
private fun EqPanel(viewModel: AppViewModel) {
    val eq by viewModel.eq.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val ready by viewModel.ready.collectAsState()
    Text("当前音效：${eq?.label ?: "未读取"}", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(8.dp))
    Column {
        EqPreset.entries.forEach { preset ->
            FilterChip(
                selected = eq == preset,
                onClick = { viewModel.selectEq(preset) },
                enabled = ready && !busy,
                label = { Text(preset.label) },
                modifier = Modifier.testTag("eq_${preset.name}"),
            )
        }
    }
}

@Composable
private fun CodecPanel(viewModel: AppViewModel) {
    val ldac by viewModel.ldac.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val ready by viewModel.ready.collectAsState()
    Text("当前解码：${ldac?.label ?: "未读取"}", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(8.dp))
    Column {
        LdacOption.entries.forEach { option ->
            FilterChip(
                selected = ldac == option,
                onClick = { viewModel.selectLdac(option) },
                enabled = ready && !busy,
                label = { Text(option.label) },
                modifier = Modifier.testTag("ldac_${option.name}"),
            )
        }
    }
}

@Composable
private fun TouchPanel(viewModel: AppViewModel) {
    val values by viewModel.touchValues.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val ready by viewModel.ready.collectAsState()
    var side by rememberSaveable { mutableStateOf(EarSide.LEFT) }
    Row {
        EarSide.entries.forEach { s ->
            FilterChip(
                selected = side == s,
                onClick = { side = s },
                label = { Text(s.label) },
                modifier = Modifier.testTag("ear_${s.name}"),
            )
        }
    }
    TouchGesture.entries.forEach { g ->
        Spacer(Modifier.height(8.dp))
        Text("${g.label}：${values["$side:$g"]?.label ?: "未设置"}", style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            TouchAction.entries.forEach { a ->
                FilterChip(
                    selected = values["$side:$g"] == a,
                    onClick = { viewModel.selectTouch(side, g, a) },
                    enabled = ready && !busy,
                    label = { Text(a.label) },
                    modifier = Modifier.testTag("touch_${side.name}_${g.name}_${a.name}"),
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("注：降噪模式/场景模式的子项选项首版不配置。", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun MultipointPanel(viewModel: AppViewModel) {
    val supported by viewModel.multipointSupported.collectAsState()
    val on by viewModel.multipointOn.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val ready by viewModel.ready.collectAsState()
    when (supported) {
        true -> Button(
            onClick = { viewModel.setMultipoint(!on) },
            enabled = ready && !busy,
            modifier = Modifier.testTag("multipoint_toggle"),
        ) { Text(if (on) "双设备连接：已开启（点击关闭）" else "双设备连接：已关闭（点击开启）") }
        false -> Text("当前设备不支持双设备连接，已隐藏开关", modifier = Modifier.testTag("multipoint_unsupported"))
        null -> Text("连接耳机后探测双设备连接能力", modifier = Modifier.testTag("multipoint_unknown"))
    }
}
