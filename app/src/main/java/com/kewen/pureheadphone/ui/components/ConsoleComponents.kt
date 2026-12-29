package com.kewen.pureheadphone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewen.pureheadphone.ui.ConsoleTab
import com.kewen.pureheadphone.ui.icons.ConsoleIcons
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

/** C1 白色细边框卡片。 */
@Composable
fun ConsoleCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(ConsoleDimens.CardRadius),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(ConsoleTokens.Surface, shape)
            .border(1.dp, ConsoleTokens.Outline, shape)
            .padding(contentPadding),
        content = content,
    )
}

/** 就绪态顶栏：kicker + 页面标题 + 已连接胶囊 + 设置齿轮。两个 Tab 共用。 */
@Composable
fun ConsoleTopBar(
    title: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    kicker: String = "EDIFIER LITE",
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(kicker, style = ConsoleTextStyles.Kicker)
            Text(
                text = title,
                style = ConsoleTextStyles.DeviceTitle,
                modifier = Modifier.padding(top = 5.dp),
                maxLines = 1,
            )
        }
        StatusPill(text = "已连接", modifier = Modifier.testTag("console_status_pill"))
        Spacer(Modifier.width(2.dp))
        ConsoleIconButton(
            icon = ConsoleIcons.Gear,
            contentDescription = "设置",
            onClick = onOpenSettings,
            modifier = Modifier.testTag("settings_entry"),
        )
    }
}

/** 「已同步 HH:mm」/「尚未同步」：固定高 24dp、仅信息展示、无点击行为。 */
@Composable
fun SyncFooter(
    syncedAtLabel: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = if (syncedAtLabel != null) "已同步 $syncedAtLabel" else "尚未同步",
            style = ConsoleTextStyles.Footer,
            modifier = Modifier.testTag("sync_label"),
            maxLines = 1,
        )
    }
}

/**
 * 就绪态底部双 Tab 栏（「控制 / 触控」），固定不随页面滚动。
 * 白底延伸到系统导航栏区域；选中 Tab 为覆盖整个 Tab 单元的墨黑全圆角胶囊（图标在上、文字在下）。
 */
@Composable
fun ConsoleTabBar(
    selectedTab: ConsoleTab,
    onSelect: (ConsoleTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ConsoleTokens.Surface)
            .testTag("console_tabbar"),
    ) {
        ConsoleHairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ConsoleDimens.TabBarHeight - 1.dp)
                .padding(
                    start = ConsoleDimens.TabBarHorizontalPadding,
                    end = ConsoleDimens.TabBarHorizontalPadding,
                    top = ConsoleDimens.TabBarTopPadding,
                )
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(ConsoleDimens.TabItemSpacing),
            verticalAlignment = Alignment.Top,
        ) {
            ConsoleTabItem(
                label = "控制",
                icon = ConsoleIcons.Sliders,
                selected = selectedTab == ConsoleTab.Control,
                onClick = { onSelect(ConsoleTab.Control) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("console_tab_control"),
            )
            ConsoleTabItem(
                label = "触控",
                icon = ConsoleIcons.Touch,
                selected = selectedTab == ConsoleTab.Touch,
                onClick = { onSelect(ConsoleTab.Touch) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("console_tab_touch"),
            )
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars),
        )
    }
}

@Composable
private fun ConsoleTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ConsoleDimens.TabItemRadius)
    val contentColor = if (selected) ConsoleTokens.OnInk else ConsoleTokens.TextMuted
    val iconTint = if (selected) ConsoleTokens.AccentIndicator else ConsoleTokens.TextMuted
    Column(
        modifier = modifier
            .height(ConsoleDimens.TabItemHeight)
            .then(
                if (selected) {
                    Modifier.shadow(elevation = ConsoleDimens.TabElevation, shape = shape, clip = false)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(if (selected) ConsoleTokens.Text else Color.Transparent, shape)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(ConsoleDimens.TabIconSize),
        )
        Spacer(Modifier.height(ConsoleDimens.TabIconLabelGap))
        Text(
            text = label,
            style = ConsoleTextStyles.TabLabel.copy(color = contentColor),
            maxLines = 1,
        )
    }
}

/** 区块标题（左）+ 可选右侧说明/操作。 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = ConsoleTextStyles.SectionTitle)
        if (trailing != null) trailing()
    }
}

/** 「当前 深度降噪」/「当前 未读取」样式提示。 */
@Composable
fun CurrentValueHint(prefix: String, value: String?, unknownLabel: String = "未读取") {
    val text = buildAnnotatedString {
        append("$prefix ")
        if (value != null) {
            withStyle(SpanStyle(color = ConsoleTokens.Text, fontWeight = FontWeight.SemiBold)) { append(value) }
        } else {
            append(unknownLabel)
        }
    }
    Text(text = text, style = ConsoleTextStyles.Hint, maxLines = 1)
}

/** 未就绪/未读取等中性提示文案。 */
@Composable
fun HintText(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = ConsoleTextStyles.Hint, modifier = modifier, maxLines = 1)
}

/** 连接状态胶囊（绿点 + 文案）。 */
@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color = ConsoleTokens.Success,
    textColor: Color = ConsoleTokens.ConnectedText,
    showDot: Boolean = true,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(shape)
            .background(ConsoleTokens.Surface, shape)
            .border(1.dp, ConsoleTokens.Outline, shape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(text = text, style = ConsoleTextStyles.Pill.copy(color = textColor), maxLines = 1)
    }
}

/** 圆形描边图标按钮（视觉 38dp，触控热区 48dp）。 */
@Composable
fun ConsoleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(ConsoleDimens.TouchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(ConsoleTokens.Surface)
                .border(1.dp, ConsoleTokens.Outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) ConsoleTokens.TextSecondary else ConsoleTokens.Offline,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/** 墨黑底主按钮（高 52dp，圆角 16dp），可显示进度并阻止重复触发。 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val shape = RoundedCornerShape(ConsoleDimens.PrimaryButtonRadius)
    val bg = if (enabled) ConsoleTokens.Text else ConsoleTokens.DisabledContainer
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ConsoleDimens.PrimaryButtonHeight)
            .clip(shape)
            .background(bg, shape)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = ConsoleTokens.OnInk,
                    strokeWidth = 2.dp,
                )
            }
            Text(text = text, style = ConsoleTextStyles.Button, maxLines = 1)
        }
    }
}

/** 白底描边按钮。 */
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(ConsoleDimens.PrimaryButtonRadius)
    Box(
        modifier = modifier
            .height(ConsoleDimens.PrimaryButtonHeight)
            .clip(shape)
            .background(ConsoleTokens.Surface, shape)
            .border(1.dp, ConsoleTokens.Outline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ConsoleTextStyles.Button.copy(color = if (enabled) ConsoleTokens.Text else ConsoleTokens.Offline),
            maxLines = 1,
        )
    }
}

/** 降噪档位 tile（高 86dp，圆角 15dp；选中=墨黑底 + 橙色指示条）。 */
@Composable
fun SelectTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(ConsoleDimens.TileRadius)
    val f = if (enabled) 1f else 0.45f
    Box(
        modifier = modifier
            .height(ConsoleDimens.TileHeight)
            .clip(shape)
            .background((if (selected) ConsoleTokens.Text else ConsoleTokens.Surface).copy(alpha = f), shape)
            .border(1.dp, (if (selected) ConsoleTokens.Text else ConsoleTokens.Outline).copy(alpha = f), shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = (if (selected) ConsoleTokens.AccentIndicator else ConsoleTokens.TextSecondary).copy(alpha = f),
                modifier = Modifier.size(23.dp),
            )
            Text(
                text = label,
                style = ConsoleTextStyles.TileLabel.copy(
                    color = (if (selected) ConsoleTokens.OnInk else ConsoleTokens.TextSecondary).copy(alpha = f),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .width(14.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(ConsoleTokens.AccentIndicator.copy(alpha = f)),
            )
        }
    }
}

/** 音效预设胶囊（高 48dp；选中=橙描边 + 浅橙底）。 */
@Composable
fun PillOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val f = if (enabled) 1f else 0.45f
    Box(
        modifier = modifier
            .height(ConsoleDimens.PillHeight)
            .clip(shape)
            .background((if (selected) ConsoleTokens.AccentSoft else ConsoleTokens.Surface).copy(alpha = f), shape)
            .border(
                if (selected) 1.5.dp else 1.dp,
                (if (selected) ConsoleTokens.Accent else ConsoleTokens.Outline).copy(alpha = f),
                shape,
            )
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = ConsoleTextStyles.OptionLabel.copy(
                color = (if (selected) ConsoleTokens.AccentText else ConsoleTokens.TextSecondary).copy(alpha = f),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

enum class SegmentSelectedStyle { Surface, Ink }

/** 分段单选控件（高 48dp；LDAC 用 Surface 白色浮起，左右耳用 Ink 墨黑选中）。 */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    enabled: Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    selectedStyle: SegmentSelectedStyle = SegmentSelectedStyle.Surface,
    itemTag: (T) -> String? = { null },
) {
    val trackShape = RoundedCornerShape(ConsoleDimens.SegmentRadius)
    Row(
        modifier = modifier
            .height(ConsoleDimens.SegmentHeight)
            .clip(trackShape)
            .background(ConsoleTokens.SegmentTrack, trackShape)
            .padding(3.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val innerShape = RoundedCornerShape(ConsoleDimens.SegmentInnerRadius)
            val bg = when {
                !isSelected -> Color.Transparent
                selectedStyle == SegmentSelectedStyle.Ink -> ConsoleTokens.Text
                else -> ConsoleTokens.Surface
            }
            val textColor = when {
                !isSelected -> ConsoleTokens.SegmentUnselected
                selectedStyle == SegmentSelectedStyle.Ink -> ConsoleTokens.OnInk
                else -> ConsoleTokens.Text
            }
            val f = if (enabled) 1f else 0.5f
            var itemModifier: Modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(innerShape)
                .background(bg.copy(alpha = bg.alpha * f), innerShape)
            if (isSelected) {
                itemModifier = itemModifier.border(
                    width = 1.dp,
                    color = if (selectedStyle == SegmentSelectedStyle.Ink) ConsoleTokens.Text else ConsoleTokens.Outline,
                    shape = innerShape,
                )
            }
            itemModifier = itemModifier.selectable(
                selected = isSelected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = { onSelect(option) },
            )
            val tag = itemTag(option)
            if (tag != null) itemModifier = itemModifier.testTag(tag)
            Box(modifier = itemModifier, contentAlignment = Alignment.Center) {
                Text(
                    text = label(option),
                    style = ConsoleTextStyles.OptionLabel.copy(color = textColor.copy(alpha = f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 二级页顶栏：返回箭头 + 居中标题 + 可选右侧操作。 */
@Composable
fun SecondaryTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(ConsoleDimens.TouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
                .testTag("back_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ConsoleIcons.ArrowBack,
                contentDescription = "返回",
                tint = ConsoleTokens.Text,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = title,
            style = ConsoleTextStyles.ScreenTitle,
            modifier = Modifier.align(Alignment.Center),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) { trailing() }
        }
    }
}

/** 细横线分隔。 */
@Composable
fun ConsoleHairline(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ConsoleTokens.Divider),
    )
}

/** 虚线分隔（触控摘要行之间）。 */
@Composable
fun DashedHairline(modifier: Modifier = Modifier) {
    val color = ConsoleTokens.Divider
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()), 0f),
        )
    }
}
