package com.home.dabingkitchenfresh.ui.rig

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.home.dabingkitchenfresh.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 原画 1024×1024 -> 裁剪框(226, 32, 612×612) -> 512×512 -> 骨骼逻辑空间严格换算常量
 */
internal object ChefRigMetrics {
    const val S_ORIG_TO_RIG: Float = 0.282f
    const val HEAD_DRAW_X: Float = (226f - 506f) * S_ORIG_TO_RIG
    const val HEAD_DRAW_Y: Float = (32f - 623f) * S_ORIG_TO_RIG
    const val HEAD_DRAW_SIZE: Float = 612f * S_ORIG_TO_RIG
    const val K_512: Float = HEAD_DRAW_SIZE / 512f

    const val EYE_PATCH_X: Float = 104f
    const val EYE_PATCH_Y: Float = 318f
    const val EYE_PATCH_W: Float = 254f
    const val EYE_PATCH_H: Float = 92f
    const val EYE_PATCH_MID: Float = 127f

    const val MOUTH_PATCH_X: Float = 166f
    const val MOUTH_PATCH_Y: Float = 396f
    const val MOUTH_PATCH_W: Float = 132f
    const val MOUTH_PATCH_H: Float = 84f

    const val LEFT_EYE_X: Float = (421f - 506f) * S_ORIG_TO_RIG
    const val LEFT_EYE_Y: Float = (470f - 623f) * S_ORIG_TO_RIG
    const val RIGHT_EYE_X: Float = (585f - 506f) * S_ORIG_TO_RIG
    const val RIGHT_EYE_Y: Float = (463f - 623f) * S_ORIG_TO_RIG

    const val MOUTH_X: Float = (501.5f - 506f) * S_ORIG_TO_RIG
    const val MOUTH_Y: Float = (545f - 623f) * S_ORIG_TO_RIG

    const val LEFT_CHEEK_X: Float = (408f - 506f) * S_ORIG_TO_RIG
    const val LEFT_CHEEK_Y: Float = (516f - 623f) * S_ORIG_TO_RIG
    const val RIGHT_CHEEK_X: Float = (594f - 506f) * S_ORIG_TO_RIG
    const val RIGHT_CHEEK_Y: Float = (510f - 623f) * S_ORIG_TO_RIG

    const val UPPER_ARM_LEN: Float = 26f
    const val FOREARM_LEN: Float = 25f
}

/**
 * 大饼小厨娘原画同源 ARGB 色彩常量与 Alpha 合成工具
 */
internal object ChefRigPalette {
    const val STROKE: Int = 0xFF3E1F15.toInt()
    const val LASH_STROKE: Int = 0xFF381910.toInt()
    const val MOUTH_STROKE: Int = 0xFF46261B.toInt()
    const val MOUTH_INSIDE: Int = 0xFF8A2E26.toInt()
    const val TONGUE: Int = 0xFFF68B7B.toInt()

    const val SKIN_LIGHT: Int = 0xFFFED4BC.toInt()
    const val SKIN_MID: Int = 0xFFF8C4AA.toInt()
    const val SKIN_NECK: Int = 0xFFDFA08C.toInt()
    const val SKIN_SHADOW: Int = 0xFFCA8674.toInt()

    const val HAIR_TOP: Int = 0xFFCC642D.toInt()
    const val HAIR_MID: Int = 0xFFAE4D2A.toInt()
    const val HAIR_DARK: Int = 0xFF7E301A.toInt()
    const val HAIR_DEEP: Int = 0xFF561E0E.toInt()

    const val SHIRT_LIGHT: Int = 0xFFFBF5EC.toInt()
    const val SHIRT_MID: Int = 0xFFEFE4D4.toInt()
    const val SHIRT_SHADOW: Int = 0xFFDBC6AF.toInt()

    const val APRON_LIGHT: Int = 0xFF466CB4.toInt()
    const val APRON_MID: Int = 0xFF305298.toInt()
    const val APRON_DARK: Int = 0xFF203A73.toInt()
    const val APRON_POCKET: Int = 0xFF3358A1.toInt()
    const val STITCH: Int = 0xFFF5F8FF.toInt()

    const val WOK_GOLD_TOP: Int = 0xFFFFE787.toInt()
    const val WOK_GOLD_MID: Int = 0xFFE6AA32.toInt()
    const val WOK_GOLD_DARK: Int = 0xFFB37412.toInt()
    const val WOK_GOLD_DEEP: Int = 0xFF8F590A.toInt()

    @Suppress("NOTHING_TO_INLINE")
    inline fun withAlpha(rgb24: Int, alpha: Float): Int {
        val a = (ChefRigMath.clampF(alpha, 0f, 1f) * 255f).roundToInt()
        return (a shl 24) or (rgb24 and 0x00FFFFFF)
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun alpha255(alpha: Double): Int =
        (ChefRigMath.clamp(alpha, 0.0, 1.0) * 255.0).roundToInt()
}

/**
 * 矢量食材种类枚举
 */
internal enum class ChefIngredientKind {
    TOMATO,
    SHRIMP,
    GREENS,
    EGG,
    MUSHROOM
}

/**
 * 手部姿态样式
 */
internal enum class CuteHandStyle {
    GRIP_WOK,
    PRESS_VEG,
    SALT_PINCH,
    ROUND
}

@Suppress("NOTHING_TO_INLINE")
internal inline fun Canvas.rotateRad(radians: Float) {
    rotate(Math.toDegrees(radians.toDouble()).toFloat())
}

@Suppress("NOTHING_TO_INLINE")
internal inline fun Canvas.rotateRad(radians: Double) {
    rotate(Math.toDegrees(radians).toFloat())
}

/**
 * 小米 18 Pro 120Hz 零 GC 渲染缓存池：
 * 预解码无损原画三件套 Bitmap，预创建全部复用 Paint、静态几何 Path、固定局部 Shader 与矩阵工作区。
 */
internal class ChefRigRenderCache(context: Context) {
    val headBitmap: Bitmap
    val eyePatchBitmap: Bitmap
    val mouthPatchBitmap: Bitmap

    init {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val res = context.resources
        headBitmap = BitmapFactory.decodeResource(res, R.drawable.chef_head, opts)
        eyePatchBitmap = BitmapFactory.decodeResource(res, R.drawable.chef_eye_patch, opts)
        mouthPatchBitmap = BitmapFactory.decodeResource(res, R.drawable.chef_mouth_patch, opts)
    }

    val bitmapPaint: Paint = Paint(
        Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG
    )

    val fillPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    val strokePaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    val dashPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    val textPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val emojiPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 16f
    }

    // 复用临时几何工作区（单线程主画布渲染零分配）
    val pathA: Path = Path()
    val pathB: Path = Path()
    val pathC: Path = Path()
    val rectF: RectF = RectF()
    val clipRectF: RectF = RectF()
    val fkMatrix: Matrix = Matrix()
    val shaderMatrix: Matrix = Matrix()
    val fkPts: FloatArray = FloatArray(2)

    // 预构建虚线样式
    val stitchDash: DashPathEffect = DashPathEffect(floatArrayOf(3.8f, 3.6f), 0f)
    val rainbowDash: DashPathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
    val orbitDash: DashPathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)

    // 预构建固定局部坐标系渐变 Shader
    val lidShader: LinearGradient = LinearGradient(
        -44f, -18f, 44f, 6f,
        intArrayOf(
            0xFFFFFFFF.toInt(),
            0xFFE4ECF5.toInt(),
            0xFFB2C2D4.toInt(),
            0xFF8FA3B8.toInt()
        ),
        floatArrayOf(0f, 0.45f, 0.85f, 1f),
        Shader.TileMode.CLAMP
    )

    val hairWaveShader: LinearGradient = LinearGradient(
        0f, -10f, 26f, 98f,
        intArrayOf(ChefRigPalette.HAIR_TOP, ChefRigPalette.HAIR_MID, ChefRigPalette.HAIR_DARK),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    val shirtShader: LinearGradient = LinearGradient(
        0f, -52f, 0f, -10f,
        intArrayOf(ChefRigPalette.SHIRT_LIGHT, ChefRigPalette.SHIRT_MID, ChefRigPalette.SHIRT_SHADOW),
        floatArrayOf(0f, 0.65f, 1f),
        Shader.TileMode.CLAMP
    )

    val apronShader: LinearGradient = LinearGradient(
        -26f, -50f, 28f, 52f,
        intArrayOf(ChefRigPalette.APRON_LIGHT, ChefRigPalette.APRON_MID, ChefRigPalette.APRON_DARK),
        floatArrayOf(0f, 0.60f, 1f),
        Shader.TileMode.CLAMP
    )

    val collarShader: LinearGradient = LinearGradient(
        0f, -54f, 24f, -34f,
        ChefRigPalette.SHIRT_LIGHT,
        ChefRigPalette.SHIRT_SHADOW,
        Shader.TileMode.CLAMP
    )

    val neckShader: LinearGradient = LinearGradient(
        0f, -62f, 0f, -46f,
        intArrayOf(ChefRigPalette.SKIN_SHADOW, ChefRigPalette.SKIN_NECK, ChefRigPalette.SKIN_MID),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP
    )

    val tomatoShader: RadialGradient = RadialGradient(
        -1.8f, -1.8f, 8.6f,
        intArrayOf(0xFFFF7A6B.toInt(), 0xFFE53528.toInt(), 0xFFB01D14.toInt()),
        floatArrayOf(0f, 0.58f, 1f),
        Shader.TileMode.CLAMP
    )

    val shrimpShader: LinearGradient = LinearGradient(
        -6f, -8f, 7f, 8f,
        intArrayOf(0xFFFFA372.toInt(), 0xFFFF6E4A.toInt(), 0xFFFFF0DC.toInt()),
        floatArrayOf(0f, 0.6f, 1f),
        Shader.TileMode.CLAMP
    )

    val greensShader: LinearGradient = LinearGradient(
        -7f, -7f, 7f, 6f,
        0xFF7CE065.toInt(),
        0xFF2E8F38.toInt(),
        Shader.TileMode.CLAMP
    )

    val eggShader: LinearGradient = LinearGradient(
        -6f, -6f, 6f, 6f,
        intArrayOf(0xFFFFF099.toInt(), 0xFFFFC93C.toInt(), 0xFFE09319.toInt()),
        floatArrayOf(0f, 0.7f, 1f),
        Shader.TileMode.CLAMP
    )

    val wokHandleShader: LinearGradient = LinearGradient(
        -22f, -5f, 24f, 6f,
        intArrayOf(ChefRigPalette.WOK_GOLD_TOP, ChefRigPalette.WOK_GOLD_MID, ChefRigPalette.WOK_GOLD_DARK),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP
    )

    val wokBodyBaseShader: LinearGradient = LinearGradient(
        -46f, 2f, 46f, 21f,
        intArrayOf(
            ChefRigPalette.WOK_GOLD_TOP,
            ChefRigPalette.WOK_GOLD_MID,
            ChefRigPalette.WOK_GOLD_DARK,
            ChefRigPalette.WOK_GOLD_DEEP
        ),
        floatArrayOf(0f, 0.35f, 0.80f, 1f),
        Shader.TileMode.CLAMP
    )

    val omeletShader: RadialGradient = RadialGradient(
        -3f, -1f, 38f,
        intArrayOf(0xFFFFF2B2.toInt(), 0xFFFFF2B2.toInt(), 0xFFF5B849.toInt(), 0xFFD18424.toInt()),
        floatArrayOf(0f, 4f / 38f, (4f + 0.7f * 34f) / 38f, 1f),
        Shader.TileMode.CLAMP
    )

    val bladeShader: LinearGradient = LinearGradient(
        5f, -6f, 38f, 18f,
        intArrayOf(0xFFFFFFFF.toInt(), 0xFFDCE5EE.toInt(), 0xFF9EB0C2.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    val spatulaShader: LinearGradient = LinearGradient(
        20f, -9f, 36f, 9f,
        0xFFFFFFFF.toInt(),
        0xFFB8C7D6.toInt(),
        Shader.TileMode.CLAMP
    )

    val armUpperShader: LinearGradient = LinearGradient(
        -8f, 0f, 8f, ChefRigMetrics.UPPER_ARM_LEN,
        ChefRigPalette.SHIRT_LIGHT,
        ChefRigPalette.SHIRT_SHADOW,
        Shader.TileMode.CLAMP
    )

    val counterLightShader: LinearGradient = LinearGradient(
        0f, 18f, 0f, 70f,
        intArrayOf(0xFFFFF8F0.toInt(), 0xFFF4E3D0.toInt(), 0xFFE5CDB4.toInt()),
        floatArrayOf(0f, 0.35f, 1f),
        Shader.TileMode.CLAMP
    )

    val counterDarkShader: LinearGradient = LinearGradient(
        0f, 18f, 0f, 70f,
        intArrayOf(0xFF4A3531.toInt(), 0xFF382623.toInt(), 0xFF291B19.toInt()),
        floatArrayOf(0f, 0.35f, 1f),
        Shader.TileMode.CLAMP
    )

    // 单位半径柔和径向光晕（通过 localMatrix 实时缩放平移实现 0 分配动态腮红/火光/锅底辉光）
    val blushUnitShader: RadialGradient = RadialGradient(
        0f, 0f, 12f,
        intArrayOf(0xFFFF6464.toInt(), 0x00FF6464),
        floatArrayOf(0.08f, 1f),
        Shader.TileMode.CLAMP
    )

    val warmApronUnitShader: RadialGradient = RadialGradient(
        -15f, 14f, 56f,
        intArrayOf(0xFFFFC45C.toInt(), 0x00FFA03C),
        floatArrayOf(0.07f, 1f),
        Shader.TileMode.CLAMP
    )

    val wokGlowUnitShader: RadialGradient = RadialGradient(
        0f, 0f, 68f,
        intArrayOf(0xFFFFE07A.toInt(), 0xFFFFE07A.toInt(), 0x7AFFBE4C, 0x00FFB43C),
        floatArrayOf(0f, 14f / 68f, (14f + 0.6f * 54f) / 68f, 1f),
        Shader.TileMode.CLAMP
    )

    val flameGlowUnitShader: RadialGradient = RadialGradient(
        0f, 0f, 1f,
        intArrayOf(0x8CFFAF37.toInt(), 0x00FF7814),
        floatArrayOf(0.08f, 1f),
        Shader.TileMode.CLAMP
    )

    val goldenRayBaseShader: LinearGradient = LinearGradient(
        0f, 0f, 0f, -148f,
        intArrayOf(0xF5FFEC78.toInt(), 0x73FFD25F, 0x00FFD25F),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    val slashNormalShader: LinearGradient = LinearGradient(
        18f, -24f, 48f, 24f,
        intArrayOf(0x00FFFFFF, 0xF2FFFCE1.toInt(), 0xE0FFD26E.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    val slashSakuraShader: LinearGradient = LinearGradient(
        18f, -24f, 48f, 24f,
        intArrayOf(0x00FFFFFF, 0xF5FFB6D4.toInt(), 0xE0FFD26E.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    val rainbowArcShader: LinearGradient = LinearGradient(
        -65f, -150f, 65f, -150f,
        intArrayOf(0xFFFF9EB5.toInt(), 0xFFFFE074.toInt(), 0xFF7CE6B8.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP
    )

    // 舞台背景径向渐变按视口尺寸缓存
    private var cachedBgW: Float = -1f
    private var cachedBgH: Float = -1f
    private var cachedBgScale: Float = -1f
    private var cachedBgDark: Boolean = false
    private var cachedBgShader: RadialGradient? = null

    fun obtainStageBgShader(vw: Float, vh: Float, cx: Float, baseY: Float, stageScale: Float, isDark: Boolean): RadialGradient {
        val existing = cachedBgShader
        if (existing != null &&
            abs(vw - cachedBgW) < 0.5f &&
            abs(vh - cachedBgH) < 0.5f &&
            abs(stageScale - cachedBgScale) < 0.002f &&
            isDark == cachedBgDark
        ) {
            return existing
        }
        val endR = max(28f, max(vw, vh) * 0.76f)
        val startFrac = ((24f * stageScale) / endR).coerceIn(0f, 0.25f)
        val colors = if (isDark) {
            intArrayOf(
                0xFF462936.toInt(),
                0xFF462936.toInt(),
                0xFF2E1B24.toInt(),
                0xFF1D1218.toInt()
            )
        } else {
            intArrayOf(
                0xFFFFF8FA.toInt(),
                0xFFFFF8FA.toInt(),
                0xFFFFE1E9.toInt(),
                0xFFFFC7D4.toInt()
            )
        }
        val midStop = startFrac + (if (isDark) 0.55f else 0.58f) * (1f - startFrac)
        val built = RadialGradient(
            cx,
            baseY - 58f * stageScale,
            endR,
            colors,
            floatArrayOf(0f, startFrac, midStop, 1f),
            Shader.TileMode.CLAMP
        )
        cachedBgW = vw
        cachedBgH = vh
        cachedBgScale = stageScale
        cachedBgDark = isDark
        cachedBgShader = built
        return built
    }

    // 预构建静态几何轮廓 Path（零逐帧重建）
    val cuteHeartPath: Path = Path().apply {
        moveTo(0f, 4f)
        cubicTo(-1f, -3f, -10f, -4f, -10f, 3f)
        cubicTo(-10f, 9f, -2f, 12f, 0f, 15f)
        cubicTo(2f, 12f, 10f, 9f, 10f, 3f)
        cubicTo(10f, -4f, 1f, -3f, 0f, 4f)
        close()
    }

    val potLidDomePath: Path = Path().apply {
        moveTo(-45f, 2f)
        cubicTo(-40f, -24f, 40f, -24f, 45f, 2f)
        quadTo(0f, 10f, -45f, 2f)
        close()
    }

    val hairWavePath: Path = Path().apply {
        moveTo(-14f, -14f)
        cubicTo(18f, -14f, 34f, 6f, 28f, 28f)
        quadTo(37f, 32f, 40f, 26f)
        quadTo(38f, 39f, 29f, 43f)
        cubicTo(40f, 56f, 38f, 76f, 24f, 86f)
        quadTo(32f, 90f, 35f, 85f)
        quadTo(30f, 98f, 18f, 99f)
        cubicTo(8f, 104f, -8f, 98f, -16f, 84f)
        cubicTo(-20f, 56f, -18f, 20f, -14f, -14f)
        close()
    }

    val hairStrandPath: Path = Path().apply {
        moveTo(8f, 18f)
        cubicTo(20f, 36f, 8f, 56f, 17f, 78f)
    }

    val shirtPath: Path = Path().apply {
        moveTo(-34f, -42f)
        quadTo(-30f, -54f, -12f, -54f)
        lineTo(12f, -54f)
        quadTo(30f, -54f, 34f, -42f)
        lineTo(35f, -14f)
        lineTo(-35f, -14f)
        close()
    }

    val apronPath: Path = Path().apply {
        moveTo(-26f, -53f)
        lineTo(-16f, -53f)
        lineTo(-14f, -34f)
        quadTo(0f, -32f, 14f, -34f)
        lineTo(16f, -53f)
        lineTo(26f, -53f)
        lineTo(24f, -26f)
        quadTo(34f, 8f, 41f, 50f)
        quadTo(0f, 56f, -41f, 50f)
        quadTo(-34f, 8f, -24f, -26f)
        close()
    }

    val pocketPath: Path = Path().apply {
        moveTo(-21f, 6f)
        quadTo(0f, 9f, 21f, 6f)
        lineTo(23f, 30f)
        quadTo(23f, 40f, 11f, 41f)
        quadTo(0f, 42f, -11f, 41f)
        quadTo(-23f, 40f, -23f, 30f)
        close()
    }

    val stitchPath: Path = Path().apply {
        moveTo(-21.5f, -50f)
        lineTo(-19.5f, -30f)
        quadTo(0f, -28f, 19.5f, -30f)
        lineTo(21.5f, -50f)

        moveTo(-21.5f, -23f)
        quadTo(-30f, 10f, -36f, 46f)
        moveTo(21.5f, -23f)
        quadTo(30f, 10f, 36f, 46f)

        moveTo(-18f, 10f)
        quadTo(0f, 12.5f, 18f, 10f)
        moveTo(-19f, 13f)
        lineTo(-19.5f, 29f)
        quadTo(-19f, 36.5f, 0f, 37.5f)
        quadTo(19f, 36.5f, 19.5f, 29f)
        lineTo(19f, 13f)
    }

    val collarPath: Path = Path().apply {
        moveTo(0f, -49f)
        cubicTo(9f, -56f, 26f, -54f, 27f, -43f)
        cubicTo(27f, -34f, 10f, -31f, 1.5f, -41f)
        close()
    }

    val collarRufflePath: Path = Path().apply {
        moveTo(4f, -43f)
        cubicTo(11f, -36f, 22.5f, -37f, 23f, -44f)
    }

    val neckPath: Path = Path().apply {
        moveTo(-9.5f, -62f)
        lineTo(9.5f, -62f)
        lineTo(10.5f, -48f)
        quadTo(0f, -43f, -10.5f, -48f)
        close()
    }

    val neckSidesPath: Path = Path().apply {
        moveTo(-9.5f, -60f)
        lineTo(-10.2f, -48f)
        moveTo(9.5f, -60f)
        lineTo(10.2f, -48f)
    }

    val cleaverBladePath: Path = Path().apply {
        moveTo(5f, -5.5f)
        lineTo(39f, -3.5f)
        quadTo(41f, 8f, 37f, 16.5f)
        quadTo(20f, 18.5f, 5f, 14.5f)
        close()
    }

    val cleaverGlintPath: Path = Path().apply {
        moveTo(13f, -3f)
        lineTo(20f, -2.5f)
        lineTo(14f, 14f)
        lineTo(8f, 13.5f)
        close()
    }

    val slashCrescentPath: Path = Path().apply {
        moveTo(22f, -26f)
        cubicTo(54f, -14f, 58f, 12f, 36f, 26f)
        cubicTo(46f, 10f, 42f, -10f, 22f, -26f)
        close()
    }

    val spatulaHeadPath: Path = Path().apply {
        moveTo(20f, -4.5f)
        lineTo(35f, -9.5f)
        quadTo(38f, 0f, 35f, 9.5f)
        lineTo(20f, 4.5f)
        close()
    }

    val sweatDropPath: Path = Path().apply {
        moveTo(0f, -6.5f)
        cubicTo(4.5f, -0.5f, 4.5f, 4.5f, 0f, 4.5f)
        cubicTo(-4.5f, 4.5f, -4.5f, -0.5f, 0f, -6.5f)
        close()
    }

    val tomatoCalyxPath: Path = Path().apply {
        moveTo(0f, -5f)
        lineTo(-4f, -8f)
        lineTo(-1f, -6.8f)
        lineTo(0f, -9.5f)
        lineTo(1.2f, -6.8f)
        lineTo(4.2f, -8f)
        close()
    }

    val shrimpBodyPath: Path = Path().apply {
        moveTo(-6f, -3f)
        cubicTo(-2f, -10f, 8f, -7f, 7f, 2f)
        cubicTo(6f, 8f, -2f, 9f, -5f, 5f)
        cubicTo(-2f, 4f, 2f, 3f, 2f, -1f)
        cubicTo(2f, -3f, -2f, -3f, -6f, -3f)
        close()
    }

    val shrimpStripesPath: Path = Path().apply {
        moveTo(0f, -6f)
        lineTo(1f, -2f)
        moveTo(5f, -2f)
        lineTo(2.5f, 0f)
    }

    val greensLeafPath: Path = Path().apply {
        moveTo(-7f, 4f)
        cubicTo(-9f, -4f, -1f, -9f, 7f, -5f)
        cubicTo(9f, 2f, 2f, 8f, -7f, 4f)
        close()
    }

    val greensVeinPath: Path = Path().apply {
        moveTo(-5f, 3f)
        quadTo(0f, -1f, 5f, -4f)
    }

    val eggPiecePath: Path = Path().apply {
        moveTo(-7f, 1f)
        cubicTo(-8f, -5f, -2f, -7f, 2f, -5f)
        cubicTo(7f, -6f, 9f, 0f, 6f, 4f)
        cubicTo(3f, 7f, -5f, 6f, -7f, 1f)
        close()
    }

    val mushroomCapPath: Path = Path().apply {
        moveTo(-8f, 2f)
        cubicTo(-8f, -6f, 8f, -6f, 8f, 2f)
        close()
    }

    val mushroomCrossPath: Path = Path().apply {
        moveTo(-3f, -2.5f)
        lineTo(3f, -1f)
        moveTo(2.5f, -3f)
        lineTo(-2.5f, -0.8f)
    }
}

/**
 * 大饼小厨娘角色部件与矢量图元绘制器（基于原生 android.graphics.Canvas，全程零对象分配）
 */
internal object ChefRigDrawHelpers {

    private enum class EyeLashMode {
        SQUINT,
        UP,
        DOWN
    }

    fun fillAndStrokeOval(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        rotRad: Float = 0f,
        fillColor: Int? = null,
        fillShader: Shader? = null,
        strokeColor: Int? = null,
        strokeWidth: Float = 2f
    ) {
        val needRotate = abs(rotRad) > 1e-4f
        if (needRotate) {
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotateRad(rotRad)
            cache.rectF.set(-rx, -ry, rx, ry)
        } else {
            cache.rectF.set(cx - rx, cy - ry, cx + rx, cy + ry)
        }

        if (fillShader != null) {
            cache.fillPaint.shader = fillShader
            cache.fillPaint.alpha = 255
            canvas.drawOval(cache.rectF, cache.fillPaint)
            cache.fillPaint.shader = null
        } else if (fillColor != null) {
            cache.fillPaint.shader = null
            cache.fillPaint.color = fillColor
            canvas.drawOval(cache.rectF, cache.fillPaint)
        }

        if (strokeColor != null && strokeWidth > 0f) {
            cache.strokePaint.shader = null
            cache.strokePaint.color = strokeColor
            cache.strokePaint.strokeWidth = strokeWidth
            canvas.drawOval(cache.rectF, cache.strokePaint)
        }

        if (needRotate) {
            canvas.restore()
        }
    }

    fun buildPartialArcPath(
        out: Path,
        cx: Float,
        cy: Float,
        r: Float,
        startAngle: Float,
        endAngle: Float,
        segments: Int = 18
    ) {
        out.reset()
        val count = max(4, segments)
        val startD = startAngle.toDouble()
        val spanD = (endAngle - startAngle).toDouble()
        for (i in 0..count) {
            val u = i.toDouble() / count.toDouble()
            val a = startD + spanD * u
            val px = cx + cos(a).toFloat() * r
            val py = cy + sin(a).toFloat() * r
            if (i == 0) out.moveTo(px, py) else out.lineTo(px, py)
        }
    }

    fun drawCenteredText(
        canvas: Canvas,
        text: String,
        cx: Float,
        cy: Float,
        paint: Paint
    ) {
        val fm = paint.fontMetrics
        val baselineY = cy - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, cx, baselineY, paint)
    }

    fun drawEmoji(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        emoji: String,
        x: Float,
        y: Float,
        rotRad: Float,
        scale: Float = 1f,
        alpha: Int = 255
    ) {
        canvas.save()
        canvas.translate(x, y)
        if (abs(rotRad) > 1e-4f) canvas.rotateRad(rotRad)
        if (abs(scale - 1f) > 1e-4f) canvas.scale(scale, scale)
        cache.emojiPaint.alpha = alpha
        drawCenteredText(canvas, emoji, 0f, 0f, cache.emojiPaint)
        canvas.restore()
    }

    fun drawFourPointStar(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        x: Float,
        y: Float,
        r: Float,
        rotRad: Float,
        fillColor: Int,
        strokeColor: Int? = null,
        lineWidth: Float = 1.4f
    ) {
        if (r <= 0.2f) return
        canvas.save()
        canvas.translate(x, y)
        if (abs(rotRad) > 1e-4f) canvas.rotateRad(rotRad)

        val p = cache.pathA
        p.reset()
        val ctrlR = r * 0.28f * 0.65f
        for (i in 0 until 4) {
            val a0 = i.toDouble() * (PI * 0.5)
            val a1 = a0 + (PI * 0.25)
            val aNext = a0 + (PI * 0.5)
            val p0x = cos(a0).toFloat() * r
            val p0y = sin(a0).toFloat() * r
            val cx = cos(a1).toFloat() * ctrlR
            val cy = sin(a1).toFloat() * ctrlR
            val p1x = cos(aNext).toFloat() * r
            val p1y = sin(aNext).toFloat() * r
            if (i == 0) p.moveTo(p0x, p0y) else p.lineTo(p0x, p0y)
            p.quadTo(cx, cy, p1x, p1y)
        }
        p.close()

        cache.fillPaint.shader = null
        cache.fillPaint.color = fillColor
        canvas.drawPath(p, cache.fillPaint)

        if (strokeColor != null && lineWidth > 0f) {
            cache.strokePaint.shader = null
            cache.strokePaint.color = strokeColor
            cache.strokePaint.strokeWidth = lineWidth
            canvas.drawPath(p, cache.strokePaint)
        }
        canvas.restore()
    }

    fun drawCuteHeart(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        x: Float,
        y: Float,
        size: Float,
        rotRad: Float,
        fillColor: Int,
        strokeColor: Int? = null
    ) {
        if (size <= 0.2f) return
        canvas.save()
        canvas.translate(x, y)
        if (abs(rotRad) > 1e-4f) canvas.rotateRad(rotRad)
        val s = size / 12f
        canvas.scale(s, s)

        cache.fillPaint.shader = null
        cache.fillPaint.color = fillColor
        canvas.drawPath(cache.cuteHeartPath, cache.fillPaint)

        if (strokeColor != null) {
            cache.strokePaint.shader = null
            cache.strokePaint.color = strokeColor
            cache.strokePaint.strokeWidth = 1.8f
            canvas.drawPath(cache.cuteHeartPath, cache.strokePaint)
        }
        canvas.restore()
    }

    fun drawRoundedFiveStar(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        x: Float,
        y: Float,
        outerR: Float,
        innerR: Float,
        rotRad: Float,
        fillColor: Int
    ) {
        canvas.save()
        canvas.translate(x, y)
        if (abs(rotRad) > 1e-4f) canvas.rotateRad(rotRad)

        val p = cache.pathA
        p.reset()
        var firstMidX = 0f
        var firstMidY = 0f

        for (i in 0 until 10) {
            val rCurr = if (i % 2 == 0) outerR else innerR
            val rNext = if ((i + 1) % 2 == 0) outerR else innerR
            val aCurr = -(PI * 0.5) + i.toDouble() * (PI / 5.0)
            val aNext = -(PI * 0.5) + ((i + 1) % 10).toDouble() * (PI / 5.0)

            val currX = cos(aCurr).toFloat() * rCurr
            val currY = sin(aCurr).toFloat() * rCurr
            val nextX = cos(aNext).toFloat() * rNext
            val nextY = sin(aNext).toFloat() * rNext
            val midX = (currX + nextX) * 0.5f
            val midY = (currY + nextY) * 0.5f

            if (i == 0) {
                val rPrev = innerR
                val aPrev = -(PI * 0.5) + 9.0 * (PI / 5.0)
                val prevX = cos(aPrev).toFloat() * rPrev
                val prevY = sin(aPrev).toFloat() * rPrev
                firstMidX = (prevX + currX) * 0.5f
                firstMidY = (prevY + currY) * 0.5f
                p.moveTo(firstMidX, firstMidY)
            }
            p.quadTo(currX, currY, midX, midY)
        }
        p.close()

        cache.fillPaint.shader = null
        cache.fillPaint.color = fillColor
        canvas.drawPath(p, cache.fillPaint)

        cache.strokePaint.shader = null
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2f
        canvas.drawPath(p, cache.strokePaint)

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = -outerR * 0.22f,
            cy = -outerR * 0.22f,
            rx = outerR * 0.16f,
            ry = outerR * 0.10f,
            rotRad = -0.5f,
            fillColor = 0xBFFFFFFF.toInt()
        )
        canvas.restore()
    }

    fun drawSilverPotLid(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        x: Float,
        y: Float,
        rotRad: Float,
        scale: Float = 1f
    ) {
        canvas.save()
        canvas.translate(x, y)
        if (abs(rotRad) > 1e-4f) canvas.rotateRad(rotRad)
        if (abs(scale - 1f) > 1e-4f) canvas.scale(scale, scale)

        cache.fillPaint.shader = cache.lidShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(cache.potLidDomePath, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.4f
        canvas.drawPath(cache.potLidDomePath, cache.strokePaint)

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = -14f,
            cy = -9f,
            rx = 13f,
            ry = 3.8f,
            rotRad = -0.25f,
            fillColor = 0xB8FFFFFF.toInt()
        )

        cache.fillPaint.color = 0xFFFFD454.toInt()
        canvas.drawCircle(0f, -21f, 6.2f, cache.fillPaint)
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.1f
        canvas.drawCircle(0f, -21f, 6.2f, cache.strokePaint)

        canvas.restore()
    }

    // =========================================================================
    // Live2D 100% 原画头雕 + 7眼×7嘴 + 6通道连续情绪贴纸
    // =========================================================================

    fun drawLive2DOriginalHead(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        canvas.save()
        canvas.translate(0f, (pose.hatSpringY * 0.32).toFloat())
        canvas.rotateRad(pose.hatSpringRot * 0.26)
        canvas.scale(
            (1.0 + pose.hatSpringSquash * 0.55).toFloat(),
            (1.0 - pose.hatSpringSquash * 0.72).toFloat()
        )

        // 1) 原画头雕无损挂载于 (506, 623) 脖子枢轴
        cache.rectF.set(
            ChefRigMetrics.HEAD_DRAW_X,
            ChefRigMetrics.HEAD_DRAW_Y,
            ChefRigMetrics.HEAD_DRAW_X + ChefRigMetrics.HEAD_DRAW_SIZE,
            ChefRigMetrics.HEAD_DRAW_Y + ChefRigMetrics.HEAD_DRAW_SIZE
        )
        cache.bitmapPaint.alpha = 255
        canvas.drawBitmap(cache.headBitmap, null, cache.rectF, cache.bitmapPaint)

        // 2) blushBoost：蜜桃粉腮红平滑加深
        val blushAmt = ChefRigMath.clamp(pose.emotionFx.blushBoost, 0.0, 1.0)
        if (blushAmt > 0.02) {
            val alphaInt = ChefRigPalette.alpha255(blushAmt * 0.55)
            drawCheekBlush(canvas, cache, ChefRigMetrics.LEFT_CHEEK_X, ChefRigMetrics.LEFT_CHEEK_Y, alphaInt)
            drawCheekBlush(canvas, cache, ChefRigMetrics.RIGHT_CHEEK_X, ChefRigMetrics.RIGHT_CHEEK_Y, alphaInt)
        }

        // 3) Live2D 7 态眼部 + 左右独立裁剪 chef_eye_patch
        drawEyes(canvas, cache, pose)

        // 4) Live2D 7 态嘴部 + 无痕 chef_mouth_patch（ORIG_LAUGH 零遮挡）
        drawMouth(canvas, cache, pose)

        // 5) 6 通道连续情绪贴纸与吹气流线
        drawHeadEmotionStickers(canvas, cache, pose)

        canvas.restore()
    }

    private fun drawCheekBlush(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        cx: Float,
        cy: Float,
        alphaInt: Int
    ) {
        cache.shaderMatrix.reset()
        cache.shaderMatrix.postTranslate(cx, cy)
        cache.blushUnitShader.setLocalMatrix(cache.shaderMatrix)
        cache.fillPaint.shader = cache.blushUnitShader
        cache.fillPaint.alpha = alphaInt
        cache.rectF.set(cx - 12f, cy - 7.6f, cx + 12f, cy + 7.6f)
        canvas.drawOval(cache.rectF, cache.fillPaint)
        cache.fillPaint.shader = null
        cache.fillPaint.alpha = 255
    }

    private fun drawEyes(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        val es = pose.eyeStyle
        val blinkAmt = ChefRigMath.clamp(pose.blink, 0.0, 1.0)
        val coverLeft = es == ChefEyeStyle.HAPPY_ARC ||
            es == ChefEyeStyle.WINK_L ||
            es == ChefEyeStyle.TIGHT_SQUINT ||
            blinkAmt > 0.12
        val coverRight = es == ChefEyeStyle.HAPPY_ARC ||
            es == ChefEyeStyle.WINK_R ||
            es == ChefEyeStyle.TIGHT_SQUINT ||
            (es != ChefEyeStyle.WINK_L && blinkAmt > 0.12)

        if (coverLeft || coverRight) {
            val dstBaseX = ChefRigMetrics.HEAD_DRAW_X + ChefRigMetrics.EYE_PATCH_X * ChefRigMetrics.K_512
            val dstBaseY = ChefRigMetrics.HEAD_DRAW_Y + ChefRigMetrics.EYE_PATCH_Y * ChefRigMetrics.K_512
            val fullW = ChefRigMetrics.EYE_PATCH_W * ChefRigMetrics.K_512
            val dstH = ChefRigMetrics.EYE_PATCH_H * ChefRigMetrics.K_512
            val leftW = ChefRigMetrics.EYE_PATCH_MID * ChefRigMetrics.K_512
            val rightW = (ChefRigMetrics.EYE_PATCH_W - ChefRigMetrics.EYE_PATCH_MID) * ChefRigMetrics.K_512

            if (coverLeft) {
                val isFull = es == ChefEyeStyle.HAPPY_ARC ||
                    es == ChefEyeStyle.WINK_L ||
                    es == ChefEyeStyle.TIGHT_SQUINT
                val alpha = if (isFull) {
                    255
                } else {
                    ChefRigPalette.alpha255(
                        ChefRigMath.smoothstep(ChefRigMath.invLerp(0.12, 0.55, blinkAmt))
                    )
                }
                val lashMode = when {
                    es == ChefEyeStyle.TIGHT_SQUINT -> EyeLashMode.SQUINT
                    es == ChefEyeStyle.HAPPY_ARC || es == ChefEyeStyle.WINK_L -> EyeLashMode.UP
                    else -> EyeLashMode.DOWN
                }
                if (alpha > 2) {
                    val saved = if (alpha < 252) {
                        canvas.saveLayerAlpha(
                            dstBaseX - 18f,
                            dstBaseY - 18f,
                            dstBaseX + leftW + 18f,
                            dstBaseY + dstH + 18f,
                            alpha
                        )
                    } else {
                        canvas.save()
                    }
                    canvas.save()
                    canvas.clipRect(dstBaseX, dstBaseY, dstBaseX + leftW, dstBaseY + dstH)
                    cache.rectF.set(dstBaseX, dstBaseY, dstBaseX + fullW, dstBaseY + dstH)
                    cache.bitmapPaint.alpha = 255
                    canvas.drawBitmap(cache.eyePatchBitmap, null, cache.rectF, cache.bitmapPaint)
                    canvas.restore()

                    drawEyeLashOverlay(
                        canvas = canvas,
                        cache = cache,
                        eyeX = ChefRigMetrics.LEFT_EYE_X,
                        eyeY = ChefRigMetrics.LEFT_EYE_Y,
                        side = -1f,
                        mode = lashMode
                    )
                    canvas.restoreToCount(saved)
                }
            }

            if (coverRight) {
                val isFull = es == ChefEyeStyle.HAPPY_ARC ||
                    es == ChefEyeStyle.WINK_R ||
                    es == ChefEyeStyle.TIGHT_SQUINT
                val alpha = if (isFull) {
                    255
                } else {
                    ChefRigPalette.alpha255(
                        ChefRigMath.smoothstep(ChefRigMath.invLerp(0.12, 0.55, blinkAmt))
                    )
                }
                val lashMode = when {
                    es == ChefEyeStyle.TIGHT_SQUINT -> EyeLashMode.SQUINT
                    es == ChefEyeStyle.HAPPY_ARC || es == ChefEyeStyle.WINK_R -> EyeLashMode.UP
                    else -> EyeLashMode.DOWN
                }
                if (alpha > 2) {
                    val saved = if (alpha < 252) {
                        canvas.saveLayerAlpha(
                            dstBaseX + leftW - 18f,
                            dstBaseY - 18f,
                            dstBaseX + leftW + rightW + 18f,
                            dstBaseY + dstH + 18f,
                            alpha
                        )
                    } else {
                        canvas.save()
                    }
                    canvas.save()
                    canvas.clipRect(dstBaseX + leftW, dstBaseY, dstBaseX + leftW + rightW, dstBaseY + dstH)
                    cache.rectF.set(dstBaseX, dstBaseY, dstBaseX + fullW, dstBaseY + dstH)
                    cache.bitmapPaint.alpha = 255
                    canvas.drawBitmap(cache.eyePatchBitmap, null, cache.rectF, cache.bitmapPaint)
                    canvas.restore()

                    drawEyeLashOverlay(
                        canvas = canvas,
                        cache = cache,
                        eyeX = ChefRigMetrics.RIGHT_EYE_X,
                        eyeY = ChefRigMetrics.RIGHT_EYE_Y,
                        side = 1f,
                        mode = lashMode
                    )
                    canvas.restoreToCount(saved)
                }
            }
        }

        if (es != ChefEyeStyle.HAPPY_ARC && es != ChefEyeStyle.TIGHT_SQUINT && blinkAmt < 0.35) {
            val gx = (ChefRigMath.clamp(pose.lookX, -1.0, 1.0) * 1.15).toFloat()
            val gy = (ChefRigMath.clamp(pose.lookY, -1.0, 1.0) * 1.15).toFloat()

            if (es == ChefEyeStyle.STARRY) {
                val pulse = (0.88 + 0.24 * sin(pose.t * 16.0)).toFloat()
                val rot = (pose.t * 2.0).toFloat()
                if (es != ChefEyeStyle.WINK_L) {
                    drawFourPointStar(
                        canvas = canvas,
                        cache = cache,
                        x = ChefRigMetrics.LEFT_EYE_X + 0.6f + gx,
                        y = ChefRigMetrics.LEFT_EYE_Y + 0.5f + gy,
                        r = 4.8f * pulse,
                        rotRad = rot,
                        fillColor = 0xFFFFF199.toInt(),
                        strokeColor = 0xFF8C4318.toInt(),
                        lineWidth = 0.7f
                    )
                }
                if (es != ChefEyeStyle.WINK_R) {
                    drawFourPointStar(
                        canvas = canvas,
                        cache = cache,
                        x = ChefRigMetrics.RIGHT_EYE_X - 0.4f + gx,
                        y = ChefRigMetrics.RIGHT_EYE_Y + 0.5f + gy,
                        r = 4.8f * pulse,
                        rotRad = rot,
                        fillColor = 0xFFFFF199.toInt(),
                        strokeColor = 0xFF8C4318.toInt(),
                        lineWidth = 0.7f
                    )
                }
            } else if (es == ChefEyeStyle.WIDE_SPARKLE) {
                cache.fillPaint.shader = null
                cache.fillPaint.color = 0xFFFFFFFF.toInt()
                if (es != ChefEyeStyle.WINK_L) {
                    canvas.drawCircle(
                        ChefRigMetrics.LEFT_EYE_X - 1.8f + gx,
                        ChefRigMetrics.LEFT_EYE_Y - 2f + gy,
                        2.3f,
                        cache.fillPaint
                    )
                    canvas.drawCircle(
                        ChefRigMetrics.LEFT_EYE_X + 2.2f + gx,
                        ChefRigMetrics.LEFT_EYE_Y + 1.8f + gy,
                        1.35f,
                        cache.fillPaint
                    )
                }
                if (es != ChefEyeStyle.WINK_R) {
                    canvas.drawCircle(
                        ChefRigMetrics.RIGHT_EYE_X - 1.8f + gx,
                        ChefRigMetrics.RIGHT_EYE_Y - 2f + gy,
                        2.3f,
                        cache.fillPaint
                    )
                    canvas.drawCircle(
                        ChefRigMetrics.RIGHT_EYE_X + 2.2f + gx,
                        ChefRigMetrics.RIGHT_EYE_Y + 1.8f + gy,
                        1.35f,
                        cache.fillPaint
                    )
                }
            }
        }
    }

    private fun drawEyeLashOverlay(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        eyeX: Float,
        eyeY: Float,
        side: Float,
        mode: EyeLashMode
    ) {
        canvas.save()
        canvas.translate(eyeX, eyeY)
        val p = cache.pathA
        p.reset()

        cache.strokePaint.shader = null
        cache.strokePaint.color = ChefRigPalette.LASH_STROKE
        cache.strokePaint.strokeWidth = 2.35f

        if (mode == EyeLashMode.SQUINT) {
            if (side < 0f) {
                p.moveTo(-7.8f, -3.8f)
                p.lineTo(5.2f, 0.5f)
                p.lineTo(-7.8f, 4.6f)
            } else {
                p.moveTo(7.8f, -3.8f)
                p.lineTo(-5.2f, 0.5f)
                p.lineTo(7.8f, 4.6f)
            }
            canvas.drawPath(p, cache.strokePaint)
        } else {
            val upward = mode == EyeLashMode.UP
            if (upward) {
                p.moveTo(-9f, 1.8f)
                p.quadTo(0f, -5.2f, 9f, 1.8f)
            } else {
                p.moveTo(-9f, -0.6f)
                p.quadTo(0f, 4.2f, 9f, -0.6f)
            }
            canvas.drawPath(p, cache.strokePaint)

            val ox = side * 8.4f
            val oy = if (upward) 1.5f else -0.4f
            cache.strokePaint.strokeWidth = 1.75f
            canvas.drawLine(ox, oy, ox + side * 2.8f, oy - 1.9f, cache.strokePaint)
        }
        canvas.restore()
    }

    private fun drawMouth(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        val ms = pose.mouthStyle
        if (ms == ChefMouthStyle.ORIG_LAUGH) return

        val mx = ChefRigMetrics.HEAD_DRAW_X + ChefRigMetrics.MOUTH_PATCH_X * ChefRigMetrics.K_512
        val my = ChefRigMetrics.HEAD_DRAW_Y + ChefRigMetrics.MOUTH_PATCH_Y * ChefRigMetrics.K_512
        val mw = ChefRigMetrics.MOUTH_PATCH_W * ChefRigMetrics.K_512
        val mh = ChefRigMetrics.MOUTH_PATCH_H * ChefRigMetrics.K_512
        cache.rectF.set(mx, my, mx + mw, my + mh)
        cache.bitmapPaint.alpha = 255
        canvas.drawBitmap(cache.mouthPatchBitmap, null, cache.rectF, cache.bitmapPaint)

        canvas.save()
        canvas.translate(ChefRigMetrics.MOUTH_X, ChefRigMetrics.MOUTH_Y)
        val mScale = ChefRigMath.clamp(pose.mouthScale, 0.5, 1.5).toFloat()
        if (abs(mScale - 1f) > 1e-3f) {
            canvas.scale(mScale, mScale)
        }

        val p = cache.pathA
        p.reset()
        cache.strokePaint.shader = null
        cache.strokePaint.color = ChefRigPalette.MOUTH_STROKE
        cache.strokePaint.strokeWidth = 2.05f

        when (ms) {
            ChefMouthStyle.ORIG_LAUGH -> Unit

            ChefMouthStyle.FOCUS_LINE -> {
                p.moveTo(-5.4f, 1.4f)
                p.quadTo(0f, -1f, 5.4f, 1.4f)
                canvas.drawPath(p, cache.strokePaint)
            }

            ChefMouthStyle.CAT_SMIRK -> {
                p.moveTo(-7.6f, -0.4f)
                p.quadTo(-3.8f, 4f, 0f, 0.3f)
                p.quadTo(3.8f, 4f, 7.6f, -0.4f)
                canvas.drawPath(p, cache.strokePaint)
            }

            ChefMouthStyle.WOW_O -> {
                cache.rectF.set(-4.3f, 1.4f - 5.3f, 4.3f, 1.4f + 5.3f)
                p.addOval(cache.rectF, Path.Direction.CW)

                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.MOUTH_INSIDE
                canvas.drawPath(p, cache.fillPaint)

                canvas.save()
                canvas.clipPath(p)
                cache.fillPaint.color = ChefRigPalette.TONGUE
                canvas.drawCircle(0f, 4.8f, 3.9f, cache.fillPaint)
                canvas.restore()

                canvas.drawPath(p, cache.strokePaint)
            }

            ChefMouthStyle.PUFF_BLOW -> {
                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.withAlpha(0xFFA292, 0.48f)
                canvas.drawCircle(6.5f, 0.8f, 4.8f, cache.fillPaint)

                p.moveTo(1.8f, -2.6f)
                p.quadTo(-3.2f, -0.8f, 0.6f, 0.8f)
                p.quadTo(-3.6f, 2.5f, 1.6f, 4.2f)
                canvas.drawPath(p, cache.strokePaint)
            }

            ChefMouthStyle.CHEW_YUM -> {
                val chew = sin(pose.t * 26.0).toFloat()
                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.withAlpha(0xFF968A, 0.56f)
                canvas.drawCircle(-8.2f, 0.5f + chew * 0.8f, 5.6f, cache.fillPaint)

                p.moveTo(-6.8f, 0.6f - chew * 0.9f)
                p.quadTo(-2.5f, 3.8f + chew * 1.1f, 1.2f, 0.6f)
                p.quadTo(4.5f, 3.4f - chew * 0.9f, 7.2f, -0.2f)
                canvas.drawPath(p, cache.strokePaint)

                buildPartialArcPath(
                    out = cache.pathB,
                    cx = -7.2f,
                    cy = 0.5f,
                    r = 3.2f,
                    startAngle = 2.2f,
                    endAngle = 4.1f,
                    segments = 12
                )
                cache.strokePaint.strokeWidth = 1.6f
                canvas.drawPath(cache.pathB, cache.strokePaint)
            }

            ChefMouthStyle.HAPPY_D -> {
                p.moveTo(-7.4f, -0.8f)
                p.lineTo(7.4f, -0.8f)
                p.cubicTo(7f, 6.8f, -7f, 6.8f, -7.4f, -0.8f)
                p.close()
                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.TONGUE
                canvas.drawPath(p, cache.fillPaint)
                canvas.drawPath(p, cache.strokePaint)
            }
        }
        canvas.restore()
    }

    private fun drawHeadEmotionStickers(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        val efx = pose.emotionFx
        val blowAmt = ChefRigMath.clamp(
            max(efx.blowAir, if (pose.mouthStyle == ChefMouthStyle.PUFF_BLOW) 0.72 else 0.0),
            0.0,
            1.0
        )
        if (blowAmt > 0.03) {
            canvas.save()
            canvas.translate(ChefRigMetrics.MOUTH_X, ChefRigMetrics.MOUTH_Y)
            val puffShift = ChefRigMath.positiveMod(pose.t * 30.0, 11.0).toFloat()
            val air = cache.pathA
            air.reset()
            air.moveTo(-4f - puffShift, -0.6f)
            air.quadTo(-11f - puffShift, -4f, -16f - puffShift, -1.2f)
            air.moveTo(-4f - puffShift * 0.75f, 2.4f)
            air.quadTo(-10f - puffShift * 0.75f, 5.8f, -15f - puffShift * 0.75f, 3.2f)

            cache.strokePaint.shader = null
            cache.strokePaint.color = ChefRigPalette.withAlpha(0xFFFFFF, (blowAmt * 0.85).toFloat())
            cache.strokePaint.strokeWidth = 1.8f
            canvas.drawPath(air, cache.strokePaint)
            canvas.restore()
        }

        if (efx.sweatDrop > 0.03) {
            val alpha = ChefRigPalette.alpha255(efx.sweatDrop)
            val dropY = (-62.0 + ChefRigMath.positiveMod(pose.t * 14.0, 7.0)).toFloat()
            val saved = canvas.saveLayerAlpha(20f, dropY - 10f, 42f, dropY + 10f, alpha)
            canvas.translate(31f, dropY)
            cache.fillPaint.shader = null
            cache.fillPaint.color = 0xFF7CE0FF.toInt()
            canvas.drawPath(cache.sweatDropPath, cache.fillPaint)
            cache.strokePaint.shader = null
            cache.strokePaint.color = ChefRigPalette.STROKE
            cache.strokePaint.strokeWidth = 1.4f
            canvas.drawPath(cache.sweatDropPath, cache.strokePaint)
            canvas.restoreToCount(saved)
        }

        if (efx.musicNotes > 0.03) {
            val alpha = ChefRigMath.clamp(efx.musicNotes, 0.0, 1.0).toFloat()
            val bob = (sin(pose.t * 10.0) * 3.0).toFloat()

            cache.textPaint.textSize = 15f
            cache.textPaint.color = ChefRigPalette.withAlpha(0xFF6B9D, alpha)
            drawCenteredText(canvas, "♪", -50f, -68f + bob, cache.textPaint)

            cache.textPaint.textSize = 12f
            cache.textPaint.color = ChefRigPalette.withAlpha(0xFFB830, alpha)
            drawCenteredText(canvas, "♫", -37f, -77f + bob * 0.5f, cache.textPaint)
        }

        if (efx.loveHearts > 0.03) {
            val alpha = ChefRigPalette.alpha255(efx.loveHearts)
            val floatY = ChefRigMath.positiveMod(pose.t * 18.0, 14.0).toFloat()
            val floatY2 = ChefRigMath.positiveMod(pose.t * 18.0 + 7.0, 14.0).toFloat()
            val saved = canvas.saveLayerAlpha(-68f, -82f, 68f, -40f, alpha)
            drawCuteHeart(
                canvas = canvas,
                cache = cache,
                x = -52f,
                y = -56f - floatY * 0.6f,
                size = 8.8f,
                rotRad = -0.2f,
                fillColor = 0xFFFF6B95.toInt(),
                strokeColor = ChefRigPalette.STROKE
            )
            drawCuteHeart(
                canvas = canvas,
                cache = cache,
                x = 52f,
                y = -62f - floatY2 * 0.6f,
                size = 7.8f,
                rotRad = 0.22f,
                fillColor = 0xFFFF8FA8.toInt(),
                strokeColor = ChefRigPalette.STROKE
            )
            canvas.restoreToCount(saved)
        }

        if (efx.confidentSpark > 0.03) {
            val alpha = ChefRigPalette.alpha255(efx.confidentSpark)
            val pulse = (0.85 + 0.25 * sin(pose.t * 18.0)).toFloat()
            val saved = canvas.saveLayerAlpha(-62f, -70f, 62f, -34f, alpha)
            drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = -46f,
                y = -48f,
                r = 7.8f * pulse,
                rotRad = 0f,
                fillColor = 0xFFFFE770.toInt(),
                strokeColor = 0xFFB57B14.toInt(),
                lineWidth = 1.1f
            )
            drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = 47f,
                y = -54f,
                r = 6.2f * pulse,
                rotRad = 0.4f,
                fillColor = 0xFFFFF5B0.toInt()
            )
            canvas.restoreToCount(saved)
        }
    }

    // =========================================================================
    // 动态弹簧后发、荷叶边娃娃领衬衫与车缝线围裙躯干
    // =========================================================================

    fun drawLowerBackHairWave(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        side: Float
    ) {
        canvas.save()
        canvas.scale(side, 1f)

        cache.fillPaint.shader = cache.hairWaveShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(cache.hairWavePath, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.6f
        canvas.drawPath(cache.hairWavePath, cache.strokePaint)

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = 19f,
            cy = 56f,
            rx = 5.5f,
            ry = 12f,
            rotRad = -0.15f,
            fillColor = 0x7AF59C58
        )

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 1.65f
        canvas.drawPath(cache.hairStrandPath, cache.strokePaint)

        canvas.restore()
    }

    fun drawTorso(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        // 后颈深棕底发阴影
        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = 0f,
            cy = -58f,
            rx = 36f,
            ry = 22f,
            fillColor = ChefRigPalette.HAIR_DEEP
        )

        // 奶油白打底衬衫
        cache.fillPaint.shader = cache.shirtShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(cache.shirtPath, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.6f
        canvas.drawPath(cache.shirtPath, cache.strokePaint)

        // 钴蓝背带主围裙
        cache.fillPaint.shader = cache.apronShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(cache.apronPath, cache.fillPaint)
        cache.fillPaint.shader = null

        if (pose.flameLevel > 0.05 || pose.wokGlow > 0.30) {
            val glowStrength = ChefRigMath.clamp(pose.flameLevel * 0.24 + pose.wokGlow * 0.14, 0.0, 0.30)
            cache.fillPaint.shader = cache.warmApronUnitShader
            cache.fillPaint.alpha = ChefRigPalette.alpha255(glowStrength)
            canvas.drawPath(cache.apronPath, cache.fillPaint)
            cache.fillPaint.shader = null
            cache.fillPaint.alpha = 255
        }
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.6f
        canvas.drawPath(cache.apronPath, cache.strokePaint)

        // 前腹大贴袋
        cache.fillPaint.color = ChefRigPalette.APRON_POCKET
        canvas.drawPath(cache.pocketPath, cache.fillPaint)
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.2f
        canvas.drawPath(cache.pocketPath, cache.strokePaint)

        // 白色虚线精致车缝明线
        cache.dashPaint.pathEffect = cache.stitchDash
        cache.dashPaint.color = ChefRigPalette.STITCH
        cache.dashPaint.strokeWidth = 1.55f
        canvas.drawPath(cache.stitchPath, cache.dashPaint)
        cache.dashPaint.pathEffect = null

        // 对称荷叶边娃娃领
        for (sIdx in 0..1) {
            val s = if (sIdx == 0) -1f else 1f
            canvas.save()
            canvas.scale(s, 1f)
            cache.fillPaint.shader = cache.collarShader
            cache.fillPaint.alpha = 255
            canvas.drawPath(cache.collarPath, cache.fillPaint)
            cache.fillPaint.shader = null

            cache.strokePaint.color = ChefRigPalette.STROKE
            cache.strokePaint.strokeWidth = 2.4f
            canvas.drawPath(cache.collarPath, cache.strokePaint)

            cache.strokePaint.color = 0xFF8C6754.toInt()
            cache.strokePaint.strokeWidth = 1.3f
            canvas.drawPath(cache.collarRufflePath, cache.strokePaint)
            canvas.restore()
        }

        // 纤细脖颈与原画头雕无缝衔接
        cache.fillPaint.shader = cache.neckShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(cache.neckPath, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.3f
        canvas.drawPath(cache.neckSidesPath, cache.strokePaint)
    }

    // =========================================================================
    // 鲜蔬食材图元、发光金锅、手持厨具与三关节双臂
    // =========================================================================

    fun drawIngredientItem(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        kind: ChefIngredientKind,
        x: Float,
        y: Float,
        rotRad: Float,
        scale: Float = 1f
    ) {
        canvas.save()
        canvas.translate(x, y)
        if (abs(rotRad) > 1e-4f) canvas.rotateRad(rotRad)
        if (abs(scale - 1f) > 1e-4f) canvas.scale(scale, scale)

        when (kind) {
            ChefIngredientKind.TOMATO -> {
                cache.fillPaint.shader = cache.tomatoShader
                cache.fillPaint.alpha = 255
                canvas.drawCircle(0f, 0.5f, 7.2f, cache.fillPaint)
                cache.fillPaint.shader = null

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 1.8f
                canvas.drawCircle(0f, 0.5f, 7.2f, cache.strokePaint)

                fillAndStrokeOval(
                    canvas = canvas,
                    cache = cache,
                    cx = -2.6f,
                    cy = -2.2f,
                    rx = 2.1f,
                    ry = 1.2f,
                    rotRad = -0.6f,
                    fillColor = 0xD1FFFFFF.toInt()
                )

                cache.fillPaint.color = 0xFF47A447.toInt()
                canvas.drawPath(cache.tomatoCalyxPath, cache.fillPaint)
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 1.3f
                canvas.drawPath(cache.tomatoCalyxPath, cache.strokePaint)
            }

            ChefIngredientKind.SHRIMP -> {
                cache.fillPaint.shader = cache.shrimpShader
                cache.fillPaint.alpha = 255
                canvas.drawPath(cache.shrimpBodyPath, cache.fillPaint)
                cache.fillPaint.shader = null

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 1.7f
                canvas.drawPath(cache.shrimpBodyPath, cache.strokePaint)

                cache.strokePaint.color = 0xFFE0482D.toInt()
                cache.strokePaint.strokeWidth = 1.3f
                canvas.drawPath(cache.shrimpStripesPath, cache.strokePaint)
            }

            ChefIngredientKind.GREENS -> {
                cache.fillPaint.shader = cache.greensShader
                cache.fillPaint.alpha = 255
                canvas.drawPath(cache.greensLeafPath, cache.fillPaint)
                cache.fillPaint.shader = null

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 1.7f
                canvas.drawPath(cache.greensLeafPath, cache.strokePaint)

                cache.strokePaint.color = 0xFFB8F7A0.toInt()
                cache.strokePaint.strokeWidth = 1.3f
                canvas.drawPath(cache.greensVeinPath, cache.strokePaint)
            }

            ChefIngredientKind.EGG -> {
                cache.fillPaint.shader = cache.eggShader
                cache.fillPaint.alpha = 255
                canvas.drawPath(cache.eggPiecePath, cache.fillPaint)
                cache.fillPaint.shader = null

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 1.7f
                canvas.drawPath(cache.eggPiecePath, cache.strokePaint)
            }

            ChefIngredientKind.MUSHROOM -> {
                cache.rectF.set(-2.5f, 1f, 2.5f, 6.5f)
                cache.fillPaint.shader = null
                cache.fillPaint.color = 0xFFF5E6D3.toInt()
                canvas.drawRoundRect(cache.rectF, 2f, 2f, cache.fillPaint)
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 1.6f
                canvas.drawRoundRect(cache.rectF, 2f, 2f, cache.strokePaint)

                cache.fillPaint.color = 0xFF9E542E.toInt()
                canvas.drawPath(cache.mushroomCapPath, cache.fillPaint)
                canvas.drawPath(cache.mushroomCapPath, cache.strokePaint)

                cache.strokePaint.color = 0xFFF7DFC6.toInt()
                cache.strokePaint.strokeWidth = 1.4f
                canvas.drawPath(cache.mushroomCrossPath, cache.strokePaint)
            }
        }
        canvas.restore()
    }

    fun drawGoldenWok(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        emojis: List<String>
    ) {
        val xp = pose.extraProp
        val burstAmt = ChefRigMath.clamp(xp.goldenBurst, 0.0, 1.0)
        val lidSeated = xp.lidProgress > 0.45 && xp.lidLift < 0.15
        val slideX = pose.wokSlideX.toFloat()
        val panX = -60f + slideX
        val panY = 2f

        // 掀盖瞬间万丈神仙金光柱
        if (burstAmt > 0.02) {
            val ray = cache.pathA
            ray.reset()
            ray.moveTo(panX - 38f, panY)
            ray.lineTo(panX - 70f, panY - 148f)
            ray.lineTo(panX + 70f, panY - 148f)
            ray.lineTo(panX + 38f, panY)
            ray.close()

            cache.shaderMatrix.reset()
            cache.shaderMatrix.postTranslate(panX, panY)
            cache.goldenRayBaseShader.setLocalMatrix(cache.shaderMatrix)
            cache.fillPaint.shader = cache.goldenRayBaseShader
            cache.fillPaint.alpha = ChefRigPalette.alpha255(burstAmt * 0.76)
            canvas.drawPath(ray, cache.fillPaint)
            cache.fillPaint.shader = null
            cache.fillPaint.alpha = 255
        }

        // 暖金锅底辉光
        if (pose.wokGlow > 0.05) {
            val g = ChefRigMath.clamp(pose.wokGlow, 0.0, 1.2)
            cache.shaderMatrix.reset()
            cache.shaderMatrix.postTranslate(panX, panY + 5f)
            cache.wokGlowUnitShader.setLocalMatrix(cache.shaderMatrix)
            cache.fillPaint.shader = cache.wokGlowUnitShader
            cache.fillPaint.alpha = ChefRigPalette.alpha255(0.46 * g)
            cache.rectF.set(panX - 68f, panY + 5f - 30f, panX + 68f, panY + 5f + 30f)
            canvas.drawOval(cache.rectF, cache.fillPaint)
            cache.fillPaint.shader = null
            cache.fillPaint.alpha = 255
        }

        // 金锅手柄与樱粉挂孔
        val handle = cache.pathA
        handle.reset()
        handle.moveTo(-22f + slideX, -4.5f)
        handle.lineTo(21f, -4.2f)
        handle.quadTo(26.5f, -4f, 26.5f, 0.5f)
        handle.quadTo(26.5f, 5f, 21f, 5.2f)
        handle.lineTo(-22f + slideX, 5.8f)
        handle.close()

        cache.fillPaint.shader = cache.wokHandleShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(handle, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.4f
        canvas.drawPath(handle, cache.strokePaint)

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = 20.5f,
            cy = 0.5f,
            rx = 2.8f,
            ry = 1.9f,
            fillColor = 0xFFFFE3EC.toInt(),
            strokeColor = ChefRigPalette.STROKE,
            strokeWidth = 1.6f
        )

        // 黄金锅体与高光
        val body = cache.pathA
        body.reset()
        body.moveTo(panX - 46f, panY)
        body.cubicTo(panX - 43f, panY + 20f, panX + 43f, panY + 20f, panX + 46f, panY)
        body.close()

        cache.shaderMatrix.reset()
        cache.shaderMatrix.postTranslate(panX, 0f)
        cache.wokBodyBaseShader.setLocalMatrix(cache.shaderMatrix)
        cache.fillPaint.shader = cache.wokBodyBaseShader
        cache.fillPaint.alpha = 255
        canvas.drawPath(body, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.6f
        canvas.drawPath(body, cache.strokePaint)

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = panX - 20f,
            cy = panY + 9.5f,
            rx = 12f,
            ry = 2.5f,
            rotRad = 0.12f,
            fillColor = 0x8CFFFCDC.toInt()
        )

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = panX,
            cy = panY,
            rx = 46f,
            ry = 13.5f,
            fillColor = 0xFFF7C95C.toInt(),
            strokeColor = ChefRigPalette.STROKE,
            strokeWidth = 2.5f
        )

        fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = panX,
            cy = panY + 1.2f,
            rx = 41f,
            ry = 10.8f,
            fillColor = 0xFFBD7C1A.toInt()
        )

        // 锅内黄金滑蛋与佳肴
        if (pose.dishProgress > 0.10 && !lidSeated) {
            val s = ChefRigMath.clamp(pose.dishProgress, 0.3, 1.0).toFloat()
            canvas.save()
            canvas.translate(panX, panY + 1.8f)
            canvas.scale(s, s)

            fillAndStrokeOval(
                canvas = canvas,
                cache = cache,
                cx = 0f,
                cy = 0f,
                rx = 37f,
                ry = 9.2f,
                fillShader = cache.omeletShader,
                strokeColor = ChefRigPalette.STROKE,
                strokeWidth = 1.8f
            )

            val isAirborne = (pose.tossU in 0.08..0.88) || (pose.juggleU in 0.08..0.88)
            val inPanAlpha = if (isAirborne) 64 else 255
            val saved = if (inPanAlpha < 255) {
                canvas.saveLayerAlpha(-40f, -20f, 40f, 20f, inPanAlpha)
            } else {
                canvas.save()
            }

            drawIngredientItem(canvas, cache, ChefIngredientKind.TOMATO, -17f, -2.5f, -0.15f, 0.72f)
            drawIngredientItem(canvas, cache, ChefIngredientKind.TOMATO, 18f, 0.8f, 0.20f, 0.66f)
            drawIngredientItem(canvas, cache, ChefIngredientKind.TOMATO, 3f, -4.2f, 0.05f, 0.86f)
            drawIngredientItem(canvas, cache, ChefIngredientKind.GREENS, -6f, -1.2f, -0.35f, 0.68f)
            drawIngredientItem(canvas, cache, ChefIngredientKind.GREENS, 4f, 1.5f, 0.45f, 0.62f)

            if (emojis.isNotEmpty()) {
                drawEmoji(canvas, cache, emojis[0], -10f, -3f, -0.12f, 0.68f)
                if (emojis.size > 1) {
                    drawEmoji(canvas, cache, emojis[1], 12f, -2.2f, 0.16f, 0.66f)
                }
            }

            canvas.restoreToCount(saved)
            canvas.restore()
        }
    }

    fun drawHeldTool(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        val xp = pose.extraProp
        when (pose.toolType) {
            ChefToolType.NONE -> return

            ChefToolType.CLEAVER -> {
                cache.rectF.set(-14f, -3.5f, 2f, 3.5f)
                cache.fillPaint.shader = null
                cache.fillPaint.color = 0xFF8B4A24.toInt()
                canvas.drawRoundRect(cache.rectF, 3f, 3f, cache.fillPaint)
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(cache.rectF, 3f, 3f, cache.strokePaint)

                cache.rectF.set(1f, -4.2f, 5f, 4.2f)
                cache.fillPaint.color = 0xFFEAB344.toInt()
                canvas.drawRect(cache.rectF, cache.fillPaint)
                canvas.drawRect(cache.rectF, cache.strokePaint)

                cache.fillPaint.shader = cache.bladeShader
                cache.fillPaint.alpha = 255
                canvas.drawPath(cache.cleaverBladePath, cache.fillPaint)
                cache.fillPaint.shader = null

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2.2f
                canvas.drawPath(cache.cleaverBladePath, cache.strokePaint)

                cache.fillPaint.color = 0xD9FFFFFF.toInt()
                canvas.drawPath(cache.cleaverGlintPath, cache.fillPaint)

                val slashA = max(pose.slashAlpha, xp.whirlwindSlash * 0.85)
                if (slashA > 0.05) {
                    val alpha = ChefRigMath.clamp(slashA, 0.0, 1.0) * 0.88
                    val isSakura = xp.airChopProgress > 0.01
                    val shader = if (isSakura) cache.slashSakuraShader else cache.slashNormalShader

                    cache.fillPaint.shader = shader
                    cache.fillPaint.alpha = ChefRigPalette.alpha255(alpha)
                    canvas.drawPath(cache.slashCrescentPath, cache.fillPaint)

                    if (xp.whirlwindSlash > 0.25) {
                        val fanAlpha = ChefRigPalette.alpha255(
                            ChefRigMath.clamp(xp.whirlwindSlash, 0.0, 1.0) * 0.65 * alpha
                        )
                        cache.fillPaint.alpha = fanAlpha
                        canvas.save()
                        canvas.rotateRad(-0.42f)
                        canvas.drawPath(cache.slashCrescentPath, cache.fillPaint)
                        canvas.rotateRad(0.80f)
                        canvas.drawPath(cache.slashCrescentPath, cache.fillPaint)
                        canvas.restore()
                    }
                    cache.fillPaint.shader = null
                    cache.fillPaint.alpha = 255
                }
            }

            ChefToolType.SPATULA -> {
                cache.rectF.set(-13f, -3f, 5f, 3f)
                cache.fillPaint.shader = null
                cache.fillPaint.color = 0xFFB86B35.toInt()
                canvas.drawRoundRect(cache.rectF, 3f, 3f, cache.fillPaint)
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(cache.rectF, 3f, 3f, cache.strokePaint)

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 4.2f
                canvas.drawLine(5f, 0f, 21f, 0f, cache.strokePaint)
                cache.strokePaint.color = 0xFFE6EEF5.toInt()
                cache.strokePaint.strokeWidth = 2f
                canvas.drawLine(5f, 0f, 21f, 0f, cache.strokePaint)

                cache.fillPaint.shader = cache.spatulaShader
                cache.fillPaint.alpha = 255
                canvas.drawPath(cache.spatulaHeadPath, cache.fillPaint)
                cache.fillPaint.shader = null

                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2.1f
                canvas.drawPath(cache.spatulaHeadPath, cache.strokePaint)

                val scoopAmt = ChefRigMath.clamp(xp.tasteScoop, 0.0, 1.0)
                if (scoopAmt > 0.03) {
                    val sc = (0.25 + 0.45 * scoopAmt).toFloat()
                    drawIngredientItem(canvas, cache, ChefIngredientKind.EGG, 28f, -1.5f, 0.1f, sc)
                    drawIngredientItem(canvas, cache, ChefIngredientKind.TOMATO, 30f, -3.5f, 0f, sc * 0.9f)

                    val wisp = cache.pathA
                    wisp.reset()
                    wisp.moveTo(29f, -9f)
                    wisp.quadTo(26f, -15f, 31f, -21f)
                    cache.strokePaint.color = ChefRigPalette.withAlpha(0xFFFFFF, (0.75 * scoopAmt).toFloat())
                    cache.strokePaint.strokeWidth = 2f
                    canvas.drawPath(wisp, cache.strokePaint)
                }

                if (pose.spatulaTrail > 0.05) {
                    val trailAlpha = (ChefRigMath.clamp(pose.spatulaTrail, 0.0, 1.0) * 0.85).toFloat()
                    buildPartialArcPath(
                        out = cache.pathB,
                        cx = 16f,
                        cy = 0f,
                        r = 26f,
                        startAngle = -0.95f,
                        endAngle = 0.95f,
                        segments = 18
                    )
                    cache.strokePaint.color = ChefRigPalette.withAlpha(0xFFD86B, trailAlpha)
                    cache.strokePaint.strokeWidth = 4.5f
                    canvas.drawPath(cache.pathB, cache.strokePaint)

                    drawFourPointStar(
                        canvas = canvas,
                        cache = cache,
                        x = 40f,
                        y = -10f,
                        r = 6.5f,
                        rotRad = (pose.t * 6.0).toFloat(),
                        fillColor = ChefRigPalette.withAlpha(0xFFF3A8, trailAlpha)
                    )
                }
            }
        }
    }

    fun drawArmUpperAndCuff(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        length: Float
    ) {
        cache.rectF.set(-8.5f, -5f, 8.5f, length + 4f)
        cache.fillPaint.shader = cache.armUpperShader
        cache.fillPaint.alpha = 255
        canvas.drawRoundRect(cache.rectF, 8.5f, 8.5f, cache.fillPaint)
        cache.fillPaint.shader = null

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(cache.rectF, 8.5f, 8.5f, cache.strokePaint)
    }

    fun drawForearmWithRolledCuff(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        length: Float
    ) {
        cache.rectF.set(-6.8f, -2f, 6.8f, length + 3f)
        cache.fillPaint.shader = null
        cache.fillPaint.color = ChefRigPalette.SKIN_MID
        canvas.drawRoundRect(cache.rectF, 6.8f, 6.8f, cache.fillPaint)

        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.4f
        canvas.drawRoundRect(cache.rectF, 6.8f, 6.8f, cache.strokePaint)

        cache.rectF.set(-10.2f, -5.5f, 10.2f, 4f)
        cache.fillPaint.color = ChefRigPalette.SHIRT_LIGHT
        canvas.drawRoundRect(cache.rectF, 4.8f, 4.8f, cache.fillPaint)
        canvas.drawRoundRect(cache.rectF, 4.8f, 4.8f, cache.strokePaint)
    }

    fun drawCuteHand(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        style: CuteHandStyle
    ) {
        when (style) {
            CuteHandStyle.GRIP_WOK -> {
                fillAndStrokeOval(
                    canvas = canvas,
                    cache = cache,
                    cx = 0f,
                    cy = -1.5f,
                    rx = 9.2f,
                    ry = 7.2f,
                    rotRad = -0.1f,
                    fillColor = ChefRigPalette.SKIN_LIGHT,
                    strokeColor = ChefRigPalette.STROKE,
                    strokeWidth = 2.2f
                )
                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.SKIN_LIGHT
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2.2f
                for (i in 0 until 3) {
                    val fx = -5.2f + i * 4.6f
                    cache.rectF.set(fx - 2.3f, 0.5f, fx + 2.3f, 7.3f)
                    canvas.drawRoundRect(cache.rectF, 2.2f, 2.2f, cache.fillPaint)
                    canvas.drawRoundRect(cache.rectF, 2.2f, 2.2f, cache.strokePaint)
                }
            }

            CuteHandStyle.PRESS_VEG -> {
                fillAndStrokeOval(
                    canvas = canvas,
                    cache = cache,
                    cx = 0f,
                    cy = 2f,
                    rx = 9.5f,
                    ry = 6.5f,
                    rotRad = 0.15f,
                    fillColor = ChefRigPalette.SKIN_LIGHT,
                    strokeColor = ChefRigPalette.STROKE,
                    strokeWidth = 2.2f
                )
            }

            CuteHandStyle.SALT_PINCH -> {
                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.SKIN_LIGHT
                canvas.drawCircle(0f, 0f, 7.5f, cache.fillPaint)
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(0f, 0f, 7.5f, cache.strokePaint)

                fillAndStrokeOval(
                    canvas = canvas,
                    cache = cache,
                    cx = 5.5f,
                    cy = 4.2f,
                    rx = 3.8f,
                    ry = 2.2f,
                    rotRad = 0.4f,
                    fillColor = ChefRigPalette.SKIN_LIGHT,
                    strokeColor = ChefRigPalette.STROKE,
                    strokeWidth = 2.2f
                )
                fillAndStrokeOval(
                    canvas = canvas,
                    cache = cache,
                    cx = 6.2f,
                    cy = -2f,
                    rx = 3.6f,
                    ry = 2f,
                    rotRad = -0.3f,
                    fillColor = ChefRigPalette.SKIN_LIGHT,
                    strokeColor = ChefRigPalette.STROKE,
                    strokeWidth = 2.2f
                )
            }

            CuteHandStyle.ROUND -> {
                cache.fillPaint.shader = null
                cache.fillPaint.color = ChefRigPalette.SKIN_LIGHT
                canvas.drawCircle(0f, 0.5f, 8.2f, cache.fillPaint)
                cache.strokePaint.color = ChefRigPalette.STROKE
                cache.strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(0f, 0.5f, 8.2f, cache.strokePaint)

                buildPartialArcPath(
                    out = cache.pathB,
                    cx = 2.5f,
                    cy = -1f,
                    r = 3.8f,
                    startAngle = -0.8f,
                    endAngle = 1.6f,
                    segments = 12
                )
                cache.strokePaint.strokeWidth = 1.6f
                canvas.drawPath(cache.pathB, cache.strokePaint)
            }
        }
    }
}
