package com.home.dabingkitchenfresh.ui.rig

import androidx.compose.runtime.Immutable
import com.home.dabingkitchenfresh.data.AppPrefs
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 骨骼舞台运行模式（做菜 4.20s / 开屏 2.80s）
 */
enum class ChefRigMode {
    COOK,
    SPLASH
}

/**
 * Live2D 7 种眼部神态枚举
 */
enum class ChefEyeStyle {
    NORMAL,
    WINK_L,
    WINK_R,
    HAPPY_ARC,
    TIGHT_SQUINT,
    STARRY,
    WIDE_SPARKLE
}

/**
 * Live2D 7 种嘴部神态枚举（ORIG_LAUGH 为原画倒 D 露齿笑零遮挡）
 */
enum class ChefMouthStyle {
    ORIG_LAUGH,
    FOCUS_LINE,
    CAT_SMIRK,
    WOW_O,
    PUFF_BLOW,
    CHEW_YUM,
    HAPPY_D
}

/**
 * 左手交互姿态（握住发光金锅 / 按压砧板鲜蔬）
 */
enum class ChefLeftHandMode {
    GRIP,
    PRESS_VEG
}

/**
 * 右手持握厨具类型
 */
enum class ChefToolType {
    CLEAVER,
    NONE,
    SPATULA
}

/**
 * 6 通道连续权重情绪贴纸（0..1）
 */
data class ChefEmotionFX(
    var sweatDrop: Double = 0.0,
    var blushBoost: Double = 0.0,
    var musicNotes: Double = 0.0,
    var loveHearts: Double = 0.0,
    var confidentSpark: Double = 0.0,
    var blowAir: Double = 0.0
) {
    fun reset() {
        sweatDrop = 0.0
        blushBoost = 0.0
        musicNotes = 0.0
        loveHearts = 0.0
        confidentSpark = 0.0
        blowAir = 0.0
    }
}

/**
 * 10 通道舞台差异化扩展道具（0..1）
 */
data class ChefExtraProp(
    var saltRain: Double = 0.0,
    var lidProgress: Double = 0.0,
    var lidLift: Double = 0.0,
    var lidShake: Double = 0.0,
    var goldenBurst: Double = 0.0,
    var tasteScoop: Double = 0.0,
    var whirlwindSlash: Double = 0.0,
    var aromaHeartCloud: Double = 0.0,
    var airChopProgress: Double = 0.0,
    var juggleRing: Double = 0.0
) {
    fun reset() {
        saltRain = 0.0
        lidProgress = 0.0
        lidLift = 0.0
        lidShake = 0.0
        goldenBurst = 0.0
        tasteScoop = 0.0
        whirlwindSlash = 0.0
        aromaHeartCloud = 0.0
        airChopProgress = 0.0
        juggleRing = 0.0
    }
}

/**
 * 剧本分幕时间段信息
 */
@Immutable
data class ChefPhaseInfo(
    val t0: Double,
    val t1: Double,
    val label: String
)

/**
 * 大饼小厨娘 14 关节 Live2D 骨骼单帧完整姿态契约（覆盖全部 94 项姿态、五官、弹簧、灯光与道具通道）
 */
class ChefRigPose(
    var mode: ChefRigMode = ChefRigMode.COOK,
    var t: Double = 0.0
) {
    // 舞台与镜头参数
    var stageZoom: Double = 1.0
    var stageOffsetX: Double = 0.0
    var stageOffsetY: Double = 0.0
    var bgWarmth: Double = 0.5
    var petalDensity: Double = 1.0
    var shadowScale: Double = 1.0

    // 根节点与躯干变换
    var rootX: Double = 0.0
    var rootY: Double = 0.0
    var rootRot: Double = 0.0
    var rootSX: Double = 1.0
    var rootSY: Double = 1.0
    var torsoX: Double = 0.0
    var torsoY: Double = 0.0
    var torsoRot: Double = 0.0
    var torsoSX: Double = 1.0
    var torsoSY: Double = 1.0
    var apronSway: Double = 0.0
    var collarBounce: Double = 0.0

    // 头雕关节与眼神/眨眼/五官状态
    var neckRot: Double = 0.0
    var headX: Double = 0.0
    var headY: Double = 0.0
    var headRot: Double = -0.04
    var headSX: Double = 1.0
    var headSY: Double = 1.0
    var lookX: Double = 0.0
    var lookY: Double = 0.0
    var blink: Double = 0.0
    var blinkL: Double = 0.0
    var blinkR: Double = 0.0
    var eyeStyle: ChefEyeStyle = ChefEyeStyle.NORMAL
    var mouthStyle: ChefMouthStyle = ChefMouthStyle.ORIG_LAUGH
    var mouthScale: Double = 1.0
    var mouthOpen: Double = 0.0
    var browLift: Double = 0.0
    var browTilt: Double = 0.0
    var cheekPuff: Double = 0.0

    // 左臂三关节与发光金锅状态
    var lShoulderX: Double = 31.0
    var lShoulderY: Double = -46.0
    var lShoulderRot: Double = -0.45
    var lElbowRot: Double = 1.60
    var lWristRot: Double = 0.0
    var wokVisible: Boolean = true
    var wokSlideX: Double = 0.0
    var wokSlideY: Double = 0.0
    var wokTilt: Double = 0.0
    var wokGlow: Double = 0.45
    var dishProgress: Double = 1.0
    var leftHandMode: ChefLeftHandMode = ChefLeftHandMode.GRIP

    // 右臂三关节与手持厨具状态
    var rShoulderX: Double = -31.0
    var rShoulderY: Double = -46.0
    var rShoulderRot: Double = 0.55
    var rElbowRot: Double = -1.45
    var rWristRot: Double = 0.0
    var useWorldToolRot: Boolean = true
    var toolWorldRot: Double = 0.45
    var toolScale: Double = 1.0
    var toolType: ChefToolType = ChefToolType.SPATULA
    var slashAlpha: Double = 0.0
    var spatulaTrail: Double = 0.0

    // 砧板切菜与燃气灶火焰道具状态
    var counterAlpha: Double = -1.0
    var boardAlpha: Double = 0.0
    var boardShake: Double = 0.0
    var chopIndex: Int = -1
    var chopSub: Double = 0.0
    var stoveAlpha: Double = 0.0
    var sparkAlpha: Double = 0.0
    var flameLevel: Double = 0.0
    var knobAngle: Double = 0.0
    var steamLevel: Double = 0.0

    // 颠勺抛物线、礼花庆典与开屏气泡/铭牌状态
    var tossActive: Boolean = false
    var tossIndex: Int = 0
    var tossU: Double = -1.0
    var celebration: Double = 0.0
    var greetingBubble: Double = 0.0
    var rainbowJuggle: Double = 0.0
    var juggleU: Double = -1.0
    var splashTitle: Double = 0.0
    var bubbleText: String = "大饼小厨娘开工啦 ♪"
    var splashSubtitle: String = "小厨娘的鲜味魔法厨房"

    // 6 通道连续情绪贴纸与 10 通道扩展道具（含 16 个子通道）
    var emotionFx: ChefEmotionFX = ChefEmotionFX()
    var extraProp: ChefExtraProp = ChefExtraProp()

    // 120Hz 二阶物理弹簧阻尼注入字段（厨师帽、双侧大波浪后发、左右刘海）
    var hatSpringRot: Double = 0.0
    var hatSpringY: Double = 0.0
    var hatSpringSquash: Double = 0.0
    var hairLSpring: Double = 0.0
    var hairRSpring: Double = 0.0
    var bangsLSpring: Double = 0.0
    var bangsRSpring: Double = 0.0
}

/**
 * 单套骨骼动画编舞定义（5 套做菜 + 5 套开屏统一结构）
 */
@Immutable
class ChefRigVariant(
    val id: String,
    val index: Int,
    val title: String,
    val mode: ChefRigMode,
    val duration: Double,
    val phases: List<ChefPhaseInfo>,
    val evaluate: (Double, ChefRigPose) -> Unit
) {
    /**
     * 查询指定时刻所属的阶段标签文案
     */
    fun phaseLabel(atTime: Double): String {
        if (phases.isEmpty()) return title
        val clamped = ChefRigMath.clamp(atTime, 0.0, duration)
        for (ph in phases) {
            if (clamped >= ph.t0 && clamped <= ph.t1) {
                return ph.label
            }
        }
        return phases.lastOrNull()?.label ?: title
    }

    /**
     * 查询当前所处阶段索引（0..phases.lastIndex）
     */
    fun activePhaseIndex(atTime: Double): Int {
        if (phases.isEmpty()) return 0
        val clamped = ChefRigMath.clamp(atTime, 0.0, duration)
        for (idx in phases.indices) {
            val ph = phases[idx]
            if (clamped >= ph.t0 && clamped < ph.t1) {
                return idx
            }
        }
        return max(0, phases.size - 1)
    }
}

/**
 * 零分配高精度骨骼缓动与脉冲数学工具集
 */
object ChefRigMath {
    @Suppress("NOTHING_TO_INLINE")
    inline fun clamp(v: Double, minVal: Double, maxVal: Double): Double =
        max(minVal, min(maxVal, v))

    @Suppress("NOTHING_TO_INLINE")
    inline fun clampF(v: Float, minVal: Float, maxVal: Float): Float =
        max(minVal, min(maxVal, v))

    @Suppress("NOTHING_TO_INLINE")
    inline fun lerp(a: Double, b: Double, t: Double): Double =
        a + (b - a) * t

    @Suppress("NOTHING_TO_INLINE")
    inline fun invLerp(a: Double, b: Double, v: Double): Double {
        val diff = b - a
        val denom = if (abs(diff) < 1e-6) {
            if (diff < 0.0) -1e-6 else 1e-6
        } else {
            diff
        }
        return clamp((v - a) / denom, 0.0, 1.0)
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun smoothstep(t: Double): Double {
        val x = clamp(t, 0.0, 1.0)
        return x * x * (3.0 - 2.0 * x)
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun easeOutCubic(t: Double): Double {
        val x = 1.0 - clamp(t, 0.0, 1.0)
        return 1.0 - x * x * x
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun easeInCubic(t: Double): Double {
        val x = clamp(t, 0.0, 1.0)
        return x * x * x
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun easeInOutSine(t: Double): Double =
        -(cos(Math.PI * clamp(t, 0.0, 1.0)) - 1.0) * 0.5

    @Suppress("NOTHING_TO_INLINE")
    inline fun easeOutBack(t: Double, s: Double = 1.70158): Double {
        val x = clamp(t, 0.0, 1.0) - 1.0
        return 1.0 + x * x * ((s + 1.0) * x + s)
    }

    @Suppress("NOTHING_TO_INLINE")
    inline fun blinkPulse(t: Double, center: Double, halfWidth: Double): Double {
        if (halfWidth <= 1e-6) return 0.0
        val d = abs(t - center)
        return if (d < halfWidth) cos((d / halfWidth) * (Math.PI * 0.5)) else 0.0
    }

    /**
     * 与 Swift `truncatingRemainder(dividingBy:)` 等价的浮点取余，且保证正模下用于循环周期时稳定
     */
    @Suppress("NOTHING_TO_INLINE")
    inline fun positiveMod(value: Double, modulus: Double): Double {
        if (modulus <= 1e-9) return 0.0
        val rem = value % modulus
        return if (rem < 0.0) rem + modulus else rem
    }
}

/**
 * 120Hz 预积分周期闭合二阶物理弹簧阻尼表缓存器（按 variant.id 独立缓存）
 */
object ChefSpringSolver {
    private class SpringSample(
        val hatRot: Double,
        val hatY: Double,
        val hairL: Double,
        val hairR: Double,
        val bangL: Double,
        val bangR: Double
    )

    private class SpringTable(
        val frames: Int,
        val duration: Double,
        val samples: Array<SpringSample>
    )

    private const val SPRING_STEP: Double = 1.0 / 120.0
    private val cache = ConcurrentHashMap<String, SpringTable>()

    /**
     * 求解给定编舞剧本在指定时刻的完整姿态（含 120Hz 弹簧发丝与厨师帽惯性）
     */
    fun evaluatePose(variant: ChefRigVariant, time: Double): ChefRigPose {
        val dur = max(0.10, variant.duration)
        val normalizedT = normalizeTime(time, duration = dur, mode = variant.mode)

        val pose = ChefRigPose(mode = variant.mode, t = normalizedT)
        variant.evaluate(normalizedT, pose)

        val table = springTable(variant)
        if (table.frames <= 0 || table.samples.isEmpty()) {
            return pose
        }

        val exact = ChefRigMath.clamp(
            (pose.t / table.duration) * table.frames.toDouble(),
            0.0,
            table.frames.toDouble() - 1e-5
        )
        val baseIndex = floor(exact).toInt()
        val i0 = max(0, min(table.frames - 1, baseIndex % table.frames))
        val i1 = if (variant.mode == ChefRigMode.SPLASH) {
            min(table.frames - 1, i0 + 1)
        } else {
            (i0 + 1) % table.frames
        }
        val frac = exact - floor(exact)

        val s0 = table.samples[i0]
        val s1 = table.samples[i1]

        pose.hatSpringRot = ChefRigMath.lerp(s0.hatRot, s1.hatRot, frac)
        pose.hatSpringY = ChefRigMath.lerp(s0.hatY, s1.hatY, frac)
        pose.hatSpringSquash = ChefRigMath.clamp(-pose.hatSpringY * 0.011, -0.06, 0.06)
        pose.hairLSpring = ChefRigMath.lerp(s0.hairL, s1.hairL, frac)
        pose.hairRSpring = ChefRigMath.lerp(s0.hairR, s1.hairR, frac)
        pose.bangsLSpring = ChefRigMath.lerp(s0.bangL, s1.bangL, frac)
        pose.bangsRSpring = ChefRigMath.lerp(s0.bangR, s1.bangR, frac)

        return pose
    }

    private fun normalizeTime(rawTime: Double, duration: Double, mode: ChefRigMode): Double {
        if (rawTime <= 0.0) return 0.0
        if (mode == ChefRigMode.SPLASH) {
            // 开屏动画在尾段定格淡出，不回绕到 0s 以防尾帧闪回初态
            return ChefRigMath.clamp(rawTime, 0.0, max(0.0, duration - 0.0001))
        }
        if (rawTime < duration) {
            return rawTime
        }
        return ChefRigMath.positiveMod(rawTime, duration)
    }

    private fun springTable(variant: ChefRigVariant): SpringTable {
        cache[variant.id]?.let { return it }

        val dur = max(0.10, variant.duration)
        val frames = max(2, (dur / SPRING_STEP).roundToInt())
        val baseRootY = DoubleArray(frames)
        val baseHeadRot = DoubleArray(frames)
        val scratchPose = ChefRigPose(mode = variant.mode, t = 0.0)

        for (i in 0 until frames) {
            val t = i.toDouble() * SPRING_STEP
            scratchPose.t = t
            variant.evaluate(t, scratchPose)
            baseRootY[i] = scratchPose.rootY
            baseHeadRot[i] = scratchPose.headRot
        }

        var hatRot = 0.0
        var hatRotV = 0.0
        var hatY = 0.0
        var hatYV = 0.0
        var hairL = 0.0
        var hairLV = 0.0
        var hairR = 0.0
        var hairRV = 0.0
        var bangL = 0.0
        var bangLV = 0.0
        var bangR = 0.0
        var bangRV = 0.0

        val zeroSample = SpringSample(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        val out = Array(frames) { zeroSample }

        val totalPasses = if (variant.mode == ChefRigMode.COOK) 2 else 1
        val dt = SPRING_STEP
        val invTwoDt = 1.0 / (2.0 * dt)
        val invDtSq = 1.0 / (dt * dt)

        for (pass in 0 until totalPasses) {
            for (i in 0 until frames) {
                val prevIdx = if (variant.mode == ChefRigMode.COOK) {
                    (i - 1 + frames) % frames
                } else {
                    max(0, i - 1)
                }
                val nextIdx = if (variant.mode == ChefRigMode.COOK) {
                    (i + 1) % frames
                } else {
                    min(frames - 1, i + 1)
                }

                val prevRootY = baseRootY[prevIdx]
                val currRootY = baseRootY[i]
                val nextRootY = baseRootY[nextIdx]

                val vy = ChefRigMath.clamp((nextRootY - prevRootY) * invTwoDt, -260.0, 260.0)
                val ay = ChefRigMath.clamp(
                    (nextRootY - 2.0 * currRootY + prevRootY) * invDtSq,
                    -2200.0,
                    2200.0
                )
                val vHeadRot = ChefRigMath.clamp(
                    (baseHeadRot[nextIdx] - baseHeadRot[prevIdx]) * invTwoDt,
                    -12.0,
                    12.0
                )

                val hatYForce = -ay * 0.010 - vy * 0.040 - 240.0 * hatY - 15.0 * hatYV
                hatYV += hatYForce * dt
                hatY = ChefRigMath.clamp(hatY + hatYV * dt, -8.0, 8.0)

                val hatRotForce = -vHeadRot * 1.5 + vy * 0.006 - 195.0 * hatRot - 13.5 * hatRotV
                hatRotV += hatRotForce * dt
                hatRot = ChefRigMath.clamp(hatRot + hatRotV * dt, -0.18, 0.18)

                val targetHairOut = ChefRigMath.clamp(-vy * 0.0014 - ay * 0.00009, -0.24, 0.28)
                val hairLForce = (targetHairOut - vHeadRot * 0.04 - hairL) * 155.0 - 11.5 * hairLV
                hairLV += hairLForce * dt
                hairL = ChefRigMath.clamp(hairL + hairLV * dt, -0.26, 0.28)

                val hairRForce = (-targetHairOut * 0.95 - vHeadRot * 0.04 - hairR) * 145.0 - 11.0 * hairRV
                hairRV += hairRForce * dt
                hairR = ChefRigMath.clamp(hairR + hairRV * dt, -0.28, 0.26)

                val bangLForce = (targetHairOut * 0.4 - vHeadRot * 0.02 - bangL) * 210.0 - 14.0 * bangLV
                bangLV += bangLForce * dt
                bangL = ChefRigMath.clamp(bangL + bangLV * dt, -0.12, 0.12)

                val bangRForce = (-targetHairOut * 0.4 - vHeadRot * 0.02 - bangR) * 205.0 - 14.0 * bangRV
                bangRV += bangRForce * dt
                bangR = ChefRigMath.clamp(bangR + bangRV * dt, -0.12, 0.12)

                if (pass == totalPasses - 1) {
                    out[i] = SpringSample(
                        hatRot = hatRot,
                        hatY = hatY,
                        hairL = hairL,
                        hairR = hairR,
                        bangL = bangL,
                        bangR = bangR
                    )
                }
            }
        }

        val built = SpringTable(frames = frames, duration = dur, samples = out)
        cache[variant.id] = built
        return built
    }
}

/**
 * 5×5 做菜与开屏动画盲盒抽取器（读写 AppPrefs 保证连续两次绝不重复）
 */
object ChefVariantPicker {

    /**
     * 随机抽取下一版做菜编舞（连续两次绝不重复）
     */
    fun nextCookVariant(prefs: AppPrefs, excludingId: String? = null): ChefRigVariant {
        val rawStored = prefs.lastCookVariantId
        val storedId = if (rawStored.isNullOrBlank()) null else rawStored
        val chosen = pickVariant(
            list = ChefRigChoreo.cookVariants,
            storedId = storedId,
            excludingId = excludingId
        )
        prefs.lastCookVariantId = chosen.id
        return chosen
    }

    /**
     * 随机抽取下一版开屏编舞（连续两次绝不重复）
     */
    fun nextSplashVariant(prefs: AppPrefs, excludingId: String? = null): ChefRigVariant {
        val rawStored = prefs.lastSplashVariantId
        val storedId = if (rawStored.isNullOrBlank()) null else rawStored
        val chosen = pickVariant(
            list = ChefRigChoreo.splashVariants,
            storedId = storedId,
            excludingId = excludingId
        )
        prefs.lastSplashVariantId = chosen.id
        return chosen
    }

    /**
     * 规范化盲盒展示序号为 1..5
     */
    fun displayIndex(variant: ChefRigVariant): Int {
        if (variant.index in 1..5) return variant.index
        val parsed = variant.id.substringAfterLast('-', "").toIntOrNull()
        if (parsed != null && parsed >= 1) return parsed
        return variant.index + 1
    }

    private fun pickVariant(
        list: List<ChefRigVariant>,
        storedId: String?,
        excludingId: String?
    ): ChefRigVariant {
        require(list.isNotEmpty()) { "ChefRigVariant 列表不能为空" }
        if (list.size == 1) return list[0]

        val primaryForbidden = excludingId?.takeIf { it.isNotBlank() } ?: storedId
        val candidates = if (primaryForbidden != null) {
            val filtered = list.filter { it.id != primaryForbidden }
            filtered.ifEmpty { list }
        } else {
            list
        }
        return candidates[Random.nextInt(candidates.size)]
    }
}
