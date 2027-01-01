package com.teago.ui.beginner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.ui.theme.LocalTeaGoPalette
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 纯 Kotlin 三维空间向量（单位：归一化器皿坐标系，Y 轴向上为正）。
 */
data class Vec3(val x: Float, val y: Float, val z: Float)

/**
 * 3D 器皿材质语义角色，用于在青瓷着色模式下映射到当前主题色盘。
 */
enum class VesselMaterialRole {
    PORCELAIN,   // 白瓷/青瓷釉面
    GLASS,       // 高透玻璃（公道杯/飘逸杯外杯）
    CLAY,        // 紫砂陶泥
    METAL,       // 不锈钢滤网/煮水壶身
    TEA_LIQUOR,  // 茶汤/茶底
    ACCENT,      // 按键/壶钮/防烫高亮
}

/**
 * 轴对称旋转体部件描述：由 (半径 r, 高度 y) 轮廓点集绕 Y 轴扫掠生成网格。
 */
data class LathePart3D(
    val id: String,
    val label: String,
    val profile: List<Pair<Float, Float>>,
    val explodeOffsetY: Float = 0f,
    val materialRole: VesselMaterialRole = VesselMaterialRole.PORCELAIN,
    val radialSegments: Int = 26,
)

/**
 * 三维空间曲线（用于壶嘴、把手、滤网纹理与盖钮环）。
 */
data class Curve3D(
    val points: List<Vec3>,
    val strokeWidthDp: Float = 3.2f,
    val explodeOffsetY: Float = 0f,
    val materialRole: VesselMaterialRole = VesselMaterialRole.PORCELAIN,
)

/**
 * 跟随 3D 旋转与拆解的引线标注。
 */
data class Callout3D(
    val anchor: Vec3,
    val label: String,
    val explodeOffsetY: Float = 0f,
    val showOnlyWhenExploded: Boolean = false,
    val isHighlight: Boolean = false,
)

/**
 * 一件器皿的完整轻量 3D 几何描述。
 */
data class VesselMesh3D(
    val vesselId: String,
    val parts: List<LathePart3D>,
    val curves: List<Curve3D> = emptyList(),
    val callouts: List<Callout3D> = emptyList(),
    val defaultPitchDeg: Float = 22f,
    val defaultYawDeg: Float = -24f,
)

/**
 * 透视投影结果：屏幕坐标 (px)、相机空间深度 zCam（越大越远）与透视缩放。
 */
data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val zCam: Float,
)

/** 绕 Y 轴（偏航）与 X 轴（俯仰）旋转 3D 点。 */
fun rotateVec3(p: Vec3, yawDeg: Float, pitchDeg: Float): Vec3 {
    val yaw = (yawDeg * PI / 180.0).toFloat()
    val pitch = (pitchDeg * PI / 180.0).toFloat()

    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val x1 = p.x * cosY + p.z * sinY
    val z1 = -p.x * sinY + p.z * cosY

    val cosP = cos(pitch)
    val sinP = sin(pitch)
    val y2 = p.y * cosP - z1 * sinP
    val z2 = p.y * sinP + z1 * cosP
    return Vec3(x1, y2, z2)
}

/** 将相机空间点透视投影到画布像素坐标。 */
fun projectPoint(
    rotated: Vec3,
    centerX: Float,
    centerY: Float,
    scalePx: Float,
    cameraDist: Float = 4.2f,
): ProjectedPoint {
    // 相机在 +Z 观察，rotated.z 越大越靠近相机
    val zDepth = (cameraDist - rotated.z).coerceAtLeast(0.8f)
    val perspective = cameraDist / zDepth
    val sx = centerX + rotated.x * scalePx * perspective
    val sy = centerY - rotated.y * scalePx * perspective
    return ProjectedPoint(x = sx, y = sy, zCam = zDepth)
}

/**
 * 8 件支持 3D 展示的核心茶具旋转体模型工厂（纯数学定义，零外部资产依赖）。
 */
object TeaVessel3DMeshFactory {

    val supportedIds: Set<String> = setOf(
        "gaiwan", "easy_cup", "pitcher", "tasting_cup", "strainer", "mug", "zisha", "kettle",
    )

    fun buildMesh(vesselId: String): VesselMesh3D = when (vesselId) {
        "gaiwan" -> VesselMesh3D(
            vesselId = "gaiwan",
            defaultPitchDeg = 24f,
            defaultYawDeg = -20f,
            parts = listOf(
                // 地 · 碗托
                LathePart3D(
                    id = "saucer",
                    label = "碗托（地）",
                    explodeOffsetY = -0.44f,
                    materialRole = VesselMaterialRole.PORCELAIN,
                    profile = listOf(
                        0.00f to -0.40f,
                        0.34f to -0.40f,
                        0.37f to -0.37f,
                        0.68f to -0.30f,
                        0.64f to -0.28f,
                        0.32f to -0.35f,
                        0.00f to -0.35f,
                    ),
                ),
                // 人 · 撇口碗身
                LathePart3D(
                    id = "bowl",
                    label = "碗身（人）",
                    explodeOffsetY = 0f,
                    materialRole = VesselMaterialRole.PORCELAIN,
                    profile = listOf(
                        0.28f to -0.33f,
                        0.31f to -0.24f,
                        0.48f to -0.06f,
                        0.58f to 0.14f,
                        0.69f to 0.25f, // 显著外翻撇口（防烫捏点）
                    ),
                ),
                // 天 · 碗盖与盖钮
                LathePart3D(
                    id = "lid",
                    label = "碗盖（天）",
                    explodeOffsetY = 0.52f,
                    materialRole = VesselMaterialRole.PORCELAIN,
                    profile = listOf(
                        0.54f to 0.22f,
                        0.44f to 0.28f,
                        0.18f to 0.34f,
                        0.14f to 0.36f,
                        0.18f to 0.43f,
                        0.11f to 0.45f,
                        0.00f to 0.45f,
                    ),
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(0.68f, 0.25f, 0f), "撇口外沿（防烫捏点）", explodeOffsetY = 0f, isHighlight = true),
                Callout3D(Vec3(0f, 0.47f, 0f), "天 · 碗盖", explodeOffsetY = 0.52f, showOnlyWhenExploded = true),
                Callout3D(Vec3(-0.56f, 0.04f, 0f), "人 · 碗身", explodeOffsetY = 0f, showOnlyWhenExploded = true),
                Callout3D(Vec3(0.54f, -0.32f, 0f), "地 · 碗托", explodeOffsetY = -0.44f, showOnlyWhenExploded = true),
            ),
        )

        "easy_cup" -> VesselMesh3D(
            vesselId = "easy_cup",
            defaultPitchDeg = 20f,
            defaultYawDeg = -28f,
            parts = listOf(
                // 透明外杯
                LathePart3D(
                    id = "outer_cup",
                    label = "透明外杯",
                    explodeOffsetY = -0.25f,
                    materialRole = VesselMaterialRole.GLASS,
                    profile = listOf(
                        0.00f to -0.50f,
                        0.40f to -0.50f,
                        0.45f to -0.20f,
                        0.47f to 0.18f,
                        0.49f to 0.38f,
                    ),
                ),
                // 茶水分离内胆
                LathePart3D(
                    id = "inner_infuser",
                    label = "茶水分离内胆",
                    explodeOffsetY = 0.30f,
                    materialRole = VesselMaterialRole.METAL,
                    profile = listOf(
                        0.00f to -0.06f,
                        0.32f to -0.06f,
                        0.38f to 0.15f,
                        0.42f to 0.39f,
                        0.48f to 0.40f,
                    ),
                ),
                // 顶盖
                LathePart3D(
                    id = "lid",
                    label = "杯盖与滤水键",
                    explodeOffsetY = 0.72f,
                    materialRole = VesselMaterialRole.ACCENT,
                    profile = listOf(
                        0.49f to 0.41f,
                        0.46f to 0.47f,
                        0.15f to 0.48f,
                        0.00f to 0.48f,
                    ),
                ),
            ),
            curves = listOf(
                // 外杯 D 形把手
                Curve3D(
                    points = listOf(
                        Vec3(0.46f, 0.25f, 0f),
                        Vec3(0.68f, 0.24f, 0f),
                        Vec3(0.74f, 0.05f, 0f),
                        Vec3(0.71f, -0.20f, 0f),
                        Vec3(0.43f, -0.26f, 0f),
                    ),
                    strokeWidthDp = 4.2f,
                    explodeOffsetY = -0.25f,
                    materialRole = VesselMaterialRole.GLASS,
                ),
                // 顶盖一侧按压出水键
                Curve3D(
                    points = listOf(
                        Vec3(0.24f, 0.49f, 0f),
                        Vec3(0.36f, 0.53f, 0f),
                        Vec3(0.42f, 0.51f, 0f),
                    ),
                    strokeWidthDp = 4.5f,
                    explodeOffsetY = 0.72f,
                    materialRole = VesselMaterialRole.ACCENT,
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(0.38f, 0.53f, 0f), "一键出水开关", explodeOffsetY = 0.72f, isHighlight = true),
                Callout3D(Vec3(-0.36f, 0.14f, 0f), "可拆滤茶内胆", explodeOffsetY = 0.30f, showOnlyWhenExploded = true),
                Callout3D(Vec3(-0.44f, -0.32f, 0f), "承接茶汤外杯", explodeOffsetY = -0.25f, showOnlyWhenExploded = true),
            ),
        )

        "pitcher" -> VesselMesh3D(
            vesselId = "pitcher",
            defaultPitchDeg = 18f,
            defaultYawDeg = -30f,
            parts = listOf(
                LathePart3D(
                    id = "body",
                    label = "公道杯身",
                    materialRole = VesselMaterialRole.GLASS,
                    profile = listOf(
                        0.00f to -0.45f,
                        0.36f to -0.45f,
                        0.46f to -0.24f,
                        0.42f to 0.04f,
                        0.34f to 0.24f,
                        0.40f to 0.38f,
                    ),
                ),
                LathePart3D(
                    id = "liquor",
                    label = "茶汤",
                    materialRole = VesselMaterialRole.TEA_LIQUOR,
                    profile = listOf(
                        0.00f to -0.04f,
                        0.40f to -0.04f,
                    ),
                ),
            ),
            curves = listOf(
                // 鹰嘴流口
                Curve3D(
                    points = listOf(
                        Vec3(-0.37f, 0.30f, 0.08f),
                        Vec3(-0.53f, 0.42f, 0f),
                        Vec3(-0.37f, 0.30f, -0.08f),
                    ),
                    strokeWidthDp = 3.0f,
                    materialRole = VesselMaterialRole.GLASS,
                ),
                // C 形玻璃把手
                Curve3D(
                    points = listOf(
                        Vec3(0.36f, 0.28f, 0f),
                        Vec3(0.62f, 0.26f, 0f),
                        Vec3(0.68f, 0.02f, 0f),
                        Vec3(0.61f, -0.24f, 0f),
                        Vec3(0.43f, -0.32f, 0f),
                    ),
                    strokeWidthDp = 4.2f,
                    materialRole = VesselMaterialRole.GLASS,
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(-0.53f, 0.42f, 0f), "防滴鹰嘴", isHighlight = true),
                Callout3D(Vec3(0.68f, 0.02f, 0f), "防烫手柄"),
            ),
        )

        "tasting_cup" -> VesselMesh3D(
            vesselId = "tasting_cup",
            defaultPitchDeg = 28f,
            defaultYawDeg = -18f,
            parts = listOf(
                LathePart3D(
                    id = "cup",
                    label = "品茗杯",
                    materialRole = VesselMaterialRole.PORCELAIN,
                    profile = listOf(
                        0.00f to -0.30f,
                        0.24f to -0.30f,
                        0.24f to -0.22f,
                        0.44f to -0.08f,
                        0.56f to 0.14f,
                        0.63f to 0.26f,
                    ),
                ),
                LathePart3D(
                    id = "liquor",
                    label = "七分茶汤",
                    materialRole = VesselMaterialRole.TEA_LIQUOR,
                    profile = listOf(
                        0.00f to 0.08f,
                        0.50f to 0.08f,
                    ),
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(0.50f, 0.08f, 0f), "茶倒七分满", isHighlight = true),
                Callout3D(Vec3(0.25f, -0.26f, 0f), "隔热圈足"),
            ),
        )

        "strainer" -> VesselMesh3D(
            vesselId = "strainer",
            defaultPitchDeg = 28f,
            defaultYawDeg = -20f,
            parts = listOf(
                LathePart3D(
                    id = "mesh",
                    label = "细目滤网",
                    materialRole = VesselMaterialRole.METAL,
                    radialSegments = 20,
                    profile = listOf(
                        0.00f to -0.24f,
                        0.18f to -0.18f,
                        0.40f to 0.04f,
                        0.50f to 0.20f,
                        0.58f to 0.22f,
                    ),
                ),
            ),
            curves = listOf(
                // 长柄支架
                Curve3D(
                    points = listOf(
                        Vec3(0.56f, 0.21f, 0f),
                        Vec3(0.86f, 0.23f, 0f),
                    ),
                    strokeWidthDp = 4.2f,
                    materialRole = VesselMaterialRole.METAL,
                ),
                // 另一侧搭耳
                Curve3D(
                    points = listOf(
                        Vec3(-0.56f, 0.21f, 0.06f),
                        Vec3(-0.68f, 0.22f, 0f),
                        Vec3(-0.56f, 0.21f, -0.06f),
                    ),
                    strokeWidthDp = 3.2f,
                    materialRole = VesselMaterialRole.METAL,
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(0f, -0.16f, 0f), "80–100目截留碎渣", isHighlight = true),
                Callout3D(Vec3(0.82f, 0.23f, 0f), "搭架在公道杯口"),
            ),
        )

        "mug" -> VesselMesh3D(
            vesselId = "mug",
            defaultPitchDeg = 20f,
            defaultYawDeg = -32f,
            parts = listOf(
                LathePart3D(
                    id = "mug_body",
                    label = "直筒杯身",
                    materialRole = VesselMaterialRole.PORCELAIN,
                    profile = listOf(
                        0.00f to -0.48f,
                        0.42f to -0.48f,
                        0.44f to 0.42f,
                        0.46f to 0.44f,
                    ),
                ),
                LathePart3D(
                    id = "liquor",
                    label = "茶汤",
                    materialRole = VesselMaterialRole.TEA_LIQUOR,
                    profile = listOf(
                        0.00f to 0.24f,
                        0.41f to 0.24f,
                    ),
                ),
            ),
            curves = listOf(
                Curve3D(
                    points = listOf(
                        Vec3(0.44f, 0.28f, 0f),
                        Vec3(0.72f, 0.26f, 0f),
                        Vec3(0.76f, 0.0f, 0f),
                        Vec3(0.71f, -0.28f, 0f),
                        Vec3(0.43f, -0.32f, 0f),
                    ),
                    strokeWidthDp = 4.6f,
                    materialRole = VesselMaterialRole.PORCELAIN,
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(0.76f, 0.0f, 0f), "防烫宽把手"),
                Callout3D(Vec3(0f, 0.24f, 0f), "适合2–3g大杯直泡", isHighlight = true),
            ),
        )

        "zisha" -> VesselMesh3D(
            vesselId = "zisha",
            defaultPitchDeg = 18f,
            defaultYawDeg = -25f,
            parts = listOf(
                // 圆润西施/水平紫砂壶身
                LathePart3D(
                    id = "pot_body",
                    label = "紫砂壶身",
                    materialRole = VesselMaterialRole.CLAY,
                    profile = listOf(
                        0.00f to -0.36f,
                        0.34f to -0.36f,
                        0.56f to -0.18f,
                        0.60f to 0.02f,
                        0.46f to 0.24f,
                        0.28f to 0.30f,
                    ),
                ),
                // 嵌盖与圆钮
                LathePart3D(
                    id = "pot_lid",
                    label = "壶盖与钮",
                    materialRole = VesselMaterialRole.CLAY,
                    profile = listOf(
                        0.27f to 0.30f,
                        0.15f to 0.36f,
                        0.08f to 0.38f,
                        0.11f to 0.46f,
                        0.05f to 0.50f,
                        0.00f to 0.50f,
                    ),
                ),
            ),
            curves = listOf(
                // 一弯/二弯流壶嘴
                Curve3D(
                    points = listOf(
                        Vec3(-0.54f, -0.02f, 0f),
                        Vec3(-0.74f, 0.04f, 0f),
                        Vec3(-0.84f, 0.24f, 0f),
                        Vec3(-0.90f, 0.28f, 0f),
                    ),
                    strokeWidthDp = 5.4f,
                    materialRole = VesselMaterialRole.CLAY,
                ),
                // 倒把/圈把
                Curve3D(
                    points = listOf(
                        Vec3(0.45f, 0.22f, 0f),
                        Vec3(0.76f, 0.26f, 0f),
                        Vec3(0.84f, 0.04f, 0f),
                        Vec3(0.75f, -0.20f, 0f),
                        Vec3(0.50f, -0.24f, 0f),
                    ),
                    strokeWidthDp = 4.6f,
                    materialRole = VesselMaterialRole.CLAY,
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(0f, 0.50f, 0f), "气孔按压控流", isHighlight = true),
                Callout3D(Vec3(-0.88f, 0.28f, 0f), "壶嘴出水口"),
            ),
        )

        else -> VesselMesh3D( // kettle 煮水壶
            vesselId = "kettle",
            defaultPitchDeg = 18f,
            defaultYawDeg = -22f,
            parts = listOf(
                LathePart3D(
                    id = "kettle_body",
                    label = "煮水壶身",
                    materialRole = VesselMaterialRole.METAL,
                    profile = listOf(
                        0.00f to -0.44f,
                        0.50f to -0.44f,
                        0.48f to -0.10f,
                        0.36f to 0.24f,
                        0.30f to 0.34f,
                    ),
                ),
                LathePart3D(
                    id = "kettle_lid",
                    label = "壶盖",
                    materialRole = VesselMaterialRole.ACCENT,
                    profile = listOf(
                        0.31f to 0.35f,
                        0.22f to 0.40f,
                        0.07f to 0.42f,
                        0.08f to 0.49f,
                        0.00f to 0.50f,
                    ),
                ),
            ),
            curves = listOf(
                // 鹅颈细长嘴
                Curve3D(
                    points = listOf(
                        Vec3(-0.44f, -0.28f, 0f),
                        Vec3(-0.74f, -0.16f, 0f),
                        Vec3(-0.82f, 0.16f, 0f),
                        Vec3(-0.90f, 0.34f, 0f),
                        Vec3(-0.98f, 0.32f, 0f),
                    ),
                    strokeWidthDp = 3.8f,
                    materialRole = VesselMaterialRole.METAL,
                ),
                // 隔热侧柄
                Curve3D(
                    points = listOf(
                        Vec3(0.36f, 0.24f, 0f),
                        Vec3(0.72f, 0.28f, 0f),
                        Vec3(0.78f, -0.02f, 0f),
                        Vec3(0.72f, -0.32f, 0f),
                        Vec3(0.49f, -0.34f, 0f),
                    ),
                    strokeWidthDp = 4.6f,
                    materialRole = VesselMaterialRole.ACCENT,
                ),
            ),
            callouts = listOf(
                Callout3D(Vec3(-0.95f, 0.33f, 0f), "细嘴稳定水流", isHighlight = true),
                Callout3D(Vec3(0.78f, 0.0f, 0f), "温控电煮底座配套"),
            ),
        )
    }
}

private sealed interface DrawPrimitive3D {
    val depth: Float
}

private data class QuadPrimitive3D(
    override val depth: Float,
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val fillColor: Color,
    val strokeColor: Color,
) : DrawPrimitive3D

private data class CurveSegmentPrimitive3D(
    override val depth: Float,
    val start: Offset,
    val end: Offset,
    val color: Color,
    val strokeWidthPx: Float,
) : DrawPrimitive3D

/** 新手指南顶部示意图 / 3D / 俯视茶席舞台统一固定高度（防止切器皿或切模式时高度跳动）。 */
internal val BEGINNER_STAGE_HEIGHT = 242.dp

/**
 * 器皿 3D / 2D 统一交互舞台：
 * - 8 件核心器皿使用纯 Compose 3D 旋转体渲染，支持 360° 拖拽、青瓷/线稿切换与盖碗/飘逸杯拆解；
 * - 4 件茶席工具自动切换为同风格宣纸矢量结构图。
 */
@Composable
fun TeaVessel3DStage(
    vesselId: String,
    supports3D: Boolean,
    supportsExplode: Boolean,
    explodeHint: String,
    onSwitchToTableMap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (!supports3D) {
        TeaToolVectorDiagram(
            vesselId = vesselId,
            onSwitchToTableMap = onSwitchToTableMap,
            modifier = modifier,
        )
        return
    }

    val mesh = remember(vesselId) { TeaVessel3DMeshFactory.buildMesh(vesselId) }
    val yawAnim = remember(vesselId) { Animatable(mesh.defaultYawDeg - 26f) }
    val pitchAnim = remember(vesselId) { Animatable(mesh.defaultPitchDeg) }
    val explodeAnim = remember(vesselId) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var motionJob by remember(vesselId) { mutableStateOf<Job?>(null) }
    var wireframeOnly by remember { mutableStateOf(false) }

    // 切换器皿时轻缓旋入默认角度，提示支持 360° 手势旋转
    LaunchedEffect(vesselId) {
        motionJob?.cancel()
        yawAnim.snapTo(mesh.defaultYawDeg - 26f)
        yawAnim.animateTo(
            targetValue = mesh.defaultYawDeg,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        )
    }

    val yawDeg = yawAnim.value
    val pitchDeg = pitchAnim.value
    val explodeProgress = explodeAnim.value

    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember(palette.textPrimary) {
        TextStyle(
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
        )
    }
    val highlightLabelStyle = remember(palette.primary) {
        TextStyle(
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = palette.primary,
        )
    }

    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .height(BEGINNER_STAGE_HEIGHT),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(vesselId) {
                        var velX = 0f
                        var velY = 0f
                        fun launchInertia() {
                            if (abs(velX) <= 0.25f && abs(velY) <= 0.25f) return
                            motionJob?.cancel()
                            motionJob = scope.launch {
                                var vx = velX.coerceIn(-12f, 12f)
                                var vy = velY.coerceIn(-8f, 8f)
                                var lastNanos = 0L
                                while (abs(vx) > 0.08f || abs(vy) > 0.08f) {
                                    withFrameNanos { frameNanos ->
                                        if (lastNanos == 0L) {
                                            lastNanos = frameNanos
                                        } else {
                                            val dtFrames = ((frameNanos - lastNanos) / 16_670_000f).coerceIn(0.2f, 3f)
                                            lastNanos = frameNanos
                                            val nextYaw = yawAnim.value + vx * dtFrames
                                            val nextPitch = (pitchAnim.value + vy * dtFrames).coerceIn(-48f, 62f)
                                            val decay = 0.90f.pow(dtFrames)
                                            vx *= decay
                                            vy *= decay
                                            launch {
                                                yawAnim.snapTo(nextYaw)
                                                pitchAnim.snapTo(nextPitch)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        detectDragGestures(
                            onDragStart = {
                                motionJob?.cancel()
                                velX = 0f
                                velY = 0f
                            },
                            onDragEnd = { launchInertia() },
                            onDragCancel = { launchInertia() },
                        ) { change, dragAmount ->
                            change.consume()
                            val dx = dragAmount.x * 0.65f
                            val dy = dragAmount.y * 0.45f
                            velX = velX * 0.35f + dx * 0.65f
                            velY = velY * 0.35f + dy * 0.65f
                            scope.launch {
                                yawAnim.snapTo(yawAnim.value + dx)
                                pitchAnim.snapTo((pitchAnim.value + dy).coerceIn(-48f, 62f))
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.54f
                    val scalePx = minOf(size.width, 206.dp.toPx()) * 0.46f

                    // 柔和台面投影椭圆
                    drawOval(
                        color = palette.outline.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
                        topLeft = Offset(cx - scalePx * 0.66f, cy + scalePx * 0.52f),
                        size = Size(scalePx * 1.32f, scalePx * 0.24f),
                    )

                    val primitives = ArrayList<DrawPrimitive3D>(512)
                    val lightDir = normalizeVec3(Vec3(-0.45f, 0.72f, 0.65f))

                    // 1. 生成旋转体四边面片
                    for (part in mesh.parts) {
                        val yShift = part.explodeOffsetY * explodeProgress
                        val segs = part.radialSegments
                        val ringCount = part.profile.size
                        if (ringCount < 2) continue

                        val rings = Array(ringCount) { rIdx ->
                            val (rad, yVal) = part.profile[rIdx]
                            Array(segs) { sIdx ->
                                val theta = (2.0 * PI * sIdx / segs).toFloat()
                                val world = Vec3(
                                    x = rad * cos(theta),
                                    y = yVal + yShift,
                                    z = rad * sin(theta),
                                )
                                val rot = rotateVec3(world, yawDeg, pitchDeg)
                                val proj = projectPoint(rot, cx, cy, scalePx)
                                rot to proj
                            }
                        }

                        val baseColor = materialBaseColor(part.materialRole, palette)
                        val strokeColor = materialStrokeColor(part.materialRole, palette)
                        val alphaMul = if (part.materialRole == VesselMaterialRole.GLASS) 0.48f else 0.94f

                        for (r in 0 until ringCount - 1) {
                            for (s in 0 until segs) {
                                val nextS = (s + 1) % segs
                                val (v0, p0) = rings[r][s]
                                val (v1, p1) = rings[r][nextS]
                                val (v2, p2) = rings[r + 1][nextS]
                                val (v3, p3) = rings[r + 1][s]

                                val depth = (p0.zCam + p1.zCam + p2.zCam + p3.zCam) * 0.25f

                                // 面片法线用于 Lambert 光照（双面翻转保证杯碗内壁同样有层次）
                                val e1 = Vec3(v1.x - v0.x, v1.y - v0.y, v1.z - v0.z)
                                val e2 = Vec3(v3.x - v0.x, v3.y - v0.y, v3.z - v0.z)
                                val normal = normalizeVec3(crossVec3(e1, e2))
                                val isInner = normal.z < 0f
                                val orientedNormal = if (isInner) Vec3(-normal.x, -normal.y, -normal.z) else normal
                                val diffuse = dotVec3(orientedNormal, lightDir).coerceIn(0f, 1f)
                                val shade = if (isInner) 0.42f + diffuse * 0.28f else 0.56f + diffuse * 0.44f

                                val litColor = if (wireframeOnly) {
                                    Color.Transparent
                                } else {
                                    val highlightTarget = if (palette.isDark) palette.surfaceCard else Color.White
                                    val shadowTarget = if (palette.isDark) Color(0xFF0E1210) else palette.textPrimary
                                    val shaded = if (shade > 0.78f) {
                                        lerp(baseColor, highlightTarget, ((shade - 0.78f) / 0.22f) * 0.45f)
                                    } else {
                                        lerp(shadowTarget, baseColor, shade.coerceIn(0.35f, 1f))
                                    }
                                    shaded.copy(alpha = alphaMul)
                                }

                                val faceStroke = if (wireframeOnly) {
                                    strokeColor.copy(alpha = 0.42f)
                                } else {
                                    strokeColor.copy(alpha = if (part.materialRole == VesselMaterialRole.GLASS) 0.24f else 0.14f)
                                }

                                primitives.add(
                                    QuadPrimitive3D(
                                        depth = depth,
                                        p0 = Offset(p0.x, p0.y),
                                        p1 = Offset(p1.x, p1.y),
                                        p2 = Offset(p2.x, p2.y),
                                        p3 = Offset(p3.x, p3.y),
                                        fillColor = litColor,
                                        strokeColor = faceStroke,
                                    ),
                                )
                            }
                        }
                    }

                    // 2. 生成 3D 空间曲线段（壶嘴/把手等）
                    for (curve in mesh.curves) {
                        val pts = curve.points.map { pt ->
                            val world = pt.copy(y = pt.y + curve.explodeOffsetY * explodeProgress)
                            projectPoint(rotateVec3(world, yawDeg, pitchDeg), cx, cy, scalePx)
                        }
                        val curveColor = materialStrokeColor(curve.materialRole, palette)
                        val strokePx = curve.strokeWidthDp.dp.toPx()
                        for (i in 0 until pts.size - 1) {
                            val a = pts[i]
                            val b = pts[i + 1]
                            primitives.add(
                                CurveSegmentPrimitive3D(
                                    depth = (a.zCam + b.zCam) * 0.5f,
                                    start = Offset(a.x, a.y),
                                    end = Offset(b.x, b.y),
                                    color = curveColor,
                                    strokeWidthPx = strokePx,
                                ),
                            )
                        }
                    }

                    // 3. 画家算法：由远及近排序绘制
                    primitives.sortByDescending { it.depth }
                    val facePath = Path()
                    val strokePx = 0.8.dp.toPx()
                    for (item in primitives) {
                        when (item) {
                            is QuadPrimitive3D -> {
                                facePath.reset()
                                facePath.moveTo(item.p0.x, item.p0.y)
                                facePath.lineTo(item.p1.x, item.p1.y)
                                facePath.lineTo(item.p2.x, item.p2.y)
                                facePath.lineTo(item.p3.x, item.p3.y)
                                facePath.close()
                                if (item.fillColor.alpha > 0f) {
                                    drawPath(path = facePath, color = item.fillColor)
                                }
                                drawPath(path = facePath, color = item.strokeColor, style = Stroke(width = strokePx))
                            }

                            is CurveSegmentPrimitive3D -> {
                                drawLine(
                                    color = item.color,
                                    start = item.start,
                                    end = item.end,
                                    strokeWidth = item.strokeWidthPx,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }

                    // 4. 绘制跟随旋转的 3D 引线标注
                    for (callout in mesh.callouts) {
                        if (callout.showOnlyWhenExploded && explodeProgress < 0.18f) continue
                        val world = callout.anchor.copy(y = callout.anchor.y + callout.explodeOffsetY * explodeProgress)
                        val proj = projectPoint(rotateVec3(world, yawDeg, pitchDeg), cx, cy, scalePx)
                        drawCallout3D(
                            anchor = Offset(proj.x, proj.y),
                            canvasCenter = Offset(cx, cy),
                            label = callout.label,
                            isHighlight = callout.isHighlight,
                            palette = palette,
                            textMeasurer = textMeasurer,
                            style = if (callout.isHighlight) highlightLabelStyle else labelStyle,
                        )
                    }
                }

                // 左上角旋转提示
                Surface(
                    color = TeaGoColors.SurfaceCard.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "360° 拖动旋转观察",
                        fontSize = 10.sp,
                        color = TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                // 右上角模式、茶席图与复位按钮
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (onSwitchToTableMap != null) {
                        Surface(
                            color = TeaGoColors.PrimaryTint,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable(onClick = onSwitchToTableMap),
                        ) {
                            Text(
                                text = "俯视茶席",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TeaGoColors.Primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        color = TeaGoColors.SurfaceCard.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.clickable { wireframeOnly = !wireframeOnly },
                    ) {
                        Text(
                            text = if (wireframeOnly) "线稿" else "青瓷",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = TeaGoColors.SurfaceCard.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.Border),
                        modifier = Modifier.clickable {
                            motionJob?.cancel()
                            motionJob = scope.launch {
                                val cur = yawAnim.value
                                val diff = ((mesh.defaultYawDeg - cur) % 360f).let { d ->
                                    when {
                                        d > 180f -> d - 360f
                                        d < -180f -> d + 360f
                                        else -> d
                                    }
                                }
                                val resetSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 280f)
                                launch { yawAnim.animateTo(cur + diff, resetSpec) }
                                launch { pitchAnim.animateTo(mesh.defaultPitchDeg, resetSpec) }
                                launch { explodeAnim.animateTo(0f, resetSpec) }
                            }
                        },
                    ) {
                        Text(
                            text = "复位",
                            fontSize = 10.sp,
                            color = TeaGoColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (supportsExplode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(TeaGoColors.SurfaceCard)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (vesselId == "gaiwan") "三才拆解" else "内胆拆解",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.widthIn(min = 44.dp),
                    )
                    Slider(
                        value = explodeProgress,
                        onValueChange = { target ->
                            scope.launch { explodeAnim.snapTo(target) }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = TeaGoColors.PrimaryContainer,
                            activeTrackColor = TeaGoColors.PrimaryContainer,
                            inactiveTrackColor = TeaGoColors.SurfaceContainerHigh,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp),
                    )
                    Text(
                        text = "${(explodeProgress * 100).toInt()}%",
                        style = TeaGoTypographyTokens.MonoTabular,
                        fontSize = 10.sp,
                        color = TeaGoColors.TextMuted,
                    )
                    Surface(
                        color = TeaGoColors.PrimaryTint,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable {
                            val target = if (explodeProgress >= 0.5f) 0f else 1f
                            scope.launch {
                                explodeAnim.animateTo(
                                    targetValue = target,
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
                                )
                            }
                        },
                    ) {
                        Text(
                            text = if (explodeProgress >= 0.5f) "合拢" else "拆开",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TeaGoColors.Primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun materialBaseColor(role: VesselMaterialRole, palette: com.teago.ui.theme.TeaGoPalette): Color = when (role) {
    VesselMaterialRole.PORCELAIN -> if (palette.isDark) Color(0xFF425B51) else Color(0xFFE7F0EA)
    VesselMaterialRole.GLASS -> if (palette.isDark) Color(0xFF5D7678) else Color(0xFFCDE2E4)
    VesselMaterialRole.CLAY -> if (palette.isDark) Color(0xFF7D503C) else Color(0xFFA26549)
    VesselMaterialRole.METAL -> if (palette.isDark) Color(0xFF6B7472) else Color(0xFFC2C9C6)
    VesselMaterialRole.TEA_LIQUOR -> palette.secondaryAmber.copy(alpha = 0.86f)
    VesselMaterialRole.ACCENT -> palette.primaryContainer
}

private fun materialStrokeColor(role: VesselMaterialRole, palette: com.teago.ui.theme.TeaGoPalette): Color = when (role) {
    VesselMaterialRole.PORCELAIN -> palette.primary
    VesselMaterialRole.GLASS -> if (palette.isDark) Color(0xFFA4CDD1) else Color(0xFF4E787D)
    VesselMaterialRole.CLAY -> if (palette.isDark) Color(0xFFD0987E) else Color(0xFF633A27)
    VesselMaterialRole.METAL -> palette.textSecondary
    VesselMaterialRole.TEA_LIQUOR -> palette.secondary
    VesselMaterialRole.ACCENT -> palette.primary
}

private fun DrawScope.drawCallout3D(
    anchor: Offset,
    canvasCenter: Offset,
    label: String,
    isHighlight: Boolean,
    palette: com.teago.ui.theme.TeaGoPalette,
    textMeasurer: TextMeasurer,
    style: TextStyle,
) {
    val toRight = anchor.x >= canvasCenter.x
    val bendX = anchor.x + if (toRight) 22.dp.toPx() else -22.dp.toPx()
    val bendY = (anchor.y - 14.dp.toPx()).coerceIn(18.dp.toPx(), size.height - 26.dp.toPx())
    val lineColor = if (isHighlight) palette.primary else palette.outline
    drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = anchor)
    drawLine(color = lineColor, start = anchor, end = Offset(bendX, bendY), strokeWidth = 1.2.dp.toPx())

    val measured = textMeasurer.measure(label, style = style)
    val padH = 6.dp.toPx()
    val padV = 2.dp.toPx()
    val boxW = measured.size.width + padH * 2f
    val boxH = measured.size.height + padV * 2f
    val boxX = if (toRight) {
        bendX.coerceAtMost(size.width - boxW - 6.dp.toPx())
    } else {
        (bendX - boxW).coerceAtLeast(6.dp.toPx())
    }
    val boxY = (bendY - boxH / 2f).coerceIn(6.dp.toPx(), size.height - boxH - 6.dp.toPx())
    val bg = if (isHighlight) palette.primaryTint else palette.surfaceCard
    drawRoundRect(
        color = bg.copy(alpha = 0.94f),
        topLeft = Offset(boxX, boxY),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
    )
    drawRoundRect(
        color = lineColor.copy(alpha = 0.6f),
        topLeft = Offset(boxX, boxY),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
    drawText(measured, topLeft = Offset(boxX + padH, boxY + padV))
}

/**
 * 4 件平面/长条茶席工具的 2D 宣纸风矢量结构线稿（茶盘壶承、茶荷茶则、茶夹、茶针建水）。
 */
@Composable
fun TeaToolVectorDiagram(
    vesselId: String,
    onSwitchToTableMap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalTeaGoPalette.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = remember(palette.primary) {
        TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.primary)
    }

    Surface(
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .height(BEGINNER_STAGE_HEIGHT),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val primary = palette.primary
                val fillTint = palette.primaryTint
                val amber = palette.secondaryAmber
                val outline = palette.outline
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                when (vesselId) {
                    "tea_tray" -> {
                        // 干泡壶承 + 折叠茶巾
                        drawOval(
                            color = fillTint,
                            topLeft = Offset(cx - 88.dp.toPx(), cy - 36.dp.toPx()),
                            size = Size(138.dp.toPx(), 74.dp.toPx()),
                        )
                        drawOval(
                            color = primary,
                            topLeft = Offset(cx - 88.dp.toPx(), cy - 36.dp.toPx()),
                            size = Size(138.dp.toPx(), 74.dp.toPx()),
                            style = stroke,
                        )
                        drawOval(
                            color = outline.copy(alpha = 0.45f),
                            topLeft = Offset(cx - 72.dp.toPx(), cy - 24.dp.toPx()),
                            size = Size(106.dp.toPx(), 50.dp.toPx()),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                        // 右侧折叠茶巾
                        drawRoundRect(
                            color = palette.secondaryTint,
                            topLeft = Offset(cx + 66.dp.toPx(), cy - 26.dp.toPx()),
                            size = Size(52.dp.toPx(), 52.dp.toPx()),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                        )
                        drawRoundRect(
                            color = amber,
                            topLeft = Offset(cx + 66.dp.toPx(), cy - 26.dp.toPx()),
                            size = Size(52.dp.toPx(), 52.dp.toPx()),
                            cornerRadius = CornerRadius(8.dp.toPx()),
                            style = stroke,
                        )
                        drawTag(textMeasurer, "干泡壶承（垫盖碗）", Offset(cx - 64.dp.toPx(), cy - 62.dp.toPx()), labelStyle, palette)
                        drawTag(textMeasurer, "吸水茶巾", Offset(cx + 64.dp.toPx(), cy + 34.dp.toPx()), labelStyle, palette)
                    }

                    "tea_scoop" -> {
                        // 左：船形茶荷 + 干茶点；右：茶则
                        val scoop = Path().apply {
                            moveTo(cx - 102.dp.toPx(), cy + 4.dp.toPx())
                            quadraticTo(cx - 62.dp.toPx(), cy - 34.dp.toPx(), cx - 10.dp.toPx(), cy - 12.dp.toPx())
                            lineTo(cx - 22.dp.toPx(), cy + 28.dp.toPx())
                            quadraticTo(cx - 68.dp.toPx(), cy + 38.dp.toPx(), cx - 102.dp.toPx(), cy + 4.dp.toPx())
                            close()
                        }
                        drawPath(scoop, color = fillTint)
                        drawPath(scoop, color = primary, style = stroke)
                        // 干茶示意短线
                        for (i in 0..4) {
                            val ox = cx - 72.dp.toPx() + i * 9.dp.toPx()
                            val oy = cy + ((i % 2) * 6 - 3).dp.toPx()
                            drawLine(amber, Offset(ox, oy), Offset(ox + 8.dp.toPx(), oy + 3.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }
                        // 茶则长勺
                        drawLine(primary, Offset(cx + 24.dp.toPx(), cy + 26.dp.toPx()), Offset(cx + 98.dp.toPx(), cy - 26.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawOval(
                            color = fillTint,
                            topLeft = Offset(cx + 12.dp.toPx(), cy + 12.dp.toPx()),
                            size = Size(24.dp.toPx(), 18.dp.toPx()),
                        )
                        drawOval(
                            color = primary,
                            topLeft = Offset(cx + 12.dp.toPx(), cy + 12.dp.toPx()),
                            size = Size(24.dp.toPx(), 18.dp.toPx()),
                            style = stroke,
                        )
                        drawTag(textMeasurer, "茶荷（赏茶滑入盖碗）", Offset(cx - 108.dp.toPx(), cy - 58.dp.toPx()), labelStyle, palette)
                        drawTag(textMeasurer, "茶则（拨茶不沾手）", Offset(cx + 22.dp.toPx(), cy + 36.dp.toPx()), labelStyle, palette)
                    }

                    "tea_tongs" -> {
                        // V 形长茶夹
                        val tipLeft = Offset(cx - 96.dp.toPx(), cy - 8.dp.toPx())
                        val tipBottom = Offset(cx - 94.dp.toPx(), cy + 14.dp.toPx())
                        val pivot = Offset(cx + 98.dp.toPx(), cy - 12.dp.toPx())
                        drawLine(primary, pivot, tipLeft, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(primary, pivot, tipBottom, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(color = amber, radius = 14.dp.toPx(), center = Offset(cx - 110.dp.toPx(), cy + 4.dp.toPx()), style = Stroke(width = 1.6.dp.toPx()))
                        drawTag(textMeasurer, "前端夹热杯/茶渣", Offset(cx - 118.dp.toPx(), cy - 52.dp.toPx()), labelStyle, palette)
                        drawTag(textMeasurer, "尾端一体弹性", Offset(cx + 24.dp.toPx(), cy + 20.dp.toPx()), labelStyle, palette)
                    }

                    else -> { // tea_needle 茶针与建水
                        // 左侧茶针
                        drawRoundRect(
                            color = palette.secondaryTint,
                            topLeft = Offset(cx - 112.dp.toPx(), cy - 8.dp.toPx()),
                            size = Size(54.dp.toPx(), 16.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx()),
                        )
                        drawRoundRect(
                            color = amber,
                            topLeft = Offset(cx - 112.dp.toPx(), cy - 8.dp.toPx()),
                            size = Size(54.dp.toPx(), 16.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx()),
                            style = stroke,
                        )
                        drawLine(primary, Offset(cx - 58.dp.toPx(), cy), Offset(cx - 10.dp.toPx(), cy), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        // 右侧建水废水缸
                        val bowl = Path().apply {
                            moveTo(cx + 26.dp.toPx(), cy - 24.dp.toPx())
                            lineTo(cx + 108.dp.toPx(), cy - 24.dp.toPx())
                            lineTo(cx + 96.dp.toPx(), cy + 30.dp.toPx())
                            lineTo(cx + 38.dp.toPx(), cy + 30.dp.toPx())
                            close()
                        }
                        drawPath(bowl, color = fillTint)
                        drawPath(bowl, color = primary, style = stroke)
                        drawTag(textMeasurer, "茶针（侧面平撬茶饼）", Offset(cx - 118.dp.toPx(), cy - 54.dp.toPx()), labelStyle, palette)
                        drawTag(textMeasurer, "建水（倒洗杯废水）", Offset(cx + 22.dp.toPx(), cy + 40.dp.toPx()), labelStyle, palette)
                    }
                }
            }
            Surface(
                color = TeaGoColors.SurfaceCard.copy(alpha = 0.9f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TeaGoColors.Border),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                Text(
                    text = "茶席工具结构示意",
                    fontSize = 10.sp,
                    color = TeaGoColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (onSwitchToTableMap != null) {
                Surface(
                    color = TeaGoColors.PrimaryTint,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clickable(onClick = onSwitchToTableMap),
                ) {
                    Text(
                        text = "俯视茶席",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TeaGoColors.Primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTag(
    measurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    style: TextStyle,
    palette: com.teago.ui.theme.TeaGoPalette,
) {
    val m = measurer.measure(text, style = style)
    val ph = 6.dp.toPx()
    val pv = 2.dp.toPx()
    drawRoundRect(
        color = palette.surfaceCard.copy(alpha = 0.92f),
        topLeft = topLeft,
        size = Size(m.size.width + ph * 2, m.size.height + pv * 2),
        cornerRadius = CornerRadius(6.dp.toPx()),
    )
    drawRoundRect(
        color = palette.border,
        topLeft = topLeft,
        size = Size(m.size.width + ph * 2, m.size.height + pv * 2),
        cornerRadius = CornerRadius(6.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
    )
    drawText(m, topLeft = Offset(topLeft.x + ph, topLeft.y + pv))
}

private fun dotVec3(a: Vec3, b: Vec3): Float = a.x * b.x + a.y * b.y + a.z * b.z

private fun crossVec3(a: Vec3, b: Vec3): Vec3 = Vec3(
    x = a.y * b.z - a.z * b.y,
    y = a.z * b.x - a.x * b.z,
    z = a.x * b.y - a.y * b.x,
)

private fun normalizeVec3(v: Vec3): Vec3 {
    val len = sqrt(v.x * v.x + v.y * v.y + v.z * v.z)
    return if (len < 1e-6f) Vec3(0f, 0f, 1f) else Vec3(v.x / len, v.y / len, v.z / len)
}
