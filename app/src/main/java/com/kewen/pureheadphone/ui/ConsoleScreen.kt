package com.kewen.pureheadphone.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewen.pureheadphone.protocol.AncMode
import com.kewen.pureheadphone.protocol.DeviceState
import com.kewen.pureheadphone.protocol.EqPreset
import com.kewen.pureheadphone.protocol.LdacOption
import com.kewen.pureheadphone.protocol.SceneMode
import com.kewen.pureheadphone.ui.components.ConsoleCard
import com.kewen.pureheadphone.ui.components.ConsoleTopBar
import com.kewen.pureheadphone.ui.components.CurrentValueHint
import com.kewen.pureheadphone.ui.components.PillOption
import com.kewen.pureheadphone.ui.components.SectionHeader
import com.kewen.pureheadphone.ui.components.SegmentedControl
import com.kewen.pureheadphone.ui.components.SelectTile
import com.kewen.pureheadphone.ui.components.SyncFooter
import com.kewen.pureheadphone.ui.icons.ConsoleIcons
import com.kewen.pureheadphone.ui.theme.ConsoleDimens
import com.kewen.pureheadphone.ui.theme.ConsoleTextStyles
import com.kewen.pureheadphone.ui.theme.ConsoleTokens

private val LdacDisplayOrder = listOf(LdacOption.OFF, LdacOption.KHZ_44_48, LdacOption.KHZ_96)

private fun ancIcon(mode: AncMode): ImageVector = when (mode) {
    AncMode.DEEP -> ConsoleIcons.AncDeep
    AncMode.COMFORT -> ConsoleIcons.AncComfort
    AncMode.WIND -> ConsoleIcons.AncWind
    AncMode.AMBIENT -> ConsoleIcons.AncAmbient
    AncMode.OFF -> ConsoleIcons.AncOff
}

private fun ldacSegmentLabel(option: LdacOption): String = when (option) {
    LdacOption.OFF -> "关闭"
    LdacOption.KHZ_44_48 -> "44.1/48kHz"
    LdacOption.KHZ_96 -> "96kHz"
}

/**
 * C2「控制」Tab：顶栏 + 电量卡 + 降噪 + 场景模式 + 音效 + LDAC + 底部同步时间。
 * 不再包含触控摘要；5 个控制区在 412×915 内完整可见，更小屏幕 / 大字体可纵向滚动。
 * 无状态，所有交互通过回调上抛。
 */
@Composable
fun ConsoleScreen(
    state: ConsoleUiState,
    onAnc: (AncMode) -> Unit,
    onEq: (EqPreset) -> Unit,
    onScene: (SceneMode) -> Unit,
    onLdac: (LdacOption) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !state.busy
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleTokens.Bg),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ConsoleDimens.ScreenPadding)
                .testTag("console_root"),
        ) {
            ConsoleTopBar(title = "Lolli Pro 3i", onOpenSettings = onOpenSettings)
            Spacer(Modifier.height(4.dp))
            BatteryCard(battery = state.battery)
            Spacer(Modifier.height(ConsoleDimens.SectionGap))
            AncSection(anc = state.anc, enabled = enabled, onAnc = onAnc)
            Spacer(Modifier.height(ConsoleDimens.SectionGap))
            SceneSection(scene = state.scene, enabled = enabled, onScene = onScene)
            Spacer(Modifier.height(ConsoleDimens.SectionGap))
            EqSection(eq = state.eq, scene = state.scene, enabled = enabled, onEq = onEq)
            Spacer(Modifier.height(ConsoleDimens.SectionGap))
            LdacSection(ldac = state.ldac, enabled = enabled, onLdac = onLdac)
            Spacer(Modifier.height(16.dp))
        }
        Box(modifier = Modifier.padding(horizontal = ConsoleDimens.ScreenPadding)) {
            SyncFooter(syncedAtLabel = state.syncedAtLabel)
        }
    }
}

@Composable
private fun BatteryCard(battery: DeviceState?) {
    ConsoleCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_card")
            .semantics(mergeDescendants = true) {},
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 19.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BatteryColumn(
                modifier = Modifier.weight(1f),
                label = "左耳",
                value = battery?.let { "${it.leftPercent}%" } ?: "—",
                offlineStyle = battery == null,
                fraction = battery?.let { it.leftPercent / 100f },
                dashed = false,
            )
            BatteryDivider()
            BatteryColumn(
                modifier = Modifier.weight(1f),
                label = "右耳",
                value = battery?.let { "${it.rightPercent}%" } ?: "—",
                offlineStyle = battery == null,
                fraction = battery?.let { it.rightPercent / 100f },
                dashed = false,
            )
            BatteryDivider()
            val caseValue: String
            val caseOffline: Boolean
            val caseFraction: Float?
            val caseDashed: Boolean
            when {
                battery == null -> {
                    caseValue = "—"; caseOffline = true; caseFraction = null; caseDashed = false
                }
                battery.casePercent == null -> {
                    caseValue = "离线"; caseOffline = true; caseFraction = null; caseDashed = true
                }
                else -> {
                    caseValue = "${battery.casePercent}%"; caseOffline = false
                    caseFraction = battery.casePercent / 100f; caseDashed = false
                }
            }
            BatteryColumn(
                modifier = Modifier.weight(1f),
                label = "充电盒",
                value = caseValue,
                offlineStyle = caseOffline,
                fraction = caseFraction,
                dashed = caseDashed,
            )
        }
    }
}

@Composable
private fun RowScope.BatteryColumn(
    label: String,
    value: String,
    offlineStyle: Boolean,
    fraction: Float?,
    dashed: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(horizontal = 17.dp)) {
        Text(label, style = ConsoleTextStyles.Hint, maxLines = 1)
        Text(
            text = value,
            style = if (offlineStyle) {
                ConsoleTextStyles.BatteryValueOffline.copy(fontSize = 21.sp)
            } else {
                ConsoleTextStyles.BatteryValue.copy(fontSize = 29.sp, lineHeight = 33.sp)
            },
            modifier = Modifier.padding(top = 5.dp),
            maxLines = 1,
        )
        Spacer(Modifier.height(10.dp))
        BatteryTrack(fraction = fraction, dashed = dashed)
    }
}

@Composable
private fun BatteryDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(62.dp)
            .background(ConsoleTokens.Divider),
    )
}

@Composable
private fun BatteryTrack(fraction: Float?, dashed: Boolean) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        if (dashed) {
            val dash = 4.dp.toPx()
            val gap = 4.dp.toPx()
            val dashColor = Color(0xFFC9CBCF)
            var x = 0f
            while (x < size.width) {
                val w = minOf(dash, size.width - x)
                drawRoundRect(
                    color = dashColor,
                    topLeft = Offset(x, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                )
                x += dash + gap
            }
        } else {
            drawRoundRect(color = ConsoleTokens.Divider, size = size, cornerRadius = radius)
            if (fraction != null) {
                drawRoundRect(
                    color = ConsoleTokens.Text,
                    size = Size(size.width * fraction.coerceIn(0f, 1f), size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

@Composable
private fun AncSection(anc: AncMode?, enabled: Boolean, onAnc: (AncMode) -> Unit) {
    Column {
        SectionHeader(title = "降噪") {
            CurrentValueHint(prefix = "当前", value = anc?.label)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AncMode.entries.forEach { mode ->
                SelectTile(
                    icon = ancIcon(mode),
                    label = mode.label,
                    selected = anc == mode,
                    enabled = enabled,
                    onClick = { onAnc(mode) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anc_${mode.name}"),
                )
            }
        }
    }
}

@Composable
private fun SceneSection(scene: SceneMode?, enabled: Boolean, onScene: (SceneMode) -> Unit) {
    Column {
        SectionHeader(title = "场景模式") {
            CurrentValueHint(prefix = "当前", value = scene?.label)
        }
        SegmentedControl(
            options = SceneMode.entries,
            selected = scene,
            label = { it.label },
            enabled = enabled,
            onSelect = onScene,
            modifier = Modifier.fillMaxWidth(),
            itemTag = { "scene_${it.name}" },
        )
    }
}

@Composable
private fun EqSection(eq: EqPreset?, scene: SceneMode?, enabled: Boolean, onEq: (EqPreset) -> Unit) {
    // 场景模式联动：仅「音乐」场景可调整音效；游戏/空间音效置灰、不显示选中项并给出官方说明；场景未读取时保持可点由设备兜底。
    val eqLocked = scene != null && scene != SceneMode.MUSIC
    val eqEnabled = enabled && !eqLocked
    Column {
        SectionHeader(title = "音效") {
            CurrentValueHint(
                prefix = "当前",
                value = if (eqLocked) null else eq?.label,
                unknownLabel = if (eqLocked) "不可用" else "未读取",
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EqPreset.entries.forEach { preset ->
                PillOption(
                    label = preset.label,
                    selected = !eqLocked && eq == preset,
                    enabled = eqEnabled,
                    onClick = { onEq(preset) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("eq_${preset.name}"),
                )
            }
        }
        if (eqLocked) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "当前场景模式已是最佳EQ设置，不建议再自行调整。",
                style = ConsoleTextStyles.BodyMuted.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                modifier = Modifier.testTag("eq_lock_notice"),
            )
        }
    }
}

@Composable
private fun LdacSection(ldac: LdacOption?, enabled: Boolean, onLdac: (LdacOption) -> Unit) {
    Column {
        SectionHeader(title = "LDAC 高清解码") {
            CurrentValueHint(prefix = "当前", value = ldac?.label)
        }
        SegmentedControl(
            options = LdacDisplayOrder,
            selected = ldac,
            label = ::ldacSegmentLabel,
            enabled = enabled,
            onSelect = onLdac,
            modifier = Modifier.fillMaxWidth(),
            itemTag = { "ldac_${it.name}" },
        )
    }
}
