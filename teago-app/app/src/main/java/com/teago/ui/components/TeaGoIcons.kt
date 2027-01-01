package com.teago.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 轻量自绘矢量图标库（避免引入庞大的 material-icons-extended 依赖）。
 */
object TeaGoIcons {

    val EcoLeaf: ImageVector by lazy {
        icon("EcoLeaf") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(17f, 8f)
                curveTo(8f, 10f, 5.9f, 16.17f, 3.82f, 21.34f)
                lineTo(5.71f, 22f)
                lineTo(6.66f, 19.7f)
                curveTo(7.14f, 19.87f, 7.64f, 20f, 8f, 20f)
                curveTo(19f, 20f, 22f, 3f, 22f, 3f)
                curveTo(21f, 5f, 14f, 5.25f, 9f, 6.25f)
                curveTo(4f, 7.25f, 2f, 11.5f, 2f, 13.5f)
                curveTo(2f, 15.5f, 3.75f, 17.25f, 3.75f, 17.25f)
                curveTo(7f, 8f, 17f, 8f, 17f, 8f)
                close()
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            strokePath {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
                moveTo(20f, 20f)
                lineTo(16.2f, 16.2f)
            }
        }
    }

    val QrScan: ImageVector by lazy {
        icon("QrScan") {
            strokePath {
                moveTo(4f, 8f); lineTo(4f, 4f); lineTo(8f, 4f)
                moveTo(16f, 4f); lineTo(20f, 4f); lineTo(20f, 8f)
                moveTo(4f, 16f); lineTo(4f, 20f); lineTo(8f, 20f)
                moveTo(16f, 20f); lineTo(20f, 20f); lineTo(20f, 16f)
                moveTo(4f, 12f); lineTo(20f, 12f)
            }
        }
    }

    val GridView: ImageVector by lazy {
        icon("GridView") {
            strokePath {
                moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
                moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val ListView: ImageVector by lazy {
        icon("ListView") {
            strokePath {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
            }
        }
    }

    val Add: ImageVector by lazy {
        icon("Add") {
            strokePath {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            strokePath {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath {
                moveTo(6f, 6f); lineTo(18f, 18f)
                moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            strokePath {
                moveTo(4f, 20f); lineTo(8f, 19f); lineTo(19f, 8f); lineTo(16f, 5f); lineTo(5f, 16f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            strokePath {
                moveTo(5f, 13f); lineTo(9.5f, 17.5f); lineTo(19f, 7f)
            }
        }
    }

    val CameraAdd: ImageVector by lazy {
        icon("CameraAdd") {
            strokePath {
                moveTo(4f, 7f); lineTo(8f, 7f); lineTo(10f, 4.5f); lineTo(14f, 4.5f); lineTo(16f, 7f); lineTo(20f, 7f)
                lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(12f, 10f); lineTo(12f, 16f)
                moveTo(9f, 13f); lineTo(15f, 13f)
            }
        }
    }

    val Cabinet: ImageVector by lazy {
        icon("Cabinet") {
            strokePath {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(4f, 10f); lineTo(20f, 10f)
                moveTo(10f, 14f); lineTo(14f, 14f)
            }
        }
    }

    val Journal: ImageVector by lazy {
        icon("Journal") {
            strokePath {
                moveTo(5f, 4f); lineTo(19f, 4f); lineTo(19f, 20f); lineTo(5f, 20f); close()
                moveTo(8f, 9f); lineTo(16f, 9f)
                moveTo(8f, 13f); lineTo(16f, 13f)
                moveTo(8f, 17f); lineTo(13f, 17f)
            }
        }
    }

    val Codex: ImageVector by lazy {
        icon("Codex") {
            strokePath {
                moveTo(4f, 5f); lineTo(12f, 7f); lineTo(20f, 5f); lineTo(20f, 18f); lineTo(12f, 20f); lineTo(4f, 18f); close()
                moveTo(12f, 7f); lineTo(12f, 20f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            strokePath {
                moveTo(5f, 7f); lineTo(19f, 7f)
                moveTo(9f, 4f); lineTo(15f, 4f)
                moveTo(7f, 7f); lineTo(8f, 20f); lineTo(16f, 20f); lineTo(17f, 7f)
            }
        }
    }

    val FlashOn: ImageVector by lazy {
        icon("FlashOn") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13f, 2f); lineTo(5f, 13f); lineTo(11f, 13f); lineTo(10f, 22f); lineTo(19f, 10f); lineTo(13f, 10f); close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            strokePath {
                // 中心轴承圆孔
                moveTo(12f, 8.9f)
                arcTo(3.1f, 3.1f, 0f, true, true, 11.99f, 8.9f)
                // 8 齿外轮廓
                val teeth = 8
                val rInner = 7.1f
                val rOuter = 9.7f
                val step = (2.0 * PI) / teeth
                for (i in 0 until teeth) {
                    val base = i * step - PI / 2.0
                    val a1 = base - step * 0.30
                    val a2 = base - step * 0.14
                    val a3 = base + step * 0.14
                    val a4 = base + step * 0.30
                    val p1x = 12f + rInner * cos(a1).toFloat()
                    val p1y = 12f + rInner * sin(a1).toFloat()
                    val p2x = 12f + rOuter * cos(a2).toFloat()
                    val p2y = 12f + rOuter * sin(a2).toFloat()
                    val p3x = 12f + rOuter * cos(a3).toFloat()
                    val p3y = 12f + rOuter * sin(a3).toFloat()
                    val p4x = 12f + rInner * cos(a4).toFloat()
                    val p4y = 12f + rInner * sin(a4).toFloat()
                    if (i == 0) moveTo(p1x, p1y) else lineTo(p1x, p1y)
                    lineTo(p2x, p2y)
                    lineTo(p3x, p3y)
                    lineTo(p4x, p4y)
                }
                close()
            }
        }
    }

    val Gallery: ImageVector by lazy {
        icon("Gallery") {
            strokePath {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(6f, 16f); lineTo(10f, 12f); lineTo(14f, 16f)
                moveTo(13f, 15f); lineTo(16f, 12f); lineTo(19f, 16f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        icon("Sparkles") {
            strokePath {
                moveTo(12f, 3f); lineTo(13.8f, 8.2f); lineTo(19f, 10f); lineTo(13.8f, 11.8f)
                lineTo(12f, 17f); lineTo(10.2f, 11.8f); lineTo(5f, 10f); lineTo(10.2f, 8.2f); close()
                moveTo(18.5f, 15.5f); lineTo(19.2f, 17.5f); lineTo(21f, 18.2f); lineTo(19.2f, 18.9f)
                lineTo(18.5f, 21f); lineTo(17.8f, 18.9f); lineTo(16f, 18.2f); lineTo(17.8f, 17.5f); close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            strokePath {
                moveTo(9f, 9f); lineTo(19f, 9f); lineTo(19f, 20f); lineTo(9f, 20f); close()
                moveTo(15f, 9f); lineTo(15f, 5f); lineTo(5f, 5f); lineTo(5f, 16f); lineTo(9f, 16f)
            }
        }
    }

    val Send: ImageVector by lazy {
        icon("Send") {
            strokePath {
                moveTo(21f, 3f); lineTo(14f, 21f); lineTo(11f, 13f); lineTo(3f, 10f); close()
                moveTo(21f, 3f); lineTo(11f, 13f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            strokePath {
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
                moveTo(20f, 4f); lineTo(20f, 8f); lineTo(16f, 8f)
            }
        }
    }

    val Chart: ImageVector by lazy {
        icon("Chart") {
            strokePath {
                moveTo(4f, 20f); lineTo(20f, 20f)
                moveTo(7f, 16f); lineTo(7f, 11f)
                moveTo(12f, 16f); lineTo(12f, 6f)
                moveTo(17f, 16f); lineTo(17f, 9f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        icon("Sort") {
            strokePath {
                moveTo(4f, 7f); lineTo(16f, 7f)
                moveTo(4f, 12f); lineTo(12f, 12f)
                moveTo(4f, 17f); lineTo(9f, 17f)
                moveTo(18f, 9f); lineTo(18f, 19f)
                moveTo(15.5f, 16.5f); lineTo(18f, 19f); lineTo(20.5f, 16.5f)
            }
        }
    }

    val Chat: ImageVector by lazy {
        icon("Chat") {
            strokePath {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 16f); lineTo(10f, 16f); lineTo(6f, 20f); lineTo(6f, 16f); lineTo(4f, 16f); close()
                moveTo(8f, 9.5f); lineTo(16f, 9.5f)
                moveTo(8f, 12.5f); lineTo(13f, 12.5f)
            }
        }
    }

    val Help: ImageVector by lazy {
        icon("Help") {
            strokePath {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(9.4f, 9.2f)
                curveTo(9.7f, 7.8f, 10.8f, 7.1f, 12.1f, 7.1f)
                curveTo(13.6f, 7.1f, 14.6f, 8.0f, 14.6f, 9.3f)
                curveTo(14.6f, 10.5f, 13.7f, 11.1f, 12.7f, 11.6f)
                curveTo(12.2f, 11.9f, 12f, 12.3f, 12f, 13.1f)
                moveTo(12f, 16.4f); lineTo(12f, 16.7f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            strokePath {
                moveTo(11f, 5f); lineTo(6f, 9f); lineTo(3f, 9f); lineTo(3f, 15f); lineTo(6f, 15f); lineTo(11f, 19f); close()
                moveTo(15.2f, 8.8f)
                arcTo(4.6f, 4.6f, 0f, false, true, 15.2f, 15.2f)
                moveTo(18.1f, 6.0f)
                arcTo(8.5f, 8.5f, 0f, false, true, 18.1f, 18.0f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff") {
            strokePath {
                moveTo(11f, 5f); lineTo(6f, 9f); lineTo(3f, 9f); lineTo(3f, 15f); lineTo(6f, 15f); lineTo(11f, 19f); close()
                moveTo(16f, 9f); lineTo(21f, 15f)
                moveTo(21f, 9f); lineTo(16f, 15f)
            }
        }
    }

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.strokePath(block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }
}
