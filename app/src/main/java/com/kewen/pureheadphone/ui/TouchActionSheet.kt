package com.kewen.pureheadphone.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewen.pureheadphone.protocol.AncTouchOption
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchSetting
import com.kewen.pureheadphone.ui.icons.ConsoleIcons
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/**
 * 方案 A 的底部抽屉覆盖层：遮罩 + 底部面板滑入/淡入，绘制在 [ConsoleHome] 的页面与 TabBar 之上。
 * 退场时保留最后一次的 target / current，避免关闭动画期间内容闪空。
 */
@Composable
fun TouchActionSheetOverlay(
    target: TouchActionSheetTarget?,
    current: TouchSetting?,
    enabled: Boolean,
    onPick: (TouchAction) -> Unit,
    onToggleAncSub: (AncTouchOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastTarget by remember { mutableStateOf<TouchActionSheetTarget?>(null) }
    var lastCurrent by remember { mutableStateOf<TouchSetting?>(null) }
    var lastEnabled by remember { mutableStateOf(enabled) }
    SideEffect {
        if (target != null) {
            lastTarget = target
            lastCurrent = current
            lastEnabled = enabled
        }
    }
    val visible = target != null
    val shownTarget = if (visible) target else lastTarget
    val shownCurrent = if (visible) current else lastCurrent
    val shownEnabled = if (visible) enabled else lastEnabled

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(160)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ConsoleTokens.SheetDim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .testTag("touch_sheet_scrim"),
            )
        }
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    animationSpec = tween(240),
                    initialOffsetY = { it },
                ) + fadeIn(animationSpec = tween(200)),
                exit = slideOutVertically(
                    animationSpec = tween(200),
                    targetOffsetY = { it },
                ) + fadeOut(animationSpec = tween(160)),
            ) {
                if (shownTarget != null) {
                    TouchActionSheet(
                        target = shownTarget,
                        current = shownCurrent,
                        enabled = shownEnabled,
                        onPick = onPick,
                        onToggleAncSub = onToggleAncSub,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }
}

/**
 * 3×3 底部动作抽屉面板（无状态）：顶部标明所属耳侧与手势，九宫格一次展示 9 个动作；
 * 当前动作为「降噪模式」时在下方展示可勾选的 5 个降噪循环档位。
 * 所有关闭方式（完成 / 关闭 / 空白处）都只收起抽屉，不发送任何命令。
 */
@Composable
fun TouchActionSheet(
    target: TouchActionSheetTarget,
    current: TouchSetting?,
    enabled: Boolean,
    onPick: (TouchAction) -> Unit,
    onToggleAncSub: (AncTouchOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(topStart = ConsoleDimens.SheetRadius, topEnd = ConsoleDimens.SheetRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 24.dp, shape = shape, clip = false)
            .clip(shape)
            .background(ConsoleTokens.Surface, shape)
            .navigationBarsPadding()
            .pointerInput(Unit) { detectTapGestures(onTap = { }) }
            .semantics { paneTitle = "选择动作" }
            .testTag("touch_sheet")
            .padding(start = 20.dp, end = 20.dp, top = 9.dp, bottom = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(38.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ConsoleTokens.SheetHandle),
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(ConsoleTokens.AccentIndicator),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${target.side.label} · ${gestureDisplayLabel(target.gesture)}",
                        style = ConsoleTextStyles.Pill.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.08.sp,
                            color = ConsoleTokens.AccentText,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "选择动作",
                    style = ConsoleTextStyles.DeviceTitle.copy(fontSize = 20.sp, lineHeight = 24.sp),
                    modifier = Modifier.testTag("touch_sheet_title"),
                    maxLines = 1,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "选中后立即下发，等待耳机回读确认",
                    style = ConsoleTextStyles.Hint.copy(fontSize = 11.sp),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(ConsoleTokens.FieldBg)
                    .border(1.dp, ConsoleTokens.Divider, CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .testTag("touch_sheet_close"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ConsoleIcons.Close,
                    contentDescription = "关闭",
                    tint = ConsoleTokens.TextSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Spacer(Modifier.height(15.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TouchAction.entries.chunked(3).forEach { rowActions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowActions.forEach { action ->
                        val selected = current?.action == action
                        SheetActionTile(
                            label = action.label,
                            selected = selected,
                            enabled = enabled,
                            onClick = { if (!selected) onPick(action) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("touch_sheet_action_${action.name}"),
                        )
                    }
                }
            }
        }

        if (current?.action == TouchAction.ANC_MODE) {
            Spacer(Modifier.height(15.dp))
            SheetAncPanel(
                mask = current.subMask,
                enabled = enabled,
                onToggleAncSub = onToggleAncSub,
                modifier = Modifier.testTag("touch_sheet_anc_panel"),
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ConsoleTokens.Text)
                .clickable(role = Role.Button, onClick = onDismiss)
                .testTag("touch_sheet_done"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = ConsoleIcons.Check,
                contentDescription = null,
                tint = Color(0xFFFF8A61),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "完成",
                style = ConsoleTextStyles.Button,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SheetActionTile(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ConsoleDimens.SheetTileRadius)
    Box(
        modifier = modifier
            .height(ConsoleDimens.SheetTileHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(if (selected) ConsoleTokens.Text else ConsoleTokens.FieldBg, shape)
            .border(
                width = 1.dp,
                color = if (selected) ConsoleTokens.Text else ConsoleTokens.Outline,
                shape = shape,
            )
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = ConsoleTextStyles.OptionLabel.copy(
                fontSize = 11.8.sp,
                lineHeight = 15.sp,
                letterSpacing = (-0.01).sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) ConsoleTokens.OnInk else ConsoleTokens.TextSecondary,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(ConsoleTokens.AccentIndicator),
            )
        }
    }
}

@Composable
private fun SheetAncPanel(
    mask: Int?,
    enabled: Boolean,
    onToggleAncSub: (AncTouchOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ConsoleTokens.FieldBg, shape)
            .border(1.dp, ConsoleTokens.Divider, shape)
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleTokens.AccentIconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ConsoleIcons.Loop,
                    contentDescription = null,
                    tint = ConsoleTokens.AccentText,
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "降噪循环",
                    style = ConsoleTextStyles.SectionTitle.copy(fontSize = 12.5.sp),
                    maxLines = 1,
                )
                Text(
                    text = "长按耳机时，在所选档位间循环",
                    style = ConsoleTextStyles.Hint.copy(fontSize = 10.sp),
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            AncCountPill(
                text = ancCountLabel(mask),
                background = ConsoleTokens.Surface,
                modifier = Modifier.testTag("touch_sheet_anc_count"),
            )
        }
        Spacer(Modifier.height(10.dp))
        AncSubChipRow(
            mask = mask,
            enabled = enabled,
            onToggle = onToggleAncSub,
            tagPrefix = "touch_sheet_anc",
        )
    }
}
