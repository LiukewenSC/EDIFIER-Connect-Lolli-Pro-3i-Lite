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
