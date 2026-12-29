package com.kewen.pureheadphone.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * 自绘 C1 矢量图标（24dp viewBox，描边风格，路径对照 docs/mockups/c1-console.html 的 SVG）。
 * 不引用官方 APK 资源，也不依赖 material-icons-extended；颜色由 `Icon(tint = ...)` 着色。
 */
object ConsoleIcons {
    val AncDeep: ImageVector by lazy {
        buildIcon("AncDeep") {
            stroke(1.7f) {
                circle(12f, 12f, 8.4f)
                circle(12f, 12f, 4.2f)
            }
            fill { circle(12f, 12f, 1.2f) }
        }
    }

    val AncComfort: ImageVector by lazy {
        buildIcon("AncComfort") {
            stroke(1.9f) {
                moveTo(4.5f, 10.5f); verticalLineTo(13.5f)
                moveTo(8.2f, 7.5f); verticalLineTo(16.5f)
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(15.8f, 8.2f); verticalLineTo(15.8f)
                moveTo(19.5f, 10.5f); verticalLineTo(13.5f)
            }
        }
    }

    val AncWind: ImageVector by lazy {
        buildIcon("AncWind") {
            stroke(1.7f) {
                // M3 8.5h10.2a2.6 2.6 0 1 0-2.6-2.6
                moveTo(3f, 8.5f); horizontalLineToRelative(10.2f)
                arcToRelative(2.6f, 2.6f, 0f, isMoreThanHalf = true, isPositiveArc = false, dx1 = -2.6f, dy1 = -2.6f)
                // M3 12.5h15a2.6 2.6 0 1 1-2.6 2.6
                moveTo(3f, 12.5f); horizontalLineToRelative(15f)
                arcToRelative(2.6f, 2.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -2.6f, dy1 = 2.6f)
                // M3 16.5h7.2a2.2 2.2 0 1 1-2.2 2.2
                moveTo(3f, 16.5f); horizontalLineToRelative(7.2f)
                arcToRelative(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -2.2f, dy1 = 2.2f)
            }
        }
    }

    val AncAmbient: ImageVector by lazy {
        buildIcon("AncAmbient") {
            stroke(1.7f) {
                moveTo(4f, 10f); verticalLineTo(14f); horizontalLineTo(7f); lineTo(11f, 17.5f)
                verticalLineTo(6.5f); lineTo(7f, 10f); close()
                // M14.3 9.2a4.2 4.2 0 0 1 0 5.6
                moveTo(14.3f, 9.2f)
                arcToRelative(4.2f, 4.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 0f, dy1 = 5.6f)
                // M17.1 6.6a8 8 0 0 1 0 10.8
                moveTo(17.1f, 6.6f)
                arcToRelative(8f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 0f, dy1 = 10.8f)
            }
        }
    }

    val AncOff: ImageVector by lazy {
        buildIcon("AncOff") {
            stroke(1.7f) {
                circle(12f, 12f, 8.3f)
                moveTo(6.4f, 6.4f); lineTo(17.6f, 17.6f)
            }
        }
    }

    val Gear: ImageVector by lazy {
        buildIcon("Gear") {
            stroke(1.7f) {
                circle(12f, 12f, 6.2f)
                circle(12f, 12f, 2.5f)
            }
            stroke(2.2f) {
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val c = cos(a).toFloat()
                    val s = sin(a).toFloat()
                    moveTo(12f + c * 6.2f, 12f + s * 6.2f)
                    lineTo(12f + c * 9f, 12f + s * 9f)
                }
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        buildIcon("ArrowBack") {
            stroke(1.9f) {
                moveTo(19f, 12f); horizontalLineTo(5f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        buildIcon("ChevronRight") {
            stroke(1.8f) {
                moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
            }
        }
    }

    val Check: ImageVector by lazy {
        buildIcon("Check") {
            stroke(2.2f) {
                moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        buildIcon("Refresh") {
            stroke(1.7f) {
                moveTo(21f, 12f)
                arcToRelative(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -9f, dy1 = -9f)
                curveToRelative(2.52f, 0f, 4.93f, 1f, 6.74f, 2.74f)
                lineTo(21f, 8f)
                moveTo(21f, 3f); verticalLineToRelative(5f); horizontalLineToRelative(-5f)
            }
        }
    }

    val Power: ImageVector by lazy {
        buildIcon("Power") {
            stroke(1.7f) {
                moveTo(12f, 3f); verticalLineTo(12f)
                moveTo(18.4f, 6.6f)
                arcToRelative(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -12.77f, dy1 = 0f)
            }
        }
    }

    val Warning: ImageVector by lazy {
        buildIcon("Warning") {
            stroke(1.7f) {
                moveTo(12f, 3.6f); lineTo(21.4f, 19.8f); lineTo(2.6f, 19.8f); close()
                moveTo(12f, 9.4f); verticalLineTo(14.2f)
            }
            fill { circle(12f, 17.2f, 1.0f) }
        }
    }

    val Earbuds: ImageVector by lazy {
        buildIcon("Earbuds") {
            stroke(1.7f) {
                circle(8f, 8.8f, 3.4f)
                circle(16f, 8.8f, 3.4f)
            }
            stroke(3.2f) {
                moveTo(8f, 12f); verticalLineTo(18.2f)
                moveTo(16f, 12f); verticalLineTo(18.2f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        buildIcon("Sliders") {
            stroke(1.7f) {
                moveTo(4f, 7f); horizontalLineTo(13f)
                moveTo(17f, 7f); horizontalLineTo(20f)
                moveTo(4f, 17f); horizontalLineTo(7f)
                moveTo(11f, 17f); horizontalLineTo(20f)
                circle(15f, 7f, 2.2f)
                circle(9f, 17f, 2.2f)
            }
        }
    }

    val Touch: ImageVector by lazy {
        buildIcon("Touch") {
            stroke(1.7f) {
                // M9 11.5V6.5a1.8 1.8 0 0 1 3.6 0V10
                moveTo(9f, 11.5f); verticalLineTo(6.5f)
                arcToRelative(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 3.6f, dy1 = 0f)
                verticalLineTo(10f)
                // M12.6 10.2V9a1.8 1.8 0 0 1 3.6 0v1.7
                moveTo(12.6f, 10.2f); verticalLineTo(9f)
                arcToRelative(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 3.6f, dy1 = 0f)
                verticalLineTo(10.7f)
                // M16.2 11.4V10.8a1.8 1.8 0 0 1 3.6 0V15a6 6 0 0 1-6 6h-1.3a5 5 0 0 1-3.9-1.9L5 14.6a1.7 1.7 0 0 1 2.5-2.3L9 13.6
                moveTo(16.2f, 11.4f); verticalLineTo(10.8f)
                arcToRelative(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 3.6f, dy1 = 0f)
                verticalLineTo(15f)
                arcToRelative(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = -6f, dy1 = 6f)
                horizontalLineToRelative(-1.3f)
                arcToRelative(5f, 5f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = -3.9f, dy1 = -1.9f)
                lineTo(5f, 14.6f)
                arcToRelative(1.7f, 1.7f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 2.5f, dy1 = -2.3f)
                lineTo(9f, 13.6f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        buildIcon("ChevronDown") {
            stroke(1.9f) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val Close: ImageVector by lazy {
        buildIcon("Close") {
            stroke(1.9f) {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Loop: ImageVector by lazy {
        buildIcon("Loop") {
            stroke(1.7f) {
                // M17 3l3 3-3 3
                moveTo(17f, 3f); lineTo(20f, 6f); lineTo(17f, 9f)
                // M4 11V9a3 3 0 0 1 3-3h13
                moveTo(4f, 11f); verticalLineTo(9f)
                arcToRelative(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = 3f, dy1 = -3f)
                horizontalLineTo(20f)
                // M7 21l-3-3 3-3
                moveTo(7f, 21f); lineTo(4f, 18f); lineTo(7f, 15f)
                // M20 13v2a3 3 0 0 1-3 3H4
                moveTo(20f, 13f); verticalLineTo(15f)
                arcToRelative(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, dx1 = -3f, dy1 = 3f)
                horizontalLineTo(4f)
            }
        }
    }

    val Info: ImageVector by lazy {
        buildIcon("Info") {
            stroke(1.7f) {
                circle(12f, 12f, 8.6f)
                moveTo(12f, 11f); verticalLineTo(16.2f)
            }
            fill { circle(12f, 7.8f, 0.8f) }
        }
    }

    val Earbud: ImageVector by lazy {
        buildIcon("Earbud") {
            stroke(1.7f) {
                // M9.2 4.2c-2.6 0-4.5 2-4.5 4.6 0 2.3 1.5 4 3.8 4.4l.7.1v5.1c0 1.1.8 1.8 1.8 1.8s1.8-.7 1.8-1.8v-8.6c0-3.4-1.3-5.6-3.6-5.6Z
                moveTo(9.2f, 4.2f)
                curveToRelative(-2.6f, 0f, -4.5f, 2f, -4.5f, 4.6f)
                curveToRelative(0f, 2.3f, 1.5f, 4f, 3.8f, 4.4f)
                lineToRelative(0.7f, 0.1f)
                verticalLineToRelative(5.1f)
                curveToRelative(0f, 1.1f, 0.8f, 1.8f, 1.8f, 1.8f)
                reflectiveCurveToRelative(1.8f, -0.7f, 1.8f, -1.8f)
                verticalLineToRelative(-8.6f)
                curveToRelative(0f, -3.4f, -1.3f, -5.6f, -3.6f, -5.6f)
                close()
                circle(8.8f, 8.8f, 1.9f)
            }
        }
    }
}

private class IconBuilder(private val builder: ImageVector.Builder) {
    fun stroke(width: Float = 1.7f, block: PathBuilder.() -> Unit) {
        builder.path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    fun fill(block: PathBuilder.() -> Unit) {
        builder.path(fill = SolidColor(Color.Black), pathBuilder = block)
    }
}

private fun buildIcon(name: String, block: IconBuilder.() -> Unit): ImageVector {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    IconBuilder(builder).block()
    return builder.build()
}

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = 2 * r, dy1 = 0f)
    arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -2 * r, dy1 = 0f)
    close()
}
