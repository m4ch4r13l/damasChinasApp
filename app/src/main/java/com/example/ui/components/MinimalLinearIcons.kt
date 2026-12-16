package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimalist monochromatic linear vector icons (stroke-width 1.75, rounded caps & joins)
 * crafted for the Linear / Apple Arcade Home screen.
 */
object MinimalLinearIcons {

    private const val STROKE = 1.75f

    private inline fun strokeIcon(
        name: String,
        crossinline block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private fun ImageVector.Builder.circleStroke(cx: Float, cy: Float, r: Float) {
        strokePath {
            moveTo(cx + r, cy)
            arcTo(r, r, 0f, true, true, cx - r, cy)
            arcTo(r, r, 0f, true, true, cx + r, cy)
            close()
        }
    }

    private fun ImageVector.Builder.dotFill(cx: Float, cy: Float, r: Float = 0.9f) {
        path(fill = SolidColor(Color.White)) {
            moveTo(cx + r, cy)
            arcTo(r, r, 0f, true, true, cx - r, cy)
            arcTo(r, r, 0f, true, true, cx + r, cy)
            close()
        }
    }

    val Palette: ImageVector by lazy {
        strokeIcon("MinimalPalette") {
            strokePath {
                moveTo(12f, 2.5f)
                curveTo(6.75f, 2.5f, 2.5f, 6.75f, 2.5f, 12f)
                curveTo(2.5f, 17.25f, 6.75f, 21.5f, 12f, 21.5f)
                curveTo(13.1f, 21.5f, 14f, 20.6f, 14f, 19.5f)
                curveTo(14f, 19f, 13.8f, 18.55f, 13.5f, 18.2f)
                curveTo(13.2f, 17.85f, 13f, 17.4f, 13f, 16.9f)
                curveTo(13f, 15.8f, 13.9f, 14.9f, 15f, 14.9f)
                horizontalLineTo(17.1f)
                curveTo(19.8f, 14.9f, 21.5f, 13.1f, 21.5f, 10.7f)
                curveTo(21.5f, 6.1f, 17.25f, 2.5f, 12f, 2.5f)
                close()
            }
            dotFill(7.5f, 11.2f, 0.95f)
            dotFill(9.6f, 7.5f, 0.95f)
            dotFill(14.4f, 7.5f, 0.95f)
            dotFill(16.9f, 10.6f, 0.95f)
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("MinimalSettings") {
            circleStroke(12f, 12f, 3.1f)
            strokePath {
                moveTo(19.4f, 15f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.73f, 16.82f)
                lineTo(19.79f, 16.88f)
                arcTo(2f, 2f, 0f, false, true, 16.96f, 19.71f)
                lineTo(16.9f, 19.65f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15.08f, 19.32f)
                arcTo(1.65f, 1.65f, 0f, false, false, 14.08f, 20.83f)
                verticalLineTo(21f)
                arcTo(2f, 2f, 0f, false, true, 10.08f, 21f)
                verticalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 9f, 19.4f)
                arcTo(1.65f, 1.65f, 0f, false, false, 7.18f, 19.73f)
                lineTo(7.12f, 19.79f)
                arcTo(2f, 2f, 0f, false, true, 4.29f, 16.96f)
                lineTo(4.35f, 16.9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.68f, 15.08f)
                arcTo(1.65f, 1.65f, 0f, false, false, 3.17f, 14.08f)
                horizontalLineTo(3f)
                arcTo(2f, 2f, 0f, false, true, 3f, 10.08f)
                horizontalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.6f, 9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 4.27f, 7.18f)
                lineTo(4.21f, 7.12f)
                arcTo(2f, 2f, 0f, false, true, 7.04f, 4.29f)
                lineTo(7.1f, 4.35f)
                arcTo(1.65f, 1.65f, 0f, false, false, 8.92f, 4.68f)
                horizontalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 10f, 3.17f)
                verticalLineTo(3f)
                arcTo(2f, 2f, 0f, false, true, 14f, 3f)
                verticalLineTo(3.09f)
                arcTo(1.65f, 1.65f, 0f, false, false, 15f, 4.6f)
                arcTo(1.65f, 1.65f, 0f, false, false, 16.82f, 4.27f)
                lineTo(16.88f, 4.21f)
                arcTo(2f, 2f, 0f, false, true, 19.71f, 7.04f)
                lineTo(19.65f, 7.1f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.32f, 8.92f)
                verticalLineTo(9f)
                arcTo(1.65f, 1.65f, 0f, false, false, 20.83f, 10f)
                horizontalLineTo(21f)
                arcTo(2f, 2f, 0f, false, true, 21f, 14f)
                horizontalLineTo(20.91f)
                arcTo(1.65f, 1.65f, 0f, false, false, 19.4f, 15f)
                close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("MinimalGlobe") {
            circleStroke(12f, 12f, 9f)
            strokePath {
                moveTo(3f, 12f)
                horizontalLineTo(21f)
            }
            strokePath {
                moveTo(12f, 3f)
                curveTo(14.5f, 5.4f, 15.8f, 8.6f, 15.8f, 12f)
                curveTo(15.8f, 15.4f, 14.5f, 18.6f, 12f, 21f)
                curveTo(9.5f, 18.6f, 8.2f, 15.4f, 8.2f, 12f)
                curveTo(8.2f, 8.6f, 9.5f, 5.4f, 12f, 3f)
                close()
            }
        }
    }

    val Cpu: ImageVector by lazy {
        strokeIcon("MinimalCpu") {
            // Outer chip housing
            strokePath {
                moveTo(7.8f, 5.5f)
                horizontalLineTo(16.2f)
                arcTo(2.3f, 2.3f, 0f, false, true, 18.5f, 7.8f)
                verticalLineTo(16.2f)
                arcTo(2.3f, 2.3f, 0f, false, true, 16.2f, 18.5f)
                horizontalLineTo(7.8f)
                arcTo(2.3f, 2.3f, 0f, false, true, 5.5f, 16.2f)
                verticalLineTo(7.8f)
                arcTo(2.3f, 2.3f, 0f, false, true, 7.8f, 5.5f)
                close()
            }
            // Inner core
            strokePath {
                moveTo(10f, 9.2f)
                horizontalLineTo(14f)
                arcTo(0.8f, 0.8f, 0f, false, true, 14.8f, 10f)
                verticalLineTo(14f)
                arcTo(0.8f, 0.8f, 0f, false, true, 14f, 14.8f)
                horizontalLineTo(10f)
                arcTo(0.8f, 0.8f, 0f, false, true, 9.2f, 14f)
                verticalLineTo(10f)
                arcTo(0.8f, 0.8f, 0f, false, true, 10f, 9.2f)
                close()
            }
            // Pins (top, bottom, left, right)
            strokePath {
                moveTo(9.5f, 2.5f); verticalLineTo(5.5f)
                moveTo(14.5f, 2.5f); verticalLineTo(5.5f)
                moveTo(9.5f, 18.5f); verticalLineTo(21.5f)
                moveTo(14.5f, 18.5f); verticalLineTo(21.5f)
                moveTo(2.5f, 9.5f); horizontalLineTo(5.5f)
                moveTo(2.5f, 14.5f); horizontalLineTo(5.5f)
                moveTo(18.5f, 9.5f); horizontalLineTo(21.5f)
                moveTo(18.5f, 14.5f); horizontalLineTo(21.5f)
            }
        }
    }

    val Users: ImageVector by lazy {
        strokeIcon("MinimalUsers") {
            circleStroke(9.2f, 8.2f, 3.1f)
            strokePath {
                moveTo(3.5f, 19.5f)
                curveTo(3.5f, 16.4f, 6f, 14.3f, 9.2f, 14.3f)
                curveTo(12.4f, 14.3f, 14.9f, 16.4f, 14.9f, 19.5f)
            }
            strokePath {
                moveTo(15.5f, 5.4f)
                curveTo(17.1f, 5.8f, 18.2f, 7.1f, 18.2f, 8.7f)
                curveTo(18.2f, 10.3f, 17.1f, 11.6f, 15.5f, 12f)
            }
            strokePath {
                moveTo(16.8f, 14.7f)
                curveTo(19f, 15.3f, 20.5f, 17.1f, 20.5f, 19.5f)
            }
        }
    }

    val Wifi: ImageVector by lazy {
        strokeIcon("MinimalWifi") {
            strokePath {
                moveTo(3.2f, 9.2f)
                curveTo(8.1f, 4.9f, 15.9f, 4.9f, 20.8f, 9.2f)
            }
            strokePath {
                moveTo(6.4f, 12.6f)
                curveTo(9.5f, 9.9f, 14.5f, 9.9f, 17.6f, 12.6f)
            }
            strokePath {
                moveTo(9.5f, 15.9f)
                curveTo(10.9f, 14.7f, 13.1f, 14.7f, 14.5f, 15.9f)
            }
            dotFill(12f, 19.1f, 1.05f)
        }
    }

    val Bluetooth: ImageVector by lazy {
        strokeIcon("MinimalBluetooth") {
            strokePath {
                moveTo(7f, 7.5f)
                lineTo(17f, 16.5f)
                lineTo(12f, 21f)
                verticalLineTo(3f)
                lineTo(17f, 7.5f)
                lineTo(7f, 16.5f)
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        strokeIcon("MinimalBookOpen") {
            strokePath {
                moveTo(12f, 6.2f)
                curveTo(10.4f, 4.7f, 8.1f, 4f, 5.5f, 4f)
                horizontalLineTo(3.5f)
                verticalLineTo(18.2f)
                horizontalLineTo(5.5f)
                curveTo(8.1f, 18.2f, 10.4f, 18.9f, 12f, 20.2f)
                curveTo(13.6f, 18.9f, 15.9f, 18.2f, 18.5f, 18.2f)
                horizontalLineTo(20.5f)
                verticalLineTo(4f)
                horizontalLineTo(18.5f)
                curveTo(15.9f, 4f, 13.6f, 4.7f, 12f, 6.2f)
                close()
            }
            strokePath {
                moveTo(12f, 6.2f)
                verticalLineTo(20.2f)
            }
        }
    }
}
