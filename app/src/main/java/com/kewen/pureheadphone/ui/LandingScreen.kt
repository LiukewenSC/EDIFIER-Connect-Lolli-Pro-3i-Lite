package com.kewen.pureheadphone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewen.pureheadphone.session.ConnectionState
import com.kewen.pureheadphone.ui.components.ConsoleCard
import com.kewen.pureheadphone.ui.components.ConsoleIconButton
import com.kewen.pureheadphone.ui.components.PrimaryButton
import com.kewen.pureheadphone.ui.icons.ConsoleIcons
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

private data class LandingView(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val buttonText: String,
    val buttonEnabled: Boolean,
    val buttonLoading: Boolean,
    val buttonAction: () -> Unit,
)

/**
 * 连接落地页：未连接 / 权限被拒 / 自动重连 / 连接中 / D8 校验中 / 失败。
 * 仅由 [LandingUiState] 驱动，主操作通过 [onPrimary] 与 [onRequestPermission] 上抛。
 */
@Composable
fun LandingScreen(
    state: LandingUiState,
    onPrimary: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissionMode = state.needsPermission && state.permissionDenied
    val view: LandingView = when {
        permissionMode -> LandingView(
            title = "需要附近设备权限",
            description = "需要「附近设备」权限才能连接 Lolli Pro 3i。该权限仅用于查找并连接已配对的 Lolli Pro 3i，不会扫描其他设备。",
            icon = ConsoleIcons.Warning,
            buttonText = "授予附近设备权限",
            buttonEnabled = true,
            buttonLoading = false,
            buttonAction = onRequestPermission,
        )
        state.reconnecting -> LandingView(
            title = "连接已断开",
            description = "连接已断开，正在自动重连…",
            icon = ConsoleIcons.Refresh,
            buttonText = "正在自动重连…",
            buttonEnabled = false,
            buttonLoading = true,
            buttonAction = {},
        )
        state.connection is ConnectionState.Connecting -> LandingView(
            title = "正在连接",
            description = "正在连接 Lolli Pro 3i…",
            icon = ConsoleIcons.Earbuds,
            buttonText = "连接中…",
            buttonEnabled = false,
            buttonLoading = true,
            buttonAction = {},
        )
        state.connection is ConnectionState.Handshaking -> LandingView(
            title = "正在校验设备",
            description = "校验中（D8）…",
            icon = ConsoleIcons.Earbuds,
            buttonText = "校验中（D8）…",
            buttonEnabled = false,
            buttonLoading = true,
            buttonAction = {},
        )
        // 自动/手动连接刚发起、会话尚未切到 Connecting 的首帧也按「正在连接」展示，避免闪现「连接耳机」。
        state.busy && state.connection is ConnectionState.Disconnected -> LandingView(
            title = "正在连接",
            description = "正在连接 Lolli Pro 3i…",
            icon = ConsoleIcons.Earbuds,
            buttonText = "连接中…",
            buttonEnabled = false,
            buttonLoading = true,
            buttonAction = {},
        )
        state.connection is ConnectionState.Failed -> LandingView(
            title = "连接失败",
            description = state.status?.takeIf { it.isNotBlank() } ?: state.connection.reason,
            icon = ConsoleIcons.Warning,
            buttonText = "重试",
            buttonEnabled = !state.busy,
            buttonLoading = state.busy,
            buttonAction = onPrimary,
        )
        else -> LandingView(
            title = "未连接",
            description = state.status?.takeIf { it.isNotBlank() } ?: "点击下方按钮连接已配对的 Lolli Pro 3i",
            icon = ConsoleIcons.Earbuds,
            buttonText = "连接耳机",
            buttonEnabled = !state.busy,
            buttonLoading = state.busy,
            buttonAction = onPrimary,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleTokens.Bg)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ConsoleDimens.ScreenPadding)
            .testTag("landing_root"),
    ) {
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("EDIFIER LITE", style = ConsoleTextStyles.Kicker)
                Text("Lolli Pro 3i", style = ConsoleTextStyles.DeviceTitle, modifier = Modifier.padding(top = 2.dp))
            }
            ConsoleIconButton(
                icon = ConsoleIcons.Gear,
                contentDescription = "设置",
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_entry"),
            )
        }
        Spacer(Modifier.height(24.dp))

        ConsoleCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ConsoleTokens.Bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = view.icon,
                    contentDescription = null,
                    tint = ConsoleTokens.Text,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = view.title,
                style = ConsoleTextStyles.ScreenTitle,
                modifier = Modifier.testTag("landing_status"),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = view.description,
                style = ConsoleTextStyles.BodyMuted.copy(color = ConsoleTokens.TextSecondary, lineHeight = 19.sp),
            )
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = view.buttonText,
                onClick = view.buttonAction,
                enabled = view.buttonEnabled,
                loading = view.buttonLoading,
                modifier = Modifier.testTag("landing_primary"),
            )
        }

        Spacer(Modifier.height(18.dp))
        ConsoleCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Text("连接前请确认", style = ConsoleTextStyles.Label)
            Spacer(Modifier.height(10.dp))
            GuidanceLine("1", "已在系统蓝牙中配对并连接 Lolli Pro 3i")
            Spacer(Modifier.height(8.dp))
            GuidanceLine("2", "官方 EDIFIER Connect 已退出或强制停止，同一时间只能有一个应用占用连接")
            Spacer(Modifier.height(8.dp))
            GuidanceLine("3", "纯离线运行，仅申请「附近设备」权限用于连接耳机")
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "EDIFIER Lite · 离线可用",
            style = ConsoleTextStyles.Footer,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GuidanceLine(index: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(ConsoleTokens.Bg),
            contentAlignment = Alignment.Center,
        ) {
            Text(index, style = ConsoleTextStyles.SmallLabel.copy(fontSize = 10.sp))
        }
        Text(
            text = text,
            style = ConsoleTextStyles.BodyMuted.copy(lineHeight = 18.sp),
            modifier = Modifier.weight(1f),
        )
    }
}
