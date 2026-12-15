package com.home.dabingkitchenfresh.ui.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 大饼小厨娘 Live2D + 14 关节骨骼动画 · 5 版做菜 (4.20s) × 5 版开屏 (2.80s) 全量编舞引擎。
 * 1:1 移植自 iPad v1.4.0 原画骨骼剧本，所有分幕均拆分为独立清晰私有函数。
 */
object ChefRigChoreo {

    private class WokTossWave(
        val bodyDip: Double,
        val armLift: Double,
        val wristSnap: Double,
        val tossU: Double
    )

    // =========================================================================
    // 一、5 版做菜编舞注册表（每版 4.20s，严卡 3.92s 立体声厨房配音）
    // =========================================================================

    /** 1. 猛火三连颠勺 */
    val cook1: ChefRigVariant = ChefRigVariant(
        id = "cook-1",
        index = 1,
        title = "猛火三连颠勺",
        mode = ChefRigMode.COOK,
        duration = 4.20,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 1.05, label = "专注切菜"),
            ChefPhaseInfo(t0 = 1.05, t1 = 1.38, label = "蓝焰点火"),
            ChefPhaseInfo(t0 = 1.38, t1 = 2.80, label = "三连颠勺"),
            ChefPhaseInfo(t0 = 2.80, t1 = 4.20, label = "荣耀出锅")
        ),
        evaluate = ::evaluateCook1
    )

    /** 2. 无影刀光爆炒 */
    val cook2: ChefRigVariant = ChefRigVariant(
        id = "cook-2",
        index = 2,
        title = "无影刀光爆炒",
        mode = ChefRigMode.COOK,
        duration = 4.20,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 1.05, label = "旋风刀影"),
            ChefPhaseInfo(t0 = 1.05, t1 = 1.38, label = "挥铲燃焰"),
            ChefPhaseInfo(t0 = 1.38, t1 = 2.80, label = "极速滑锅"),
            ChefPhaseInfo(t0 = 2.80, t1 = 4.20, label = "帅气收铲")
        ),
        evaluate = ::evaluateCook2
    )

    /** 3. 优雅魔法洒盐 */
    val cook3: ChefRigVariant = ChefRigVariant(
        id = "cook-3",
        index = 3,
        title = "优雅魔法洒盐",
        mode = ChefRigMode.COOK,
        duration = 4.20,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 1.05, label = "欢快备料"),
            ChefPhaseInfo(t0 = 1.05, t1 = 1.38, label = "热油滋啦"),
            ChefPhaseInfo(t0 = 1.38, t1 = 2.80, label = "魔法洒盐"),
            ChefPhaseInfo(t0 = 2.80, t1 = 4.20, label = "闻香出锅")
        ),
        evaluate = ::evaluateCook3
    )

    /** 4. 神仙掀盖爆香 */
    val cook4: ChefRigVariant = ChefRigVariant(
        id = "cook-4",
        index = 4,
        title = "神仙掀盖爆香",
        mode = ChefRigMode.COOK,
        duration = 4.20,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 1.05, label = "精细切配"),
            ChefPhaseInfo(t0 = 1.05, t1 = 1.38, label = "点火扣盖"),
            ChefPhaseInfo(t0 = 1.38, t1 = 2.80, label = "焖煮掀盖"),
            ChefPhaseInfo(t0 = 2.80, t1 = 4.20, label = "金光出锅")
        ),
        evaluate = ::evaluateCook4
    )

    /** 5. 元气偷尝一口 */
    val cook5: ChefRigVariant = ChefRigVariant(
        id = "cook-5",
        index = 5,
        title = "元气偷尝一口",
        mode = ChefRigMode.COOK,
        duration = 4.20,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 1.05, label = "轻快切菜"),
            ChefPhaseInfo(t0 = 1.05, t1 = 1.38, label = "元气点火"),
            ChefPhaseInfo(t0 = 1.38, t1 = 2.80, label = "吹气偷尝"),
            ChefPhaseInfo(t0 = 2.80, t1 = 4.20, label = "幸福递菜")
        ),
        evaluate = ::evaluateCook5
    )

    /** 全部 5 版做菜动画变体列表 */
    val cookVariants: List<ChefRigVariant> = listOf(cook1, cook2, cook3, cook4, cook5)

    // =========================================================================
    // 二、5 版开屏编舞注册表（每版 2.80s）
    // =========================================================================

    /** 1. 单手花式颠锅 */
    val splash1: ChefRigVariant = ChefRigVariant(
        id = "splash-1",
        index = 1,
        title = "单手花式颠锅",
        mode = ChefRigMode.SPLASH,
        duration = 2.80,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 0.75, label = "蹦跳登场"),
            ChefPhaseInfo(t0 = 0.75, t1 = 1.95, label = "单手颠锅"),
            ChefPhaseInfo(t0 = 1.95, t1 = 2.80, label = "招牌定格")
        ),
        evaluate = ::evaluateSplash1
    )

    /** 2. 樱花半空斩菜 */
    val splash2: ChefRigVariant = ChefRigVariant(
        id = "splash-2",
        index = 2,
        title = "樱花半空斩菜",
        mode = ChefRigMode.SPLASH,
        duration = 2.80,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 0.70, label = "侧滑亮刀"),
            ChefPhaseInfo(t0 = 0.70, t1 = 1.85, label = "凌空三斩"),
            ChefPhaseInfo(t0 = 1.85, t1 = 2.80, label = "收刀软萌")
        ),
        evaluate = ::evaluateSplash2
    )

    /** 3. 掀盖礼花惊喜 */
    val splash3: ChefRigVariant = ChefRigVariant(
        id = "splash-3",
        index = 3,
        title = "掀盖礼花惊喜",
        mode = ChefRigMode.SPLASH,
        duration = 2.80,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 0.75, label = "锅后探头"),
            ChefPhaseInfo(t0 = 0.75, t1 = 1.75, label = "掀盖礼花"),
            ChefPhaseInfo(t0 = 1.75, t1 = 2.80, label = "元气迎客")
        ),
        evaluate = ::evaluateSplash3
    )

    /** 4. 鲜蔬杂技圆环 */
    val splash4: ChefRigVariant = ChefRigVariant(
        id = "splash-4",
        index = 4,
        title = "鲜蔬杂技圆环",
        mode = ChefRigMode.SPLASH,
        duration = 2.80,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 0.70, label = "轻跳开场"),
            ChefPhaseInfo(t0 = 0.70, t1 = 1.90, label = "鲜蔬转环"),
            ChefPhaseInfo(t0 = 1.90, t1 = 2.80, label = "挥铲收菜")
        ),
        evaluate = ::evaluateSplash4
    )

    /** 5. 闻香陶醉开饭 */
    val splash5: ChefRigVariant = ChefRigVariant(
        id = "splash-5",
        index = 5,
        title = "闻香陶醉开饭",
        mode = ChefRigMode.SPLASH,
        duration = 2.80,
        phases = listOf(
            ChefPhaseInfo(t0 = 0.00, t1 = 0.95, label = "闻香陶醉"),
            ChefPhaseInfo(t0 = 0.95, t1 = 1.95, label = "惊喜端锅"),
            ChefPhaseInfo(t0 = 1.95, t1 = 2.80, label = "等你开火")
        ),
        evaluate = ::evaluateSplash5
    )

    /** 全部 5 版开屏动画变体列表 */
    val splashVariants: List<ChefRigVariant> = listOf(splash1, splash2, splash3, splash4, splash5)

    // =========================================================================
    // 三、做菜通用辅助与物理平滑过渡
    // =========================================================================

    private fun resetCookPose(p: ChefRigPose, t: Double) {
        p.mode = ChefRigMode.COOK
        p.t = t
        p.stageZoom = 1.0
        p.rootX = 0.0
        p.rootY = 0.0
        p.rootRot = 0.0
        p.rootSX = 1.0
        p.rootSY = 1.0
        p.torsoRot = 0.0
        p.headX = 0.0
        p.headY = 0.0
        p.headRot = 0.0
        p.lookX = 0.0
        p.lookY = 0.0
        p.blink = 0.0
        p.eyeStyle = ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.mouthScale = 1.0

        p.lShoulderRot = -0.45
        p.lElbowRot = 1.60
        p.lWristRot = 0.0
        p.wokVisible = true
        p.wokSlideX = 0.0
        p.wokTilt = 0.0
        p.wokGlow = 0.45
        p.dishProgress = 1.0
        p.leftHandMode = ChefLeftHandMode.GRIP

        p.rShoulderRot = 0.55
        p.rElbowRot = -1.45
        p.rWristRot = 0.0
        p.useWorldToolRot = true
        p.toolWorldRot = 0.45
        p.toolType = ChefToolType.SPATULA

        p.slashAlpha = 0.0
        p.spatulaTrail = 0.0
        p.boardAlpha = 0.0
        p.boardShake = 0.0
        p.chopIndex = -1
        p.chopSub = 0.0

        p.stoveAlpha = 0.0
        p.sparkAlpha = 0.0
        p.flameLevel = 0.0
        p.knobAngle = 0.0

        p.tossActive = false
        p.tossIndex = 0
        p.tossU = -1.0
        p.celebration = 0.0
        p.greetingBubble = 0.0
        p.rainbowJuggle = 0.0
        p.juggleU = -1.0
        p.splashTitle = 0.0

        p.emotionFx.reset()
        p.extraProp.reset()
    }

    private fun finalizeFxBounds(p: ChefRigPose) {
        p.emotionFx.sweatDrop = ChefRigMath.clamp(p.emotionFx.sweatDrop, 0.0, 1.0)
        p.emotionFx.blushBoost = ChefRigMath.clamp(p.emotionFx.blushBoost, 0.0, 1.0)
        p.emotionFx.musicNotes = ChefRigMath.clamp(p.emotionFx.musicNotes, 0.0, 1.0)
        p.emotionFx.loveHearts = ChefRigMath.clamp(p.emotionFx.loveHearts, 0.0, 1.0)
        p.emotionFx.confidentSpark = ChefRigMath.clamp(p.emotionFx.confidentSpark, 0.0, 1.0)
        p.emotionFx.blowAir = ChefRigMath.clamp(p.emotionFx.blowAir, 0.0, 1.0)

        p.extraProp.saltRain = ChefRigMath.clamp(p.extraProp.saltRain, 0.0, 1.0)
        p.extraProp.lidProgress = ChefRigMath.clamp(p.extraProp.lidProgress, 0.0, 1.0)
        p.extraProp.lidLift = ChefRigMath.clamp(p.extraProp.lidLift, 0.0, 1.0)
        p.extraProp.lidShake = ChefRigMath.clamp(p.extraProp.lidShake, 0.0, 1.0)
        p.extraProp.goldenBurst = ChefRigMath.clamp(p.extraProp.goldenBurst, 0.0, 1.0)
        p.extraProp.tasteScoop = ChefRigMath.clamp(p.extraProp.tasteScoop, 0.0, 1.0)
        p.extraProp.whirlwindSlash = ChefRigMath.clamp(p.extraProp.whirlwindSlash, 0.0, 1.0)
        p.extraProp.aromaHeartCloud = ChefRigMath.clamp(p.extraProp.aromaHeartCloud, 0.0, 1.0)
        p.extraProp.airChopProgress = ChefRigMath.clamp(p.extraProp.airChopProgress, 0.0, 1.0)
        p.extraProp.juggleRing = ChefRigMath.clamp(p.extraProp.juggleRing, 0.0, 1.0)

        p.tossIndex = min(2, max(0, p.tossIndex))
    }

    /**
     * 通用单次抛锅运动求解（C1 连续平滑加速，使 120Hz 弹簧发丝/厨师帽自然弹跳无尖刺）
     */
    private fun computeWokTossWave(sub: Double, intensity: Double): WokTossWave {
        val bodyDip: Double
        val armLift: Double
        val wristSnap: Double
        when {
            sub < 0.24 -> {
                val k = ChefRigMath.easeInOutSine(sub / 0.24)
                bodyDip = k * 6.0 * intensity
                armLift = -k * 0.45 * intensity
                wristSnap = -k * 0.26 * intensity
            }
            sub < 0.48 -> {
                val k = ChefRigMath.smoothstep((sub - 0.24) / 0.24)
                bodyDip = ChefRigMath.lerp(6.0 * intensity, -8.2 * intensity, k)
                armLift = ChefRigMath.lerp(-0.45 * intensity, 1.02 * intensity, k)
                wristSnap = ChefRigMath.lerp(-0.26 * intensity, 0.45 * intensity, k)
            }
            sub < 0.84 -> {
                val k = ChefRigMath.easeInOutSine((sub - 0.48) / 0.36)
                bodyDip = ChefRigMath.lerp(-8.2 * intensity, 2.2 * intensity, k)
                armLift = ChefRigMath.lerp(1.02 * intensity, -0.15 * intensity, k)
                wristSnap = ChefRigMath.lerp(0.45 * intensity, -0.06, k)
            }
            else -> {
                val k = ChefRigMath.easeInOutSine((sub - 0.84) / 0.16)
                bodyDip = ChefRigMath.lerp(2.2 * intensity, 0.0, k)
                armLift = ChefRigMath.lerp(-0.15 * intensity, 0.0, k)
                wristSnap = ChefRigMath.lerp(-0.06, 0.0, k)
            }
        }
        val tossU = if (sub in 0.25..0.92) (sub - 0.25) / 0.67 else -1.0
        return WokTossWave(bodyDip, armLift, wristSnap, tossU)
    }

    /**
     * 尾帧 4.08~4.20s 循环收势平滑过渡至备料初态，保障循环与弹簧表无缝衔接
     */
    private fun applyLoopTailBlend(
        p: ChefRigPose,
        t: Double,
        rSh0: Double = 0.46,
        rEl0: Double = -1.42,
        toolRot0: Double = -0.56
    ) {
        if (t <= 4.08) return
        val u = ChefRigMath.smoothstep(ChefRigMath.invLerp(4.08, 4.20, t))
        p.lShoulderRot = ChefRigMath.lerp(p.lShoulderRot, -0.10, u)
        p.lElbowRot = ChefRigMath.lerp(p.lElbowRot, 0.56, u)
        p.rShoulderRot = ChefRigMath.lerp(p.rShoulderRot, rSh0, u)
        p.rElbowRot = ChefRigMath.lerp(p.rElbowRot, rEl0, u)
        p.toolWorldRot = ChefRigMath.lerp(p.toolWorldRot, toolRot0, u)
        p.wokGlow = ChefRigMath.lerp(p.wokGlow, 0.20, u)
        p.celebration *= (1.0 - u)
    }

    // =========================================================================
    // 四、做菜 1：cook-1「猛火三连颠勺」
    // =========================================================================

    private fun evaluateCook1(t: Double, p: ChefRigPose) {
        resetCookPose(p, t)
        when {
            t < 1.05 -> evaluateCook1Act1(t, p)
            t < 1.38 -> evaluateCook1Act2(t, p)
            t < 2.80 -> evaluateCook1Act3(t, p)
            else -> evaluateCook1Act4(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateCook1Act1(t: Double, p: ChefRigPose) {
        val prepIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.00, 0.07, t))
        val fadeOut = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.93, 1.05, t))
        p.boardAlpha = ChefRigMath.lerp(0.85, 1.0, prepIn) * (1.0 - fadeOut)
        p.wokVisible = false
        p.leftHandMode = ChefLeftHandMode.PRESS_VEG
        p.toolType = ChefToolType.CLEAVER

        val cutStart = 0.05
        val cutDur = 0.126
        val cutIdx = floor((t - cutStart) / cutDur).toInt()
        var chopWave = 0.0
        if (t >= cutStart && cutIdx in 0 until 7) {
            val sub = ((t - cutStart) - cutIdx.toDouble() * cutDur) / cutDur
            p.chopIndex = cutIdx
            p.chopSub = sub
            val boost = 1.0 + cutIdx.toDouble() * 0.035
            chopWave = if (sub < 0.37) {
                ChefRigMath.easeInCubic(sub / 0.37) * boost
            } else {
                (1.0 - ChefRigMath.easeOutCubic((sub - 0.37) / 0.63)) * boost
            }
            if (sub > 0.20 && sub < 0.58) {
                p.slashAlpha = sin(((sub - 0.20) / 0.38) * PI)
            }
            if (sub > 0.32 && sub < 0.55) {
                p.boardShake = sin(((sub - 0.32) / 0.23) * PI) * 2.35
            }
        }

        p.torsoRot = ChefRigMath.lerp(0.01, 0.065, prepIn) * (1.0 - fadeOut * 0.6)
        p.headRot = ChefRigMath.lerp(0.02, 0.11, prepIn) * (1.0 - fadeOut * 0.6) + chopWave * 0.030
        p.headY = 2.6 * prepIn * (1.0 - fadeOut)
        p.lookX = -0.32 * prepIn
        p.lookY = 0.58 * prepIn

        p.rootY = chopWave * 2.3
        p.rootSX = 1.0 + chopWave * 0.015
        p.rootSY = 1.0 - chopWave * 0.015

        val prog = ChefRigMath.clamp((t - cutStart) / 0.88, 0.0, 1.0)
        p.lShoulderRot = ChefRigMath.lerp(-0.10 - prog * 0.035, -0.52, fadeOut)
        p.lElbowRot = ChefRigMath.lerp(0.56, 1.78, fadeOut)
        p.lWristRot = 0.08

        p.rShoulderRot = ChefRigMath.lerp(0.47 - chopWave * 0.15, 0.46, fadeOut)
        p.rElbowRot = ChefRigMath.lerp(-1.43 + chopWave * 0.38, -1.35, fadeOut)
        p.toolWorldRot = ChefRigMath.lerp(-0.58, 0.08, ChefRigMath.clamp(chopWave, 0.0, 1.15))

        p.mouthStyle = ChefMouthStyle.FOCUS_LINE
        p.eyeStyle = if (t > 0.68 && t < 0.82) ChefEyeStyle.TIGHT_SQUINT else ChefEyeStyle.NORMAL
        p.blink = max(
            ChefRigMath.blinkPulse(t = t, center = 0.42, halfWidth = 0.052),
            ChefRigMath.blinkPulse(t = t, center = 0.97, halfWidth = 0.048)
        )
        p.emotionFx.sweatDrop =
            ChefRigMath.smoothstep(ChefRigMath.invLerp(0.16, 0.42, t)) * (1.0 - fadeOut) * 0.92
    }

    private fun evaluateCook1Act2(t: Double, p: ChefRigPose) {
        val u = ChefRigMath.invLerp(1.05, 1.38, t)
        val toStir = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.27, 1.38, t))
        p.stoveAlpha = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.05, 1.16, t))
        p.wokVisible = true
        p.leftHandMode = ChefLeftHandMode.GRIP
        p.toolType = if (u < 0.78) ChefToolType.NONE else ChefToolType.SPATULA
        p.dishProgress = 0.25
        p.wokGlow = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.18, 1.38, t)) * 0.52

        val placeEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.05, 1.24, t), s = 1.35)
        p.lShoulderRot = ChefRigMath.lerp(-0.52, -0.34, placeEase)
        p.lElbowRot = ChefRigMath.lerp(1.78, 1.36, placeEase)
        p.wokTilt = ChefRigMath.lerp(0.14, 0.0, placeEase)

        val reach = sin(ChefRigMath.clamp(ChefRigMath.invLerp(1.05, 1.29, t), 0.0, 1.0) * PI)
        val twist = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.13, 1.21, t))
        p.knobAngle = twist * (PI * 0.56)
        p.rShoulderRot = ChefRigMath.lerp(ChefRigMath.lerp(0.46, 0.34, reach), 0.60, toStir)
        p.rElbowRot = ChefRigMath.lerp(ChefRigMath.lerp(-1.35, 0.26, reach), -1.07, toStir)
        p.useWorldToolRot = u >= 0.78
        p.rWristRot = twist * 0.66 * (1.0 - toStir)
        p.toolWorldRot = 0.68

        if (t in 1.15..1.28) {
            p.sparkAlpha = sin(ChefRigMath.invLerp(1.15, 1.28, t) * PI)
        }
        if (t >= 1.18) {
            val fireIn = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.18, 1.33, t), s = 2.15)
            p.flameLevel = ChefRigMath.clamp(fireIn * 0.88, 0.0, 1.25)
        }

        val ignited = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.17, 1.25, t))
        val hopWave = sin(ChefRigMath.invLerp(1.15, 1.38, t) * PI)
        p.torsoRot = ChefRigMath.lerp(0.025, 0.0, toStir) - hopWave * 0.03
        p.headRot = ChefRigMath.lerp(0.045, 0.05, toStir) - hopWave * 0.06
        p.rootY = -hopWave * 3.8
        p.lookX = ChefRigMath.lerp(-0.45, -0.22, ignited)
        p.lookY = ChefRigMath.lerp(0.50, 0.22, ignited)

        if (ignited > 0.35) {
            p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
            p.mouthStyle = ChefMouthStyle.WOW_O
            p.emotionFx.blushBoost = 0.38 * ignited
        } else {
            p.eyeStyle = ChefEyeStyle.NORMAL
            p.mouthStyle = ChefMouthStyle.FOCUS_LINE
        }
    }

    private fun evaluateCook1Act3(t: Double, p: ChefRigPose) {
        p.stoveAlpha = 1.0
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.tossActive = true

        val local = t - 1.38
        val dur3 = 1.42
        val cycleDur = dur3 / 3.0
        val idx = min(2, max(0, floor(local / cycleDur).toInt()))
        val sub = (local - idx.toDouble() * cycleDur) / cycleDur
        val intensity = when (idx) {
            0 -> 0.86
            1 -> 1.06
            else -> 1.26
        }

        p.tossIndex = idx
        p.dishProgress = ChefRigMath.lerp(0.35, 0.96, local / dur3)

        val w = computeWokTossWave(sub = sub, intensity = intensity)
        p.tossU = w.tossU

        p.rootY = w.bodyDip
        p.rootSX = 1.0 + (w.bodyDip / 165.0)
        p.rootSY = 1.0 - (w.bodyDip / 150.0)
        p.torsoRot = (if (w.bodyDip > 0.0) 0.052 else -0.048) * (abs(w.bodyDip) / 8.0)

        p.lShoulderRot = -0.34 - w.armLift * 0.26
        p.lElbowRot = 1.36 + w.armLift * 0.52
        p.wokTilt = w.wristSnap
        p.wokGlow = 0.56 + max(0.0, w.armLift) * 0.36
        p.flameLevel = 0.88 + max(0.0, w.armLift) * 0.58 + 0.12 * sin(t * 38.0)

        val stirAngle = sub * PI * 2.0
        p.rShoulderRot = 0.60 + sin(stirAngle) * 0.19
        p.rElbowRot = -1.38 + cos(stirAngle) * 0.31
        p.toolWorldRot = 0.38 + sin(stirAngle + 0.7) * 0.44 - max(0.0, w.armLift) * 0.35
        p.spatulaTrail = if (sub > 0.28 && sub < 0.86) {
            sin(ChefRigMath.invLerp(0.28, 0.86, sub) * PI)
        } else {
            0.0
        }

        val airLook = if (p.tossU >= 0.0) sin(p.tossU * PI) else 0.0
        p.headRot = ChefRigMath.lerp(0.05, -0.11 * intensity, airLook)
        p.headY = -airLook * 2.6
        p.lookX = -0.22 + cos(stirAngle) * 0.12
        p.lookY = ChefRigMath.lerp(0.28, -0.70, airLook)

        when (idx) {
            0 -> {
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.eyeStyle = if (sub > 0.34 && sub < 0.72) ChefEyeStyle.WINK_R else ChefEyeStyle.NORMAL
                p.emotionFx.confidentSpark =
                    sin(ChefRigMath.clamp(ChefRigMath.invLerp(0.22, 0.84, sub), 0.0, 1.0) * PI) * 0.88
            }
            1 -> {
                p.eyeStyle = if (sub > 0.14 && sub < 0.90) ChefEyeStyle.TIGHT_SQUINT else ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.PUFF_BLOW
                p.emotionFx.blowAir =
                    sin(ChefRigMath.clamp(ChefRigMath.invLerp(0.16, 0.88, sub), 0.0, 1.0) * PI)
                p.emotionFx.sweatDrop = 0.78 * sin(sub * PI)
            }
            else -> {
                p.eyeStyle = if (airLook > 0.20) ChefEyeStyle.STARRY else ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = if (sub < 0.34) ChefMouthStyle.WOW_O else ChefMouthStyle.HAPPY_D
                p.emotionFx.blushBoost = 0.55
                p.emotionFx.confidentSpark = airLook * 0.92
            }
        }
    }

    private fun evaluateCook1Act4(t: Double, p: ChefRigPose) {
        val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(2.80, 3.20, t), s = 1.46)
        val loopEase = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(4.02, 4.18, t))
        val victoryHop = sin(ChefRigMath.invLerp(2.80, 3.12, t) * PI)

        p.stoveAlpha = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.80, 3.06, t))
        p.flameLevel = p.stoveAlpha * 0.52
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.dishProgress = 1.0
        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.88, 3.16, t))
        p.wokGlow = 0.86 + 0.14 * sin(t * 8.0)

        val breath =
            sin((t - 3.12) * 5.4) * ChefRigMath.smoothstep(ChefRigMath.invLerp(3.05, 3.25, t)) * loopEase
        p.rootY = -victoryHop * 3.8 + breath * 1.8
        p.rootSX = 1.0 - victoryHop * 0.018 - breath * 0.010
        p.rootSY = 1.0 + victoryHop * 0.020 + breath * 0.010
        p.torsoRot = (-victoryHop * 0.025 + breath * 0.01) * loopEase
        p.headRot = (ChefRigMath.lerp(0.05, -0.015, settle) + sin((t - 2.80) * 4.4) * 0.022) * loopEase

        p.lShoulderRot = ChefRigMath.lerp(-0.34, -0.46, settle)
        p.lElbowRot = ChefRigMath.lerp(1.36, 1.62, settle) + breath * 0.03
        p.wokTilt = ChefRigMath.lerp(0.0, 0.015, settle) * loopEase

        val wave = sin((t - 2.80) * 11.5) * loopEase
        p.rShoulderRot = ChefRigMath.lerp(0.60, 2.34, settle) + wave * 0.10
        p.rElbowRot = ChefRigMath.lerp(-1.07, 0.42, settle) + wave * 0.20
        p.toolWorldRot = ChefRigMath.lerp(0.66, -1.42, settle) + wave * 0.30

        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.eyeStyle = if (t > 3.52 && t < 3.78) ChefEyeStyle.HAPPY_ARC else ChefEyeStyle.STARRY
        p.emotionFx.loveHearts = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.88, 3.14, t)) * loopEase
        p.emotionFx.blushBoost = 0.65 * ChefRigMath.smoothstep(ChefRigMath.invLerp(2.86, 3.10, t)) * loopEase

        applyLoopTailBlend(p, t = t, rSh0 = 0.47, rEl0 = -1.43, toolRot0 = -0.58)
    }

    // =========================================================================
    // 五、做菜 2：cook-2「无影刀光爆炒」
    // =========================================================================

    private fun evaluateCook2(t: Double, p: ChefRigPose) {
        resetCookPose(p, t)
        when {
            t < 1.05 -> evaluateCook2Act1(t, p)
            t < 1.38 -> evaluateCook2Act2(t, p)
            t < 2.80 -> evaluateCook2Act3(t, p)
            else -> evaluateCook2Act4(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateCook2Act1(t: Double, p: ChefRigPose) {
        val prepIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.00, 0.07, t))
        val fadeOut = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.94, 1.05, t))
        p.boardAlpha = ChefRigMath.lerp(0.85, 1.0, prepIn) * (1.0 - fadeOut)
        p.wokVisible = false
        p.leftHandMode = ChefLeftHandMode.PRESS_VEG
        p.toolType = ChefToolType.CLEAVER

        val cutStart = 0.12
        val cutDur = 0.074
        val cutIdx = floor((t - cutStart) / cutDur).toInt()
        var chopWave = 0.0

        if (t < cutStart) {
            val poseIn = ChefRigMath.easeOutBack(ChefRigMath.invLerp(0.00, cutStart, t), s = 1.55)
            p.rShoulderRot = ChefRigMath.lerp(0.50, 0.70, poseIn)
            p.rElbowRot = ChefRigMath.lerp(-1.45, -1.65, poseIn)
            p.toolWorldRot = ChefRigMath.lerp(-0.35, -0.80, poseIn)
            p.torsoRot = -0.02 * poseIn
            p.headRot = -0.04 * poseIn
        } else if (cutIdx in 0 until 11) {
            val sub = ((t - cutStart) - cutIdx.toDouble() * cutDur) / cutDur
            p.chopIndex = cutIdx
            p.chopSub = sub
            chopWave = if (sub < 0.36) {
                ChefRigMath.easeInCubic(sub / 0.36)
            } else {
                1.0 - ChefRigMath.easeOutCubic((sub - 0.36) / 0.64)
            }

            p.slashAlpha = 0.62 + 0.38 * sin(sub * PI)
            p.boardShake = sin(sub * PI) * 2.85

            p.rShoulderRot = 0.50 - chopWave * 0.20 + sin(t * 58.0) * 0.032
            p.rElbowRot = -1.46 + chopWave * 0.44
            p.toolWorldRot = ChefRigMath.lerp(-0.72, 0.12, chopWave)

            val chopFocus = ChefRigMath.smoothstep(ChefRigMath.invLerp(cutStart, cutStart + 0.09, t))
            p.torsoRot = ChefRigMath.lerp(-0.02, 0.072, chopFocus) * (1.0 - fadeOut)
            p.headRot =
                ChefRigMath.lerp(-0.04, 0.090, chopFocus) + chopWave * 0.024 + sin(t * 42.0) * 0.014 * chopFocus
            p.headY = 2.8 * chopFocus * (1.0 - fadeOut)
        } else {
            val flourish = ChefRigMath.invLerp(0.934, 1.05, t)
            p.rShoulderRot = ChefRigMath.lerp(0.50, 0.62, flourish)
            p.rElbowRot = ChefRigMath.lerp(-1.46, -1.55, flourish)
            p.toolWorldRot = ChefRigMath.lerp(0.05, -0.65, flourish)
            p.slashAlpha = (1.0 - flourish) * 0.8
            p.torsoRot = ChefRigMath.lerp(0.07, 0.03, flourish)
            p.headRot = ChefRigMath.lerp(0.09, 0.03, flourish)
        }

        p.rootY = chopWave * 2.1
        p.rootSX = 1.0 + chopWave * 0.016
        p.rootSY = 1.0 - chopWave * 0.016
        p.lookX = -0.28
        p.lookY = if (t < cutStart) 0.20 else 0.55

        val prog = ChefRigMath.clamp((t - cutStart) / 0.82, 0.0, 1.0)
        p.lShoulderRot = ChefRigMath.lerp(-0.11 - prog * 0.04, -0.54, fadeOut)
        p.lElbowRot = ChefRigMath.lerp(0.58, 1.80, fadeOut)
        p.lWristRot = 0.08

        p.extraProp.whirlwindSlash = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.11, 0.22, t)) *
            (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.90, 1.03, t)))
        p.emotionFx.confidentSpark =
            ChefRigMath.smoothstep(ChefRigMath.invLerp(0.03, 0.14, t)) * (1.0 - fadeOut * 0.3) * 0.95

        p.mouthStyle = ChefMouthStyle.CAT_SMIRK
        p.eyeStyle = if (t > 0.48 && t < 0.76) ChefEyeStyle.NORMAL else ChefEyeStyle.WINK_R
    }

    private fun evaluateCook2Act2(t: Double, p: ChefRigPose) {
        p.stoveAlpha = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.05, 1.15, t))
        p.wokVisible = true
        p.leftHandMode = ChefLeftHandMode.GRIP
        p.toolType = ChefToolType.SPATULA
        p.useWorldToolRot = true
        p.dishProgress = 0.28

        val placeEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.05, 1.22, t), s = 1.40)
        p.lShoulderRot = ChefRigMath.lerp(-0.54, -0.35, placeEase)
        p.lElbowRot = ChefRigMath.lerp(1.80, 1.38, placeEase)
        p.wokTilt = ChefRigMath.lerp(0.14, 0.0, placeEase)

        if (t < 1.19) {
            val sweepDown = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(1.05, 1.19, t))
            p.rShoulderRot = ChefRigMath.lerp(0.62, 0.36, sweepDown)
            p.rElbowRot = ChefRigMath.lerp(-1.55, -0.22, sweepDown)
            p.toolWorldRot = ChefRigMath.lerp(-0.65, 0.68, sweepDown)
        } else {
            val sweepUp = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(1.19, 1.38, t))
            p.rShoulderRot = ChefRigMath.lerp(0.36, 0.68, sweepUp)
            p.rElbowRot = ChefRigMath.lerp(-0.22, -0.98, sweepUp)
            p.toolWorldRot = ChefRigMath.lerp(0.68, 0.71, sweepUp)
            p.spatulaTrail = sin(ChefRigMath.invLerp(1.17, 1.37, t) * PI)
        }

        p.knobAngle = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.12, 1.20, t)) * (PI * 0.62)
        if (t in 1.14..1.27) {
            p.sparkAlpha = sin(ChefRigMath.invLerp(1.14, 1.27, t) * PI)
        }
        if (t >= 1.17) {
            val fireSurge = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.17, 1.32, t), s = 2.45)
            p.flameLevel = ChefRigMath.clamp(fireSurge * 1.12, 0.0, 1.35)
        }
        p.wokGlow = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.17, 1.38, t)) * 0.65

        val ignited = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.16, 1.25, t))
        val hopWave = sin(ChefRigMath.invLerp(1.14, 1.38, t) * PI)
        p.rootY = -hopWave * 4.2
        p.torsoRot = ChefRigMath.lerp(0.03, -0.03, ignited)
        p.headRot = ChefRigMath.lerp(0.03, -0.04, ignited) - hopWave * 0.04
        p.lookX = -0.30
        p.lookY = ChefRigMath.lerp(0.42, 0.14, ignited)

        p.eyeStyle = if (ignited > 0.38) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
        p.mouthStyle = if (ignited > 0.38) ChefMouthStyle.WOW_O else ChefMouthStyle.CAT_SMIRK
        p.emotionFx.confidentSpark = 0.80
    }

    private fun evaluateCook2Act3(t: Double, p: ChefRigPose) {
        p.stoveAlpha = 1.0
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.useWorldToolRot = true
        p.tossActive = true

        val local = t - 1.38
        val dur3 = 1.42
        val cycleDur = dur3 / 6.0
        val idx = min(5, max(0, floor(local / cycleDur).toInt()))
        val sub = (local - idx.toDouble() * cycleDur) / cycleDur
        val edgeEnv = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.0, 0.08, local)) *
            (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(1.34, 1.42, local)))

        p.tossIndex = if (idx == 5) 2 else (idx % 2)
        p.dishProgress = ChefRigMath.lerp(0.36, 0.98, local / dur3)

        val slidePhase = sub * PI * 2.0
        val snap = sin(slidePhase) * edgeEnv
        val lift = max(0.0, -cos(slidePhase)) * edgeEnv

        p.tossU = if (sub in 0.14..0.90) (sub - 0.14) / 0.76 else -1.0

        p.rootX = snap * 3.6
        p.rootY = snap * 2.6 - lift * 3.0
        p.rootSX = 1.0 + snap * 0.015
        p.rootSY = 1.0 - snap * 0.015
        p.torsoRot = -0.03 + snap * 0.042

        p.lShoulderRot = -0.35 - lift * 0.22 + snap * 0.07
        p.lElbowRot = 1.38 + lift * 0.40 - snap * 0.06
        p.wokTilt = lift * 0.34 - snap * 0.12
        p.wokGlow = 0.68 + lift * 0.28
        p.flameLevel = 1.04 + lift * 0.32 + 0.14 * sin(t * 48.0)

        val stirFast = (local / dur3) * PI * 12.0
        p.rShoulderRot = 0.68 + sin(stirFast) * 0.22
        p.rElbowRot = -1.32 + cos(stirFast) * 0.34
        p.toolWorldRot = 0.35 + sin(stirFast + 0.8) * 0.50 - lift * 0.25
        p.spatulaTrail = 0.75 + 0.25 * sin(stirFast)
        p.extraProp.whirlwindSlash = (0.26 + 0.16 * sin(t * 34.0)) * edgeEnv

        p.headRot = -0.04 + snap * 0.045
        p.headY = (1.2 - lift * 2.2) * edgeEnv
        p.lookX = -0.26 + cos(stirFast) * 0.15
        p.lookY = if (idx == 5) -0.48 else 0.18

        when {
            t < 1.76 -> {
                p.eyeStyle = ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.FOCUS_LINE
                p.emotionFx.sweatDrop = ChefRigMath.invLerp(1.38, 1.76, t) * 0.85
            }
            t < 2.50 -> {
                p.eyeStyle = ChefEyeStyle.TIGHT_SQUINT
                p.mouthStyle = ChefMouthStyle.PUFF_BLOW
                p.emotionFx.sweatDrop = 1.0
                p.emotionFx.blowAir = 0.62 + 0.38 * sin((t - 1.76) * 16.0)
            }
            else -> {
                p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.emotionFx.sweatDrop = 0.65 * (1.0 - ChefRigMath.invLerp(2.50, 2.80, t))
                p.emotionFx.confidentSpark = 0.90
            }
        }
    }

    private fun evaluateCook2Act4(t: Double, p: ChefRigPose) {
        val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(2.80, 3.14, t), s = 1.60)
        val loopEase = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(4.02, 4.18, t))
        val victoryHop = sin(ChefRigMath.invLerp(2.80, 3.10, t) * PI)

        p.stoveAlpha = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.80, 3.05, t))
        p.flameLevel = p.stoveAlpha * 0.60
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.dishProgress = 1.0
        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.86, 3.14, t))
        p.wokGlow = 0.90 + 0.10 * sin(t * 9.0)

        val breath =
            sin((t - 3.10) * 5.6) * ChefRigMath.smoothstep(ChefRigMath.invLerp(3.04, 3.24, t)) * loopEase
        p.rootY = -victoryHop * 4.2 + breath * 1.6
        p.rootSX = 1.0 - victoryHop * 0.020 - breath * 0.010
        p.rootSY = 1.0 + victoryHop * 0.022 + breath * 0.010
        p.torsoRot = ChefRigMath.lerp(-0.03, 0.015, settle) * loopEase
        p.headRot = (ChefRigMath.lerp(-0.04, 0.025, settle) + sin((t - 2.80) * 4.5) * 0.02) * loopEase

        p.lShoulderRot = ChefRigMath.lerp(-0.35, -0.53, settle)
        p.lElbowRot = ChefRigMath.lerp(1.38, 1.70, settle)
        p.wokTilt = ChefRigMath.lerp(0.0, 0.025, settle) * loopEase

        val wave = sin((t - 2.80) * 10.5) * loopEase
        p.rShoulderRot = ChefRigMath.lerp(0.68, 2.42, settle) + wave * 0.08
        p.rElbowRot = ChefRigMath.lerp(-0.98, 0.34, settle) + wave * 0.16
        p.toolWorldRot = ChefRigMath.lerp(0.71, -1.50, settle) + wave * 0.24
        p.spatulaTrail = (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.80, 3.08, t))) * 0.85

        if (t < 3.06) {
            p.eyeStyle = ChefEyeStyle.WINK_L
            p.mouthStyle = ChefMouthStyle.CAT_SMIRK
            p.emotionFx.confidentSpark = 1.0
        } else {
            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.confidentSpark = 0.78 * loopEase
            p.emotionFx.loveHearts =
                0.75 * ChefRigMath.smoothstep(ChefRigMath.invLerp(3.06, 3.28, t)) * loopEase
            p.emotionFx.blushBoost = 0.52 * loopEase
        }

        applyLoopTailBlend(p, t = t, rSh0 = 0.50, rEl0 = -1.45, toolRot0 = -0.35)
    }

    // =========================================================================
    // 六、做菜 3：cook-3「优雅魔法洒盐」
    // =========================================================================

    private fun evaluateCook3(t: Double, p: ChefRigPose) {
        resetCookPose(p, t)
        when {
            t < 1.05 -> evaluateCook3Act1(t, p)
            t < 1.38 -> evaluateCook3Act2(t, p)
            t < 2.80 -> evaluateCook3Act3(t, p)
            else -> evaluateCook3Act4(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateCook3Act1(t: Double, p: ChefRigPose) {
        val prepIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.00, 0.07, t))
        val fadeOut = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.93, 1.05, t))
        p.boardAlpha = ChefRigMath.lerp(0.85, 1.0, prepIn) * (1.0 - fadeOut)
        p.wokVisible = false
        p.leftHandMode = ChefLeftHandMode.PRESS_VEG
        p.toolType = ChefToolType.CLEAVER

        val cutStart = 0.06
        val cutDur = 0.148
        val cutIdx = floor((t - cutStart) / cutDur).toInt()
        var chopWave = 0.0
        if (t >= cutStart && cutIdx in 0 until 6) {
            val sub = ((t - cutStart) - cutIdx.toDouble() * cutDur) / cutDur
            p.chopIndex = cutIdx
            p.chopSub = sub
            chopWave = if (sub < 0.40) {
                ChefRigMath.easeInCubic(sub / 0.40)
            } else {
                1.0 - ChefRigMath.easeOutCubic((sub - 0.40) / 0.60)
            }
            if (sub > 0.22 && sub < 0.60) {
                p.slashAlpha = sin(((sub - 0.22) / 0.38) * PI) * 0.85
            }
            if (sub > 0.34 && sub < 0.56) {
                p.boardShake = sin(((sub - 0.34) / 0.22) * PI) * 1.9
            }
        }

        val sway = sin((t - 0.04) * PI * 3.8) * prepIn * (1.0 - fadeOut)
        p.rootX = sway * 2.2
        p.rootY = chopWave * 2.5 - abs(sway) * 1.5
        p.rootSX = 1.0 + chopWave * 0.013
        p.rootSY = 1.0 - chopWave * 0.013
        p.torsoRot = 0.03 * prepIn * (1.0 - fadeOut) + sway * 0.028
        p.headRot = 0.045 * prepIn * (1.0 - fadeOut) + sway * 0.095 + chopWave * 0.02
        p.headY = 2.0 * prepIn * (1.0 - fadeOut)
        p.lookX = -0.26 * prepIn
        p.lookY = 0.52 * prepIn

        val prog = ChefRigMath.clamp((t - cutStart) / 0.88, 0.0, 1.0)
        p.lShoulderRot = ChefRigMath.lerp(-0.10 - prog * 0.03, -0.52, fadeOut)
        p.lElbowRot = ChefRigMath.lerp(0.56, 1.78, fadeOut)
        p.lWristRot = 0.08

        p.rShoulderRot = ChefRigMath.lerp(0.46 - chopWave * 0.14, 0.45, fadeOut)
        p.rElbowRot = ChefRigMath.lerp(-1.42 + chopWave * 0.35, -1.35, fadeOut)
        p.toolWorldRot = ChefRigMath.lerp(-0.54, 0.06, chopWave)

        p.mouthStyle = ChefMouthStyle.HAPPY_D
        p.eyeStyle = if (t > 0.34 && t < 0.68) ChefEyeStyle.HAPPY_ARC else ChefEyeStyle.NORMAL
        p.blink = ChefRigMath.blinkPulse(t = t, center = 0.95, halfWidth = 0.05)
        p.emotionFx.musicNotes =
            ChefRigMath.smoothstep(ChefRigMath.invLerp(0.06, 0.22, t)) * (1.0 - fadeOut) * 0.95
        p.emotionFx.blushBoost = 0.36 * (1.0 - fadeOut * 0.3)
    }

    private fun evaluateCook3Act2(t: Double, p: ChefRigPose) {
        val toSprinkle = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.28, 1.38, t))
        p.stoveAlpha = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.05, 1.16, t))
        p.wokVisible = true
        p.leftHandMode = ChefLeftHandMode.GRIP
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false
        p.dishProgress = 0.32
        p.wokGlow = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.16, 1.38, t)) * 0.60

        val placeEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.05, 1.24, t), s = 1.35)
        p.lShoulderRot = ChefRigMath.lerp(-0.52, -0.35, placeEase)
        p.lElbowRot = ChefRigMath.lerp(1.78, 1.38, placeEase)
        p.wokTilt = ChefRigMath.lerp(0.12, 0.03, placeEase)

        val reach = sin(ChefRigMath.clamp(ChefRigMath.invLerp(1.05, 1.30, t), 0.0, 1.0) * PI)
        val twist = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.13, 1.21, t))
        p.knobAngle = twist * (PI * 0.55)
        p.rShoulderRot = ChefRigMath.lerp(ChefRigMath.lerp(0.45, 0.34, reach), 0.45, toSprinkle)
        p.rElbowRot = ChefRigMath.lerp(ChefRigMath.lerp(-1.35, 0.24, reach), -1.10, toSprinkle)
        p.rWristRot = twist * 0.62 * (1.0 - toSprinkle)

        if (t in 1.15..1.28) {
            p.sparkAlpha = sin(ChefRigMath.invLerp(1.15, 1.28, t) * PI)
        }
        if (t >= 1.18) {
            val fireIn = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.18, 1.33, t), s = 2.0)
            p.flameLevel = ChefRigMath.clamp(fireIn * 0.86, 0.0, 1.20)
        }

        val ignited = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.17, 1.25, t))
        val hopWave = sin(ChefRigMath.invLerp(1.15, 1.38, t) * PI)
        p.rootY = -hopWave * 3.2
        p.torsoRot = ChefRigMath.lerp(0.0, 0.036, toSprinkle) - hopWave * 0.025
        p.headRot = ChefRigMath.lerp(0.0, 0.075, toSprinkle) - hopWave * 0.05
        p.lookX = -0.35
        p.lookY = ChefRigMath.lerp(0.46, 0.16, ignited)

        p.eyeStyle = if (ignited > 0.32) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
        p.mouthStyle = if (t > 1.17 && t < 1.31) ChefMouthStyle.WOW_O else ChefMouthStyle.HAPPY_D
        p.emotionFx.blushBoost = 0.40
    }

    private fun evaluateCook3Act3(t: Double, p: ChefRigPose) {
        p.stoveAlpha = 1.0
        p.wokVisible = true
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false

        val local = t - 1.38
        val dur3 = 1.42
        val fadeToWaft = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.64, 2.80, t))
        p.dishProgress = ChefRigMath.lerp(0.38, 0.98, local / dur3)

        val shimmy = sin(local * PI * 5.6) * (1.0 - fadeToWaft)
        val shimmyLift = max(0.0, shimmy)
        p.lShoulderRot = ChefRigMath.lerp(-0.35 - shimmyLift * 0.11 + shimmy * 0.04, -0.42, fadeToWaft)
        p.lElbowRot = ChefRigMath.lerp(1.38 + shimmy * 0.16, 1.56, fadeToWaft)
        p.wokTilt = shimmy * 0.16 + 0.03
        p.wokGlow = 0.66 + 0.24 * sin(local * 10.0)
        p.flameLevel = 0.82 + 0.16 * sin(t * 36.0)

        val subCycle = (local % 0.355) / 0.355
        p.tossActive = local < 1.18
        p.tossIndex = 0
        p.tossU = if (p.tossActive && subCycle in 0.22..0.82) (subCycle - 0.22) / 0.60 else -1.0

        if (t < 1.62) {
            val liftEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.38, 1.62, t), s = 1.45)
            p.rShoulderRot = ChefRigMath.lerp(0.45, 2.22, liftEase)
            p.rElbowRot = ChefRigMath.lerp(-1.10, 1.04, liftEase)
            p.rWristRot = ChefRigMath.lerp(0.0, -0.45, liftEase)
        } else if (t < 2.60) {
            val sprinkleT = t - 1.62
            val flutter = sin(sprinkleT * 28.0)
            val drift = sin(sprinkleT * PI * 2.4)
            p.rShoulderRot = 2.22 + drift * 0.08 + flutter * 0.025
            p.rElbowRot = 1.04 - drift * 0.10 + flutter * 0.068
            p.rWristRot = -0.45 + flutter * 0.25
        } else {
            val downEase = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(2.60, 2.80, t))
            p.rShoulderRot = ChefRigMath.lerp(2.22, 1.28, downEase)
            p.rElbowRot = ChefRigMath.lerp(1.04, -2.08, downEase)
            p.rWristRot = ChefRigMath.lerp(-0.45, 0.0, downEase)
        }

        p.extraProp.saltRain = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.52, 1.65, t)) *
            (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.55, 2.72, t)))

        p.rootY = shimmy * 2.0
        p.rootSX = 1.0 + shimmy * 0.010
        p.rootSY = 1.0 - shimmy * 0.010
        p.torsoRot = (0.036 + shimmy * 0.014) * (1.0 - fadeToWaft)
        p.headRot = (0.075 + sin(local * 7.2) * 0.028) * (1.0 - fadeToWaft)
        p.headY = ChefRigMath.lerp(0.0, -0.1, fadeToWaft)
        p.lookX = -0.34 * (1.0 - fadeToWaft)
        p.lookY = 0.12 * (1.0 - fadeToWaft)

        when {
            t < 1.55 -> {
                p.eyeStyle = ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.emotionFx.confidentSpark = ChefRigMath.invLerp(1.38, 1.55, t) * 0.85
            }
            t < 2.58 -> {
                p.eyeStyle = if (t > 2.12 && t < 2.26) ChefEyeStyle.STARRY else ChefEyeStyle.WINK_L
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.emotionFx.confidentSpark = 1.0
                p.emotionFx.blushBoost = 0.45
                p.emotionFx.musicNotes = 0.55
            }
            else -> {
                val whiff = ChefRigMath.invLerp(2.58, 2.80, t)
                p.eyeStyle = ChefEyeStyle.HAPPY_ARC
                p.mouthStyle = ChefMouthStyle.HAPPY_D
                p.extraProp.aromaHeartCloud = whiff * 0.90
                p.emotionFx.musicNotes = 0.90
                p.emotionFx.blushBoost = 0.65
            }
        }
    }

    private fun evaluateCook3Act4(t: Double, p: ChefRigPose) {
        val loopEase = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(4.02, 4.18, t))
        p.stoveAlpha = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.80, 3.06, t))
        p.flameLevel = p.stoveAlpha * 0.48
        p.wokVisible = true
        p.dishProgress = 1.0
        p.wokGlow = 0.88 + 0.12 * sin(t * 7.5)

        if (t < 3.44) {
            p.toolType = ChefToolType.NONE
            p.useWorldToolRot = false
            val waftIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.80, 2.94, t))
            val waft = sin((t - 2.80) * 9.8) * waftIn
            val sway = sin((t - 2.80) * 6.2)

            p.rootY = sway * 1.8
            p.torsoRot = sway * 0.022
            p.headRot = sway * 0.072
            p.headY = (-1.5 + cos((t - 2.80) * 6.2) * 1.4) * waftIn

            p.lShoulderRot = -0.42
            p.lElbowRot = 1.56 + sway * 0.03
            p.wokTilt = 0.03

            p.rShoulderRot = 1.28 + waft * 0.14
            p.rElbowRot = -2.08 + waft * 0.18
            p.rWristRot = waft * 0.26

            p.eyeStyle = ChefEyeStyle.HAPPY_ARC
            p.mouthStyle = ChefMouthStyle.HAPPY_D
            p.extraProp.aromaHeartCloud = 1.0
            p.emotionFx.musicNotes = 1.0
            p.emotionFx.blushBoost = 0.72
            p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.90, 3.20, t)) * 0.65
        } else {
            p.toolType = ChefToolType.SPATULA
            p.useWorldToolRot = true
            val present = ChefRigMath.easeOutBack(ChefRigMath.invLerp(3.44, 3.72, t), s = 1.45)
            val breath = sin((t - 3.44) * 5.8) * loopEase
            val wave = sin((t - 3.44) * 11.2) * loopEase

            val swayEnd = sin((3.44 - 2.80) * 6.2)
            val waftEnd = sin((3.44 - 2.80) * 9.8)

            p.rootY = ChefRigMath.lerp(swayEnd * 1.8, 0.0, present) + breath * 1.6
            p.rootSX = 1.0 - breath * 0.010
            p.rootSY = 1.0 + breath * 0.010
            p.torsoRot = ChefRigMath.lerp(swayEnd * 0.022, 0.0, present) + breath * 0.012
            p.headRot = (ChefRigMath.lerp(swayEnd * 0.072, -0.015, present) + sin(t * 4.5) * 0.020) * loopEase

            p.lShoulderRot = ChefRigMath.lerp(-0.42, -0.46, present)
            p.lElbowRot = ChefRigMath.lerp(1.56 + swayEnd * 0.03, 1.62, present) + breath * 0.03
            p.wokTilt = ChefRigMath.lerp(0.03, 0.01, present) * loopEase

            p.rShoulderRot = ChefRigMath.lerp(1.28 + waftEnd * 0.14, 2.34, present) + wave * 0.09
            p.rElbowRot = ChefRigMath.lerp(-2.08 + waftEnd * 0.18, 0.42, present) + wave * 0.18
            p.toolWorldRot = ChefRigMath.lerp(-0.50, -1.42, present) + wave * 0.28

            p.celebration = 0.65 + 0.35 * present
            p.extraProp.aromaHeartCloud =
                ChefRigMath.lerp(1.0, 0.30, ChefRigMath.invLerp(3.44, 4.04, t)) * loopEase
            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.loveHearts = 0.92 * present * loopEase
            p.emotionFx.musicNotes = 0.55 * loopEase
            p.emotionFx.blushBoost = 0.68 * loopEase

            applyLoopTailBlend(p, t = t, rSh0 = 0.46, rEl0 = -1.42, toolRot0 = -0.54)
        }
    }

    // =========================================================================
    // 七、做菜 4：cook-4「神仙掀盖爆香」
    // =========================================================================

    private fun evaluateCook4(t: Double, p: ChefRigPose) {
        resetCookPose(p, t)
        when {
            t < 1.05 -> evaluateCook4Act1(t, p)
            t < 1.38 -> evaluateCook4Act2(t, p)
            t < 2.76 -> evaluateCook4Act3(t, p)
            else -> evaluateCook4Act4(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateCook4Act1(t: Double, p: ChefRigPose) {
        val prepIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.00, 0.07, t))
        val fadeOut = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.93, 1.05, t))
        p.boardAlpha = ChefRigMath.lerp(0.85, 1.0, prepIn) * (1.0 - fadeOut)
        p.wokVisible = false
        p.leftHandMode = ChefLeftHandMode.PRESS_VEG
        p.toolType = ChefToolType.CLEAVER

        val cutStart = 0.055
        val cutDur = 0.126
        val cutIdx = floor((t - cutStart) / cutDur).toInt()
        var chopWave = 0.0
        if (t >= cutStart && cutIdx in 0 until 7) {
            val sub = ((t - cutStart) - cutIdx.toDouble() * cutDur) / cutDur
            p.chopIndex = cutIdx
            p.chopSub = sub
            chopWave = if (sub < 0.38) {
                ChefRigMath.easeInCubic(sub / 0.38)
            } else {
                1.0 - ChefRigMath.easeOutCubic((sub - 0.38) / 0.62)
            }
            if (sub > 0.22 && sub < 0.58) {
                p.slashAlpha = sin(((sub - 0.22) / 0.36) * PI)
            }
            if (sub > 0.34 && sub < 0.55) {
                p.boardShake = sin(((sub - 0.34) / 0.21) * PI) * 2.1
            }
        }

        p.rootY = chopWave * 2.1
        p.rootSX = 1.0 + chopWave * 0.013
        p.rootSY = 1.0 - chopWave * 0.013
        p.torsoRot = 0.055 * prepIn * (1.0 - fadeOut)
        p.headRot = 0.10 * prepIn * (1.0 - fadeOut) + chopWave * 0.026
        p.headY = 2.4 * prepIn * (1.0 - fadeOut)
        p.lookX = -0.32 * prepIn
        p.lookY = 0.56 * prepIn

        val prog = ChefRigMath.clamp((t - cutStart) / 0.88, 0.0, 1.0)
        p.lShoulderRot = ChefRigMath.lerp(-0.10 - prog * 0.03, -0.52, fadeOut)
        p.lElbowRot = ChefRigMath.lerp(0.56, 1.78, fadeOut)
        p.lWristRot = 0.08

        p.rShoulderRot = ChefRigMath.lerp(0.46 - chopWave * 0.14, 0.45, fadeOut)
        p.rElbowRot = ChefRigMath.lerp(-1.42 + chopWave * 0.36, -1.35, fadeOut)
        p.toolWorldRot = ChefRigMath.lerp(-0.56, 0.06, chopWave)

        p.mouthStyle = ChefMouthStyle.FOCUS_LINE
        p.eyeStyle = ChefEyeStyle.NORMAL
        p.blink = max(
            ChefRigMath.blinkPulse(t = t, center = 0.44, halfWidth = 0.052),
            ChefRigMath.blinkPulse(t = t, center = 0.96, halfWidth = 0.048)
        )
        p.emotionFx.sweatDrop =
            0.42 * ChefRigMath.smoothstep(ChefRigMath.invLerp(0.28, 0.60, t)) * (1.0 - fadeOut)
    }

    private fun evaluateCook4Act2(t: Double, p: ChefRigPose) {
        p.stoveAlpha = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.05, 1.15, t))
        p.wokVisible = true
        p.leftHandMode = ChefLeftHandMode.GRIP
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false
        p.dishProgress = 0.35
        p.wokGlow = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.16, 1.38, t)) * 0.55

        val placeEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.05, 1.22, t), s = 1.35)
        p.lShoulderRot = ChefRigMath.lerp(-0.52, -0.32, placeEase)
        p.lElbowRot = ChefRigMath.lerp(1.78, 1.32, placeEase)
        p.wokTilt = ChefRigMath.lerp(0.14, 0.0, placeEase)

        if (t < 1.21) {
            val reach = sin(ChefRigMath.invLerp(1.05, 1.21, t) * (PI * 0.65))
            p.rShoulderRot = ChefRigMath.lerp(0.45, 0.34, reach)
            p.rElbowRot = ChefRigMath.lerp(-1.35, 0.20, reach)
            p.rWristRot = reach * 0.58
        } else {
            val coverEase = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(1.21, 1.38, t))
            p.rShoulderRot = ChefRigMath.lerp(0.35, 1.32, coverEase)
            p.rElbowRot = ChefRigMath.lerp(0.18, -2.05, coverEase)
            p.rWristRot = ChefRigMath.lerp(0.55, 0.15, coverEase)
        }

        p.knobAngle = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.11, 1.19, t)) * (PI * 0.58)
        if (t in 1.12..1.24) {
            p.sparkAlpha = sin(ChefRigMath.invLerp(1.12, 1.24, t) * PI)
        }
        if (t >= 1.15) {
            val fireIn = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.15, 1.30, t), s = 2.1)
            p.flameLevel = ChefRigMath.clamp(fireIn * 0.94, 0.0, 1.25)
        }

        p.extraProp.lidProgress = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.21, 1.38, t))

        val ignited = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.14, 1.22, t))
        val hopWave = sin(ChefRigMath.invLerp(1.13, 1.38, t) * PI)
        p.rootY = -hopWave * 2.6
        p.torsoRot = -hopWave * 0.02
        p.headRot = -hopWave * 0.04
        p.lookX = -0.40
        p.lookY = 0.30

        if (t < 1.24) {
            p.eyeStyle = if (ignited > 0.35) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
            p.mouthStyle = if (ignited > 0.35) ChefMouthStyle.WOW_O else ChefMouthStyle.FOCUS_LINE
        } else {
            p.eyeStyle = ChefEyeStyle.NORMAL
            p.mouthStyle = ChefMouthStyle.CAT_SMIRK
        }
    }

    private fun evaluateCook4Act3(t: Double, p: ChefRigPose) {
        p.stoveAlpha = 1.0
        p.wokVisible = true
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false
        p.extraProp.lidProgress = 1.0
        p.dishProgress = ChefRigMath.lerp(0.40, 1.0, ChefRigMath.invLerp(1.38, 2.75, t))
        p.flameLevel = 0.96 + 0.18 * sin(t * 42.0)
        p.wokGlow = ChefRigMath.lerp(0.55, 0.92, ChefRigMath.invLerp(1.38, 2.76, t))

        val pressure = ChefRigMath.lerp(0.55, 1.0, ChefRigMath.invLerp(1.38, 2.74, t))
        val rattle = abs(sin((t - 1.38) * 28.0)) * (0.65 + 0.35 * sin((t - 1.38) * 9.5))

        p.lShoulderRot = -0.32
        p.lElbowRot = 1.32 + rattle * 0.03
        p.wokTilt = sin(t * 32.0) * 0.024 * pressure

        when {
            t < 2.08 -> {
                val leanIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.38, 1.62, t))
                p.extraProp.lidShake = pressure * rattle

                p.rootX = -4.5 * leanIn
                p.rootY = 3.2 * leanIn + sin((t - 1.38) * 14.0) * 0.6 * leanIn
                p.torsoRot = -0.065 * leanIn
                p.headX = -2.5 * leanIn
                p.headY = 3.0 * leanIn
                p.headRot = -0.075 * leanIn + sin((t - 1.38) * 11.0) * 0.022 * leanIn
                p.lookX = -0.48
                p.lookY = 0.32 + sin(t * 28.0) * 0.07

                p.rShoulderRot = ChefRigMath.lerp(1.32, 1.05, leanIn)
                p.rElbowRot = ChefRigMath.lerp(-2.05, -2.28, leanIn)
                p.rWristRot = 0.20

                p.eyeStyle = if (t > 1.62 && t < 1.98) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
                p.blink = ChefRigMath.blinkPulse(t = t, center = 1.52, halfWidth = 0.048)
                p.mouthStyle = ChefMouthStyle.WOW_O
                p.emotionFx.blushBoost = 0.36
            }
            t < 2.60 -> {
                val blowEnv = sin(ChefRigMath.invLerp(2.08, 2.60, t) * PI)
                p.extraProp.lidShake = pressure * rattle

                p.rootX = -4.5 + blowEnv * 0.3
                p.rootY = 3.0 - blowEnv * 2.0
                p.torsoRot = -0.062
                p.headX = -2.8 + blowEnv * 1.2
                p.headY = 2.8
                p.headRot = -0.065
                p.lookX = -0.44
                p.lookY = 0.26

                val armBlend = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.08, 2.20, t))
                p.rShoulderRot = ChefRigMath.lerp(1.05, 1.14, armBlend) + sin((t - 2.08) * 18.0) * 0.09 * blowEnv
                p.rElbowRot = ChefRigMath.lerp(-2.28, -2.16, armBlend) + sin((t - 2.08) * 18.0) * 0.12 * blowEnv
                p.rWristRot = 0.18

                p.mouthStyle = ChefMouthStyle.PUFF_BLOW
                p.eyeStyle = if (t > 2.15 && t < 2.48) ChefEyeStyle.TIGHT_SQUINT else ChefEyeStyle.NORMAL
                p.emotionFx.blowAir = ChefRigMath.clamp(blowEnv * 1.15, 0.0, 1.0)
                p.emotionFx.sweatDrop = 0.45 * blowEnv
            }
            else -> {
                val grab = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(2.60, 2.76, t))
                p.extraProp.lidShake = ChefRigMath.lerp(pressure * rattle, 0.96, grab)

                p.rootX = ChefRigMath.lerp(-4.5, -3.5, grab)
                p.rootY = ChefRigMath.lerp(3.0, 5.4, grab)
                p.rootSX = 1.0 + grab * 0.026
                p.rootSY = 1.0 - grab * 0.026
                p.torsoRot = ChefRigMath.lerp(-0.062, -0.070, grab)
                p.headX = -2.6
                p.headY = ChefRigMath.lerp(2.8, 3.6, grab)
                p.headRot = -0.065
                p.lookX = -0.46
                p.lookY = 0.34

                p.rShoulderRot = ChefRigMath.lerp(1.14, 1.32, grab)
                p.rElbowRot = ChefRigMath.lerp(-2.16, -2.05, grab)
                p.rWristRot = 0.15

                p.eyeStyle = ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.FOCUS_LINE
            }
        }
    }

    private fun evaluateCook4Act4(t: Double, p: ChefRigPose) {
        val loopEase = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(4.02, 4.18, t))
        p.stoveAlpha = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.84, 3.10, t))
        p.flameLevel = p.stoveAlpha * 0.55
        p.wokVisible = true
        p.dishProgress = 1.0
        p.wokGlow = 1.0 - 0.08 * (1.0 - loopEase)

        val liftEase = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(2.76, 3.10, t))
        p.extraProp.lidLift = liftEase
        p.extraProp.lidProgress = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(3.08, 3.30, t))
        p.extraProp.lidShake = 0.0

        if (t < 3.36) {
            p.toolType = if (t < 3.24) ChefToolType.NONE else ChefToolType.SPATULA
            p.useWorldToolRot = t >= 3.24

            val springUp = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.76, 3.04, t))
            val settleMid = ChefRigMath.smoothstep(ChefRigMath.invLerp(3.04, 3.36, t))
            val sway = sin((t - 2.96) * 6.5) * ChefRigMath.smoothstep(ChefRigMath.invLerp(2.96, 3.14, t))

            p.rootX = ChefRigMath.lerp(-3.5, 0.0, liftEase)
            p.rootY = ChefRigMath.lerp(ChefRigMath.lerp(5.4, -5.0, springUp), 0.0, settleMid) + sway * 1.4
            p.rootSX = 1.0 + ChefRigMath.lerp(0.026, -0.020, springUp) * (1.0 - settleMid)
            p.rootSY = 1.0 + ChefRigMath.lerp(-0.026, 0.022, springUp) * (1.0 - settleMid)
            p.torsoRot = ChefRigMath.lerp(-0.070, 0.02, liftEase) * (1.0 - settleMid * 0.6) + sway * 0.015
            p.headX = ChefRigMath.lerp(-2.6, 0.0, liftEase)
            p.headY = ChefRigMath.lerp(3.6, 0.0, liftEase)
            p.headRot = ChefRigMath.lerp(-0.065, 0.03, liftEase) + sway * 0.052
            p.lookX = ChefRigMath.lerp(-0.46, 0.0, liftEase)
            p.lookY = ChefRigMath.lerp(0.34, 0.0, liftEase)

            p.lShoulderRot = ChefRigMath.lerp(-0.32, -0.44, liftEase)
            p.lElbowRot = ChefRigMath.lerp(1.32, 1.58, liftEase)
            p.wokTilt = ChefRigMath.lerp(0.0, 0.01, liftEase)

            p.rShoulderRot = ChefRigMath.lerp(1.32, 2.46, liftEase)
            p.rElbowRot = ChefRigMath.lerp(-2.05, 0.36, liftEase)
            p.rWristRot = ChefRigMath.lerp(0.15, -0.25, liftEase)
            p.toolWorldRot = -1.42

            p.extraProp.goldenBurst = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.77, 2.90, t))
            p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.92, 3.22, t)) * 0.85

            if (t < 2.96) {
                p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = ChefMouthStyle.WOW_O
                p.emotionFx.blushBoost = 0.55
            } else {
                val bliss = ChefRigMath.invLerp(2.96, 3.12, t)
                p.eyeStyle = ChefEyeStyle.HAPPY_ARC
                p.mouthStyle = ChefMouthStyle.HAPPY_D
                p.extraProp.aromaHeartCloud = bliss * 0.88
                p.emotionFx.musicNotes = bliss * 0.88
                p.emotionFx.blushBoost = 0.72
            }
        } else {
            p.toolType = ChefToolType.SPATULA
            p.useWorldToolRot = true
            val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(3.36, 3.66, t), s = 1.42)
            val breath = sin((t - 3.36) * 5.6) * loopEase
            val wave = sin((t - 3.36) * 11.2) * loopEase
            val swayEnd = sin((3.36 - 2.96) * 6.5)

            p.rootY = ChefRigMath.lerp(swayEnd * 1.4, 0.0, settle) + breath * 1.7
            p.rootSX = 1.0 - breath * 0.010
            p.rootSY = 1.0 + breath * 0.010
            p.torsoRot = ChefRigMath.lerp(0.008 + swayEnd * 0.015, 0.0, settle) + breath * 0.012
            p.headRot =
                (ChefRigMath.lerp(0.03 + swayEnd * 0.052, -0.015, settle) + sin((t - 3.36) * 4.4) * 0.022) * loopEase

            p.lShoulderRot = ChefRigMath.lerp(-0.44, -0.46, settle)
            p.lElbowRot = ChefRigMath.lerp(1.58, 1.62, settle) + breath * 0.03
            p.wokTilt = 0.01 * loopEase

            p.rShoulderRot = ChefRigMath.lerp(2.46, 2.34, settle) + wave * 0.09
            p.rElbowRot = ChefRigMath.lerp(0.36, 0.42, settle) + wave * 0.18
            p.toolWorldRot = -1.42 + wave * 0.26

            p.celebration = 0.85 + 0.15 * settle
            p.extraProp.goldenBurst =
                ChefRigMath.lerp(1.0, 0.32, ChefRigMath.invLerp(3.36, 4.04, t)) * loopEase
            p.extraProp.aromaHeartCloud =
                ChefRigMath.lerp(0.88, 0.25, ChefRigMath.invLerp(3.36, 4.04, t)) * loopEase

            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.loveHearts = 1.0 * loopEase
            p.emotionFx.blushBoost = 0.78 * loopEase

            applyLoopTailBlend(p, t = t, rSh0 = 0.46, rEl0 = -1.42, toolRot0 = -0.56)
        }
    }

    // =========================================================================
    // 八、做菜 5：cook-5「元气偷尝一口」
    // =========================================================================

    private fun evaluateCook5(t: Double, p: ChefRigPose) {
        resetCookPose(p, t)
        when {
            t < 1.05 -> evaluateCook5Act1(t, p)
            t < 1.38 -> evaluateCook5Act2(t, p)
            t < 2.15 -> evaluateCook5Act3Toss(t, p)
            t < 2.95 -> evaluateCook5Act3Taste(t, p)
            else -> evaluateCook5Act4(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateCook5Act1(t: Double, p: ChefRigPose) {
        val prepIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.00, 0.07, t))
        val fadeOut = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.93, 1.05, t))
        p.boardAlpha = ChefRigMath.lerp(0.85, 1.0, prepIn) * (1.0 - fadeOut)
        p.wokVisible = false
        p.leftHandMode = ChefLeftHandMode.PRESS_VEG
        p.toolType = ChefToolType.CLEAVER

        val cutStart = 0.055
        val cutDur = 0.126
        val cutIdx = floor((t - cutStart) / cutDur).toInt()
        var chopWave = 0.0
        if (t >= cutStart && cutIdx in 0 until 7) {
            val sub = ((t - cutStart) - cutIdx.toDouble() * cutDur) / cutDur
            p.chopIndex = cutIdx
            p.chopSub = sub
            chopWave = if (sub < 0.38) {
                ChefRigMath.easeInCubic(sub / 0.38)
            } else {
                1.0 - ChefRigMath.easeOutCubic((sub - 0.38) / 0.62)
            }
            if (sub > 0.22 && sub < 0.58) {
                p.slashAlpha = sin(((sub - 0.22) / 0.36) * PI) * 0.9
            }
            if (sub > 0.34 && sub < 0.55) {
                p.boardShake = sin(((sub - 0.34) / 0.21) * PI) * 2.0
            }
        }

        val peppy = sin(t * 11.5) * prepIn * (1.0 - fadeOut)
        p.rootX = peppy * 1.8
        p.rootY = chopWave * 2.4 - abs(peppy) * 1.4
        p.rootSX = 1.0 + chopWave * 0.014
        p.rootSY = 1.0 - chopWave * 0.014
        p.torsoRot = 0.045 * prepIn * (1.0 - fadeOut) + peppy * 0.02
        p.headRot = 0.08 * prepIn * (1.0 - fadeOut) + peppy * 0.055 + chopWave * 0.022
        p.headY = 2.2 * prepIn * (1.0 - fadeOut)
        p.lookX = -0.30 * prepIn
        p.lookY = 0.54 * prepIn

        val prog = ChefRigMath.clamp((t - cutStart) / 0.88, 0.0, 1.0)
        p.lShoulderRot = ChefRigMath.lerp(-0.10 - prog * 0.03, -0.52, fadeOut)
        p.lElbowRot = ChefRigMath.lerp(0.56, 1.78, fadeOut)
        p.lWristRot = 0.08

        p.rShoulderRot = ChefRigMath.lerp(0.46 - chopWave * 0.14, 0.45, fadeOut)
        p.rElbowRot = ChefRigMath.lerp(-1.42 + chopWave * 0.36, -1.35, fadeOut)
        p.toolWorldRot = ChefRigMath.lerp(-0.56, 0.06, chopWave)

        p.mouthStyle = ChefMouthStyle.HAPPY_D
        p.eyeStyle = if (t > 0.52 && t < 0.70) ChefEyeStyle.WINK_R else ChefEyeStyle.NORMAL
        p.blink = max(
            ChefRigMath.blinkPulse(t = t, center = 0.30, halfWidth = 0.048),
            ChefRigMath.blinkPulse(t = t, center = 0.96, halfWidth = 0.048)
        )
        p.emotionFx.blushBoost = 0.38
        p.emotionFx.musicNotes = 0.55 * (1.0 - fadeOut)
    }

    private fun evaluateCook5Act2(t: Double, p: ChefRigPose) {
        val u = ChefRigMath.invLerp(1.05, 1.38, t)
        val toStir = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.27, 1.38, t))
        p.stoveAlpha = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.05, 1.16, t))
        p.wokVisible = true
        p.leftHandMode = ChefLeftHandMode.GRIP
        p.toolType = if (u < 0.78) ChefToolType.NONE else ChefToolType.SPATULA
        p.dishProgress = 0.30
        p.wokGlow = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.16, 1.38, t)) * 0.55

        val placeEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.05, 1.24, t), s = 1.38)
        p.lShoulderRot = ChefRigMath.lerp(-0.52, -0.34, placeEase)
        p.lElbowRot = ChefRigMath.lerp(1.78, 1.36, placeEase)
        p.wokTilt = ChefRigMath.lerp(0.14, 0.0, placeEase)

        val reach = sin(ChefRigMath.clamp(ChefRigMath.invLerp(1.05, 1.29, t), 0.0, 1.0) * PI)
        val twist = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.13, 1.21, t))
        p.knobAngle = twist * (PI * 0.56)
        p.rShoulderRot = ChefRigMath.lerp(ChefRigMath.lerp(0.45, 0.34, reach), 0.64, toStir)
        p.rElbowRot = ChefRigMath.lerp(ChefRigMath.lerp(-1.35, 0.25, reach), -1.04, toStir)
        p.useWorldToolRot = u >= 0.78
        p.rWristRot = twist * 0.64 * (1.0 - toStir)
        p.toolWorldRot = 0.60

        if (t in 1.15..1.28) {
            p.sparkAlpha = sin(ChefRigMath.invLerp(1.15, 1.28, t) * PI)
        }
        if (t >= 1.18) {
            val fireIn = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.18, 1.33, t), s = 2.1)
            p.flameLevel = ChefRigMath.clamp(fireIn * 0.90, 0.0, 1.22)
        }

        val ignited = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.17, 1.25, t))
        val hopWave = sin(ChefRigMath.invLerp(1.15, 1.38, t) * PI)
        p.rootY = -hopWave * 3.5
        p.torsoRot = -hopWave * 0.025
        p.headRot = ChefRigMath.lerp(0.0, 0.04, toStir) - hopWave * 0.05
        p.lookX = ChefRigMath.lerp(-0.35, -0.22, toStir)
        p.lookY = ChefRigMath.lerp(0.48, 0.26, ignited)

        p.eyeStyle = if (ignited > 0.35) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
        p.mouthStyle = if (ignited > 0.35) ChefMouthStyle.WOW_O else ChefMouthStyle.CAT_SMIRK
        p.emotionFx.blushBoost = ChefRigMath.lerp(0.38, 0.55, ignited)
    }

    private fun evaluateCook5Act3Toss(t: Double, p: ChefRigPose) {
        p.stoveAlpha = 1.0
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.useWorldToolRot = true
        p.tossActive = true

        val local = t - 1.38
        val durToss = 0.77
        val cycleDur = durToss / 2.0
        val idx = min(1, max(0, floor(local / cycleDur).toInt()))
        val sub = (local - idx.toDouble() * cycleDur) / cycleDur
        val intensity = if (idx == 0) 0.90 else 1.08

        p.tossIndex = idx
        p.dishProgress = ChefRigMath.lerp(0.38, 0.96, local / durToss)

        val w = computeWokTossWave(sub = sub, intensity = intensity)
        p.tossU = w.tossU

        p.rootY = w.bodyDip
        p.rootSX = 1.0 + (w.bodyDip / 165.0)
        p.rootSY = 1.0 - (w.bodyDip / 150.0)
        p.torsoRot = (if (w.bodyDip > 0.0) 0.05 else -0.045) * (abs(w.bodyDip) / 8.0)

        p.lShoulderRot = -0.34 - w.armLift * 0.25
        p.lElbowRot = 1.36 + w.armLift * 0.50
        p.wokTilt = w.wristSnap
        p.wokGlow = 0.58 + max(0.0, w.armLift) * 0.34
        p.flameLevel = 0.88 + max(0.0, w.armLift) * 0.50 + 0.12 * sin(t * 38.0)

        val stirAngle = sub * PI * 2.0
        p.rShoulderRot = 0.64 + sin(stirAngle) * 0.18
        p.rElbowRot = -1.32 + cos(stirAngle) * 0.28
        p.toolWorldRot = 0.34 + sin(stirAngle + 0.7) * 0.40 - max(0.0, w.armLift) * 0.32
        p.spatulaTrail = if (sub > 0.28 && sub < 0.85) {
            sin(ChefRigMath.invLerp(0.28, 0.85, sub) * PI)
        } else {
            0.0
        }

        val airLook = if (p.tossU >= 0.0) sin(p.tossU * PI) else 0.0
        p.headRot = ChefRigMath.lerp(0.04, -0.10 * intensity, airLook)
        p.headY = -airLook * 2.4
        p.lookX = -0.22
        p.lookY = ChefRigMath.lerp(0.26, -0.66, airLook)

        if (idx == 0) {
            p.eyeStyle = if (airLook > 0.35) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
            p.mouthStyle = ChefMouthStyle.HAPPY_D
            p.emotionFx.blushBoost = 0.65
        } else {
            p.eyeStyle = if (airLook > 0.25) ChefEyeStyle.STARRY else ChefEyeStyle.NORMAL
            p.mouthStyle = ChefMouthStyle.CAT_SMIRK
            p.emotionFx.blushBoost = 0.75
        }
    }

    private fun evaluateCook5Act3Taste(t: Double, p: ChefRigPose) {
        p.stoveAlpha = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.80, 2.95, t)) * 0.6
        p.flameLevel = p.stoveAlpha * 0.55
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.useWorldToolRot = true
        p.dishProgress = 1.0
        p.wokGlow = 0.78 + 0.12 * sin(t * 9.0)

        val holdWok = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.15, 2.28, t))
        p.lShoulderRot = ChefRigMath.lerp(-0.34, -0.36, holdWok)
        p.lElbowRot = ChefRigMath.lerp(1.36, 1.42, holdWok)
        p.wokTilt = ChefRigMath.lerp(0.0, 0.02, holdWok)

        when {
            t < 2.33 -> {
                val scoopEase = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(2.15, 2.33, t))
                p.rShoulderRot = ChefRigMath.lerp(0.64, 1.64, scoopEase)
                p.rElbowRot = ChefRigMath.lerp(-1.04, -2.74, scoopEase)
                p.toolWorldRot = ChefRigMath.lerp(0.60, -1.10, scoopEase)

                p.headX = ChefRigMath.lerp(0.0, -3.5, scoopEase)
                p.headY = ChefRigMath.lerp(0.0, 3.8, scoopEase)
                p.headRot = ChefRigMath.lerp(0.04, -0.07, scoopEase)
                p.torsoRot = ChefRigMath.lerp(0.0, -0.035, scoopEase)
                p.rootY = ChefRigMath.lerp(0.0, 1.5, scoopEase)
                p.lookX = ChefRigMath.lerp(-0.22, -0.42, scoopEase)
                p.lookY = ChefRigMath.lerp(0.26, 0.48, scoopEase)

                p.extraProp.tasteScoop = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.16, 2.26, t))
                p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.emotionFx.blushBoost = 0.78
            }
            t < 2.58 -> {
                val blowEnv = sin(ChefRigMath.invLerp(2.33, 2.58, t) * PI)
                p.rShoulderRot = 1.64 + sin((t - 2.33) * 22.0) * 0.015 * blowEnv
                p.rElbowRot = -2.74
                p.toolWorldRot = -1.10 + sin((t - 2.33) * 24.0) * 0.025 * blowEnv

                p.headX = -3.5 + blowEnv * 1.2
                p.headY = 3.8
                p.headRot = -0.07
                p.torsoRot = -0.035
                p.rootY = 1.5 - blowEnv * 1.8
                p.lookX = -0.42
                p.lookY = 0.48

                p.extraProp.tasteScoop = 1.0
                p.mouthStyle = ChefMouthStyle.PUFF_BLOW
                p.eyeStyle = if (t > 2.38 && t < 2.52) ChefEyeStyle.TIGHT_SQUINT else ChefEyeStyle.NORMAL
                p.emotionFx.blowAir = ChefRigMath.clamp(blowEnv * 1.18, 0.0, 1.0)
                p.emotionFx.blushBoost = 0.82
            }
            t < 2.71 -> {
                val biteU = ChefRigMath.invLerp(2.58, 2.71, t)
                val biteDip = sin(biteU * PI)
                p.rShoulderRot = 1.64 + biteDip * 0.04
                p.rElbowRot = -2.74 - biteDip * 0.05
                p.toolWorldRot = -1.10 - biteDip * 0.08

                p.headX = -3.5 - biteDip * 3.0
                p.headY = 3.8 + biteDip * 2.6
                p.headRot = -0.07 - biteDip * 0.045
                p.torsoRot = -0.035 - biteDip * 0.025
                p.rootY = 1.5 + biteDip * 2.2
                p.lookX = -0.35
                p.lookY = 0.42

                p.extraProp.tasteScoop =
                    1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.64, 2.72, t)) * 0.65
                p.eyeStyle = ChefEyeStyle.HAPPY_ARC
                p.mouthStyle = if (biteU < 0.55) ChefMouthStyle.WOW_O else ChefMouthStyle.CHEW_YUM
                p.emotionFx.blushBoost = 0.88
            }
            else -> {
                val chewT = t - 2.71
                val lowerU = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(2.71, 2.95, t))
                val chewEnv = sin(ChefRigMath.invLerp(2.71, 2.95, t) * PI)
                val chewWave = sin(chewT * 26.0) * chewEnv

                p.rShoulderRot = ChefRigMath.lerp(1.64, 1.18, lowerU)
                p.rElbowRot = ChefRigMath.lerp(-2.74, -2.02, lowerU)
                p.toolWorldRot = ChefRigMath.lerp(-1.10, -0.45, lowerU)

                p.headX = ChefRigMath.lerp(-3.5, 0.0, lowerU)
                p.headY = ChefRigMath.lerp(3.8, 0.0, lowerU)
                p.headRot = ChefRigMath.lerp(-0.07, 0.0, lowerU) + chewWave * 0.075
                p.torsoRot = ChefRigMath.lerp(-0.035, 0.0, lowerU) + chewWave * 0.026
                p.rootY = ChefRigMath.lerp(1.5, 0.0, lowerU) + abs(chewWave) * 2.2
                p.rootSX = 1.0 + abs(chewWave) * 0.015
                p.rootSY = 1.0 - abs(chewWave) * 0.015
                p.lookX = ChefRigMath.lerp(-0.35, 0.0, lowerU)
                p.lookY = ChefRigMath.lerp(0.42, 0.0, lowerU)

                p.extraProp.tasteScoop = 0.35 * (1.0 - lowerU)
                p.eyeStyle = ChefEyeStyle.HAPPY_ARC
                p.mouthStyle = ChefMouthStyle.CHEW_YUM
                p.emotionFx.blushBoost = 0.94
                p.emotionFx.musicNotes = 0.88
            }
        }
    }

    private fun evaluateCook5Act4(t: Double, p: ChefRigPose) {
        val loopEase = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(4.02, 4.18, t))
        p.stoveAlpha = (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.95, 3.08, t))) * 0.4
        p.flameLevel = p.stoveAlpha * 0.4
        p.wokVisible = true
        p.toolType = ChefToolType.SPATULA
        p.useWorldToolRot = true
        p.dishProgress = 1.0
        p.wokGlow = 0.92 + 0.08 * sin(t * 9.0)
        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.96, 3.20, t))

        if (t < 3.40) {
            val popArc = sin(ChefRigMath.invLerp(2.95, 3.36, t) * PI)
            p.rootY = -6.2 * popArc
            p.rootSX = 1.0 - 0.030 * popArc
            p.rootSY = 1.0 + 0.033 * popArc
            p.torsoRot = -0.02 * popArc
            p.headRot = -0.03 * popArc + sin((t - 2.95) * 14.0) * 0.028 * popArc

            val raise = ChefRigMath.easeOutBack(ChefRigMath.invLerp(2.95, 3.26, t), s = 1.55)
            p.lShoulderRot = ChefRigMath.lerp(-0.36, -0.44, raise)
            p.lElbowRot = ChefRigMath.lerp(1.42, 1.58, raise)
            p.wokTilt = ChefRigMath.lerp(0.02, 0.04, raise)

            p.rShoulderRot = ChefRigMath.lerp(1.18, 2.36, raise)
            p.rElbowRot = ChefRigMath.lerp(-2.02, 0.42, raise)
            p.toolWorldRot = ChefRigMath.lerp(-0.45, -1.42, raise)

            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = if (t < 3.12) ChefMouthStyle.WOW_O else ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.loveHearts = 1.0
            p.emotionFx.blushBoost = 1.0
            p.emotionFx.confidentSpark = 0.75 * popArc
        } else {
            val pushEase = ChefRigMath.easeOutBack(ChefRigMath.invLerp(3.40, 3.70, t), s = 1.50)
            val breath = sin((t - 3.40) * 5.8) * loopEase
            val wave = sin((t - 3.40) * 11.4) * loopEase

            p.rootY = breath * 1.7
            p.rootSX = 1.0 - breath * 0.012
            p.rootSY = 1.0 + (0.016 * pushEase + breath * 0.012) * loopEase
            p.torsoRot = (0.024 * pushEase + breath * 0.01) * loopEase
            p.headRot = (ChefRigMath.lerp(0.0, 0.02, pushEase) + sin((t - 3.40) * 4.5) * 0.022) * loopEase

            p.lShoulderRot = ChefRigMath.lerp(-0.44, -0.50, pushEase)
            p.lElbowRot = ChefRigMath.lerp(1.58, 1.68, pushEase) + breath * 0.03
            p.wokTilt = ChefRigMath.lerp(0.04, -0.015, pushEase) * loopEase

            p.rShoulderRot = 2.36 + wave * 0.09
            p.rElbowRot = 0.42 + wave * 0.18
            p.toolWorldRot = -1.42 + wave * 0.26

            p.eyeStyle = if (t > 3.74 && t < 3.92) ChefEyeStyle.WINK_R else ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.loveHearts = 1.0 * loopEase
            p.emotionFx.blushBoost = ChefRigMath.lerp(1.0, 0.78, ChefRigMath.invLerp(3.40, 4.00, t)) * loopEase

            applyLoopTailBlend(p, t = t, rSh0 = 0.46, rEl0 = -1.42, toolRot0 = -0.56)
        }
    }

    // =========================================================================
    // 九、开屏通用数学与二连杆逆运动学工具
    // =========================================================================

    private fun windowBell(
        t: Double,
        t0: Double,
        peak0: Double,
        peak1: Double,
        t1: Double
    ): Double {
        if (t <= t0 || t >= t1) return 0.0
        val up = ChefRigMath.smoothstep(ChefRigMath.invLerp(t0, peak0, t))
        val down = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(peak1, t1, t))
        return up * down
    }

    private fun evalBubbleEnvelope(
        t: Double,
        tIn0: Double,
        tIn1: Double,
        tOut0: Double,
        tOut1: Double
    ): Double {
        if (t <= tIn0 || t >= tOut1) return 0.0
        val popIn = ChefRigMath.easeOutBack(ChefRigMath.invLerp(tIn0, tIn1, t), s = 1.75)
        val fadeOut = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(tOut0, tOut1, t))
        return max(0.0, popIn * fadeOut)
    }

    private fun resetSplashContract(p: ChefRigPose, t: Double, subtitle: String) {
        p.mode = ChefRigMode.SPLASH
        p.t = t
        p.stageZoom = 1.0
        p.rootX = 0.0
        p.rootY = 0.0
        p.rootRot = 0.0
        p.rootSX = 1.0
        p.rootSY = 1.0
        p.torsoRot = 0.0
        p.headX = 0.0
        p.headY = 0.0
        p.headRot = -0.04

        p.wokVisible = true
        p.wokSlideX = 0.0
        p.wokTilt = 0.0
        p.wokGlow = 0.65
        p.dishProgress = 1.0
        p.leftHandMode = ChefLeftHandMode.GRIP

        p.lShoulderRot = -0.45
        p.lElbowRot = 1.60
        p.lWristRot = 0.0

        p.rShoulderRot = 0.44
        p.rElbowRot = -1.52
        p.rWristRot = 0.0
        p.useWorldToolRot = true
        p.toolWorldRot = 0.35
        p.toolType = ChefToolType.SPATULA

        p.slashAlpha = 0.0
        p.spatulaTrail = 0.0
        p.boardAlpha = 0.0
        p.boardShake = 0.0
        p.chopIndex = -1
        p.chopSub = 0.0
        p.stoveAlpha = 0.0
        p.sparkAlpha = 0.0
        p.flameLevel = 0.0
        p.knobAngle = 0.0
        p.tossActive = false
        p.tossIndex = 0
        p.tossU = -1.0

        p.celebration = 0.0
        p.greetingBubble = 0.0
        p.rainbowJuggle = 0.0
        p.juggleU = -1.0
        p.splashTitle = 0.0

        p.eyeStyle = ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.mouthScale = 1.0
        p.blink = 0.0
        p.lookX = 0.0
        p.lookY = 0.0

        p.emotionFx.reset()
        p.extraProp.reset()

        p.bubbleText = ""
        p.splashSubtitle = subtitle
    }

    /**
     * 左臂精确二连杆逆运动学（L1=26, L2=25）：令金锅中心稳稳锚定在舞台指定坐标，严防遮脸
     */
    private fun solveLeftArmWokIK(
        p: ChefRigPose,
        targetWokX: Double,
        targetWokY: Double,
        wokTilt: Double
    ) {
        val l1 = 26.0
        val l2 = 25.0
        val cosT = cos(wokTilt)
        val sinT = sin(wokTilt)
        val wristStageX = targetWokX + 60.0 * cosT + 2.0 * sinT
        val wristStageY = targetWokY + 60.0 * sinT - 2.0 * cosT

        val safeSX = if (p.rootSX == 0.0) 1.0 else p.rootSX
        val safeSY = if (p.rootSY == 0.0) 1.0 else p.rootSY
        val wx = (wristStageX - p.rootX) / safeSX
        val wy = (wristStageY - p.rootY) / safeSY
        val dx = wx - 31.0
        val dy = wy + 46.0

        val dist = ChefRigMath.clamp(hypot(dx, dy), 4.0, l1 + l2 - 0.4)
        val cosElbow = ChefRigMath.clamp((dist * dist - l1 * l1 - l2 * l2) / (2.0 * l1 * l2), -1.0, 1.0)
        val theta2 = acos(cosElbow)
        val alpha = atan2(-dx, dy)
        val beta = atan2(l2 * sin(theta2), l1 + l2 * cos(theta2))

        p.lShoulderRot = alpha - beta
        p.lElbowRot = theta2
        p.wokTilt = wokTilt
    }

    // =========================================================================
    // 十、开屏 1：splash-1「单手花式颠锅」
    // =========================================================================

    private fun evaluateSplash1(t: Double, p: ChefRigPose) {
        resetSplashContract(p, t, subtitle = "小厨娘的鲜味魔法厨房")
        p.bubbleText = "大饼小厨娘开工啦 ♪"
        when {
            t < 0.75 -> evaluateSplash1Phase1(t, p)
            t < 1.95 -> evaluateSplash1Phase2(t, p)
            else -> evaluateSplash1Phase3(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateSplash1Phase1(t: Double, p: ChefRigPose) {
        when {
            t < 0.18 -> {
                val k = ChefRigMath.easeOutCubic(t / 0.18)
                p.rootY = ChefRigMath.lerp(48.0, -12.5, k)
                p.rootSX = ChefRigMath.lerp(1.11, 0.93, k)
                p.rootSY = ChefRigMath.lerp(0.89, 1.07, k)
            }
            t < 0.34 -> {
                val k = ChefRigMath.easeInOutSine((t - 0.18) / 0.16)
                p.rootY = ChefRigMath.lerp(-12.5, 5.2, k)
                p.rootSX = ChefRigMath.lerp(0.93, 1.05, k)
                p.rootSY = ChefRigMath.lerp(1.07, 0.95, k)
            }
            else -> {
                val k = ChefRigMath.easeOutBack((t - 0.34) / 0.41, s = 1.5)
                p.rootY = ChefRigMath.lerp(5.2, 0.0, k)
                p.rootSX = ChefRigMath.lerp(1.05, 1.0, k)
                p.rootSY = ChefRigMath.lerp(0.95, 1.0, k)
            }
        }

        p.torsoRot = -0.022 + sin(t * 9.0) * 0.012
        p.headRot = -0.045 + sin(t * 10.5) * 0.038
        p.headY = sin(t * 12.0) * 0.8

        when {
            t < 0.24 -> {
                p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = ChefMouthStyle.HAPPY_D
            }
            t < 0.64 -> {
                p.eyeStyle = ChefEyeStyle.WINK_R
                p.mouthStyle = if (t < 0.44) ChefMouthStyle.CAT_SMIRK else ChefMouthStyle.ORIG_LAUGH
            }
            else -> {
                p.eyeStyle = ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            }
        }

        p.emotionFx.confidentSpark = windowBell(t, 0.22, 0.32, 0.56, 0.68) * 0.90
        p.emotionFx.blushBoost = 0.40
        p.emotionFx.musicNotes = windowBell(t, 0.16, 0.30, 0.58, 0.72) * 0.55

        p.wokGlow = 0.68
        p.lShoulderRot = -0.45
        p.lElbowRot = 1.60
        p.wokTilt = sin(t * 12.0) * 0.05

        val wave = sin(t * 18.5)
        p.rShoulderRot = 2.32 + wave * 0.12
        p.rElbowRot = 0.44 + wave * 0.22
        p.toolWorldRot = -1.38 + wave * 0.32
        p.spatulaTrail = abs(wave) * 0.28

        p.greetingBubble = evalBubbleEnvelope(t, 0.14, 0.34, 0.62, 0.74)
    }

    private fun evaluateSplash1Phase2(t: Double, p: ChefRigPose) {
        val local = t - 0.75
        p.rainbowJuggle = 1.0
        p.wokGlow = 0.90

        val prepDip = if (local < 0.10) sin((local / 0.10) * PI) * 3.5 else 0.0
        val flick1 = sin(ChefRigMath.clamp((local - 0.06) / 0.36, 0.0, 1.0) * PI)
        val flick2 = sin(ChefRigMath.clamp((local - 0.42) / 0.36, 0.0, 1.0) * PI)
        val flick = flick1 + flick2 * 0.86
        val catchDip = if (local > 0.90) {
            sin(ChefRigMath.invLerp(0.90, 1.14, local) * PI) * 3.8
        } else {
            0.0
        }

        p.rootY = prepDip - flick * 6.2 + catchDip
        p.rootSX = 1.0 - flick * 0.022 + (prepDip + catchDip) * 0.006
        p.rootSY = 1.0 + flick * 0.024 - (prepDip + catchDip) * 0.006
        p.torsoRot = -flick * 0.042 + catchDip * 0.006

        p.lShoulderRot = -0.44 - flick * 0.25 + catchDip * 0.02
        p.lElbowRot = 1.58 + flick * 0.45 - catchDip * 0.04
        val catchTilt = if (local > 0.88) {
            sin(ChefRigMath.invLerp(0.88, 1.14, local) * PI) * 0.10
        } else {
            0.0
        }
        p.wokTilt = flick * 0.38 - catchTilt

        p.juggleU = if (local in 0.08..1.08) (local - 0.08) / 1.00 else -1.0

        val arcU = ChefRigMath.invLerp(0.20, 0.98, local)
        val sweep = ChefRigMath.easeInOutSine(arcU)
        when {
            local < 0.20 -> {
                val prep = ChefRigMath.easeInOutSine(local / 0.20)
                p.rShoulderRot = ChefRigMath.lerp(2.32, 0.86, prep)
                p.rElbowRot = ChefRigMath.lerp(0.44, -1.52, prep)
                p.toolWorldRot = ChefRigMath.lerp(-1.38, -0.52, prep)
            }
            local < 0.98 -> {
                val sArc = sin(sweep * PI)
                p.rShoulderRot = ChefRigMath.lerp(0.86, 2.08, sArc)
                p.rElbowRot = ChefRigMath.lerp(-1.52, -0.42, sArc)
                p.toolWorldRot = ChefRigMath.lerp(-0.88, 0.54, sweep)
                p.spatulaTrail = sin(arcU * PI) * 0.95
            }
            else -> {
                val back = ChefRigMath.easeInOutSine((local - 0.98) / 0.22)
                p.rShoulderRot = ChefRigMath.lerp(0.86, 0.44, back)
                p.rElbowRot = ChefRigMath.lerp(-1.52, -1.52, back)
                p.toolWorldRot = ChefRigMath.lerp(0.54, 0.30, back)
            }
        }

        val air = if (p.juggleU >= 0.0) sin(p.juggleU * PI) else 0.0
        val headFollow = if (p.juggleU >= 0.0) (0.5 - p.juggleU) * 0.095 else 0.0
        p.headRot = -0.075 * air + headFollow
        p.headY = -air * 2.2
        p.lookX = if (p.juggleU >= 0.0) ChefRigMath.lerp(0.38, -0.44, p.juggleU) else 0.0
        p.lookY = ChefRigMath.lerp(0.0, -0.74, air)

        when {
            local < 0.16 -> {
                p.eyeStyle = ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
            }
            local < 0.36 -> {
                p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = ChefMouthStyle.WOW_O
            }
            local < 0.94 -> {
                p.eyeStyle = ChefEyeStyle.STARRY
                p.mouthStyle = ChefMouthStyle.WOW_O
            }
            else -> {
                p.eyeStyle = ChefEyeStyle.STARRY
                p.mouthStyle = ChefMouthStyle.HAPPY_D
            }
        }

        p.emotionFx.confidentSpark = air * 0.85
        p.emotionFx.blushBoost = 0.45 + air * 0.20
        p.emotionFx.musicNotes = if (local > 0.86) {
            ChefRigMath.smoothstep(ChefRigMath.invLerp(0.86, 1.05, local)) * 0.55
        } else {
            0.0
        }
    }

    private fun evaluateSplash1Phase3(t: Double, p: ChefRigPose) {
        val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.95, 2.26, t), s = 1.5)
        val breath = sin((t - 2.0) * 6.5)

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.96, 2.18, t))
        p.splashTitle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(2.00, 2.28, t), s = 1.35)
        p.wokGlow = 0.94

        p.rootY = breath * 1.4
        p.rootSX = 1.0 - breath * 0.008
        p.rootSY = 1.0 + breath * 0.008
        p.torsoRot = breath * 0.006
        p.headRot = ChefRigMath.lerp(-0.025, 0.0, settle) + breath * 0.014
        p.lookX = 0.0
        p.lookY = 0.0

        p.eyeStyle = if (t < 2.24) ChefEyeStyle.STARRY else ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.blink = ChefRigMath.blinkPulse(t = t, center = 2.50, halfWidth = 0.055)

        p.emotionFx.blushBoost = 0.45
        p.emotionFx.loveHearts = p.celebration * 0.55

        p.lShoulderRot = -0.45
        p.lElbowRot = 1.60 + breath * 0.02
        p.wokTilt = 0.01

        p.rShoulderRot = ChefRigMath.lerp(0.44, 0.42, settle)
        p.rElbowRot = -1.52
        p.useWorldToolRot = false
        p.rWristRot = 0.15
        p.toolType = if (t < 2.02) ChefToolType.SPATULA else ChefToolType.NONE
    }

    // =========================================================================
    // 十一、开屏 2：splash-2「樱花半空斩菜」
    // =========================================================================

    private fun evaluateSplash2(t: Double, p: ChefRigPose) {
        resetSplashContract(p, t, subtitle = "今日份鲜味就交给我吧！")
        p.bubbleText = "看我的无影刀法 ✨"
        when {
            t < 0.70 -> evaluateSplash2Phase1(t, p)
            t < 1.85 -> evaluateSplash2Phase2(t, p)
            else -> evaluateSplash2Phase3(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateSplash2Phase1(t: Double, p: ChefRigPose) {
        p.toolType = ChefToolType.CLEAVER
        p.dishProgress = 0.35
        p.wokGlow = 0.58

        if (t < 0.32) {
            val k = ChefRigMath.easeOutCubic(t / 0.32)
            p.rootX = ChefRigMath.lerp(64.0, -3.5, k)
            p.rootY = ChefRigMath.lerp(6.0, -2.5, sin(k * PI))
            p.rootRot = ChefRigMath.lerp(-0.085, 0.022, k)
            p.rootSX = ChefRigMath.lerp(1.06, 0.97, k)
            p.rootSY = ChefRigMath.lerp(0.94, 1.03, k)
        } else {
            val k = ChefRigMath.easeOutBack((t - 0.32) / 0.38, s = 1.4)
            p.rootX = ChefRigMath.lerp(-3.5, 0.0, k)
            p.rootY = ChefRigMath.lerp(-1.0, 0.0, k)
            p.rootRot = ChefRigMath.lerp(0.022, 0.0, k)
            p.rootSX = ChefRigMath.lerp(0.97, 1.0, k)
            p.rootSY = ChefRigMath.lerp(1.03, 1.0, k)
        }

        p.torsoRot = ChefRigMath.lerp(-0.05, 0.025, ChefRigMath.smoothstep(t / 0.36))
        p.headRot = ChefRigMath.lerp(-0.06, 0.045, ChefRigMath.smoothstep(t / 0.40))
        p.lookX = 0.12
        p.lookY = -0.05

        p.eyeStyle = if (t in 0.20..0.62) ChefEyeStyle.WINK_L else ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.CAT_SMIRK
        p.emotionFx.confidentSpark = windowBell(t, 0.16, 0.28, 0.56, 0.69)
        p.emotionFx.blushBoost = 0.25

        p.lShoulderRot = -0.42
        p.lElbowRot = 1.54
        p.wokTilt = -0.04

        val drawOut = ChefRigMath.easeOutBack(ChefRigMath.invLerp(0.05, 0.34, t), s = 1.55)
        p.rShoulderRot = ChefRigMath.lerp(0.60, 1.52, drawOut)
        p.rElbowRot = ChefRigMath.lerp(-1.35, -0.48, drawOut)
        p.toolWorldRot = ChefRigMath.lerp(0.35, -0.78, drawOut)
        p.slashAlpha = windowBell(t, 0.24, 0.32, 0.38, 0.48) * 0.72

        p.greetingBubble = evalBubbleEnvelope(t, 0.12, 0.30, 0.57, 0.69)
    }

    private fun evaluateSplash2Phase2(t: Double, p: ChefRigPose) {
        val local = t - 0.70
        p.toolType = ChefToolType.CLEAVER
        p.extraProp.airChopProgress = ChefRigMath.clamp(local / 1.15, 0.0, 1.0)

        when {
            local < 0.16 -> {
                val u = local / 0.16
                val flick = sin(u * PI)
                val dipSin = sin(min(1.0, u * 2.0) * PI * 0.5)
                p.rootY = ChefRigMath.lerp(0.0, 4.0, dipSin) - u * 4.5
                p.rootSX = 1.0 + flick * 0.02
                p.rootSY = 1.0 - flick * 0.02
                p.torsoRot = 0.03 - u * 0.05
                p.headRot = -0.05 * u
                p.lookX = 0.15
                p.lookY = ChefRigMath.lerp(0.0, -0.68, u)

                p.lShoulderRot = -0.42 - flick * 0.22
                p.lElbowRot = 1.54 + flick * 0.34
                p.wokTilt = -0.04 + flick * 0.28
                p.wokGlow = 0.65
                p.dishProgress = 0.35

                val easeU = ChefRigMath.easeInOutSine(u)
                p.rShoulderRot = ChefRigMath.lerp(1.52, 0.72, easeU)
                p.rElbowRot = ChefRigMath.lerp(-0.48, -1.32, easeU)
                p.toolWorldRot = ChefRigMath.lerp(-0.78, 0.48, easeU)

                p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                p.mouthStyle = ChefMouthStyle.FOCUS_LINE
                p.extraProp.whirlwindSlash = ChefRigMath.smoothstep(u) * 0.35
            }
            local < 0.94 -> evaluateSplash2TripleSlash(local, p)
            else -> {
                val uCatch = (local - 0.94) / 0.21
                val bounce = sin(uCatch * PI)
                p.rootY = ChefRigMath.lerp(-2.5, 0.0, uCatch) + bounce * 3.8
                p.rootSX = 1.0 + bounce * 0.028
                p.rootSY = 1.0 - bounce * 0.028
                p.torsoRot = ChefRigMath.lerp(-0.04, 0.02, uCatch)
                p.headRot = ChefRigMath.lerp(-0.04, 0.04, uCatch)
                p.lookX = -0.18 * (1.0 - uCatch)
                p.lookY = ChefRigMath.lerp(-0.15, 0.28, sin(uCatch * PI))

                p.lShoulderRot = -0.45 + bounce * 0.06
                p.lElbowRot = 1.60 - bounce * 0.10
                p.wokTilt = -bounce * 0.12
                p.dishProgress = ChefRigMath.lerp(0.88, 1.0, ChefRigMath.smoothstep(uCatch))
                p.wokGlow = ChefRigMath.lerp(0.88, 0.98, uCatch)

                val outCatch = ChefRigMath.easeOutCubic(uCatch)
                p.rShoulderRot = ChefRigMath.lerp(1.16, 1.56, outCatch)
                p.rElbowRot = ChefRigMath.lerp(-1.08, -0.45, outCatch)
                p.toolWorldRot = ChefRigMath.lerp(0.28, -0.85, outCatch)
                p.extraProp.whirlwindSlash = (1.0 - ChefRigMath.smoothstep(uCatch)) * 0.55

                p.eyeStyle = ChefEyeStyle.STARRY
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.emotionFx.confidentSpark = (1.0 - uCatch) * 0.80
            }
        }
    }

    private fun evaluateSplash2TripleSlash(local: Double, p: ChefRigPose) {
        val slashLocal = local - 0.16
        val slashDur = 0.26
        val idx = min(2, max(0, floor(slashLocal / slashDur).toInt()))
        val sub = (slashLocal - idx.toDouble() * slashDur) / slashDur
        val strike = ChefRigMath.easeInOutSine(ChefRigMath.clamp(sub / 0.76, 0.0, 1.0))
        val pulse = sin(sub * PI)

        p.dishProgress = ChefRigMath.lerp(0.38, 0.88, slashLocal / 0.78)
        p.wokGlow = ChefRigMath.lerp(0.68, 0.90, slashLocal / 0.78)
        p.slashAlpha = pulse * 0.98
        p.extraProp.whirlwindSlash = ChefRigMath.clamp(0.55 + pulse * 0.45, 0.0, 1.0)

        when (idx) {
            0 -> {
                p.rootY = -4.5 - pulse * 4.5
                p.rootSX = 0.97
                p.rootSY = 1.03
                p.torsoRot = ChefRigMath.lerp(0.04, -0.055, strike)
                p.headRot = ChefRigMath.lerp(0.02, -0.07, strike)
                p.lookX = ChefRigMath.lerp(0.20, -0.35, strike)
                p.lookY = -0.66

                p.rShoulderRot = ChefRigMath.lerp(0.72, 2.16, strike)
                p.rElbowRot = ChefRigMath.lerp(-1.32, 0.22, strike)
                p.toolWorldRot = ChefRigMath.lerp(0.48, -1.32, strike)

                p.eyeStyle = ChefEyeStyle.NORMAL
                p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                p.emotionFx.confidentSpark = pulse * 0.75
            }
            1 -> {
                p.rootY = -5.0 + pulse * 3.5
                p.rootSX = 1.0 + pulse * 0.025
                p.rootSY = 1.0 - pulse * 0.025
                p.torsoRot = ChefRigMath.lerp(-0.055, 0.065, strike)
                p.headRot = ChefRigMath.lerp(-0.07, 0.06, strike)
                p.lookX = ChefRigMath.lerp(-0.35, 0.22, strike)
                p.lookY = -0.52

                p.rShoulderRot = ChefRigMath.lerp(2.16, 0.84, strike)
                p.rElbowRot = ChefRigMath.lerp(0.22, -1.36, strike)
                p.toolWorldRot = ChefRigMath.lerp(-1.32, 0.52, strike)

                p.eyeStyle = ChefEyeStyle.TIGHT_SQUINT
                p.mouthStyle = ChefMouthStyle.FOCUS_LINE
                p.emotionFx.sweatDrop = 0.32 * pulse
                p.emotionFx.confidentSpark = 0.55
            }
            else -> {
                val hop = sin(sub * PI)
                p.rootY = -3.0 - hop * 9.5
                p.rootSX = 1.0 - hop * 0.045
                p.rootSY = 1.0 + hop * 0.055
                p.torsoRot = ChefRigMath.lerp(0.065, -0.06, strike)
                p.headRot = ChefRigMath.lerp(0.05, -0.08, strike)
                p.lookX = ChefRigMath.lerp(0.22, -0.28, strike)
                p.lookY = ChefRigMath.lerp(-0.68, -0.25, sub)

                if (sub < 0.36) {
                    val uUp = ChefRigMath.easeOutCubic(sub / 0.36)
                    p.rShoulderRot = ChefRigMath.lerp(0.84, 2.38, uUp)
                    p.rElbowRot = ChefRigMath.lerp(-1.36, 0.38, uUp)
                    p.toolWorldRot = ChefRigMath.lerp(0.52, -1.52, uUp)
                } else {
                    val uCut = ChefRigMath.easeInOutSine((sub - 0.36) / 0.64)
                    p.rShoulderRot = ChefRigMath.lerp(2.38, 1.16, uCut)
                    p.rElbowRot = ChefRigMath.lerp(0.38, -1.08, uCut)
                    p.toolWorldRot = ChefRigMath.lerp(-1.52, 0.28, uCut)
                }

                p.eyeStyle = ChefEyeStyle.STARRY
                p.mouthStyle = if (sub < 0.52) ChefMouthStyle.WOW_O else ChefMouthStyle.CAT_SMIRK
                p.emotionFx.confidentSpark = 0.95
            }
        }

        val sway = sin(slashLocal * 16.0)
        p.lShoulderRot = -0.48 - 0.06 * sway
        p.lElbowRot = 1.58 + 0.08 * sway
        p.wokTilt = 0.06 * sway
    }

    private fun evaluateSplash2Phase3(t: Double, p: ChefRigPose) {
        val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.85, 2.22, t), s = 1.48)
        val breath = sin((t - 2.0) * 6.2)

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.90, 2.15, t))
        p.splashTitle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.95, 2.26, t), s = 1.35)
        p.wokGlow = 0.94
        p.dishProgress = 1.0

        p.rootY = breath * 1.4
        p.rootSX = 1.0 - breath * 0.008
        p.rootSY = 1.0 + breath * 0.008
        p.torsoRot = ChefRigMath.lerp(0.02, 0.0, settle) + breath * 0.008
        p.headRot = ChefRigMath.lerp(0.04, 0.058, settle) + sin((t - 1.9) * 5.2) * 0.016
        p.lookX = 0.0
        p.lookY = 0.0

        p.eyeStyle = when {
            t < 2.12 -> ChefEyeStyle.HAPPY_ARC
            t < 2.38 -> ChefEyeStyle.STARRY
            else -> ChefEyeStyle.NORMAL
        }
        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.blink = ChefRigMath.blinkPulse(t = t, center = 2.58, halfWidth = 0.055)

        p.emotionFx.loveHearts = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.88, 2.08, t)) * 0.95
        p.emotionFx.blushBoost = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.88, 2.06, t)) * 0.72
        p.emotionFx.confidentSpark =
            (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(1.85, 2.04, t))) * 0.65

        p.lShoulderRot = -0.45
        p.lElbowRot = 1.60 + breath * 0.02
        p.wokTilt = 0.01

        if (t < 2.06) {
            val kSheathe = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(1.85, 2.06, t))
            p.toolType = ChefToolType.CLEAVER
            p.rShoulderRot = ChefRigMath.lerp(1.56, 0.46, kSheathe)
            p.rElbowRot = ChefRigMath.lerp(-0.45, -1.48, kSheathe)
            p.toolWorldRot = ChefRigMath.lerp(-0.85, 0.65, kSheathe)
            p.slashAlpha = sin(kSheathe * PI) * 0.45
        } else {
            p.toolType = ChefToolType.NONE
            val fadeWave = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(2.35, 2.75, t))
            val cuteWave = sin((t - 2.06) * 10.0) * fadeWave
            p.rShoulderRot = 0.44 + cuteWave * 0.14
            p.rElbowRot = -1.50 - abs(cuteWave) * 0.12
            p.useWorldToolRot = false
            p.rWristRot = 0.16 + cuteWave * 0.20
        }
    }

    // =========================================================================
    // 十二、开屏 3：splash-3「掀盖礼花惊喜」
    // =========================================================================

    private fun evaluateSplash3(t: Double, p: ChefRigPose) {
        resetSplashContract(p, t, subtitle = "每天都有新鲜好味道")
        p.bubbleText = "叮咚！鲜味厨房营业中 ♪"
        when {
            t < 0.75 -> evaluateSplash3Phase1(t, p)
            t < 1.75 -> evaluateSplash3Phase2(t, p)
            else -> evaluateSplash3Phase3(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateSplash3Phase1(t: Double, p: ChefRigPose) {
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false
        p.extraProp.lidProgress = 1.0
        p.extraProp.lidLift = 0.0
        p.extraProp.lidShake = 0.52 + 0.48 * abs(sin(t * 28.0))
        p.wokGlow = 0.68 + 0.18 * sin(t * 20.0)

        val crouchY: Double
        val neckHideY: Double
        when {
            t < 0.18 -> {
                val k = ChefRigMath.easeOutCubic(t / 0.18)
                crouchY = ChefRigMath.lerp(18.0, 13.0, k)
                neckHideY = ChefRigMath.lerp(16.0, 11.0, k)
            }
            t < 0.60 -> {
                val peek = sin(((t - 0.18) / 0.42) * PI)
                crouchY = 13.0 - peek * 7.5
                neckHideY = 11.0 - peek * 8.0
            }
            else -> {
                val prep = ChefRigMath.easeInOutSine((t - 0.60) / 0.15)
                crouchY = ChefRigMath.lerp(13.0, 19.0, prep)
                neckHideY = ChefRigMath.lerp(11.0, 15.0, prep)
            }
        }

        p.rootY = crouchY
        p.rootSX = 1.0 + (crouchY / 180.0)
        p.rootSY = 1.0 - (crouchY / 165.0)
        p.headY = neckHideY
        p.torsoRot = sin(t * 7.5) * 0.025
        p.headRot = sin(t * 8.4) * 0.085

        p.lookX = sin(t * 9.2) * 0.62
        p.lookY = 0.30
        p.eyeStyle = if (t > 0.56) ChefEyeStyle.WIDE_SPARKLE else ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.WOW_O
        p.blink = ChefRigMath.blinkPulse(t = t, center = 0.33, halfWidth = 0.048)
        p.emotionFx.blushBoost = 0.35

        val settleStop = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.62, 0.75, t))
        val potBounce = -abs(sin(t * 28.0)) * 2.6 * settleStop
        val potTilt = sin(t * 32.0) * 0.045 * settleStop
        solveLeftArmWokIK(p, targetWokX = -2.0, targetWokY = -26.0 + potBounce, wokTilt = potTilt)

        p.rShoulderRot = 1.12 + sin(t * 9.0) * 0.08 * settleStop
        p.rElbowRot = -1.42
        p.rWristRot = 0.12
    }

    private fun evaluateSplash3Phase2(t: Double, p: ChefRigPose) {
        val local = t - 0.75
        p.toolType = ChefToolType.SPATULA
        p.useWorldToolRot = true
        p.wokGlow = 1.0

        when {
            local < 0.24 -> {
                val k = ChefRigMath.easeOutCubic(local / 0.24)
                p.rootY = ChefRigMath.lerp(19.0, -10.5, k)
                p.rootSX = ChefRigMath.lerp(1.10, 0.94, k)
                p.rootSY = ChefRigMath.lerp(0.89, 1.06, k)
                p.headY = ChefRigMath.lerp(15.0, -1.0, k)
            }
            local < 0.44 -> {
                val k = ChefRigMath.easeInOutSine((local - 0.24) / 0.20)
                p.rootY = ChefRigMath.lerp(-10.5, 4.0, k)
                p.rootSX = ChefRigMath.lerp(0.94, 1.04, k)
                p.rootSY = ChefRigMath.lerp(1.06, 0.96, k)
                p.headY = ChefRigMath.lerp(-1.0, 0.5, k)
            }
            else -> {
                val k = ChefRigMath.easeOutBack((local - 0.44) / 0.56, s = 1.45)
                val cheerHop = sin((local - 0.44) * 14.0) * (1.0 - k) * 2.5
                p.rootY = ChefRigMath.lerp(4.0, 0.0, k) + cheerHop
                p.rootSX = ChefRigMath.lerp(1.04, 1.0, k)
                p.rootSY = ChefRigMath.lerp(0.96, 1.0, k)
                p.headY = 0.0
            }
        }

        p.torsoRot = -0.03 * sin(ChefRigMath.clamp(local / 0.6, 0.0, 1.0) * PI)
        val startHeadRot = sin(0.75 * 8.4) * 0.085
        val headBlend = ChefRigMath.smoothstep(ChefRigMath.clamp(local / 0.18, 0.0, 1.0))
        val headWobble =
            sin(local * 12.0) * 0.042 * ChefRigMath.smoothstep(ChefRigMath.clamp(local / 0.2, 0.0, 1.0))
        p.headRot = ChefRigMath.lerp(startHeadRot, -0.05, headBlend) + headWobble

        val startLookX = sin(0.75 * 9.2) * 0.62
        p.lookX = ChefRigMath.lerp(
            startLookX,
            0.0,
            ChefRigMath.smoothstep(ChefRigMath.clamp(local / 0.16, 0.0, 1.0))
        )
        p.lookY = if (local < 0.35) {
            ChefRigMath.lerp(0.30, -0.35, local / 0.35)
        } else {
            ChefRigMath.lerp(-0.35, 0.0, (local - 0.35) / 0.65)
        }

        p.extraProp.lidLift = ChefRigMath.easeOutCubic(ChefRigMath.clamp(local / 0.62, 0.0, 1.0))
        p.extraProp.lidProgress = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.68, 0.95, local))
        p.extraProp.lidShake =
            (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.0, 0.16, local))) * 0.5
        p.extraProp.goldenBurst = windowBell(t, 0.75, 0.86, 1.45, 1.74)

        val armBlend = ChefRigMath.smoothstep(ChefRigMath.clamp(local / 0.52, 0.0, 1.0))
        solveLeftArmWokIK(
            p,
            targetWokX = ChefRigMath.lerp(-2.0, -40.51, armBlend),
            targetWokY = ChefRigMath.lerp(-26.0, -10.38, armBlend),
            wokTilt = ChefRigMath.lerp(0.0, 0.01, armBlend)
        )

        val liftIn = ChefRigMath.easeOutBack(ChefRigMath.clamp(local / 0.26, 0.0, 1.0), s = 1.60)
        val waveIn = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.14, 0.28, local))
        val waveOut = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.84, 1.0, local))
        val cheerWave = sin(local * 20.0) * waveIn * waveOut
        p.rShoulderRot = ChefRigMath.lerp(1.12, 2.38, liftIn) + cheerWave * 0.13
        p.rElbowRot = ChefRigMath.lerp(-1.42, 0.46, liftIn) + cheerWave * 0.22
        p.toolWorldRot = ChefRigMath.lerp(-0.20, -1.42, liftIn) + cheerWave * 0.30
        p.spatulaTrail =
            (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.55, 0.95, local))) * 0.78

        p.eyeStyle = if (local < 0.40) ChefEyeStyle.HAPPY_ARC else ChefEyeStyle.STARRY
        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.emotionFx.blushBoost = 0.65
        p.emotionFx.musicNotes =
            0.90 * (1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.75, 1.0, local)) * 0.4)
        p.emotionFx.loveHearts = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.20, 0.45, local)) * 0.80
        p.emotionFx.confidentSpark = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.10, 0.30, local)) * 0.75

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.78, 1.05, t)) * 0.85
        p.greetingBubble = evalBubbleEnvelope(t, 0.79, 0.97, 1.58, 1.74)
    }

    private fun evaluateSplash3Phase3(t: Double, p: ChefRigPose) {
        val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.75, 2.15, t), s = 1.45)
        val breath = sin((t - 1.85) * 6.2)

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.75, 2.02, t))
        p.splashTitle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.84, 2.18, t), s = 1.35)
        p.wokGlow = 0.94

        p.rootY = breath * 1.4
        p.rootSX = 1.0 - breath * 0.008
        p.rootSY = 1.0 + breath * 0.008
        p.torsoRot = breath * 0.008
        p.headRot = ChefRigMath.lerp(-0.04, 0.0, settle) + breath * 0.015
        p.lookX = 0.0
        p.lookY = 0.0

        p.eyeStyle = if (t < 2.10) ChefEyeStyle.STARRY else ChefEyeStyle.NORMAL
        p.mouthStyle = if (t in 1.82..2.02) ChefMouthStyle.HAPPY_D else ChefMouthStyle.ORIG_LAUGH
        p.blink = ChefRigMath.blinkPulse(t = t, center = 2.48, halfWidth = 0.055)

        p.emotionFx.blushBoost = 0.48
        p.emotionFx.loveHearts = 0.65
        p.emotionFx.musicNotes = 0.38

        p.lShoulderRot = -0.45
        p.lElbowRot = 1.60 + breath * 0.02
        p.wokTilt = 0.01

        if (t < 2.08) {
            val down = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(1.75, 2.08, t))
            p.toolType = ChefToolType.SPATULA
            p.rShoulderRot = ChefRigMath.lerp(2.38, 0.44, down)
            p.rElbowRot = ChefRigMath.lerp(0.46, -1.52, down)
            p.toolWorldRot = ChefRigMath.lerp(-1.42, 0.30, down)
        } else {
            p.toolType = ChefToolType.NONE
            p.rShoulderRot = 0.42
            p.rElbowRot = -1.52
            p.useWorldToolRot = false
            p.rWristRot = 0.15
        }
    }

    // =========================================================================
    // 十三、开屏 4：splash-4「鲜蔬杂技圆环」
    // =========================================================================

    private fun evaluateSplash4(t: Double, p: ChefRigPose) {
        resetSplashContract(p, t, subtitle = "今天想吃点什么好呢？")
        p.bubbleText = "鲜蔬魔法转转转 ♪"
        when {
            t < 0.70 -> evaluateSplash4Phase1(t, p)
            t < 1.90 -> evaluateSplash4Phase2(t, p)
            else -> evaluateSplash4Phase3(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateSplash4Phase1(t: Double, p: ChefRigPose) {
        p.dishProgress = 0.32
        p.wokGlow = 0.62

        val hopPhase = (t / 0.35) * PI
        val hopArc = abs(sin(hopPhase))
        val slideIn = ChefRigMath.easeOutCubic(ChefRigMath.clamp(t / 0.58, 0.0, 1.0))

        p.rootX = ChefRigMath.lerp(-26.0, 0.0, slideIn)
        val hopAmp = if (t < 0.35) 13.5 else 8.5
        val hopDamp = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.60, 0.70, t))
        p.rootY = 3.0 - hopArc * hopAmp * hopDamp
        p.rootSX = 1.0 - p.rootY * 0.0055
        p.rootSY = 1.0 + (-p.rootY) * 0.0055

        val toJuggle = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.52, 0.70, t))
        val osc = 1.0 - toJuggle
        p.torsoRot = sin(t * 13.0) * 0.032 * osc
        p.headRot = sin(t * 13.0) * 0.065 * osc
        p.lookX = ChefRigMath.lerp(0.10, 0.48, toJuggle)
        p.lookY = ChefRigMath.lerp(-0.12, -0.68, toJuggle)

        p.eyeStyle = if (t in 0.22..0.48) ChefEyeStyle.HAPPY_ARC else ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.CAT_SMIRK
        p.emotionFx.musicNotes = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.08, 0.25, t)) * 0.90
        p.emotionFx.blushBoost = 0.42

        val sin14 = sin(t * 14.0)
        val cos14 = cos(t * 14.0)
        p.lShoulderRot = ChefRigMath.lerp(-0.50, -0.56, toJuggle) + sin14 * 0.08 * osc
        p.lElbowRot = ChefRigMath.lerp(1.54, 1.52, toJuggle) - sin14 * 0.10 * osc
        p.wokTilt = sin14 * 0.07 * osc

        p.rShoulderRot = ChefRigMath.lerp(1.38, 1.48, toJuggle) + cos14 * 0.18 * osc
        p.rElbowRot = ChefRigMath.lerp(-0.72, -0.58, toJuggle) + cos14 * 0.18 * osc
        p.toolWorldRot = -0.82 + sin14 * 0.22 * osc

        p.greetingBubble = evalBubbleEnvelope(t, 0.10, 0.28, 0.56, 0.69)
    }

    private fun evaluateSplash4Phase2(t: Double, p: ChefRigPose) {
        val local = t - 0.70
        p.dishProgress = if (local < 1.02) 0.30 else ChefRigMath.lerp(0.30, 0.85, (local - 1.02) / 0.18)
        p.wokGlow = 0.78 + 0.12 * sin(local * 14.0)

        val ringIn = ChefRigMath.clamp(
            ChefRigMath.easeOutBack(ChefRigMath.invLerp(0.00, 0.22, local), s = 1.35),
            0.0,
            1.0
        )
        val ringOut = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.98, 1.20, local))
        p.extraProp.juggleRing = ChefRigMath.clamp(ringIn * ringOut, 0.0, 1.0)

        if (local < 1.00) {
            val beatAngle = local * PI * 6.0
            val alt = sin(beatAngle)
            val bounce = abs(sin(beatAngle))
            val headSway = sin(local * PI * 4.0)

            p.rootY = 3.2 - bounce * 7.4
            p.rootSX = 1.0 + p.rootY * 0.005
            p.rootSY = 1.0 - p.rootY * 0.005
            p.torsoRot = headSway * 0.042
            p.headX = headSway * 2.2
            p.headRot = headSway * 0.098
            p.headY = -bounce * 1.4

            p.lookX = cos(local * PI * 4.0) * 0.48
            p.lookY = -0.68

            p.lShoulderRot = -0.56 + alt * 0.22
            p.lElbowRot = 1.52 - alt * 0.26
            p.wokTilt = -alt * 0.22

            p.rShoulderRot = 1.48 + alt * 0.42
            p.rElbowRot = -0.58 + alt * 0.46
            p.toolWorldRot = -0.82 - alt * 0.44
            p.spatulaTrail = 0.35 + max(0.0, alt) * 0.45

            when {
                local < 0.42 -> {
                    p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
                    p.mouthStyle = ChefMouthStyle.CAT_SMIRK
                }
                local < 0.78 -> {
                    p.eyeStyle = ChefEyeStyle.STARRY
                    p.mouthStyle = ChefMouthStyle.WOW_O
                }
                else -> {
                    p.eyeStyle = ChefEyeStyle.STARRY
                    p.mouthStyle = ChefMouthStyle.HAPPY_D
                }
            }

            p.emotionFx.musicNotes = 1.0
            p.emotionFx.blushBoost = 0.48
            p.emotionFx.confidentSpark = 0.55 + 0.30 * bounce
        } else {
            val uSweep = (local - 1.00) / 0.20
            val outSweep = ChefRigMath.easeOutCubic(uSweep)
            p.rootY = ChefRigMath.lerp(0.0, -6.5, outSweep)
            p.rootSX = 0.97
            p.rootSY = 1.03
            p.torsoRot = ChefRigMath.lerp(0.0, -0.04, uSweep)
            p.headRot = ChefRigMath.lerp(0.0, -0.05, uSweep)
            p.lookX = ChefRigMath.lerp(0.25, -0.20, uSweep)
            p.lookY = ChefRigMath.lerp(-0.65, -0.25, uSweep)

            p.lShoulderRot = ChefRigMath.lerp(-0.56, -0.50, uSweep)
            p.lElbowRot = ChefRigMath.lerp(1.52, 1.62, uSweep)
            p.wokTilt = ChefRigMath.lerp(0.0, 0.14, uSweep)

            p.rShoulderRot = ChefRigMath.lerp(1.48, 2.24, outSweep)
            p.rElbowRot = ChefRigMath.lerp(-0.58, 0.34, outSweep)
            p.toolWorldRot = ChefRigMath.lerp(-0.82, -1.38, outSweep)
            p.spatulaTrail = 0.88

            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.CAT_SMIRK
            p.emotionFx.confidentSpark = 0.85
            p.emotionFx.musicNotes = 0.75
        }
    }

    private fun evaluateSplash4Phase3(t: Double, p: ChefRigPose) {
        val local = t - 1.90
        val breath = sin((t - 2.15) * 6.0)

        if (local < 0.22) {
            val uCatch = local / 0.22
            val dip = sin(uCatch * PI)
            p.rootY = ChefRigMath.lerp(-6.5, 0.0, ChefRigMath.easeOutCubic(uCatch)) + dip * 4.2
            p.rootSX = 1.0 + dip * 0.03
            p.rootSY = 1.0 - dip * 0.03
            p.torsoRot = ChefRigMath.lerp(-0.04, 0.02, uCatch)
            p.headRot = ChefRigMath.lerp(-0.05, -0.055, uCatch)
            p.lookX = ChefRigMath.lerp(-0.20, 0.0, uCatch)
            p.lookY = ChefRigMath.lerp(-0.20, 0.0, uCatch)

            p.lShoulderRot = -0.45 + dip * 0.06
            p.lElbowRot = 1.60 - dip * 0.10
            p.wokTilt = ChefRigMath.lerp(0.14, 0.01, uCatch) - dip * 0.10
            p.dishProgress = ChefRigMath.lerp(0.85, 1.0, ChefRigMath.smoothstep(uCatch))
            p.wokGlow = ChefRigMath.lerp(0.85, 0.98, uCatch)

            val easeCatch = ChefRigMath.easeInOutSine(uCatch)
            p.rShoulderRot = ChefRigMath.lerp(2.24, 1.48, easeCatch)
            p.rElbowRot = ChefRigMath.lerp(0.34, -0.52, easeCatch)
            p.toolWorldRot = ChefRigMath.lerp(-1.38, -0.92, easeCatch)
            p.spatulaTrail = (1.0 - uCatch) * 0.92

            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.confidentSpark = 0.90
        } else {
            val settle = ChefRigMath.easeOutBack((local - 0.22) / 0.32, s = 1.45)
            p.rootY = breath * 1.4
            p.rootSX = 1.0 - breath * 0.008
            p.rootSY = 1.0 + breath * 0.008
            p.torsoRot = ChefRigMath.lerp(0.02, -0.015, settle) + breath * 0.008
            p.headRot = ChefRigMath.lerp(-0.055, -0.048, settle) + breath * 0.015
            p.lookX = 0.0
            p.lookY = 0.0

            p.lShoulderRot = -0.45
            p.lElbowRot = 1.60 + breath * 0.02
            p.wokTilt = 0.01
            p.wokGlow = 0.94
            p.dishProgress = 1.0

            p.rShoulderRot = ChefRigMath.lerp(1.48, 1.56, settle) + breath * 0.03
            p.rElbowRot = ChefRigMath.lerp(-0.52, 0.28, settle) + breath * 0.04
            p.toolWorldRot = ChefRigMath.lerp(-0.92, -1.16, settle) + breath * 0.05

            p.eyeStyle = if (t in 2.12..2.62) ChefEyeStyle.WINK_R else ChefEyeStyle.NORMAL
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
            p.emotionFx.confidentSpark = windowBell(t, 2.10, 2.22, 2.52, 2.70) * 0.90
            p.emotionFx.blushBoost = 0.55
            p.emotionFx.loveHearts = ChefRigMath.smoothstep(ChefRigMath.invLerp(2.10, 2.30, t)) * 0.70
        }

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.94, 2.20, t))
        p.splashTitle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(2.00, 2.30, t), s = 1.35)
    }

    // =========================================================================
    // 十四、开屏 5：splash-5「闻香陶醉开饭」
    // =========================================================================

    private fun evaluateSplash5(t: Double, p: ChefRigPose) {
        resetSplashContract(p, t, subtitle = "大饼小厨娘等你开火啦！")
        p.bubbleText = "哇～好香呀 ♪"
        when {
            t < 0.95 -> evaluateSplash5Phase1(t, p)
            t < 1.95 -> evaluateSplash5Phase2(t, p)
            else -> evaluateSplash5Phase3(t, p)
        }
        finalizeFxBounds(p)
    }

    private fun evaluateSplash5Phase1(t: Double, p: ChefRigPose) {
        val inhale = sin(ChefRigMath.clamp(t / 0.90, 0.0, 1.0) * PI)
        val gentleSway = sin(t * 6.6)
        val zoom = 0.97 + inhale * 0.015

        p.extraProp.aromaHeartCloud = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.00, 0.16, t))
        p.wokGlow = 0.82 + inhale * 0.14
        p.dishProgress = 1.0
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false

        val fadeSway = 1.0 - ChefRigMath.smoothstep(ChefRigMath.invLerp(0.80, 0.95, t))
        val phaseU = ChefRigMath.invLerp(0.0, 0.95, t)
        p.rootY = ChefRigMath.lerp(2.5, 1.0, phaseU) - inhale * 5.2
        p.rootSX = zoom * (1.0 - inhale * 0.015)
        p.rootSY = zoom * (1.0 + inhale * 0.018)
        p.torsoRot = (0.035 - inhale * 0.055 + gentleSway * 0.012) * fadeSway
        p.headRot = ChefRigMath.lerp(0.068, 0.02, phaseU) - inhale * 0.105 + gentleSway * 0.032 * fadeSway
        p.headY = (1.8 - inhale * 2.8) * fadeSway

        p.eyeStyle = ChefEyeStyle.HAPPY_ARC
        p.mouthStyle = ChefMouthStyle.HAPPY_D
        p.emotionFx.musicNotes = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.06, 0.22, t)) * 0.95
        p.emotionFx.blushBoost = 0.48 + inhale * 0.20
        p.emotionFx.loveHearts = inhale * 0.42

        p.lShoulderRot = -0.36 - inhale * 0.04
        p.lElbowRot = 1.72 + inhale * 0.05
        p.wokTilt = -0.05

        val waft = sin(t * 10.5) * fadeSway
        p.rShoulderRot = 0.98 + waft * 0.12
        p.rElbowRot = -1.28 + waft * 0.18
        p.rWristRot = 0.25 + waft * 0.26

        p.greetingBubble = evalBubbleEnvelope(t, 0.12, 0.32, 0.79, 0.94)
    }

    private fun evaluateSplash5Phase2(t: Double, p: ChefRigPose) {
        val local = t - 0.95
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false
        p.wokGlow = 1.0
        p.extraProp.aromaHeartCloud = ChefRigMath.lerp(1.0, 0.32, ChefRigMath.smoothstep(local))

        val rushZoom = ChefRigMath.lerp(
            0.97,
            1.038,
            ChefRigMath.easeOutBack(ChefRigMath.clamp(local / 0.45, 0.0, 1.0), s = 1.35)
        )

        when {
            local < 0.12 -> {
                val k = ChefRigMath.easeInOutSine(local / 0.12)
                p.rootY = ChefRigMath.lerp(1.0, 5.0, k)
                p.rootSX = rushZoom * ChefRigMath.lerp(1.0, 1.04, k)
                p.rootSY = rushZoom * ChefRigMath.lerp(1.0, 0.96, k)
            }
            local < 0.36 -> {
                val k = ChefRigMath.easeOutCubic((local - 0.12) / 0.24)
                p.rootY = ChefRigMath.lerp(5.0, -7.8, k)
                p.rootSX = rushZoom * ChefRigMath.lerp(1.04, 0.96, k)
                p.rootSY = rushZoom * ChefRigMath.lerp(0.96, 1.03, k)
            }
            local < 0.56 -> {
                val k = ChefRigMath.easeInOutSine((local - 0.36) / 0.20)
                p.rootY = ChefRigMath.lerp(-7.8, 3.2, k)
                p.rootSX = rushZoom * ChefRigMath.lerp(0.96, 1.03, k)
                p.rootSY = rushZoom * ChefRigMath.lerp(1.03, 0.97, k)
            }
            else -> {
                val tailU = (local - 0.56) / 0.44
                val miniHop = abs(sin((local - 0.56) * 14.0)) * 3.5 * (1.0 - tailU)
                p.rootY = ChefRigMath.lerp(3.2, 0.0, tailU) - miniHop
                p.rootSX = rushZoom
                p.rootSY = rushZoom
            }
        }

        val blendIn = ChefRigMath.smoothstep(ChefRigMath.clamp(local / 0.18, 0.0, 1.0))
        p.torsoRot = (-0.025 + sin(local * 12.0) * 0.022) * blendIn
        p.headRot = ChefRigMath.lerp(0.02, -0.045, blendIn) + sin(local * 11.0) * 0.040 * blendIn
        p.headY = 0.0
        p.lookX = 0.0
        p.lookY = 0.0

        if (local < 0.30) {
            p.eyeStyle = ChefEyeStyle.WIDE_SPARKLE
            p.mouthStyle = if (local < 0.20) ChefMouthStyle.WOW_O else ChefMouthStyle.HAPPY_D
        } else {
            p.eyeStyle = ChefEyeStyle.STARRY
            p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        }

        p.emotionFx.blushBoost = ChefRigMath.lerp(
            0.60,
            0.78,
            ChefRigMath.smoothstep(ChefRigMath.clamp(local / 0.30, 0.0, 1.0))
        )
        p.emotionFx.loveHearts = ChefRigMath.smoothstep(ChefRigMath.invLerp(0.10, 0.34, local))
        p.emotionFx.musicNotes = 0.65
        p.emotionFx.confidentSpark = windowBell(local, 0.02, 0.14, 0.36, 0.55) * 0.80

        val presentEase = ChefRigMath.easeOutBack(ChefRigMath.clamp(local / 0.35, 0.0, 1.0), s = 1.45)
        p.lShoulderRot = ChefRigMath.lerp(-0.36, -0.48, presentEase)
        p.lElbowRot = ChefRigMath.lerp(1.72, 1.56, presentEase)
        p.wokTilt = ChefRigMath.lerp(-0.05, 0.03, presentEase) + sin(local * 14.0) * 0.035

        val waveUp = ChefRigMath.easeOutBack(ChefRigMath.clamp(local / 0.28, 0.0, 1.0), s = 1.55)
        val handWave = sin(local * 21.0) * ChefRigMath.smoothstep(ChefRigMath.invLerp(0.12, 0.26, local))
        p.rShoulderRot = ChefRigMath.lerp(0.98, 2.34, waveUp) + handWave * 0.14
        p.rElbowRot = ChefRigMath.lerp(-1.28, 0.46, waveUp) + handWave * 0.24
        p.rWristRot = handWave * 0.28

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.25, 1.60, t)) * 0.80
    }

    private fun evaluateSplash5Phase3(t: Double, p: ChefRigPose) {
        val settle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.95, 2.28, t), s = 1.45)
        val zoomBack = ChefRigMath.lerp(1.038, 1.0, ChefRigMath.smoothstep(ChefRigMath.invLerp(1.95, 2.32, t)))
        val breath = sin((t - 2.0) * 6.2)

        p.celebration = ChefRigMath.smoothstep(ChefRigMath.invLerp(1.95, 2.18, t))
        p.splashTitle = ChefRigMath.easeOutBack(ChefRigMath.invLerp(1.98, 2.28, t), s = 1.35)
        p.wokGlow = 0.95
        p.extraProp.aromaHeartCloud = 0.28

        p.rootY = breath * 1.4
        p.rootSX = zoomBack * (1.0 - breath * 0.008)
        p.rootSY = zoomBack * (1.0 + breath * 0.008)
        p.torsoRot = breath * 0.008
        p.headRot = ChefRigMath.lerp(-0.04, 0.0, settle) + breath * 0.015
        p.lookX = 0.0
        p.lookY = 0.0

        p.eyeStyle = if (t < 2.25) ChefEyeStyle.STARRY else ChefEyeStyle.NORMAL
        p.mouthStyle = ChefMouthStyle.ORIG_LAUGH
        p.blink = ChefRigMath.blinkPulse(t = t, center = 2.54, halfWidth = 0.055)

        p.emotionFx.blushBoost = 0.62
        p.emotionFx.loveHearts = 0.88
        p.emotionFx.musicNotes = 0.48

        p.lShoulderRot = ChefRigMath.lerp(-0.48, -0.45, settle)
        p.lElbowRot = ChefRigMath.lerp(1.56, 1.60, settle) + breath * 0.02
        p.wokTilt = ChefRigMath.lerp(0.03, 0.01, settle)

        val endWave = sin(1.0 * 21.0)
        val armDown = ChefRigMath.easeInOutSine(ChefRigMath.invLerp(1.95, 2.30, t))
        p.toolType = ChefToolType.NONE
        p.useWorldToolRot = false
        p.rShoulderRot = ChefRigMath.lerp(2.34 + endWave * 0.14, 0.42, armDown)
        p.rElbowRot = ChefRigMath.lerp(0.46 + endWave * 0.24, -1.52, armDown)
        p.rWristRot = ChefRigMath.lerp(endWave * 0.28, 0.15, armDown)
    }
}

/** 兼容快捷访问做菜 5 版编舞 */
object ChefCookVariants {
    val all: List<ChefRigVariant> get() = ChefRigChoreo.cookVariants
}

/** 兼容快捷访问开屏 5 版编舞 */
object ChefSplashVariants {
    val all: List<ChefRigVariant> get() = ChefRigChoreo.splashVariants
}
