package com.home.dabingkitchenfresh.ui.rig

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.data.AppPrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

private const val SPLASH_TOTAL_DURATION_SEC: Float = 2.80f
private const val SPLASH_EXIT_START_SEC: Float = 2.56f
private const val REDUCE_MOTION_FREEZE_SEC: Float = 2.35f

/**
 * 「大饼鲜厨记」小米 18 Pro 全屏沉浸式开屏盲盒动画浮层。
 *
 * - 每次启动通过 [ChefVariantPicker.nextSplashVariant] 随机抽取 5 版开屏编舞之一（连续两次绝不重复）；
 * - 采用 `withFrameNanos` 原生帧时钟丝滑驱动 2.80s（尾段 2.56~2.80s 合成层轻放大淡出，零重组开销）；
 * - 左上角展示盲盒序号与标题胶囊（如 `🌸 1/5 单手花式颠锅`），右上角提供「跳过」胶囊，全屏沉浸适配挖孔与手势导航栏。
 */
@Composable
fun LaunchSplashOverlay(
    prefs: AppPrefs,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val hostView = LocalView.current

    val appearanceMode by prefs.appearanceModeFlow.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDarkMode = when (appearanceMode.lowercase()) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    val reduceMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale <= 0.01f
    }

    val selectedVariant = remember { ChefVariantPicker.nextSplashVariant(prefs) }
    var elapsed by remember {
        mutableFloatStateOf(if (reduceMotion) REDUCE_MOTION_FREEZE_SEC else 0f)
    }
    var reduceMotionFadeAlpha by remember { mutableFloatStateOf(1f) }
    var hasFinished by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (!hasFinished) {
            hasFinished = true
            onFinish()
        }
    }

    BackHandler(enabled = !hasFinished) {
        finishOnce()
    }

    LaunchedEffect(selectedVariant.id, reduceMotion) {
        if (reduceMotion) {
            elapsed = REDUCE_MOTION_FREEZE_SEC
            delay(950L)
            val fadeSteps = 15
            for (step in 1..fadeSteps) {
                if (hasFinished) break
                reduceMotionFadeAlpha = 1f - (step.toFloat() / fadeSteps.toFloat())
                delay(16L)
            }
            finishOnce()
        } else {
            // 轻柔开场与高光触觉点缀（不播放音频，绝不打断后台音乐）
            val hapticJob = launch {
                delay(50L)
                if (!hasFinished) {
                    runCatching {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                delay(730L)
                if (!hasFinished) {
                    runCatching {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            }

            var startNanos = -1L
            val maxDur = selectedVariant.duration.toFloat().coerceAtLeast(SPLASH_TOTAL_DURATION_SEC)
            while (!hasFinished) {
                val nowNanos = withFrameNanos { it }
                if (startNanos < 0L) {
                    startNanos = nowNanos
                }
                val rawSec = ((nowNanos - startNanos).coerceAtLeast(0L)).toDouble() / 1_000_000_000.0
                if (rawSec >= maxDur) {
                    elapsed = max(0f, maxDur - 0.001f)
                    hapticJob.cancel()
                    finishOnce()
                    break
                } else {
                    elapsed = rawSec.toFloat()
                }
            }
            hapticJob.cancel()
        }
    }

    val exitProgress = if (reduceMotion) {
        0f
    } else {
        val fadeWindow = (SPLASH_TOTAL_DURATION_SEC - SPLASH_EXIT_START_SEC).coerceAtLeast(0.05f)
        ChefRigMath.smoothstep(((elapsed - SPLASH_EXIT_START_SEC) / fadeWindow).toDouble()).toFloat()
    }
    val overallScale = 1f + 0.045f * exitProgress
    val overallAlpha = if (reduceMotion) {
        reduceMotionFadeAlpha.coerceIn(0f, 1f)
    } else {
        (1f - exitProgress).coerceIn(0f, 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = overallScale
                scaleY = overallScale
                alpha = overallAlpha
            }
            .pointerInput(Unit) {
                // 拦截开屏期间对底层主界面的误触穿透
                detectTapGestures { }
            }
    ) {
        SplashAmbientBackdrop(isDarkMode = isDarkMode)

        ChefRigCanvas(
            variant = selectedVariant,
            elapsed = elapsed,
            isDarkMode = isDarkMode,
            showBubbleAndTitle = true,
            customIngredientEmojis = emptyList(),
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SplashVariantBadge(
                variant = selectedVariant,
                isDarkMode = isDarkMode,
                modifier = Modifier.weight(1f, fill = false)
            )

            Spacer(modifier = Modifier.width(12.dp))

            SplashSkipCapsule(
                isDarkMode = isDarkMode,
                onSkip = ::finishOnce
            )
        }
    }
}

/**
 * 全屏樱花粉暖阳径向延展背景（与骨骼画布舞台边缘无缝融合，消除状态栏与手势条黑边）
 */
@Composable
private fun SplashAmbientBackdrop(isDarkMode: Boolean) {
    val stops = remember(isDarkMode) {
        if (isDarkMode) {
            listOf(
                Color(0xFF462936),
                Color(0xFF2E1B24),
                Color(0xFF1D1218)
            )
        } else {
            listOf(
                Color(0xFFFFF8FA),
                Color(0xFFFFE1E9),
                Color(0xFFFFC7D4)
            )
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val maxSide = max(size.width, size.height).coerceAtLeast(1f)
        val brush = Brush.radialGradient(
            colors = stops,
            center = Offset(size.width * 0.5f, size.height * 0.44f),
            radius = maxSide * 0.76f
        )
        drawRect(brush = brush)
    }
}

/**
 * 左上角淡雅盲盒序号与标题胶囊（如：`🌸 1/5 单手花式颠锅`）
 */
@Composable
private fun SplashVariantBadge(
    variant: ChefRigVariant,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val number = ChefVariantPicker.displayIndex(variant)
    val textColor = if (isDarkMode) {
        Color(0xFFFCE8F0).copy(alpha = 0.92f)
    } else {
        Color(0xFF75354A).copy(alpha = 0.88f)
    }
    val bgColor = if (isDarkMode) {
        Color(0xFF402633).copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.78f)
    }
    val borderColor = if (isDarkMode) {
        Color(0xFFFAAEC7).copy(alpha = 0.30f)
    } else {
        Color(0xFFF594B2).copy(alpha = 0.40f)
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDarkMode) 4.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🌸",
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "$number/5",
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = variant.title,
                color = textColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 右上角精致跳过胶囊按钮
 */
@Composable
private fun SplashSkipCapsule(
    isDarkMode: Boolean,
    onSkip: () -> Unit
) {
    val textColor = if (isDarkMode) {
        Color.White.copy(alpha = 0.88f)
    } else {
        Color(0xFF6B3847).copy(alpha = 0.86f)
    }
    val bgColor = if (isDarkMode) {
        Color(0xFF3D2630).copy(alpha = 0.76f)
    } else {
        Color.White.copy(alpha = 0.80f)
    }
    val borderColor = if (isDarkMode) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color(0xFFF28FAD).copy(alpha = 0.38f)
    }

    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onSkip)
            .semantics { contentDescription = "跳过开屏动画" },
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDarkMode) 4.dp else 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "跳过 ›",
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
