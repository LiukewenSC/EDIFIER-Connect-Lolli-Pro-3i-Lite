package com.kewen.pureheadphone.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kewen.pureheadphone.AppViewModel
import com.kewen.pureheadphone.formatSyncedAt
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.ui.theme.ConsoleTheme
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

enum class ConsoleRoute { Console, TouchEdit, Settings }

/**
 * C1 界面根壳层：就绪态进入控制台/二级页，非就绪态展示连接落地页；
 * 负责 Snackbar 收集、本地路由与返回处理（不引入 navigation 库）。
 */
@Composable
fun ConsoleApp(viewModel: AppViewModel) {
    val context = LocalContext.current
    val connection by viewModel.connection.collectAsState()
    val ready by viewModel.ready.collectAsState()
    val battery by viewModel.battery.collectAsState()
    val anc by viewModel.anc.collectAsState()
    val eq by viewModel.eq.collectAsState()
    val ldac by viewModel.ldac.collectAsState()
    val scene by viewModel.scene.collectAsState()
    val touchValues by viewModel.touchValues.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val permissionDenied by viewModel.permissionDenied.collectAsState()
    val status by viewModel.status.collectAsState()
    val statusEvent by viewModel.statusEvent.collectAsState()
    val syncedAt by viewModel.syncedAt.collectAsState()
    val reconnecting by viewModel.reconnecting.collectAsState()
    val multipointSupported by viewModel.multipointSupported.collectAsState()
    val multipointOn by viewModel.multipointOn.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var route by rememberSaveable { mutableStateOf(ConsoleRoute.Console) }
    var touchSide by rememberSaveable { mutableStateOf(EarSide.LEFT) }

    // 断连（非就绪）时回到落地页；重新就绪后从控制台首页开始。
    LaunchedEffect(ready) {
        if (!ready) route = ConsoleRoute.Console
    }
    // 新事件先关闭当前 Snackbar 再展示最新一条（最新优先）。
    LaunchedEffect(statusEvent) {
        val event = statusEvent ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
    }
    BackHandler(enabled = route != ConsoleRoute.Console) { route = ConsoleRoute.Console }

    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onPermissionResult(granted)
    }
    val syncedAtLabel = syncedAt?.let { formatSyncedAt(it) }

    ConsoleTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ConsoleTokens.Bg)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            when {
                route == ConsoleRoute.Settings -> SettingsScreen(
                    state = SettingsUiState(
                        connectionLabel = stateLabel(connection),
                        connected = ready,
                        busy = busy,
                        syncedAtLabel = if (ready) syncedAtLabel else null,
                        multipointSupported = multipointSupported,
                        multipointOn = multipointOn,
                    ),
                    onBack = { route = ConsoleRoute.Console },
                    onRefresh = { viewModel.refresh() },
                    onDisconnect = { viewModel.disconnect() },
                    onConnect = { viewModel.connect() },
                    onMultipoint = { viewModel.setMultipoint(it) },
                )
                !ready -> LandingScreen(
                    state = LandingUiState(
                        connection = connection,
                        permissionDenied = permissionDenied,
                        needsPermission = needsPermission,
                        reconnecting = reconnecting,
                        busy = busy,
                        status = status,
                    ),
                    onPrimary = { viewModel.connect() },
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) },
                    onOpenSettings = { route = ConsoleRoute.Settings },
                )
                route == ConsoleRoute.TouchEdit -> TouchEditScreen(
                    side = touchSide,
                    values = touchValues,
                    busy = busy,
                    ready = ready,
                    onSide = { touchSide = it },
                    onPick = { side, gesture, action -> viewModel.selectTouch(side, gesture, action) },
                    onBack = { route = ConsoleRoute.Console },
                )
                else -> ConsoleScreen(
                    state = ConsoleUiState(
                        battery = battery,
                        anc = anc,
                        eq = eq,
                        ldac = ldac,
                        scene = scene,
                        touchValues = touchValues,
                        busy = busy,
                        syncedAtLabel = syncedAtLabel,
                    ),
                    onAnc = { viewModel.selectAnc(it) },
                    onEq = { viewModel.selectEq(it) },
                    onScene = { viewModel.selectScene(it) },
                    onLdac = { viewModel.selectLdac(it) },
                    onEditTouch = {
                        touchSide = EarSide.LEFT
                        route = ConsoleRoute.TouchEdit
                    },
                    onOpenSettings = { route = ConsoleRoute.Settings },
                )
            }
            if (ready && busy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    color = ConsoleTokens.AccentIndicator,
                    trackColor = Color.Transparent,
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = ConsoleTokens.Snackbar,
                    contentColor = ConsoleTokens.OnInk,
                )
            }
        }
    }
}
