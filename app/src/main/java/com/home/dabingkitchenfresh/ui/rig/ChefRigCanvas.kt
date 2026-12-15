package com.home.dabingkitchenfresh.ui.rig

import android.graphics.Canvas
import android.graphics.Path
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 「大饼小厨娘」小米 18 Pro 60/120Hz 原生骨骼渲染画布（支持 5 版做菜 × 5 版开屏）。
 *
 * 采用 Compose `Canvas` + Android `nativeCanvas` 硬件加速直绘，配合 [ChefRigRenderCache]
 * 缓存无损 Bitmap、Paint、Shader 与静态几何 Path，实现 120Hz 全程零 GC 抖动。
 */
@Composable
fun ChefRigCanvas(
    variant: ChefRigVariant,
    elapsed: Float,
    isDarkMode: Boolean,
    showBubbleAndTitle: Boolean = true,
    customIngredientEmojis: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderCache = remember(context) { ChefRigRenderCache(context) }

    val cleanedEmojis = remember(customIngredientEmojis) {
        if (customIngredientEmojis.isEmpty()) {
            emptyList()
        } else {
            buildList {
                for (raw in customIngredientEmojis) {
                    val trimmed = raw.trim()
                    if (trimmed.isNotEmpty()) {
                        add(trimmed)
                        if (size >= 6) break
                    }
                }
            }
        }
    }

    ComposeCanvas(
        modifier = modifier.semantics {
            contentDescription = "大饼小厨娘动画：${variant.title}"
        }
    ) {
        val pose = ChefSpringSolver.evaluatePose(variant = variant, time = elapsed.toDouble())
        val densityScale = density.coerceAtLeast(1f)
        val vwDp = max(1f, size.width / densityScale)
        val vhDp = max(1f, size.height / densityScale)

        val native = drawContext.canvas.nativeCanvas
        val rootSave = native.save()
        // 将画布统一归一至逻辑 dp 空间，使 512×512 高清切片与线宽在小米 18 Pro 屏幕上与蓝本 1:1 物理等比
        native.scale(densityScale, densityScale)

        ChefRigSceneRenderer.renderScene(
            canvas = native,
            cache = renderCache,
            vw = vwDp,
            vh = vhDp,
            pose = pose,
            isDark = isDarkMode,
            showBubbleAndTitle = showBubbleAndTitle,
            emojis = cleanedEmojis
        )

        native.restoreToCount(rootSave)
    }
}

/**
 * 14 关节 + 10 通道舞台主合成渲染器
 */
private object ChefRigSceneRenderer {

    // 预分配的静态舞台粒子与食材轨迹参数表，避免 120Hz 逐帧绘制触发临时对象 GC
    private class PetalSpec(
        val seedX: Double,
        val seedY: Double,
        val size: Float,
        val speed: Double,
        val phase: Double
    )

    private class TossSpec(
        val kind: ChefIngredientKind,
        val dx0: Double,
        val dx1: Double,
        val arc: Double,
        val h: Double,
        val spin: Double,
        val s: Float
    )

    private class JuggleSpec(
        val kind: ChefIngredientKind,
        val delay: Double,
        val span: Double,
        val peakX: Double,
        val peakY: Double,
        val s: Float
    )

    private val petals: Array<PetalSpec> = Array(10) { i ->
        val idxD = i.toDouble()
        val sx = (idxD * 0.137 + 0.08) % 1.0
        val sy = (idxD * 0.219 + 0.12) % 1.0
        val sz = (4.2 + (i % 3) * 1.4).toFloat()
        val spd = 14.0 + (i % 4) * 5.0
        val ph = idxD * 1.3
        PetalSpec(seedX = sx, seedY = sy, size = sz, speed = spd, phase = ph)
    }

    private val tossSpecs: Array<TossSpec> = arrayOf(
        TossSpec(ChefIngredientKind.TOMATO, dx0 = -14.0, dx1 = 12.0, arc = -10.0, h = 78.0, spin = 6.2, s = 0.92f),
        TossSpec(ChefIngredientKind.SHRIMP, dx0 = 6.0, dx1 = -12.0, arc = 14.0, h = 94.0, spin = -7.5, s = 0.96f),
        TossSpec(ChefIngredientKind.GREENS, dx0 = -4.0, dx1 = 6.0, arc = -16.0, h = 86.0, spin = 8.4, s = 0.90f),
        TossSpec(ChefIngredientKind.EGG, dx0 = 16.0, dx1 = -4.0, arc = 8.0, h = 68.0, spin = -5.4, s = 0.92f),
        TossSpec(ChefIngredientKind.MUSHROOM, dx0 = -20.0, dx1 = 0.0, arc = -6.0, h = 74.0, spin = 6.8, s = 0.85f),
        TossSpec(ChefIngredientKind.TOMATO, dx0 = 10.0, dx1 = -16.0, arc = 18.0, h = 98.0, spin = -8.0, s = 0.82f),
        TossSpec(ChefIngredientKind.GREENS, dx0 = 0.0, dx1 = 16.0, arc = 10.0, h = 62.0, spin = 5.8, s = 0.80f)
    )

    private val juggleSpecs: Array<JuggleSpec> = arrayOf(
        JuggleSpec(ChefIngredientKind.TOMATO, delay = 0.00, span = 0.82, peakX = -54.0, peakY = -128.0, s = 0.95f),
        JuggleSpec(ChefIngredientKind.SHRIMP, delay = 0.06, span = 0.82, peakX = -24.0, peakY = -148.0, s = 0.98f),
        JuggleSpec(ChefIngredientKind.EGG, delay = 0.12, span = 0.82, peakX = 6.0, peakY = -154.0, s = 0.95f),
        JuggleSpec(ChefIngredientKind.GREENS, delay = 0.18, span = 0.82, peakX = 34.0, peakY = -144.0, s = 0.92f),
        JuggleSpec(ChefIngredientKind.MUSHROOM, delay = 0.24, span = 0.76, peakX = 56.0, peakY = -122.0, s = 0.90f)
    )

    private val sakuraChopItems: Array<ChefIngredientKind> = arrayOf(
        ChefIngredientKind.TOMATO,
        ChefIngredientKind.SHRIMP,
        ChefIngredientKind.GREENS,
        ChefIngredientKind.MUSHROOM
    )

    private val ferrisRingKinds: Array<ChefIngredientKind> = arrayOf(
        ChefIngredientKind.TOMATO,
        ChefIngredientKind.SHRIMP,
        ChefIngredientKind.GREENS,
        ChefIngredientKind.EGG
    )

    private val celebrationStarsX: FloatArray = floatArrayOf(-112f, -88f, -100f, 102f, 88f, 86f, -88f)
    private val celebrationStarsY: FloatArray = floatArrayOf(-22f, -54f, 8f, -32f, 4f, -116f, -118f)
    private val celebrationStarsR: FloatArray = floatArrayOf(11f, 7.5f, 6.5f, 10.5f, 7f, 8.5f, 8f)

    private val haloEmojiAnchorsX: FloatArray = floatArrayOf(-98f, 98f, -114f)
    private val haloEmojiAnchorsY: FloatArray = floatArrayOf(-98f, -94f, -14f)

    private val crownBadgeX: FloatArray = floatArrayOf(-82f, 0f, 86f)
    private val crownBadgeY: FloatArray = floatArrayOf(-165f, -224f, -165f)
    private val crownBadgeR: FloatArray = floatArrayOf(9f, 10.5f, 9f)

    /**
     * 按 5 层景深顺序（Bg 背景花瓣 → Pass A 后发/躯干/Live2D 头雕 → Pass B 料理台/砧板/燃气灶
     * → Pass C 前景双臂与厨具 → Pass D 空中特效与铭牌）合成单帧舞台画面。
     *
     * 画布统一按 356×340 逻辑设计基准等比适配，并复用 [ChefRigRenderCache.fkMatrix] 完成
     * 零分配正向运动学求解，将空中食材、锅盖与蒸汽精准锚定至移动中的手腕与金锅中心。
     */
    fun renderScene(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        vw: Float,
        vh: Float,
        pose: ChefRigPose,
        isDark: Boolean,
        showBubbleAndTitle: Boolean,
        emojis: List<String>
    ) {
        val rawFit = min(vw / 356f, vh / 340f)
        val baseScale = ChefRigMath.clampF(rawFit, 0.45f, 1.62f)
        val stageScale = baseScale * ChefRigMath.clamp(pose.stageZoom, 0.6, 1.4).toFloat()
        val cx = vw * 0.5f
        val baseY = vh * 0.5f + 80f * baseScale

        // Pass Bg：柔和樱花粉径向舞台背景 + 飘落樱花瓣 + 脚底柔影
        drawStageBackgroundAndPetals(
            canvas = canvas,
            cache = cache,
            vw = vw,
            vh = vh,
            cx = cx,
            baseY = baseY,
            stageScale = stageScale,
            pose = pose,
            isDark = isDark
        )

        // 进入舞台根坐标系 (cx, baseY) + stageScale
        val stageSave = canvas.save()
        canvas.translate(cx, baseY)
        canvas.scale(stageScale, stageScale)

        // Pass A：动态二阶弹簧大波浪后发 + 荷叶边围裙躯干 + 100% 原画 Live2D 头雕
        val rootSave = canvas.save()
        canvas.translate(pose.rootX.toFloat(), pose.rootY.toFloat())
        canvas.rotateRad(pose.rootRot)
        canvas.scale(pose.rootSX.toFloat(), pose.rootSY.toFloat())

        drawBackHair(canvas, cache, pose)

        val torsoSave = canvas.save()
        canvas.rotateRad(pose.torsoRot)
        ChefRigDrawHelpers.drawTorso(canvas, cache, pose)

        canvas.save()
        canvas.translate(pose.headX.toFloat(), (-58.0 + pose.headY).toFloat())
        canvas.rotateRad(pose.headRot)
        ChefRigDrawHelpers.drawLive2DOriginalHead(canvas, cache, pose)
        canvas.restore()

        canvas.restoreToCount(torsoSave)
        canvas.restoreToCount(rootSave)

        // Pass B：前景料理操作台、相思木砧板切菜与蓝芯橙焰燃气灶
        drawKitchenCounterAndProps(canvas, cache, pose, isDark, emojis)

        // Pass C：左右三关节手臂链 + 发光金锅 + 多样厨具
        val armRootSave = canvas.save()
        canvas.translate(pose.rootX.toFloat(), pose.rootY.toFloat())
        canvas.rotateRad(pose.rootRot)
        canvas.scale(pose.rootSX.toFloat(), pose.rootSY.toFloat())
        canvas.rotateRad(pose.torsoRot)
        drawArmsAndToolsPass(canvas, cache, pose, emojis)
        canvas.restoreToCount(armRootSave)

        // 正向运动学精确求解金锅中心与右手腕舞台局部坐标
        var wokWorldX = 0f
        var wokWorldY = 0f
        var hasWokWorld = false
        val m = cache.fkMatrix
        val pts = cache.fkPts

        // 右手腕舞台局部坐标
        m.reset()
        m.preTranslate(pose.rootX.toFloat(), pose.rootY.toFloat())
        m.preRotate(Math.toDegrees(pose.rootRot).toFloat())
        m.preScale(pose.rootSX.toFloat(), pose.rootSY.toFloat())
        m.preRotate(Math.toDegrees(pose.torsoRot).toFloat())
        m.preTranslate(-31f, -46f)
        m.preRotate(Math.toDegrees(pose.rShoulderRot).toFloat())
        m.preTranslate(0f, ChefRigMetrics.UPPER_ARM_LEN)
        m.preRotate(Math.toDegrees(pose.rElbowRot).toFloat())
        m.preTranslate(0f, ChefRigMetrics.FOREARM_LEN)
        val compR = if (pose.useWorldToolRot) {
            -(pose.rootRot + pose.torsoRot + pose.rShoulderRot + pose.rElbowRot) + pose.toolWorldRot
        } else {
            pose.rWristRot
        }
        m.preRotate(Math.toDegrees(compR).toFloat())
        pts[0] = 0f
        pts[1] = 0f
        m.mapPoints(pts)
        val rightWristX = pts[0]
        val rightWristY = pts[1]

        // 金锅中心舞台局部坐标
        if (pose.wokVisible) {
            m.reset()
            m.preTranslate(pose.rootX.toFloat(), pose.rootY.toFloat())
            m.preRotate(Math.toDegrees(pose.rootRot).toFloat())
            m.preScale(pose.rootSX.toFloat(), pose.rootSY.toFloat())
            m.preRotate(Math.toDegrees(pose.torsoRot).toFloat())
            m.preTranslate(31f, -46f)
            m.preRotate(Math.toDegrees(pose.lShoulderRot).toFloat())
            m.preTranslate(0f, ChefRigMetrics.UPPER_ARM_LEN)
            m.preRotate(Math.toDegrees(pose.lElbowRot).toFloat())
            m.preTranslate(0f, ChefRigMetrics.FOREARM_LEN)
            val compL = -(pose.rootRot + pose.torsoRot + pose.lShoulderRot + pose.lElbowRot) + pose.wokTilt
            m.preRotate(Math.toDegrees(compL).toFloat())
            pts[0] = -60f + pose.wokSlideX.toFloat()
            pts[1] = 2f
            m.mapPoints(pts)
            wokWorldX = pts[0]
            wokWorldY = pts[1]
            hasWokWorld = true
        }

        val stageHalfWidth = (vw * 0.5f) / max(0.2f, stageScale)

        // Pass D：全 10 通道空中食材、亮银锅盖、金色盐雨、礼花、杂技圆环、气泡与品牌铭牌
        drawAirborneEffectsAndUI(
            canvas = canvas,
            cache = cache,
            stageHalfWidth = stageHalfWidth,
            pose = pose,
            hasWok = hasWokWorld,
            wokX = wokWorldX,
            wokY = wokWorldY,
            rWristX = rightWristX,
            rWristY = rightWristY,
            isDark = isDark,
            showBubbleAndTitle = showBubbleAndTitle,
            emojis = emojis
        )

        canvas.restoreToCount(stageSave)
    }

    private fun drawStageBackgroundAndPetals(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        vw: Float,
        vh: Float,
        cx: Float,
        baseY: Float,
        stageScale: Float,
        pose: ChefRigPose,
        isDark: Boolean
    ) {
        cache.fillPaint.shader = cache.obtainStageBgShader(vw, vh, cx, baseY, stageScale, isDark)
        cache.fillPaint.alpha = 255
        canvas.drawRect(0f, 0f, vw, vh, cache.fillPaint)
        cache.fillPaint.shader = null

        val petalColor = if (isDark) 0x47FFB6CB else 0x8CFFA6BE.toInt()
        val petalScale = max(1f, stageScale * 0.88f)
        val fallSpan = max(40.0, (vh - 20f).toDouble())
        val widthD = vw.toDouble()

        cache.fillPaint.color = petalColor
        for (pt in petals) {
            val sway = sin(pose.t * 1.5 + pt.phase) * 18.0 * petalScale.toDouble()
            val px = ChefRigMath.positiveMod(pt.seedX * widthD + sway, widthD).toFloat()
            val py = ChefRigMath.positiveMod(
                pt.seedY * fallSpan + pose.t * pt.speed * petalScale.toDouble(),
                fallSpan
            ).toFloat()

            canvas.save()
            canvas.translate(px, py)
            canvas.rotateRad(pose.t * 1.8 + pt.phase)
            val rx = pt.size * petalScale
            cache.rectF.set(-rx, -rx * 0.58f, rx, rx * 0.58f)
            canvas.drawOval(cache.rectF, cache.fillPaint)
            canvas.restore()
        }

        val shadowColor = if (isDark) 0x47000000 else 0x38DA88A2
        ChefRigDrawHelpers.fillAndStrokeOval(
            canvas = canvas,
            cache = cache,
            cx = cx,
            cy = baseY + 52f * stageScale,
            rx = 76f * stageScale,
            ry = 13f * stageScale,
            fillColor = shadowColor
        )
    }

    private fun drawBackHair(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose
    ) {
        canvas.save()
        canvas.translate(-36f, -86f)
        canvas.rotateRad(pose.torsoRot * 0.6 + pose.headRot * 0.55 + pose.hairLSpring)
        ChefRigDrawHelpers.drawLowerBackHairWave(canvas, cache, side = -1f)
        canvas.restore()

        canvas.save()
        canvas.translate(42f, -82f)
        canvas.rotateRad(pose.torsoRot * 0.6 + pose.headRot * 0.55 + pose.hairRSpring)
        ChefRigDrawHelpers.drawLowerBackHairWave(canvas, cache, side = 1f)
        canvas.restore()
    }

    private fun drawArmsAndToolsPass(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        emojis: List<String>
    ) {
        val l1 = ChefRigMetrics.UPPER_ARM_LEN
        val l2 = ChefRigMetrics.FOREARM_LEN

        // 右臂三关节链（屏幕左侧）
        canvas.save()
        canvas.translate(-31f, -46f)
        canvas.rotateRad(pose.rShoulderRot)
        ChefRigDrawHelpers.drawArmUpperAndCuff(canvas, cache, l1)

        canvas.translate(0f, l1)
        canvas.rotateRad(pose.rElbowRot)
        ChefRigDrawHelpers.drawForearmWithRolledCuff(canvas, cache, l2)

        canvas.translate(0f, l2)
        val compRWrist = if (pose.useWorldToolRot) {
            -(pose.rootRot + pose.torsoRot + pose.rShoulderRot + pose.rElbowRot) + pose.toolWorldRot
        } else {
            pose.rWristRot
        }
        canvas.rotateRad(compRWrist)
        ChefRigDrawHelpers.drawHeldTool(canvas, cache, pose)
        val isPinch = pose.extraProp.saltRain > 0.05 && pose.toolType == ChefToolType.NONE
        ChefRigDrawHelpers.drawCuteHand(
            canvas,
            cache,
            if (isPinch) CuteHandStyle.SALT_PINCH else CuteHandStyle.ROUND
        )
        canvas.restore()

        // 左臂三关节链（屏幕右侧）
        canvas.save()
        canvas.translate(31f, -46f)
        canvas.rotateRad(pose.lShoulderRot)
        ChefRigDrawHelpers.drawArmUpperAndCuff(canvas, cache, l1)

        canvas.translate(0f, l1)
        canvas.rotateRad(pose.lElbowRot)
        ChefRigDrawHelpers.drawForearmWithRolledCuff(canvas, cache, l2)

        canvas.translate(0f, l2)
        val compLWrist = if (pose.wokVisible) {
            -(pose.rootRot + pose.torsoRot + pose.lShoulderRot + pose.lElbowRot) + pose.wokTilt
        } else {
            pose.lWristRot
        }
        canvas.rotateRad(compLWrist)

        if (pose.wokVisible) {
            ChefRigDrawHelpers.drawGoldenWok(canvas, cache, pose, emojis)
            ChefRigDrawHelpers.drawCuteHand(canvas, cache, CuteHandStyle.GRIP_WOK)
        } else {
            ChefRigDrawHelpers.drawCuteHand(
                canvas,
                cache,
                if (pose.leftHandMode == ChefLeftHandMode.PRESS_VEG) CuteHandStyle.PRESS_VEG else CuteHandStyle.ROUND
            )
        }
        canvas.restore()
    }

    private fun drawKitchenCounterAndProps(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        isDark: Boolean,
        emojis: List<String>
    ) {
        val counterY = 18f
        val counterAlpha = if (pose.mode == ChefRigMode.COOK) {
            1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.82, 3.12, pose.t))
        } else {
            0.0
        }

        if (counterAlpha > 0.01) {
            val alphaInt = ChefRigPalette.alpha255(counterAlpha)
            val saved = if (alphaInt < 252) {
                canvas.saveLayerAlpha(-155f, counterY - 6f, 155f, counterY + 60f, alphaInt)
            } else {
                canvas.save()
            }
            cache.rectF.set(-148f, counterY, 148f, counterY + 54f)
            cache.fillPaint.shader = if (isDark) cache.counterDarkShader else cache.counterLightShader
            cache.fillPaint.alpha = 255
            canvas.drawRoundRect(cache.rectF, 12f, 12f, cache.fillPaint)
            cache.fillPaint.shader = null

            cache.strokePaint.color = ChefRigPalette.STROKE
            cache.strokePaint.strokeWidth = 2.4f
            canvas.drawRoundRect(cache.rectF, 12f, 12f, cache.strokePaint)
            canvas.restoreToCount(saved)
        }

        if (pose.boardAlpha > 0.01) {
            drawChoppingBoard(canvas, cache, counterY, pose, emojis)
        }

        if (pose.stoveAlpha > 0.01) {
            drawGasStove(canvas, cache, counterY, pose, isDark)
        }
    }

    private fun drawChoppingBoard(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        counterY: Float,
        pose: ChefRigPose,
        emojis: List<String>
    ) {
        val bx = 2f
        val by = counterY + 2f + pose.boardShake.toFloat()
        val alphaInt = ChefRigPalette.alpha255(pose.boardAlpha)
        val saved = if (alphaInt < 252) {
            canvas.saveLayerAlpha(bx - 75f, by - 85f, bx + 75f, by + 26f, alphaInt)
        } else {
            canvas.save()
        }

        cache.rectF.set(bx - 56f, by - 4f, bx + 56f, by + 18f)
        cache.fillPaint.shader = null
        cache.fillPaint.color = 0xFFA86838.toInt()
        canvas.drawRoundRect(cache.rectF, 8f, 8f, cache.fillPaint)
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.3f
        canvas.drawRoundRect(cache.rectF, 8f, 8f, cache.strokePaint)

        cache.rectF.set(bx - 54f, by - 9f, bx + 54f, by + 8f)
        cache.fillPaint.color = 0xFFDBA069.toInt()
        canvas.drawRoundRect(cache.rectF, 7f, 7f, cache.fillPaint)
        canvas.drawRoundRect(cache.rectF, 7f, 7f, cache.strokePaint)

        val cutProgress = ChefRigMath.clamp((pose.t - 0.05) / 0.92, 0.0, 1.0)
        val vegLeft = ChefRigMath.lerp(-26.0, 2.0, cutProgress).toFloat()
        val vegW = 32f - vegLeft * 0.4f
        cache.rectF.set(bx + vegLeft, by - 10f, bx + vegLeft + vegW, by - 1.5f)
        cache.fillPaint.color = 0xFF4EB84E.toInt()
        canvas.drawRoundRect(cache.rectF, 4f, 4f, cache.fillPaint)
        cache.strokePaint.strokeWidth = 1.9f
        canvas.drawRoundRect(cache.rectF, 4f, 4f, cache.strokePaint)

        if (emojis.isNotEmpty()) {
            ChefRigDrawHelpers.drawEmoji(canvas, cache, emojis[0], bx + 28f, by - 7f, 0.08f, 0.78f)
        } else {
            ChefRigDrawHelpers.drawIngredientItem(
                canvas,
                cache,
                ChefIngredientKind.TOMATO,
                bx + 28f,
                by - 6f,
                0.1f,
                0.72f
            )
        }

        val doneSlices = min(8, max(0, pose.chopIndex))
        for (k in 0 until doneSlices) {
            val sx = bx - 38f + (k % 3) * 7f
            val sy = by - 3f - (k / 3) * 3.5f
            val col = if (k % 2 == 0) 0xFF74DE68.toInt() else 0xFFFF7B54.toInt()
            ChefRigDrawHelpers.fillAndStrokeOval(
                canvas = canvas,
                cache = cache,
                cx = sx,
                cy = sy,
                rx = 4.5f,
                ry = 3f,
                rotRad = 0.2f * k,
                fillColor = col,
                strokeColor = ChefRigPalette.STROKE,
                strokeWidth = 1.4f
            )
        }

        if (pose.chopIndex >= 0) {
            val u = pose.chopSub
            val count = if (pose.extraProp.whirlwindSlash > 0.3) 3 else 1
            for (m in 0 until count) {
                val mu = (u + m * 0.27) % 1.0
                val fx = bx - 8f - (mu * (32.0 + m * 10.0)).toFloat()
                val fy = (by - 8f) - (4.0 * (28.0 + m * 12.0) * mu * (1.0 - mu)).toFloat()
                val col = if ((pose.chopIndex + m) % 2 == 0) 0xFF6AD85F.toInt() else 0xFFFF6B4A.toInt()
                ChefRigDrawHelpers.fillAndStrokeOval(
                    canvas = canvas,
                    cache = cache,
                    cx = fx,
                    cy = fy,
                    rx = 5f,
                    ry = 3.6f,
                    rotRad = (-mu * 7.5 + m).toFloat(),
                    fillColor = col,
                    strokeColor = ChefRigPalette.STROKE,
                    strokeWidth = 1.5f
                )
            }
        }

        canvas.restoreToCount(saved)
    }

    private fun drawGasStove(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        counterY: Float,
        pose: ChefRigPose,
        isDark: Boolean
    ) {
        val sx = -40f
        val sy = counterY + 6f
        val alphaInt = ChefRigPalette.alpha255(pose.stoveAlpha)
        val saved = if (alphaInt < 252) {
            canvas.saveLayerAlpha(sx - 68f, sy - 92f, sx + 70f, sy + 24f, alphaInt)
        } else {
            canvas.save()
        }

        cache.rectF.set(sx - 48f, sy - 6f, sx + 50f, sy + 16f)
        cache.fillPaint.shader = null
        cache.fillPaint.color = if (isDark) 0xFFE2DCE0.toInt() else 0xFFF8F4EE.toInt()
        canvas.drawRoundRect(cache.rectF, 8f, 8f, cache.fillPaint)
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.3f
        canvas.drawRoundRect(cache.rectF, 8f, 8f, cache.strokePaint)

        // 旋钮
        val kx = sx - 12f
        val ky = sy + 5f
        canvas.save()
        canvas.translate(kx, ky)
        canvas.rotateRad(pose.knobAngle)
        cache.fillPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(0f, 0f, 6.2f, cache.fillPaint)
        cache.strokePaint.strokeWidth = 1.8f
        canvas.drawCircle(0f, 0f, 6.2f, cache.strokePaint)
        canvas.drawLine(0f, -4.5f, 0f, 1f, cache.strokePaint)
        canvas.restore()

        // 铸铁炉架
        val trivet = cache.pathA
        trivet.reset()
        trivet.moveTo(sx - 24f, sy - 6f)
        trivet.lineTo(sx - 18f, sy - 13f)
        trivet.lineTo(sx + 28f, sy - 13f)
        trivet.lineTo(sx + 34f, sy - 6f)
        cache.strokePaint.strokeWidth = 3.1f
        canvas.drawPath(trivet, cache.strokePaint)

        // 脉冲电子打火蓝光
        if (pose.sparkAlpha > 0.02) {
            val spAlpha = ChefRigMath.clamp(pose.sparkAlpha, 0.0, 1.0).toFloat()
            ChefRigDrawHelpers.drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = sx + 4f,
                y = sy - 14f,
                r = 15f,
                rotRad = (pose.t * 12.0).toFloat(),
                fillColor = ChefRigPalette.withAlpha(0x7CEEFF, spAlpha),
                strokeColor = ChefRigPalette.withAlpha(0x0284C7, spAlpha),
                lineWidth = 1.4f
            )
            ChefRigDrawHelpers.drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = kx + 7f,
                y = ky - 6f,
                r = 9f,
                rotRad = (-pose.t * 10.0).toFloat(),
                fillColor = ChefRigPalette.withAlpha(0xBAE6FD, spAlpha)
            )
        }

        // 蓝芯橙焰燃气火苗
        if (pose.flameLevel > 0.02) {
            val fl = pose.flameLevel.toFloat()
            val flameY = sy - 11f
            val radius = max(5f, 48f * fl)

            cache.shaderMatrix.reset()
            cache.shaderMatrix.postScale(radius, radius)
            cache.shaderMatrix.postTranslate(sx + 5f, flameY - 9f)
            cache.flameGlowUnitShader.setLocalMatrix(cache.shaderMatrix)
            cache.fillPaint.shader = cache.flameGlowUnitShader
            cache.fillPaint.alpha = 255
            canvas.drawCircle(sx + 5f, flameY - 8f, radius, cache.fillPaint)
            cache.fillPaint.shader = null

            for (i in -3..3) {
                val fx = sx + 5f + i * 7.5f
                val flicker = (sin(pose.t * 42.0 + i * 1.7) * 3.5).toFloat()
                val h = max(3f, (14f + (3 - abs(i)) * 4.5f) * fl + flicker)
                val spread = i * 2.2f * fl

                val outerFlame = cache.pathA
                outerFlame.reset()
                outerFlame.moveTo(fx - 5.5f, flameY)
                outerFlame.quadTo(
                    fx - 3f + spread,
                    flameY - h * 0.65f,
                    fx + spread * 1.4f,
                    flameY - h
                )
                outerFlame.quadTo(
                    fx + 5f + spread,
                    flameY - h * 0.55f,
                    fx + 5.5f,
                    flameY
                )
                outerFlame.close()

                cache.fillPaint.color = if (i % 2 == 0) 0xFFFF8A2B.toInt() else 0xFFFFB838.toInt()
                canvas.drawPath(outerFlame, cache.fillPaint)

                val coreFlame = cache.pathB
                coreFlame.reset()
                coreFlame.moveTo(fx - 3f, flameY)
                coreFlame.quadTo(fx + spread * 0.5f, flameY - h * 0.48f, fx + 3f, flameY)
                coreFlame.close()
                cache.fillPaint.color = 0xFF38BDF8.toInt()
                canvas.drawPath(coreFlame, cache.fillPaint)
            }
        }

        canvas.restoreToCount(saved)
    }

    private fun drawAirborneEffectsAndUI(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        stageHalfWidth: Float,
        pose: ChefRigPose,
        hasWok: Boolean,
        wokX: Float,
        wokY: Float,
        rWristX: Float,
        rWristY: Float,
        isDark: Boolean,
        showBubbleAndTitle: Boolean,
        emojis: List<String>
    ) {
        val xp = pose.extraProp

        // 1) 猛火颠勺抛物线食材
        if (pose.tossActive && pose.tossU >= 0.0 && hasWok) {
            drawWokTossAirborne(canvas, cache, pose, wokX, wokY, emojis)
        }

        // 2) 亮银大锅盖突突跳动焖煮 & 跟随右手高掀
        if (xp.lidProgress > 0.02 && hasWok) {
            drawPotLidSequence(canvas, cache, pose, wokX, wokY, rWristX, rWristY)
        }

        // 3) 仙女抖腕金色海盐与香草碎雨
        if (xp.saltRain > 0.02 && hasWok) {
            drawMagicSaltRain(canvas, cache, pose, rWristX, rWristY, wokX, wokY)
        }

        // 4) 掀盖绽放金色星芒、爱心与真实食材礼花
        if (xp.goldenBurst > 0.02 && hasWok) {
            drawGoldenBurstFireworks(canvas, cache, pose, wokX, wokY, emojis)
        }

        // 5) 开屏 1：单手花式颠锅 5 食材彩虹弧线
        if (pose.rainbowJuggle > 0.0 && pose.juggleU >= 0.0 && hasWok) {
            drawRainbowJuggleArc(canvas, cache, pose, wokX, wokY)
        }

        // 6) 开屏 2：樱花半空三连斩飞舞鲜蔬
        if (xp.airChopProgress > 0.01 && xp.airChopProgress < 0.99 && hasWok) {
            drawSakuraAirChop(canvas, cache, pose, wokX, wokY)
        }

        // 7) 开屏 4：头顶鲜蔬杂技旋转摩天轮圆环
        if (xp.juggleRing > 0.02) {
            drawFerrisJuggleRing(canvas, cache, pose, hasWok, wokX, wokY)
        }

        // 8) 心形暖白香气云 & 常规锅气蒸汽丝带
        if (hasWok) {
            drawAromaCloudOrSteam(canvas, cache, pose, wokX, wokY)
        }

        // 9) 荣耀出锅星芒、粉金爱心与菜谱真实蔬菜星环
        if (pose.celebration > 0.02) {
            drawCelebrationHalo(canvas, cache, pose, emojis)
        }

        // 10 & 11) 开屏软萌对话气泡与厨神三星品牌副标
        if (showBubbleAndTitle) {
            if (pose.greetingBubble > 0.02 && pose.bubbleText.isNotEmpty()) {
                drawGreetingBubble(canvas, cache, stageHalfWidth, pose)
            }
            if (pose.splashTitle > 0.02) {
                drawSplashCrownAndSubtitle(canvas, cache, stageHalfWidth, pose, isDark)
            }
        }
    }

    private fun drawWokTossAirborne(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        wokX: Float,
        wokY: Float,
        emojis: List<String>
    ) {
        val u = pose.tossU
        val heightBoost = when (pose.tossIndex.coerceIn(0, 2)) {
            0 -> 0.74
            1 -> 1.00
            else -> 1.22
        }

        val steamAlpha = (sin(u * PI) * 0.52).toFloat()
        if (steamAlpha > 0.01f) {
            cache.fillPaint.shader = null
            cache.fillPaint.color = ChefRigPalette.withAlpha(0xFFFFFF, steamAlpha)
            for (i in 0 until 4) {
                val wobble = (sin(pose.t * 8.0 + i) * 6.0).toFloat()
                val sx = wokX - 24f + i * 16f + wobble
                val sy = wokY - 18f - (u * 44.0).toFloat() - i * 5f
                canvas.drawCircle(sx, sy, (9 + i * 2).toFloat(), cache.fillPaint)
            }
        }

        val emojiCount = emojis.size
        for (i in tossSpecs.indices) {
            val sp = tossSpecs[i]
            val staggerU = ChefRigMath.clamp((u - i * 0.025) / 0.85, 0.0, 1.0)
            if (staggerU <= 0.0 || staggerU >= 1.0) continue

            val dxOffset = ChefRigMath.lerp(sp.dx0, sp.dx1, staggerU) + sp.arc * sin(PI * staggerU)
            val ix = wokX + dxOffset.toFloat()
            val iy = wokY - (4.0 * (sp.h * heightBoost) * staggerU * (1.0 - staggerU)).toFloat()
            val rot = (staggerU * sp.spin + i).toFloat()

            if (emojiCount > 0 && i % 2 == 0) {
                val emoji = emojis[(i / 2) % emojiCount]
                ChefRigDrawHelpers.drawEmoji(canvas, cache, emoji, ix, iy, rot * 0.45f, sp.s * 1.05f)
            } else {
                ChefRigDrawHelpers.drawIngredientItem(canvas, cache, sp.kind, ix, iy, rot, sp.s)
            }
        }

        for (k in 0 until 5) {
            val su = ChefRigMath.positiveMod(u * 1.4 + k * 0.17, 1.0)
            val kx = wokX + (k - 2) * 16f
            val ky = wokY - (4.0 * 52.0 * su * (1.0 - su)).toFloat()
            ChefRigDrawHelpers.drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = kx,
                y = ky,
                r = 4.5f,
                rotRad = (pose.t * 9.0 + k).toFloat(),
                fillColor = 0xFFFFE678.toInt()
            )
        }
    }

    private fun drawPotLidSequence(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        wokX: Float,
        wokY: Float,
        rWristX: Float,
        rWristY: Float
    ) {
        val xp = pose.extraProp
        val lidProg = ChefRigMath.clamp(xp.lidProgress, 0.0, 1.0)
        val lift = ChefRigMath.clamp(xp.lidLift, 0.0, 1.0)
        val shake = ChefRigMath.clamp(xp.lidShake, 0.0, 1.0)

        val targetX = rWristX - 6f
        val targetY = rWristY + 12f
        val lx = ChefRigMath.lerp(wokX.toDouble(), targetX.toDouble(), lift).toFloat()
        val ly = ChefRigMath.lerp(wokY.toDouble() - shake * 7.2, targetY.toDouble(), lift).toFloat()
        val rattleRot = sin(pose.t * 36.0) * shake * 0.05
        val lrot = ChefRigMath.lerp(rattleRot, -0.45, lift).toFloat()
        val lscale = ChefRigMath.lerp(1.0, 0.94, lift).toFloat()

        val alphaInt = ChefRigPalette.alpha255(lidProg)
        val saved = if (alphaInt < 252) {
            val minX = min(wokX - 58f, lx - 58f)
            val maxX = max(wokX + 58f, lx + 58f)
            val minY = min(wokY - 36f, ly - 38f)
            val maxY = max(wokY + 18f, ly + 18f)
            canvas.saveLayerAlpha(minX, minY, maxX, maxY, alphaInt)
        } else {
            canvas.save()
        }

        if (shake > 0.08 && lift < 0.12) {
            cache.fillPaint.shader = null
            cache.fillPaint.color = ChefRigPalette.withAlpha(0xFFFFFF, (shake * 0.78).toFloat())
            val yPuff = wokY - 5f - (shake * 9.0).toFloat()
            canvas.drawCircle(wokX - 45f, yPuff, 5.5f, cache.fillPaint)
            canvas.drawCircle(wokX + 45f, yPuff, 5.5f, cache.fillPaint)
        }

        ChefRigDrawHelpers.drawSilverPotLid(canvas, cache, lx, ly, lrot, lscale)
        canvas.restoreToCount(saved)
    }

    private fun drawMagicSaltRain(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        rWristX: Float,
        rWristY: Float,
        wokX: Float,
        wokY: Float
    ) {
        val alpha = ChefRigMath.clamp(pose.extraProp.saltRain, 0.0, 1.0).toFloat()
        val starCol = ChefRigPalette.withAlpha(0xFFE875, alpha)
        val whiteCol = ChefRigPalette.withAlpha(0xFFFFFF, alpha)
        val herbCol = ChefRigPalette.withAlpha(0x96E86B, alpha)

        for (i in 0 until 15) {
            val prog = ChefRigMath.positiveMod(pose.t * 2.5 + i * 0.067, 1.0)
            val endX = wokX.toDouble() + ((i % 5) - 2) * 11.0
            val baseSx = ChefRigMath.lerp(rWristX.toDouble() + 5.0, endX, prog)
            val sx = (baseSx + sin(prog * 9.0 + i) * 3.5).toFloat()
            val sy = ChefRigMath.lerp(rWristY.toDouble() + 4.0, wokY.toDouble() - 2.0, prog * prog).toFloat()

            if (i % 3 == 0) {
                ChefRigDrawHelpers.drawFourPointStar(
                    canvas = canvas,
                    cache = cache,
                    x = sx,
                    y = sy,
                    r = 4.8f,
                    rotRad = (pose.t * 8.0 + i).toFloat(),
                    fillColor = starCol
                )
            } else {
                cache.fillPaint.shader = null
                cache.fillPaint.color = if (i % 2 == 0) whiteCol else herbCol
                canvas.drawCircle(sx, sy, 2.1f, cache.fillPaint)
            }
        }
    }

    private fun drawGoldenBurstFireworks(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        wokX: Float,
        wokY: Float,
        emojis: List<String>
    ) {
        val b = ChefRigMath.clamp(pose.extraProp.goldenBurst, 0.0, 1.0)
        val spread = 1.0 - (1.0 - b) * (1.0 - b)
        val alphaInt = ChefRigPalette.alpha255(b)
        val emojiCount = emojis.size

        val saved = if (alphaInt < 252) {
            canvas.saveLayerAlpha(wokX - 135f, wokY - 145f, wokX + 135f, wokY + 30f, alphaInt)
        } else {
            canvas.save()
        }

        for (i in 0 until 10) {
            val ang = -PI * 0.86 + (i.toDouble() / 9.0) * PI * 0.72
            val dist = 22.0 + spread * 96.0
            val px = wokX + (cos(ang) * dist).toFloat()
            val py = wokY - 12f + (sin(ang) * dist).toFloat()

            if (emojiCount > 0 && i % 3 == 1) {
                val emoji = emojis[(i / 3) % emojiCount]
                ChefRigDrawHelpers.drawEmoji(
                    canvas = canvas,
                    cache = cache,
                    emoji = emoji,
                    x = px,
                    y = py,
                    rotRad = ((ang + PI * 0.5) * 0.35).toFloat(),
                    scale = 0.92f
                )
            } else if (i % 2 == 0) {
                ChefRigDrawHelpers.drawFourPointStar(
                    canvas = canvas,
                    cache = cache,
                    x = px,
                    y = py,
                    r = 7.2f,
                    rotRad = (pose.t * 6.0 + i).toFloat(),
                    fillColor = 0xFFFFE26A.toInt(),
                    strokeColor = 0xFFB57B14.toInt(),
                    lineWidth = 1f
                )
            } else {
                ChefRigDrawHelpers.drawCuteHeart(
                    canvas = canvas,
                    cache = cache,
                    x = px,
                    y = py,
                    size = 7.8f,
                    rotRad = (ang + 1.5).toFloat(),
                    fillColor = 0xFFFF8DA6.toInt(),
                    strokeColor = ChefRigPalette.STROKE
                )
            }
        }

        canvas.restoreToCount(saved)
    }

    private fun drawRainbowJuggleArc(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        wokX: Float,
        wokY: Float
    ) {
        val u = pose.juggleU
        val arcAlpha = sin(u * PI) * 0.60
        if (arcAlpha > 0.01) {
            val arc = cache.pathA
            arc.reset()
            arc.moveTo(wokX - 16f, wokY - 6f)
            arc.cubicTo(-82f, -196f, 86f, -196f, wokX + 12f, wokY - 6f)

            cache.dashPaint.shader = cache.rainbowArcShader
            cache.dashPaint.pathEffect = cache.rainbowDash
            cache.dashPaint.strokeWidth = 4f
            cache.dashPaint.alpha = ChefRigPalette.alpha255(arcAlpha)
            canvas.drawPath(arc, cache.dashPaint)
            cache.dashPaint.shader = null
            cache.dashPaint.pathEffect = null
            cache.dashPaint.alpha = 255
        }

        for (i in juggleSpecs.indices) {
            val sp = juggleSpecs[i]
            val lu = ChefRigMath.clamp((u - sp.delay) / sp.span, 0.0, 1.0)
            if (lu <= 0.0 || lu >= 1.0) continue

            val wokXD = wokX.toDouble()
            val wokYD = wokY.toDouble()
            val xBase = ChefRigMath.lerp(wokXD - 10.0, wokXD + 8.0, lu)
            val x = (xBase + (sp.peakX - wokXD) * sin(PI * lu)).toFloat()
            val y = (wokYD + (sp.peakY - wokYD) * (4.0 * lu * (1.0 - lu))).toFloat()

            ChefRigDrawHelpers.drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = x - 6f,
                y = y + 6f,
                r = 4.5f,
                rotRad = (pose.t * 8.0 + i).toFloat(),
                fillColor = 0xFFFFE885.toInt()
            )
            ChefRigDrawHelpers.drawIngredientItem(
                canvas = canvas,
                cache = cache,
                kind = sp.kind,
                x = x,
                y = y,
                rotRad = (lu * PI * 4.0 + i).toFloat(),
                scale = sp.s
            )
        }
    }

    private fun drawSakuraAirChop(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        wokX: Float,
        wokY: Float
    ) {
        val u = pose.extraProp.airChopProgress
        for (i in 0 until 4) {
            val lu = ChefRigMath.clamp((u - i * 0.13) / 0.60, 0.0, 1.0)
            if (lu <= 0.0 || lu >= 1.0) continue
            val startX = if (i % 2 == 0) -112.0 else 112.0
            val ix = ChefRigMath.lerp(startX, wokX.toDouble(), lu).toFloat()
            val iy = (ChefRigMath.lerp(-92.0, wokY.toDouble() - 4.0, lu) - 4.0 * 64.0 * lu * (1.0 - lu)).toFloat()

            ChefRigDrawHelpers.drawIngredientItem(
                canvas = canvas,
                cache = cache,
                kind = sakuraChopItems[i],
                x = ix,
                y = iy,
                rotRad = (lu * 9.0 + i).toFloat(),
                scale = 0.92f
            )
            if (lu > 0.36 && lu < 0.64) {
                ChefRigDrawHelpers.drawFourPointStar(
                    canvas = canvas,
                    cache = cache,
                    x = ix,
                    y = iy,
                    r = 13.5f,
                    rotRad = 0.4f,
                    fillColor = 0xFFFFD6E6.toInt(),
                    strokeColor = 0xFFFF6B9D.toInt(),
                    lineWidth = 1.2f
                )
            }
        }
    }

    private fun drawFerrisJuggleRing(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        hasWok: Boolean,
        wokX: Float,
        wokY: Float
    ) {
        val ringAmt = ChefRigMath.clamp(pose.extraProp.juggleRing, 0.0, 1.0)
        val ringCy = -126.0
        val rx = 68.0 * ringAmt
        val ry = 42.0 * ringAmt
        val alphaInt = ChefRigPalette.alpha255(ringAmt)

        val saved = if (alphaInt < 252) {
            canvas.saveLayerAlpha(-92f, -186f, 92f, 24f, alphaInt)
        } else {
            canvas.save()
        }

        cache.rectF.set(-rx.toFloat(), (ringCy - ry).toFloat(), rx.toFloat(), (ringCy + ry).toFloat())
        cache.dashPaint.shader = null
        cache.dashPaint.pathEffect = cache.orbitDash
        cache.dashPaint.color = ChefRigPalette.withAlpha(0xFFD66E, 0.48f)
        cache.dashPaint.strokeWidth = 2.5f
        canvas.drawOval(cache.rectF, cache.dashPaint)
        cache.dashPaint.pathEffect = null

        for (i in 0 until 4) {
            val ang = pose.t * 5.2 + i * (PI * 0.5)
            val targetX = cos(ang) * rx
            val targetY = ringCy + sin(ang) * ry
            val tx = if (hasWok) ChefRigMath.lerp(wokX.toDouble(), targetX, ringAmt).toFloat() else targetX.toFloat()
            val ty = if (hasWok) ChefRigMath.lerp(wokY.toDouble(), targetY, ringAmt).toFloat() else targetY.toFloat()

            ChefRigDrawHelpers.drawIngredientItem(
                canvas = canvas,
                cache = cache,
                kind = ferrisRingKinds[i],
                x = tx,
                y = ty,
                rotRad = ang.toFloat(),
                scale = 0.95f
            )
        }

        canvas.restoreToCount(saved)
    }

    private fun drawAromaCloudOrSteam(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        wokX: Float,
        wokY: Float
    ) {
        val xp = pose.extraProp
        val lidSeated = xp.lidProgress > 0.45 && xp.lidLift < 0.15
        if (lidSeated) return

        val heartCloudAmt = ChefRigMath.clamp(xp.aromaHeartCloud, 0.0, 1.0)
        if (heartCloudAmt > 0.03) {
            for (i in 0 until 3) {
                val hu = ChefRigMath.positiveMod(pose.t * 0.72 + i * 0.33, 1.0)
                val hxWobble = (sin(pose.t * 4.0 + i) * 5.0).toFloat()
                val hx = wokX - 10f + i * 12f + hxWobble
                val hy = wokY - 14f - (hu * 58.0).toFloat()
                val alpha = sin(hu * PI) * 0.82 * heartCloudAmt
                if (alpha <= 0.01) continue

                val saved = canvas.saveLayerAlpha(hx - 16f, hy - 16f, hx + 16f, hy + 18f, ChefRigPalette.alpha255(alpha))
                ChefRigDrawHelpers.drawCuteHeart(
                    canvas = canvas,
                    cache = cache,
                    x = hx,
                    y = hy,
                    size = (9.5 + hu * 5.0).toFloat(),
                    rotRad = (sin(hu * 4.0 + i) * 0.2).toFloat(),
                    fillColor = 0xFFFFF5F8.toInt(),
                    strokeColor = 0xFFFF9EB5.toInt()
                )
                canvas.restoreToCount(saved)
            }
        } else if (pose.celebration > 0.05 || pose.mode == ChefRigMode.SPLASH) {
            val steamStrength = if (pose.mode == ChefRigMode.SPLASH) 0.62 else pose.celebration * 0.78
            val steamAlpha = ChefRigMath.clamp(steamStrength * 0.72, 0.0, 0.9).toFloat()
            val steam = cache.pathA
            steam.reset()
            for (i in -1..1) {
                val sx = wokX + i * 16f
                val sy = wokY - 8f
                val wave = (sin(pose.t * 4.5 + i * 1.4) * 5.0).toFloat()
                steam.moveTo(sx, sy)
                steam.cubicTo(
                    sx - 6f + wave,
                    sy - 16f,
                    sx + 8f - wave,
                    sy - 30f,
                    sx + wave * 0.6f,
                    sy - 45f
                )
            }
            cache.strokePaint.shader = null
            cache.strokePaint.color = ChefRigPalette.withAlpha(0xFFFFFF, steamAlpha)
            cache.strokePaint.strokeWidth = 5.2f
            canvas.drawPath(steam, cache.strokePaint)
        }
    }

    private fun drawCelebrationHalo(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        pose: ChefRigPose,
        emojis: List<String>
    ) {
        val alphaInt = ChefRigPalette.alpha255(pose.celebration)
        val pulse = (0.85 + 0.18 * sin(pose.t * 8.0)).toFloat()

        val saved = if (alphaInt < 252) {
            canvas.saveLayerAlpha(-132f, -140f, 132f, 28f, alphaInt)
        } else {
            canvas.save()
        }

        for (i in celebrationStarsX.indices) {
            val bob = (sin(pose.t * 5.0 + i) * 3.0).toFloat()
            ChefRigDrawHelpers.drawFourPointStar(
                canvas = canvas,
                cache = cache,
                x = celebrationStarsX[i],
                y = celebrationStarsY[i] + bob,
                r = celebrationStarsR[i] * pulse,
                rotRad = 0f,
                fillColor = 0xFFFFE474.toInt(),
                strokeColor = 0xFFB58318.toInt(),
                lineWidth = 1.2f
            )
        }

        ChefRigDrawHelpers.drawCuteHeart(
            canvas = canvas,
            cache = cache,
            x = -102f,
            y = -78f + (sin(pose.t * 4.0) * 3.0).toFloat(),
            size = 9.5f,
            rotRad = -0.25f,
            fillColor = 0xFFFF8FA3.toInt(),
            strokeColor = ChefRigPalette.STROKE
        )
        ChefRigDrawHelpers.drawCuteHeart(
            canvas = canvas,
            cache = cache,
            x = -108f,
            y = -46f + (cos(pose.t * 4.5) * 3.0).toFloat(),
            size = 8.5f,
            rotRad = 0.20f,
            fillColor = 0xFFF7C95C.toInt(),
            strokeColor = ChefRigPalette.STROKE
        )
        ChefRigDrawHelpers.drawCuteHeart(
            canvas = canvas,
            cache = cache,
            x = 102f,
            y = -58f + (sin(pose.t * 4.2 + 1.0) * 3.0).toFloat(),
            size = 9f,
            rotRad = 0.22f,
            fillColor = 0xFFFF9EB2.toInt(),
            strokeColor = ChefRigPalette.STROKE
        )

        if (emojis.isNotEmpty()) {
            val showCount = min(haloEmojiAnchorsX.size, emojis.size)
            for (idx in 0 until showCount) {
                val bob = (sin(pose.t * 4.8 + idx * 1.9) * 3.5).toFloat()
                val rotVal = (sin(pose.t * 3.0 + idx) * 0.14).toFloat()
                ChefRigDrawHelpers.drawEmoji(
                    canvas = canvas,
                    cache = cache,
                    emoji = emojis[idx],
                    x = haloEmojiAnchorsX[idx],
                    y = haloEmojiAnchorsY[idx] + bob,
                    rotRad = rotVal,
                    scale = 0.90f * pulse
                )
            }
        }

        canvas.restoreToCount(saved)
    }

    private fun drawGreetingBubble(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        stageHalfWidth: Float,
        pose: ChefRigPose
    ) {
        val s = ChefRigMath.clamp(pose.greetingBubble, 0.0, 1.25).toFloat()
        if (s <= 0.02f) return

        cache.textPaint.textSize = 12f
        cache.textPaint.color = ChefRigPalette.STROKE
        val textWidth = cache.textPaint.measureText(pose.bubbleText)
        val bubbleW = max(136f, textWidth + 26f)
        val halfW = bubbleW * 0.5f
        val safeMaxX = max(0f, stageHalfWidth - halfW * min(1.05f, s) - 6f)
        val bubbleCenterX = min(78f, safeMaxX)

        canvas.save()
        canvas.translate(bubbleCenterX, -172f)
        canvas.scale(s, s)

        val pill = cache.pathA
        pill.reset()
        cache.rectF.set(-halfW, -15f, halfW, 13f)
        pill.addRoundRect(cache.rectF, 14f, 14f, Path.Direction.CW)

        val pointer = cache.pathB
        pointer.reset()
        pointer.moveTo(-36f, 11f)
        pointer.lineTo(-46f, 21f)
        pointer.lineTo(-25f, 11f)
        pointer.close()

        // 先外描边后填充，彻底消除小尖角与胶囊重叠处的内部接缝线
        cache.strokePaint.shader = null
        cache.strokePaint.color = ChefRigPalette.STROKE
        cache.strokePaint.strokeWidth = 2.2f
        canvas.drawPath(pointer, cache.strokePaint)
        canvas.drawPath(pill, cache.strokePaint)

        cache.fillPaint.shader = null
        cache.fillPaint.color = 0xFFFFFDF9.toInt()
        canvas.drawPath(pointer, cache.fillPaint)
        canvas.drawPath(pill, cache.fillPaint)

        ChefRigDrawHelpers.drawCenteredText(canvas, pose.bubbleText, 0f, -1f, cache.textPaint)
        canvas.restore()
    }

    private fun drawSplashCrownAndSubtitle(
        canvas: Canvas,
        cache: ChefRigRenderCache,
        stageHalfWidth: Float,
        pose: ChefRigPose,
        isDark: Boolean
    ) {
        val s = pose.splashTitle
        for (i in 0 until 3) {
            val starScale = ChefRigMath.clamp((s - abs(i - 1) * 0.12) * 1.15, 0.0, 1.08).toFloat()
            if (starScale > 0.02f) {
                canvas.save()
                canvas.translate(crownBadgeX[i], crownBadgeY[i])
                canvas.scale(starScale, starScale)
                val r = crownBadgeR[i]
                ChefRigDrawHelpers.drawRoundedFiveStar(
                    canvas = canvas,
                    cache = cache,
                    x = 0f,
                    y = 0f,
                    outerR = r,
                    innerR = r * 0.48f,
                    rotRad = 0f,
                    fillColor = 0xFFFFD84D.toInt()
                )
                canvas.restore()
            }
        }

        val subtitleBody = pose.splashSubtitle.ifEmpty { "小厨娘的鲜味魔法厨房" }
        val fullText = "✨ 大饼鲜厨记 · $subtitleBody"
        val textColor = if (isDark) 0xFFFFEBF0.toInt() else ChefRigPalette.STROKE

        cache.textPaint.textSize = 12f
        cache.textPaint.color = textColor
        val measuredW = cache.textPaint.measureText(fullText)
        val maxPillW = max(220f, stageHalfWidth * 2f - 16f)
        val pillW = min(maxPillW, max(256f, measuredW + 28f))

        val pillScale = ChefRigMath.clamp(s, 0.0, 1.04).toFloat()
        canvas.save()
        canvas.translate(0f, 46f)
        canvas.scale(pillScale, pillScale)

        val bgCol = if (isDark) 0xEB2A1A22.toInt() else 0xF0FFFCF8.toInt()
        val borderCol = if (isDark) 0xFFF5A3B8.toInt() else ChefRigPalette.STROKE

        cache.rectF.set(-pillW * 0.5f, -13.5f, pillW * 0.5f, 13.5f)
        cache.fillPaint.shader = null
        cache.fillPaint.color = bgCol
        canvas.drawRoundRect(cache.rectF, 13.5f, 13.5f, cache.fillPaint)

        cache.strokePaint.shader = null
        cache.strokePaint.color = borderCol
        cache.strokePaint.strokeWidth = 2.1f
        canvas.drawRoundRect(cache.rectF, 13.5f, 13.5f, cache.strokePaint)

        ChefRigDrawHelpers.drawCenteredText(canvas, fullText, 0f, 0f, cache.textPaint)
        canvas.restore()
    }
}
