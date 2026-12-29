package com.kewen.pureheadphone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewen.pureheadphone.protocol.AncTouchOption
import com.kewen.pureheadphone.protocol.EarSide
import com.kewen.pureheadphone.protocol.TouchAction
import com.kewen.pureheadphone.protocol.TouchGesture
import com.kewen.pureheadphone.protocol.TouchMap
import com.kewen.pureheadphone.protocol.TouchSetting
import com.kewen.pureheadphone.ui.components.ConsoleTopBar
import com.kewen.pureheadphone.ui.components.SyncFooter
import com.kewen.pureheadphone.ui.icons.ConsoleIcons
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/**
 * C2「触控」Tab（方案 A）：左右耳双栏当前配置 +「降噪循环」上下文卡 + 触控小贴士。
 * 动作选择由同一壳层中的 [TouchActionSheetOverlay] 负责；本页无状态，只上抛回调。
 *
 * [contextKey] 是用户最近点开 / 选择的手势 key（可为 null）；本组件内部会结合当前
 * [TouchSettingsUiState.values] 派生有效上下文——无降噪手势时为 null。
 */
@Composable
fun TouchSettingsScreen(
    state: TouchSettingsUiState,
    contextKey: String?,
    onSelectContext: (String) -> Unit,
    onOpenSheet: (EarSide, TouchGesture) -> Unit,
    onToggleAncSub: (EarSide, TouchGesture, AncTouchOption) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = state.ready && !state.busy
    val ancKeys = ancGestureKeys(state.values)
    val effectiveKey = effectiveAncContextKey(state.values, contextKey)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleTokens.Bg)
            .testTag("touch_root"),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ConsoleDimens.ScreenPadding),
        ) {
            ConsoleTopBar(title = "触控设置", onOpenSettings = onOpenSettings)
            Text(
                text = "左右耳独立设置 · 点按动作即可更换",
                style = ConsoleTextStyles.BodyMuted.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                modifier = Modifier.padding(bottom = 2.dp),
                maxLines = 1,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EarConfigCard(
                    side = EarSide.LEFT,
                    values = state.values,
                    enabled = enabled,
                    onOpenSheet = onOpenSheet,
                    modifier = Modifier.weight(1f),
                )
                EarConfigCard(
                    side = EarSide.RIGHT,
                    values = state.values,
                    enabled = enabled,
                    onOpenSheet = onOpenSheet,
                    modifier = Modifier.weight(1f),
                )
            }

            if (effectiveKey != null && ancKeys.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                AncLoopContextCard(
                    values = state.values,
                    ancKeys = ancKeys,
                    contextKey = effectiveKey,
                    enabled = enabled,
                    onSelectContext = onSelectContext,
                    onToggleAncSub = onToggleAncSub,
                )
            }

            Spacer(Modifier.height(16.dp))
            TouchTipsCard()
            Spacer(Modifier.height(16.dp))
        }
        Box(modifier = Modifier.padding(horizontal = ConsoleDimens.ScreenPadding)) {
            SyncFooter(syncedAtLabel = state.syncedAtLabel)
        }
    }
}

@Composable
private fun EarConfigCard(
    side: EarSide,
    values: Map<String, TouchSetting>,
    enabled: Boolean,
    onOpenSheet: (EarSide, TouchGesture) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(ConsoleTokens.Surface, shape)
            .border(1.dp, ConsoleTokens.Outline, shape)
            .padding(start = 13.dp, end = 13.dp, top = 14.dp, bottom = 15.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ConsoleTokens.FieldBg)
                    .border(1.dp, ConsoleTokens.Divider, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ConsoleIcons.Earbud,
                    contentDescription = null,
                    tint = ConsoleTokens.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer(
                            scaleX = if (side == EarSide.RIGHT) -1f else 1f,
                            scaleY = 1f,
                        ),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column {
                Text(
                    text = side.label,
                    style = ConsoleTextStyles.SectionTitle.copy(fontSize = 14.sp),
                    maxLines = 1,
                )
                Text(
                    text = if (side == EarSide.LEFT) "LEFT" else "RIGHT",
                    style = ConsoleTextStyles.Kicker.copy(
                        fontSize = 8.sp,
                        letterSpacing = 0.12.sp,
                        color = ConsoleTokens.Offline,
                    ),
                    modifier = Modifier.padding(top = 3.dp),
                    maxLines = 1,
                )
            }
        }
        TouchGesture.entries.forEach { gesture ->
            val key = touchFieldKey(side, gesture)
            GestureActionField(
                label = gestureDisplayLabel(gesture),
                current = values[key],
                enabled = enabled,
                onClick = { onOpenSheet(side, gesture) },
                modifier = Modifier.testTag("touch_field_${side.name}_${gesture.name}"),
            )
        }
    }
}

@Composable
private fun GestureActionField(
    label: String,
    current: TouchSetting?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEmpty = current == null
    val isAnc = current?.action == TouchAction.ANC_MODE
    val ancBadge = if (isAnc && current?.subMask != null) {
        "${TouchMap.ancSelectedCount(current.subMask)}/5"
    } else {
        null
    }
    val shape = RoundedCornerShape(14.dp)

    Column {
        Text(
            text = label,
            style = ConsoleTextStyles.SmallLabel.copy(fontSize = 11.sp),
            maxLines = 1,
            modifier = Modifier.padding(start = 1.dp, bottom = 6.dp),
        )
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(ConsoleDimens.TouchFieldHeight)
                .clip(shape)
                .background(if (isAnc) ConsoleTokens.AncFieldBg else ConsoleTokens.FieldBg, shape)
                .then(
                    if (isEmpty) {
                        Modifier.dashedBorder(
                            color = ConsoleTokens.DashedOutline,
                            radius = 14.dp,
                            width = 1.dp,
                        )
                    } else {
                        Modifier.border(
                            width = 1.dp,
                            color = if (isAnc) ConsoleTokens.AccentBorderSoft else ConsoleTokens.Outline,
                            shape = shape,
                        )
                    },
                )
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .alpha(if (enabled) 1f else 0.45f)
                .semantics(mergeDescendants = true) {}
                .padding(start = 12.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = current?.action?.label ?: "未设置",
                style = ConsoleTextStyles.OptionLabel.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (isEmpty) FontWeight.Medium else FontWeight.Bold,
                    color = if (isEmpty) ConsoleTokens.Offline else ConsoleTokens.Text,
                ),
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (ancBadge != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .height(20.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ConsoleTokens.AccentSoft)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ancBadge,
                        style = ConsoleTextStyles.Pill.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ConsoleTokens.AccentText,
                        ),
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = ConsoleIcons.ChevronDown,
                contentDescription = null,
                tint = if (isAnc) ConsoleTokens.AccentText else ConsoleTokens.Offline,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun AncLoopContextCard(
    values: Map<String, TouchSetting>,
    ancKeys: List<String>,
    contextKey: String,
    enabled: Boolean,
    onSelectContext: (String) -> Unit,
    onToggleAncSub: (EarSide, TouchGesture, AncTouchOption) -> Unit,
) {
    val target = sheetTargetOf(contextKey) ?: return
    val mask = values[contextKey]?.subMask
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ConsoleTokens.Surface, shape)
            .border(1.dp, ConsoleTokens.Outline, shape)
            .testTag("touch_anc_context")
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 15.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(ConsoleTokens.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ConsoleIcons.Loop,
                    contentDescription = null,
                    tint = ConsoleTokens.AccentText,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "降噪循环",
                    style = ConsoleTextStyles.SectionTitle.copy(fontSize = 12.5.sp),
                    maxLines = 1,
                )
                Text(
                    text = "${target.side.label} · ${gestureDisplayLabel(target.gesture)} · 长按时循环",
                    style = ConsoleTextStyles.Hint.copy(fontSize = 10.5.sp),
                    modifier = Modifier.padding(top = 3.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            AncCountPill(
                text = ancCountLabel(mask),
                background = ConsoleTokens.AccentSoft,
                modifier = Modifier.testTag("touch_anc_context_count"),
            )
        }
        if (ancKeys.size > 1) {
            Spacer(Modifier.height(10.dp))
            AncContextSwitcher(
                ancKeys = ancKeys,
                selectedKey = contextKey,
                enabled = enabled,
                onSelectContext = onSelectContext,
            )
        }
        Spacer(Modifier.height(11.dp))
        AncSubChipRow(
            mask = mask,
            enabled = enabled,
            onToggle = { option -> onToggleAncSub(target.side, target.gesture, option) },
            tagPrefix = "touch_anc_context",
        )
    }
}

@Composable
private fun AncContextSwitcher(
    ancKeys: List<String>,
    selectedKey: String,
    enabled: Boolean,
    onSelectContext: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ancKeys.forEach { key ->
            val target = sheetTargetOf(key) ?: return@forEach
            val selected = key == selectedKey
            val shape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .height(ConsoleDimens.AncChipTouchTarget)
                    .alpha(if (enabled) 1f else 0.45f)
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = { onSelectContext(key) },
                    )
                    .testTag("touch_anc_context_switch_$key"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(shape)
                        .background(if (selected) ConsoleTokens.Text else ConsoleTokens.FieldBg, shape)
                        .border(
                            width = 1.dp,
                            color = if (selected) ConsoleTokens.Text else ConsoleTokens.Outline,
                            shape = shape,
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(ConsoleTokens.AccentIndicator),
                        )
                    }
                    Text(
                        text = "${target.side.label} · ${gestureDisplayLabel(target.gesture)}",
                        style = ConsoleTextStyles.Pill.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) ConsoleTokens.OnInk else ConsoleTokens.TextSecondary,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 降噪循环 5 个档位的 chips；上下文卡与抽屉共用。
 * 默认一行 5 列等宽；大字体（fontScale > 1.15）或极窄宽度（< 300dp）时改为 3+2 两行，
 * 避免「深度降噪 / 舒适降噪」等 4 字标签被截断，页面由纵向滚动兜底。
 */
@Composable
internal fun AncSubChipRow(
    mask: Int?,
    enabled: Boolean,
    onToggle: (AncTouchOption) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val wrapChips = fontScale > 1.15f || maxWidth < 300.dp
        if (!wrapChips) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AncTouchOption.entries.forEach { option ->
                    AncSubChip(
                        option = option,
                        selected = TouchMap.ancSelected(mask, option),
                        enabled = enabled,
                        onClick = { onToggle(option) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${tagPrefix}_${option.name}"),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AncTouchOption.entries.chunked(3).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        rowOptions.forEach { option ->
                            AncSubChip(
                                option = option,
                                selected = TouchMap.ancSelected(mask, option),
                                enabled = enabled,
                                onClick = { onToggle(option) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("${tagPrefix}_${option.name}"),
                            )
                        }
                        repeat(3 - rowOptions.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** 降噪子项 chip：外层 48dp 触控热区、内层 38dp 视觉，选中橙底橙描边 + 小橙点。 */
@Composable
internal fun AncSubChip(
    option: AncTouchOption,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualShape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .height(ConsoleDimens.AncChipTouchTarget)
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ConsoleDimens.AncChipHeight)
                .alpha(if (enabled) 1f else 0.45f)
                .clip(visualShape)
                .background(if (selected) ConsoleTokens.AccentSoft else ConsoleTokens.FieldBg, visualShape)
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) ConsoleTokens.Accent else ConsoleTokens.Outline,
                    shape = visualShape,
                )
                .padding(horizontal = 3.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(ConsoleTokens.Accent),
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = option.label,
                style = ConsoleTextStyles.OptionLabel.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    letterSpacing = (-0.01).sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) ConsoleTokens.AccentText else ConsoleTokens.TextSecondary,
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun AncCountPill(
    text: String,
    background: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(24.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ConsoleTextStyles.Pill.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = ConsoleTokens.AccentText,
            ),
            maxLines = 1,
        )
    }
}

internal fun ancCountLabel(mask: Int?): String =
    if (mask == null) "未读取" else "已选 ${TouchMap.ancSelectedCount(mask)}/5"

@Composable
private fun TouchTipsCard(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ConsoleTokens.FieldBg, shape)
            .border(1.dp, ConsoleTokens.CardBorderSoft, shape)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(ConsoleTokens.Surface)
                .border(1.dp, ConsoleTokens.Outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ConsoleIcons.Info,
                contentDescription = null,
                tint = ConsoleTokens.TextMuted,
                modifier = Modifier.size(13.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "触控小贴士",
                style = ConsoleTextStyles.Label.copy(color = ConsoleTokens.Text, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(Modifier.height(5.dp))
            TipLine("点按任一动作字段即可更换，选中后立即写入耳机。")
            TipLine("降噪循环可自由勾选 1~5 项，取消最后一项会被拦截。")
            TipLine("修改以耳机回读为准，失败或超时保留原值。")
        }
    }
}

@Composable
private fun TipLine(text: String) {
    Row(
        modifier = Modifier.padding(top = 1.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.5.dp)
                .size(3.5.dp)
                .clip(CircleShape)
                .background(ConsoleTokens.InkSubtle),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = ConsoleTextStyles.Hint.copy(fontSize = 10.6.sp, lineHeight = 17.sp),
            modifier = Modifier.weight(1f),
        )
    }
}

/** 未设置字段用的圆角虚线描边（1dp，4dp dash / 4dp gap）。 */
private fun Modifier.dashedBorder(
    color: Color,
    radius: Dp,
    width: Dp,
): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
        style = Stroke(
            width = width.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f),
        ),
    )
}
