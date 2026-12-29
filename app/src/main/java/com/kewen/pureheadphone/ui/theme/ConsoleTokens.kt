package com.kewen.pureheadphone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** C1 一屏控制台设计 token（见 openspec/changes/c1-console-ui/design.md §4）。固定浅色主题。 */
object ConsoleTokens {
    // 颜色
    val Bg = Color(0xFFF2F2EE)
    val Surface = Color(0xFFFFFFFF)
    val Outline = Color(0xFFE3E4DE)
    val Divider = Color(0xFFECEDE7)
    val Text = Color(0xFF17191C)
    val TextSecondary = Color(0xFF4B4F56)
    val TextMuted = Color(0xFF6B7078)
    val Offline = Color(0xFF9A9EA6)
    val Accent = Color(0xFFE8552B)
    val AccentSoft = Color(0xFFFFF1EA)
    val AccentText = Color(0xFFC33E17)
    val AccentIndicator = Color(0xFFFF6B3D)
    val Success = Color(0xFF2FAE5B)
    val SegmentTrack = Color(0xFFE7E8E2)
    val SegmentUnselected = Color(0xFF6C7078)
    val Snackbar = Color(0xFF17191C)
    val OnInk = Color(0xFFFFFFFF)
    val ConnectedText = Color(0xFF22643A)
    val DisabledContainer = Color(0xFFB9BDC4)
    val OnSurface = Color(0xFFFFFFFF)
    val FieldBg = Color(0xFFFAFAF7)
    val AccentIconBg = Color(0xFFFFE9DD)
    val AncFieldBg = Color(0xFFFFFBF8)
    val AccentBorderSoft = Color(0xFFF0D3C5)
    val SheetDim = Color(0x7817191C)
    val SheetHandle = Color(0xFFD7D8D2)
    val CardBorderSoft = Color(0xFFE6E7E0)
    val DashedOutline = Color(0xFFC9CBCF)
    val InkSubtle = Color(0xFFB9BDC4)
}

/** 尺寸（dp）。 */
object ConsoleDimens {
    val ScreenPadding = 20.dp
    val SectionGap = 26.dp
    val CardRadius = 18.dp
    val CardPaddingH = 16.dp
    val TileRadius = 16.dp
    val TileHeight = 94.dp
    val SegmentRadius = 15.dp
    val SegmentHeight = 50.dp
    val SegmentInnerRadius = 12.dp
    val PillHeight = 48.dp
    val PrimaryButtonHeight = 52.dp
    val PrimaryButtonRadius = 16.dp
    val TouchTarget = 48.dp
    /** 底栏在系统导航区之上的总高（1dp 分隔线 + 66dp 行）。 */
    val TabBarHeight = 67.dp
    val TabBarTopPadding = 6.dp
    val TabBarHorizontalPadding = 16.dp
    val TabItemHeight = 60.dp
    val TabItemSpacing = 8.dp
    val TabItemRadius = 30.dp
    val TabIconSize = 22.dp
    val TabIconLabelGap = 2.dp
    val TabElevation = 6.dp
    val TouchFieldHeight = 56.dp
    val SheetRadius = 28.dp
    val SheetTileHeight = 52.dp
    val SheetTileRadius = 14.dp
    val AncChipHeight = 38.dp
    val AncChipTouchTarget = 48.dp
}

/** 文本样式（字号/字重/颜色）。 */
object ConsoleTextStyles {
    val Kicker = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, color = ConsoleTokens.TextMuted)
    val DeviceTitle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp, color = ConsoleTokens.Text)
    val SectionTitle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ConsoleTokens.Text)
    val BatteryValue = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = ConsoleTokens.Text)
    val BatteryValueOffline = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ConsoleTokens.Offline)
    val Hint = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Normal, color = ConsoleTokens.TextMuted)
    val HintStrong = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = ConsoleTokens.Text)
    val Body = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = ConsoleTokens.Text)
    val BodyMuted = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Normal, color = ConsoleTokens.TextMuted)
    val Label = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ConsoleTokens.TextSecondary)
    val SmallLabel = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ConsoleTokens.TextMuted)
    val Footer = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Normal, color = ConsoleTokens.Offline, letterSpacing = 0.4.sp)
    val Pill = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    val TabLabel = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    val Button = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = ConsoleTokens.OnInk)
    val TileLabel = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    val OptionLabel = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    val TouchAction = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF23262B))
    val TouchGesture = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Normal, color = ConsoleTokens.TextMuted)
    val RadioLabel = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Normal, color = ConsoleTokens.TextSecondary)
    val RadioLabelSelected = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ConsoleTokens.Text)
    val ScreenTitle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ConsoleTokens.Text)
}

private val ConsoleColorScheme = lightColorScheme(
    primary = ConsoleTokens.Text,
    onPrimary = ConsoleTokens.OnInk,
    primaryContainer = ConsoleTokens.Text,
    onPrimaryContainer = ConsoleTokens.OnInk,
    secondary = ConsoleTokens.Accent,
    onSecondary = ConsoleTokens.OnInk,
    background = ConsoleTokens.Bg,
    onBackground = ConsoleTokens.Text,
    surface = ConsoleTokens.Surface,
    onSurface = ConsoleTokens.Text,
    surfaceVariant = ConsoleTokens.SegmentTrack,
    onSurfaceVariant = ConsoleTokens.TextSecondary,
    outline = ConsoleTokens.Outline,
    outlineVariant = ConsoleTokens.Divider,
    error = Color(0xFFB3261E),
    onError = ConsoleTokens.OnInk,
    inverseSurface = ConsoleTokens.Snackbar,
    inverseOnSurface = ConsoleTokens.OnInk,
)

/** 固定浅色主题：不跟随系统深色切换。 */
@Composable
fun ConsoleTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ConsoleColorScheme, content = content)
}
