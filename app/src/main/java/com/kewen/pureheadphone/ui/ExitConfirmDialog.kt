package com.kewen.pureheadphone.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/**
 * 顶层返回触发的退出确认框：无状态，由调用方控制显示时机并处理取消/确认。
 * 就绪时提示退出将断开耳机连接；未就绪/落地页提示确认退出应用。
 * 点空白处或按返回键均触发 [onCancel]。
 */
@Composable
fun ExitConfirmDialog(
    connected: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.testTag("exit_dialog"),
        onDismissRequest = onCancel,
        containerColor = ConsoleTokens.Surface,
        titleContentColor = ConsoleTokens.Text,
        textContentColor = ConsoleTokens.TextSecondary,
        title = {
            Text(
                text = "退出 EDIFIER Lite？",
                style = ConsoleTextStyles.ScreenTitle,
            )
        },
        text = {
            Text(
                text = if (connected) "退出后将断开与 Lolli Pro 3i 的连接" else "确定退出应用？",
                style = ConsoleTextStyles.Body.copy(color = ConsoleTokens.TextSecondary),
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("exit_confirm"),
            ) {
                Text(
                    text = "退出",
                    style = ConsoleTextStyles.Button.copy(color = ConsoleTokens.AccentText),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("exit_cancel"),
            ) {
                Text(
                    text = "取消",
                    style = ConsoleTextStyles.Button.copy(color = ConsoleTokens.TextSecondary),
                )
            }
        },
    )
}
