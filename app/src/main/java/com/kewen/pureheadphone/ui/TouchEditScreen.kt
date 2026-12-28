package com.kewen.pureheadphone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.ui.components.ChoiceRow
import com.kewen.pureheadphone.ui.components.ConsoleCard
import com.kewen.pureheadphone.ui.components.ConsoleHairline
import com.kewen.pureheadphone.ui.components.CurrentValueHint
import com.kewen.pureheadphone.ui.components.SecondaryTopBar
import com.kewen.pureheadphone.ui.components.SectionHeader
import com.kewen.pureheadphone.ui.components.SegmentSelectedStyle
import com.kewen.pureheadphone.ui.components.SegmentedControl
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/**
 * 触控编辑页：左耳/右耳分段 +「轻触2下 / 轻触3下 / 长按」三组单选动作列表（9 个实测选项）。
 * 无状态：当前耳侧由调用方持有，选择结果通过 [onPick] 上抛。
 */
@Composable
fun TouchEditScreen(
    side: EarSide,
    values: Map<String, TouchAction>,
    busy: Boolean,
    ready: Boolean,
    onSide: (EarSide) -> Unit,
    onPick: (EarSide, TouchGesture, TouchAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = ready && !busy
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleTokens.Bg)
            .testTag("touch_edit_root"),
    ) {
        SecondaryTopBar(title = "触控", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ConsoleDimens.ScreenPadding),
        ) {
            Text("选择左耳或右耳，再为每种手势指定动作。", style = ConsoleTextStyles.BodyMuted)
            Spacer(Modifier.height(12.dp))
            SegmentedControl(
                options = EarSide.entries.toList(),
                selected = side,
                label = { it.label },
                enabled = enabled,
                onSelect = onSide,
                selectedStyle = SegmentSelectedStyle.Ink,
                itemTag = { "touch_side_${it.name}" },
                modifier = Modifier
                    .width(240.dp)
                    .align(Alignment.CenterHorizontally),
            )
            TouchGesture.entries.forEach { gesture ->
                val current = values["$side:$gesture"]
                Spacer(Modifier.height(14.dp))
                SectionHeader(title = gesture.label) {
                    CurrentValueHint(prefix = "当前", value = current?.label, unknownLabel = "未设置")
                }
                ConsoleCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("touch_group_${gesture.name}"),
                ) {
                    TouchAction.entries.forEachIndexed { index, action ->
                        if (index > 0) {
                            ConsoleHairline(Modifier.padding(horizontal = 16.dp))
                        }
                        ChoiceRow(
                            label = action.label,
                            selected = current == action,
                            enabled = enabled,
                            onClick = { onPick(side, gesture, action) },
                            modifier = Modifier.testTag("touch_option_${side.name}_${gesture.name}_${action.name}"),
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            ConsoleCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
            ) {
                Text("说明", style = ConsoleTextStyles.Label)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "降噪模式 / 场景模式仅切换顶层动作，子项设置首版不提供。",
                    style = ConsoleTextStyles.BodyMuted.copy(lineHeight = 18.sp),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
