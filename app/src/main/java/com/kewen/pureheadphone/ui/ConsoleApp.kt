package com.kewen.pureheadphone.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kewen.pureheadphone.AppViewModel
import com.kewen.pureheadphone.formatSyncedAt
import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.AncTouchOption
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.ui.components.ConsoleTabBar
import com.kewen.pureheadphone.ui.theme.ConsoleTheme
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/**
 * 无状态就绪态壳层：当前 Tab 的页面 + 固定底部双 Tab 栏 + 底部动作抽屉覆盖层。
 * 抽屉覆盖在 TabBar 之上；根级 Snackbar 与进度条由 [ConsoleApp] 排在其后绘制，保证始终可见。
 */
@Composable
fun ConsoleHome(
    activeTab: ConsoleTab,
    controlState: ConsoleUiState,
    touchState: TouchSettingsUiState,
    contextKey: String?,
    sheetKey: String?,
    onTab: (ConsoleTab) -> Unit,
    onOpenSettings: () -> Unit,
    onAnc: (AncMode) -> Unit,
    onScene: (SceneMode) -> Unit,
    onEq: (EqPreset) -> Unit,
    onLdac: (LdacOption) -> Unit,
    onOpenSheet: (EarSide, TouchGesture) -> Unit,
    onDismissSheet: () -> Unit,
    onSelectContext: (String) -> Unit,
    onPick: (EarSide, TouchGesture, TouchAction) -> Unit,
    onToggleAncSub: (EarSide, TouchGesture, AncTouchOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetTarget = sheetTargetOf(sheetKey)
    val sheetCurrent = sheetTarget?.let { touchState.values[it.key] }
    val sheetEnabled = touchState.ready && !touchState.busy

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleTokens.Bg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (activeTab) {
                    ConsoleTab.Control -> ConsoleScreen(
                        state = controlState,
                        onAnc = onAnc,
                        onEq = onEq,
                        onScene = onScene,
                        onLdac = onLdac,
                        onOpenSettings = onOpenSettings,
                    )
                    ConsoleTab.Touch -> TouchSettingsScreen(
                        state = touchState,
                        contextKey = contextKey,
                        onSelectContext = onSelectContext,
                        onOpenSheet = onOpenSheet,
                        onToggleAncSub = onToggleAncSub,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
            ConsoleTabBar(
                selectedTab = activeTab,
                onSelect = onTab,
            )
        }

        TouchActionSheetOverlay(
            target = sheetTarget,
            current = sheetCurrent,
            enabled = sheetEnabled,
            onPick = { action -> sheetTarget?.let { onPick(it.side, it.gesture, action) } },
            onToggleAncSub = { option -> sheetTarget?.let { onToggleAncSub(it.side, it.gesture, option) } },
            onDismiss = onDismissSheet,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * 根级 Snackbar 的底部间距（不含系统导航栏 inset）：底栏自身已吸收导航区并向上占 67dp，
 * 就绪无抽屉时留 8dp 间隙（67 + 8 = 75dp）；调用方再叠加系统导航栏 inset。
 */
private fun snackbarBottomPadding(
    ready: Boolean,
    showSettings: Boolean,
    sheetOpen: Boolean,
    navigationBarInset: Dp,
): Dp {
    val base = when {
        !ready || showSettings -> 8.dp
        sheetOpen -> 84.dp
        else -> 75.dp
    }
    return base + navigationBarInset
}

/**
 * C2 界面根壳层：非就绪展示连接落地页；就绪展示「控制 / 触控」双 Tab 壳层（[ConsoleHome]）；
 * 设置页从任一 Tab 或落地页打开，返回时回到来源 Tab。负责 Snackbar 收集、本地导航与统一返回键，
 * 不引入 navigation 库。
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
    var homeTab by rememberSaveable { mutableStateOf(ConsoleTab.Control) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsReturnTab by rememberSaveable { mutableStateOf(ConsoleTab.Control) }
    var sheetKey by rememberSaveable { mutableStateOf<String?>(null) }
    var ancContextKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    // 断连（非就绪）时清空就绪态 UI 状态并回到落地页；重新就绪后默认从「控制」Tab 开始。
    LaunchedEffect(ready) {
        if (!ready) {
            homeTab = ConsoleTab.Control
            showSettings = false
            settingsReturnTab = ConsoleTab.Control
            sheetKey = null
            ancContextKey = null
        }
    }
    // 新事件先关闭当前 Snackbar 再展示最新一条（最新优先）。
    LaunchedEffect(statusEvent) {
        val event = statusEvent ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
    }

    fun closeSettings() {
        showSettings = false
        if (ready) homeTab = settingsReturnTab
    }

    val backAction = resolveConsoleBack(
        sheetOpen = ready && sheetKey != null,
        settingsOpen = showSettings,
        activeTab = homeTab,
    )
    // 顶层返回不再直接交给系统退出，而是弹出退出确认框；对话框打开时再次按返回由 onDismissRequest 等价取消。
    BackHandler(enabled = true) {
        when (backAction) {
            ConsoleBackAction.CloseSheet -> sheetKey = null
            ConsoleBackAction.CloseSettings -> closeSettings()
            ConsoleBackAction.GoToControl -> homeTab = ConsoleTab.Control
            ConsoleBackAction.ConfirmExit -> showExitDialog = true
        }
    }

    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onPermissionResult(granted)
    }
    val syncedAtLabel = syncedAt?.let { formatSyncedAt(it) }
    val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ConsoleTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ConsoleTokens.Bg)
                .statusBarsPadding(),
        ) {
            when {
                showSettings -> SettingsScreen(
                    state = SettingsUiState(
                        connectionLabel = stateLabel(connection),
                        connected = ready,
                        busy = busy,
                        syncedAtLabel = if (ready) syncedAtLabel else null,
                        multipointSupported = multipointSupported,
                        multipointOn = multipointOn,
                    ),
                    onBack = { closeSettings() },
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
                    onOpenSettings = {
                        settingsReturnTab = homeTab
                        showSettings = true
                    },
                )
                else -> ConsoleHome(
                    activeTab = homeTab,
                    controlState = ConsoleUiState(
                        battery = battery,
                        anc = anc,
                        eq = eq,
                        ldac = ldac,
                        scene = scene,
                        busy = busy,
                        syncedAtLabel = syncedAtLabel,
                    ),
                    touchState = TouchSettingsUiState(
                        values = touchValues,
                        busy = busy,
                        ready = ready,
                        syncedAtLabel = syncedAtLabel,
                    ),
                    contextKey = ancContextKey,
                    sheetKey = sheetKey,
                    onTab = { homeTab = it },
                    onOpenSettings = {
                        settingsReturnTab = homeTab
                        showSettings = true
                    },
                    onAnc = { viewModel.selectAnc(it) },
                    onScene = { viewModel.selectScene(it) },
                    onEq = { viewModel.selectEq(it) },
                    onLdac = { viewModel.selectLdac(it) },
                    onOpenSheet = { side, gesture ->
                        val key = touchFieldKey(side, gesture)
                        sheetKey = key
                        ancContextKey = key
                    },
                    onDismissSheet = { sheetKey = null },
                    onSelectContext = { ancContextKey = it },
                    onPick = { side, gesture, action -> viewModel.selectTouch(side, gesture, action) },
                    onToggleAncSub = { side, gesture, option -> viewModel.toggleTouchAncSub(side, gesture, option) },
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
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        bottom = snackbarBottomPadding(
                            ready = ready,
                            showSettings = showSettings,
                            sheetOpen = sheetKey != null,
                            navigationBarInset = navigationBarInset,
                        ),
                    ),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = ConsoleTokens.Snackbar,
                    contentColor = ConsoleTokens.OnInk,
                )
            }
            if (showExitDialog) {
                ExitConfirmDialog(
                    connected = ready,
                    onCancel = { showExitDialog = false },
                    onConfirm = {
                        showExitDialog = false
                        viewModel.shutdown()
                        context.findActivity()?.finishAndRemoveTask()
                    },
                )
            }
        }
    }
}
