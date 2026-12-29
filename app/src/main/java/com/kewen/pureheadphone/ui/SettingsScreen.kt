package com.kewen.pureheadphone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kewen.pureheadphone.ui.components.ConsoleCard
import com.kewen.pureheadphone.ui.components.ConsoleHairline
import com.kewen.pureheadphone.ui.components.SecondaryTopBar
import com.kewen.pureheadphone.ui.components.SectionHeader
import com.kewen.pureheadphone.ui.components.StatusPill
import com.kewen.pureheadphone.ui.icons.ConsoleIcons
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/**
 * 设置页：设备信息、同步时间、刷新状态、断开/连接耳机；
 * 双设备连接卡片仅在 multipointSupported == true 时渲染。
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onConnect: () -> Unit,
    onMultipoint: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleTokens.Bg)
            .navigationBarsPadding()
            .testTag("settings_root"),
    ) {
        SecondaryTopBar(title = "设置", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ConsoleDimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(6.dp))
            ConsoleCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_device_card")
                    .semantics(mergeDescendants = true) {},
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(ConsoleTokens.Bg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ConsoleIcons.Earbuds,
                            contentDescription = null,
                            tint = ConsoleTokens.TextSecondary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lolli Pro 3i", style = ConsoleTextStyles.SectionTitle)
                        Spacer(Modifier.height(6.dp))
                        StatusPill(
                            text = state.connectionLabel,
                            dotColor = if (state.connected) ConsoleTokens.Success else ConsoleTokens.Offline,
                            textColor = if (state.connected) ConsoleTokens.ConnectedText else ConsoleTokens.TextSecondary,
                            modifier = Modifier.testTag("settings_connection_pill"),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                ConsoleHairline()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("同步时间", style = ConsoleTextStyles.BodyMuted, modifier = Modifier.weight(1f))
                    Text(
                        text = state.syncedAtLabel?.let { "已同步 $it" } ?: "尚未同步",
                        style = ConsoleTextStyles.Label.copy(color = ConsoleTokens.Text),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader(title = "连接")
            ConsoleCard(modifier = Modifier.fillMaxWidth()) {
                SettingsActionRow(
                    icon = ConsoleIcons.Refresh,
                    label = "刷新状态",
                    enabled = state.connected && !state.busy,
                    onClick = onRefresh,
                    modifier = Modifier.testTag("settings_refresh"),
                )
                ConsoleHairline(Modifier.padding(horizontal = 16.dp))
                if (state.connected) {
                    SettingsActionRow(
                        icon = ConsoleIcons.Power,
                        label = "断开",
                        enabled = !state.busy,
                        onClick = onDisconnect,
                        modifier = Modifier.testTag("settings_disconnect"),
                    )
                } else {
                    SettingsActionRow(
                        icon = ConsoleIcons.Earbuds,
                        label = "连接耳机",
                        enabled = !state.busy,
                        onClick = onConnect,
                        modifier = Modifier.testTag("settings_connect"),
                    )
                }
            }

            if (state.multipointSupported == true) {
                Spacer(Modifier.height(20.dp))
                SectionHeader(title = "双设备连接")
                ConsoleCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_multipoint_card"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "双设备连接",
                                style = ConsoleTextStyles.Body.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(text = "同时连接两台设备", style = ConsoleTextStyles.BodyMuted)
                        }
                        Switch(
                            checked = state.multipointOn,
                            onCheckedChange = onMultipoint,
                            enabled = state.connected && !state.busy,
                            modifier = Modifier.testTag("multipoint_toggle"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ConsoleTokens.OnInk,
                                checkedTrackColor = ConsoleTokens.Text,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = ConsoleTokens.OnInk,
                                uncheckedTrackColor = ConsoleTokens.DisabledContainer,
                                uncheckedBorderColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "EDIFIER Lite · 离线可用",
                style = ConsoleTextStyles.Footer,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ConsoleTokens.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = ConsoleTextStyles.Body.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = ConsoleIcons.ChevronRight,
            contentDescription = null,
            tint = ConsoleTokens.Offline,
            modifier = Modifier.size(16.dp),
        )
    }
}
