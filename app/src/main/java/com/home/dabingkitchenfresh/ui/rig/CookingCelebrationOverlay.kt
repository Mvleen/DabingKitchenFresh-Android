package com.home.dabingkitchenfresh.ui.rig

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.data.AppPrefs
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.service.CookingSoundPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

private const val AUTO_DISMISS_DURATION_SEC: Float = 4.75f

/**
 * 确认做菜全屏盲盒庆祝动画浮层（小米 18 Pro 竖屏 & 横屏自适应磨砂卡片）。
 *
 * - 每次开火通过 [ChefVariantPicker.nextCookVariant] 随机抽取 5 版做菜编舞之一（连续两次绝不重复）；
 * - 同步卡点播放 48kHz 立体声 `cooking_sfx.m4a`，支持实时静音切换与中途卡点续播；
 * - 顶部含盲盒版本 + 实时阶段胶囊、静音切换、**`🎲 换一版`** 实时重抽按钮与「跳过」；
 * - 底部展示「🔥 开火啦 · 《菜名》」、暖阳金橙→炽焰珊瑚红渐变「进入大字跟做」与「完成」按钮；
 * - 4.75s 自动收起，组件销毁时通过 `DisposableEffect` 自动停音防泄漏。
 */
@Composable
fun CookingCelebrationOverlay(
    recipe: Recipe,
    ingredients: List<Ingredient>,
    prefs: AppPrefs,
    soundPlayer: CookingSoundPlayer,
    isPreview: Boolean = false,
    showStartCookingButton: Boolean = true,
    onStartCookingMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hostView = LocalView.current

    val appearanceMode by prefs.appearanceModeFlow.collectAsState()
    val soundEnabled by prefs.cookingAnimationSoundEnabledFlow.collectAsState()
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

    val ingredientEmojis = remember(recipe.emoji, ingredients) {
        val cleaned = ingredients
            .map { it.emoji.trim() }
            .filter { it.isNotEmpty() }
            .take(6)
        if (cleaned.isNotEmpty()) {
            cleaned
        } else {
            val mainEmoji = recipe.emoji.trim().ifEmpty { "🍳" }
            listOf(mainEmoji, "🥬", "🍅", "🥕", "🧄")
        }
    }

    var currentVariant by remember { mutableStateOf(ChefVariantPicker.nextCookVariant(prefs)) }
    var playSessionId by remember { mutableIntStateOf(0) }
    var rawElapsed by remember { mutableFloatStateOf(0f) }
    var isAppeared by remember { mutableStateOf(false) }
    var hasExited by remember { mutableStateOf(false) }

    // 离开浮层时强制停止并释放 MediaPlayer，杜绝残留播音与内存泄漏
    DisposableEffect(soundPlayer) {
        onDispose {
            soundPlayer.stop()
        }
    }

    fun finishWithDismiss() {
        if (!hasExited) {
            hasExited = true
            soundPlayer.stop()
            onDismiss()
        }
    }

    fun finishWithStartCooking() {
        if (!hasExited) {
            hasExited = true
            soundPlayer.stop()
            onStartCookingMode()
        }
    }

    fun switchToNextVariant() {
        if (hasExited) return
        currentVariant = ChefVariantPicker.nextCookVariant(prefs, excludingId = currentVariant.id)
        rawElapsed = 0f
        playSessionId += 1
        if (!reduceMotion) {
            runCatching {
                hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }

    fun toggleSound() {
        val nextEnabled = !prefs.cookingAnimationSoundEnabled
        prefs.cookingAnimationSoundEnabled = nextEnabled
        if (nextEnabled) {
            if (rawElapsed < 3.85f && !hasExited) {
                soundPlayer.playCookingSfx(startMs = (rawElapsed * 1000f).toInt())
            }
        } else {
            soundPlayer.stop()
        }
    }

    BackHandler(enabled = !hasExited) {
        finishWithDismiss()
    }

    LaunchedEffect(Unit) {
        isAppeared = true
    }

    LaunchedEffect(playSessionId) {
        rawElapsed = 0f
        if (prefs.cookingAnimationSoundEnabled && !hasExited) {
            soundPlayer.playCookingSfx(startMs = 0)
        } else {
            soundPlayer.stop()
        }

        val hapticJob = if (!reduceMotion) {
            launch {
                // 卡点 4.20s 四幕节奏：切菜轻触 -> 打火清脆 -> 颠勺爆炒 -> 2.80s 荣耀出锅
                val timelineMs = intArrayOf(80, 360, 640, 900, 1140, 1660, 2060, 2440, 2800)
                var prevMs = 0
                for (i in timelineMs.indices) {
                    val waitMs = (timelineMs[i] - prevMs).coerceAtLeast(0).toLong()
                    prevMs = timelineMs[i]
                    delay(waitMs)
                    if (hasExited) break
                    val constant = when {
                        i == 4 -> HapticFeedbackConstants.CONTEXT_CLICK
                        i == 8 -> HapticFeedbackConstants.CONFIRM
                        else -> HapticFeedbackConstants.CLOCK_TICK
                    }
                    runCatching { hostView.performHapticFeedback(constant) }
                }
            }
        } else {
            null
        }

        var startNanos = -1L
        while (!hasExited) {
            val nowNanos = withFrameNanos { it }
            if (startNanos < 0L) {
                startNanos = nowNanos
            }
            val sec = ((nowNanos - startNanos).coerceAtLeast(0L)).toDouble() / 1_000_000_000.0
            rawElapsed = sec.toFloat()
            if (sec >= AUTO_DISMISS_DURATION_SEC) {
                hapticJob?.cancel()
                finishWithDismiss()
                break
            }
        }
        hapticJob?.cancel()
    }

    val cardScale by animateFloatAsState(
        targetValue = if (isAppeared) 1f else 0.91f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "celebrationCardScale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (isAppeared) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "celebrationCardAlpha"
    )

    val variantDur = currentVariant.duration.toFloat().coerceAtLeast(0.1f)
    val clampedElapsed = if (reduceMotion) {
        min(variantDur - 0.05f, 3.45f)
    } else {
        rawElapsed.coerceIn(0f, max(0f, variantDur - 0.01f))
    }
    val stageProgress = (rawElapsed / variantDur).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { }
            },
        contentAlignment = Alignment.Center
    ) {
        CelebrationBackdropDimmer(isDarkMode = isDarkMode)

        val isLandscapeCompact = maxWidth > maxHeight && maxHeight < 500.dp
        val isCompactHeight = maxHeight < 700.dp
        val isNarrowCard = maxWidth < 460.dp

        val maxCardWidth = if (isLandscapeCompact) {
            (maxWidth - 28.dp).coerceIn(290.dp, 780.dp)
        } else {
            (maxWidth - 24.dp).coerceIn(290.dp, 560.dp)
        }

        CelebrationFrostedCard(
            recipe = recipe,
            ingredients = ingredients,
            ingredientEmojis = ingredientEmojis,
            variant = currentVariant,
            elapsed = clampedElapsed,
            progress = stageProgress,
            isDarkMode = isDarkMode,
            isPreview = isPreview,
            showStartCookingButton = showStartCookingButton,
            soundEnabled = soundEnabled,
            isLandscapeCompact = isLandscapeCompact,
            isCompactHeight = isCompactHeight,
            isNarrowCard = isNarrowCard,
            maxCardWidth = maxCardWidth,
            containerHeight = maxHeight,
            onToggleMute = ::toggleSound,
            onSwitchVariant = ::switchToNextVariant,
            onSkip = ::finishWithDismiss,
            onStartCookingMode = ::finishWithStartCooking,
            onFinish = ::finishWithDismiss,
            modifier = Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                    alpha = cardAlpha
                }
        )
    }
}

/**
 * 全屏半透明樱花粉×暖阳柔光暗罩背景
 */
@Composable
private fun CelebrationBackdropDimmer(isDarkMode: Boolean) {
    val topTint = if (isDarkMode) {
        Color(0xFF1A0D14).copy(alpha = 0.84f)
    } else {
        Color(0xFF381C26).copy(alpha = 0.62f)
    }
    val bottomTint = if (isDarkMode) {
        Color(0xFF12090E).copy(alpha = 0.90f)
    } else {
        Color(0xFF29141C).copy(alpha = 0.72f)
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(listOf(topTint, bottomTint))
        )
        val glowRadius = max(size.width, size.height) * 0.62f
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF9EB8).copy(alpha = if (isDarkMode) 0.22f else 0.28f),
                    Color(0xFFFFA34D).copy(alpha = if (isDarkMode) 0.10f else 0.16f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.46f),
                radius = glowRadius.coerceAtLeast(80f)
            )
        )
    }
}

/**
 * 樱花粉×暖阳圆角磨砂主卡片（自动切换竖屏单列与小米 18 Pro 横屏双栏布局）
 */
@Composable
private fun CelebrationFrostedCard(
    recipe: Recipe,
    ingredients: List<Ingredient>,
    ingredientEmojis: List<String>,
    variant: ChefRigVariant,
    elapsed: Float,
    progress: Float,
    isDarkMode: Boolean,
    isPreview: Boolean,
    showStartCookingButton: Boolean,
    soundEnabled: Boolean,
    isLandscapeCompact: Boolean,
    isCompactHeight: Boolean,
    isNarrowCard: Boolean,
    maxCardWidth: Dp,
    containerHeight: Dp,
    onToggleMute: () -> Unit,
    onSwitchVariant: () -> Unit,
    onSkip: () -> Unit,
    onStartCookingMode: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(28.dp)
    val cardBgBrush = if (isDarkMode) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF2B1A24).copy(alpha = 0.96f),
                Color(0xFF1F131A).copy(alpha = 0.97f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFFFF8FA).copy(alpha = 0.97f),
                Color(0xFFFFEFF4).copy(alpha = 0.96f)
            )
        )
    }
    val borderBrush = if (isDarkMode) {
        Brush.linearGradient(
            listOf(
                Color(0xFFFFB8D1).copy(alpha = 0.44f),
                Color(0xFFFFBD70).copy(alpha = 0.32f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.95f),
                Color(0xFFFFB8D1).copy(alpha = 0.72f)
            )
        )
    }

    val cardPadding = if (isLandscapeCompact || isCompactHeight) 14.dp else 18.dp
    val sectionGap = if (isLandscapeCompact || isCompactHeight) 10.dp else 14.dp

    Column(
        modifier = modifier
            .widthIn(min = 290.dp, max = maxCardWidth)
            .fillMaxWidth()
            .shadow(
                elevation = if (isDarkMode) 24.dp else 18.dp,
                shape = cardShape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(cardShape)
            .background(cardBgBrush)
            .border(width = 1.4.dp, brush = borderBrush, shape = cardShape)
            .padding(cardPadding),
        verticalArrangement = Arrangement.spacedBy(sectionGap)
    ) {
        CelebrationTopBar(
            variant = variant,
            elapsed = elapsed,
            isDarkMode = isDarkMode,
            isNarrow = isNarrowCard && !isLandscapeCompact,
            soundEnabled = soundEnabled,
            onToggleMute = onToggleMute,
            onSwitchVariant = onSwitchVariant,
            onSkip = onSkip
        )

        if (isLandscapeCompact) {
            val landscapeStageHeight = (containerHeight - 116.dp).coerceIn(176.dp, 260.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CelebrationRigStageBox(
                    variant = variant,
                    elapsed = elapsed,
                    progress = progress,
                    isDarkMode = isDarkMode,
                    ingredientEmojis = ingredientEmojis,
                    stageHeight = landscapeStageHeight,
                    modifier = Modifier.weight(0.54f)
                )

                CelebrationBottomInfoAndActions(
                    recipe = recipe,
                    ingredients = ingredients,
                    isDarkMode = isDarkMode,
                    isPreview = isPreview,
                    showStartCookingButton = showStartCookingButton,
                    isCompactHeight = true,
                    onStartCookingMode = onStartCookingMode,
                    onFinish = onFinish,
                    modifier = Modifier.weight(0.46f)
                )
            }
        } else {
            val portraitStageHeight = if (isCompactHeight) {
                (containerHeight * 0.40f).coerceIn(206.dp, 276.dp)
            } else {
                (containerHeight * 0.42f).coerceIn(252.dp, 344.dp)
            }

            CelebrationRigStageBox(
                variant = variant,
                elapsed = elapsed,
                progress = progress,
                isDarkMode = isDarkMode,
                ingredientEmojis = ingredientEmojis,
                stageHeight = portraitStageHeight,
                modifier = Modifier.fillMaxWidth()
            )

            CelebrationBottomInfoAndActions(
                recipe = recipe,
                ingredients = ingredients,
                isDarkMode = isDarkMode,
                isPreview = isPreview,
                showStartCookingButton = showStartCookingButton,
                isCompactHeight = isCompactHeight,
                onStartCookingMode = onStartCookingMode,
                onFinish = onFinish,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * 顶部控制栏：盲盒版本+实时阶段胶囊、静音切换、`🎲 换一版` 与「跳过」
 */
@Composable
private fun CelebrationTopBar(
    variant: ChefRigVariant,
    elapsed: Float,
    isDarkMode: Boolean,
    isNarrow: Boolean,
    soundEnabled: Boolean,
    onToggleMute: () -> Unit,
    onSwitchVariant: () -> Unit,
    onSkip: () -> Unit
) {
    val number = ChefVariantPicker.displayIndex(variant)
    val phaseText = variant.phaseLabel(elapsed.toDouble())
    val bannerText = "🔥 $number/5 ${variant.title} · $phaseText"
    val activeStep = variant.activePhaseIndex(elapsed.toDouble())
    val totalSteps = max(1, variant.phases.size)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // 左侧盲盒标题与四幕实时阶段胶囊
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .height(36.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFFF2618A),
                            Color(0xFFF7803D)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.36f), CircleShape)
                .padding(horizontal = if (isNarrow) 10.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = bannerText,
                color = Color.White,
                fontSize = if (isNarrow) 12.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (!isNarrow) {
                Spacer(modifier = Modifier.width(7.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (step in 0 until totalSteps) {
                        val dotColor = if (step <= activeStep) {
                            Color(0xFFFFE075)
                        } else {
                            Color.White.copy(alpha = 0.34f)
                        }
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (step == activeStep) 11.dp else 5.dp,
                                    height = 5.dp
                                )
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // 右侧操作组：静音 / 🎲 换一版 / 跳过
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 实时静音切换胶囊
            val muteFg = if (isDarkMode) Color.White.copy(alpha = 0.92f) else Color(0xFF5C2E3B)
            val muteBg = if (isDarkMode) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color(0xFFFADCE6).copy(alpha = 0.85f)
            }
            val muteBorder = if (isDarkMode) {
                Color.White.copy(alpha = 0.22f)
            } else {
                Color(0xFFF29EB8).copy(alpha = 0.50f)
            }

            Surface(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleMute)
                    .semantics {
                        contentDescription = if (soundEnabled) "关闭厨房配音" else "开启厨房配音"
                    },
                shape = CircleShape,
                color = muteBg,
                border = BorderStroke(1.dp, muteBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (isNarrow) 9.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (soundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = null,
                        tint = muteFg,
                        modifier = Modifier.size(16.dp)
                    )
                    if (!isNarrow) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (soundEnabled) "配音开" else "已静音",
                            color = muteFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 🎲 换一版 按钮
            val rerollFg = if (isDarkMode) Color(0xFFFFE6AD) else Color(0xFF943D19)
            val rerollBg = if (isDarkMode) {
                Color(0xFFFFAD52).copy(alpha = 0.22f)
            } else {
                Color(0xFFFFE8C2).copy(alpha = 0.94f)
            }
            val rerollBorder = if (isDarkMode) {
                Color(0xFFFFC26B).copy(alpha = 0.45f)
            } else {
                Color(0xFFFAAD57).copy(alpha = 0.60f)
            }

            Surface(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSwitchVariant)
                    .semantics { contentDescription = "随机切换另一版做菜动画" },
                shape = CircleShape,
                color = rerollBg,
                border = BorderStroke(1.dp, rerollBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎲 换一版",
                        color = rerollFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // 跳过按钮
            val skipFg = if (isDarkMode) Color.White.copy(alpha = 0.86f) else Color(0xFF6B3D47)
            val skipBg = if (isDarkMode) {
                Color.Black.copy(alpha = 0.30f)
            } else {
                Color.Black.copy(alpha = 0.06f)
            }
            val skipBorder = if (isDarkMode) {
                Color.White.copy(alpha = 0.18f)
            } else {
                Color.Black.copy(alpha = 0.10f)
            }

            Surface(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSkip)
                    .semantics { contentDescription = "跳过做菜庆祝动画" },
                shape = CircleShape,
                color = skipBg,
                border = BorderStroke(1.dp, skipBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "跳过",
                        color = skipFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (!isNarrow) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = skipFg,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 中央高清 Live2D 骨骼渲染舞台嵌框 + 底部渐变细进度光条
 */
@Composable
private fun CelebrationRigStageBox(
    variant: ChefRigVariant,
    elapsed: Float,
    progress: Float,
    isDarkMode: Boolean,
    ingredientEmojis: List<String>,
    stageHeight: Dp,
    modifier: Modifier = Modifier
) {
    val stageShape = RoundedCornerShape(22.dp)
    val fallbackBg = if (isDarkMode) Color(0xFF331F29) else Color(0xFFFFE6ED)
    val borderCol = if (isDarkMode) {
        Color(0xFFFFB8CC).copy(alpha = 0.32f)
    } else {
        Color(0xFFFA9EBD).copy(alpha = 0.52f)
    }

    Box(
        modifier = modifier
            .height(stageHeight)
            .clip(stageShape)
            .background(fallbackBg)
            .border(1.5.dp, borderCol, stageShape)
    ) {
        ChefRigCanvas(
            variant = variant,
            elapsed = elapsed,
            isDarkMode = isDarkMode,
            showBubbleAndTitle = false,
            customIngredientEmojis = ingredientEmojis,
            modifier = Modifier.fillMaxSize()
        )

        // 舞台底部细腻进度光条
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .align(Alignment.BottomStart)
                .background(Color.Black.copy(alpha = if (isDarkMode) 0.26f else 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFF9EC2),
                                Color(0xFFFF942E),
                                Color(0xFFF2523D)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * 底部菜品标题、状态副标、食材胶囊与操作按钮组
 */
@Composable
private fun CelebrationBottomInfoAndActions(
    recipe: Recipe,
    ingredients: List<Ingredient>,
    isDarkMode: Boolean,
    isPreview: Boolean,
    showStartCookingButton: Boolean,
    isCompactHeight: Boolean,
    onStartCookingMode: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleColor = if (isDarkMode) Color.White else Color(0xFF3D1E28)
    val subtitleColor = if (isDarkMode) {
        Color.White.copy(alpha = 0.88f)
    } else {
        Color(0xFF70404D)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 8.dp else 11.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "🔥 开火啦 · 《${recipe.name}》",
                color = titleColor,
                fontSize = if (isCompactHeight) 18.sp else 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isPreview) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFFAAD26),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "试播预览模式 · 不会扣减冰箱库存",
                        color = subtitleColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF33C77A),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "库存已按先过期先消耗自动扣减",
                        color = subtitleColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (ingredients.isNotEmpty() && !isCompactHeight) {
            val chipBg = if (isDarkMode) {
                Color.White.copy(alpha = 0.12f)
            } else {
                Color(0xFFFCE0EA).copy(alpha = 0.86f)
            }
            val chipText = if (isDarkMode) {
                Color.White.copy(alpha = 0.92f)
            } else {
                Color(0xFF5C2E3B)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (item in ingredients.take(6)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chipBg)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = item.emoji, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.name,
                            color = chipText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val btnHeight = if (isCompactHeight) 46.dp else 52.dp
        if (showStartCookingButton && !isPreview) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryWarmGradientButton(
                    title = "进入大字跟做",
                    isPreviewIcon = false,
                    height = btnHeight,
                    onClick = onStartCookingMode,
                    modifier = Modifier.weight(1f)
                )

                SecondaryFinishButton(
                    title = "完成",
                    height = btnHeight,
                    isDarkMode = isDarkMode,
                    onClick = onFinish,
                    modifier = Modifier.width(if (isCompactHeight) 88.dp else 104.dp)
                )
            }
        } else if (isPreview) {
            PrimaryWarmGradientButton(
                title = "完成预览",
                isPreviewIcon = true,
                height = btnHeight,
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            PrimaryWarmGradientButton(
                title = "完成 · 开饭啦！",
                isPreviewIcon = false,
                height = btnHeight,
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PrimaryWarmGradientButton(
    title: String,
    isPreviewIcon: Boolean,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val warmGradient = Brush.horizontalGradient(
        listOf(
            Color(0xFFFF9429),
            Color(0xFFF24D42)
        )
    )

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color(0xFFF55C38),
                spotColor = Color(0xFFF55C38)
            )
            .clip(shape)
            .background(warmGradient)
            .border(1.dp, Color.White.copy(alpha = 0.38f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = if (isPreviewIcon) {
                    Icons.Rounded.AutoAwesome
                } else {
                    Icons.Rounded.LocalFireDepartment
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SecondaryFinishButton(
    title: String,
    height: Dp,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val textColor = if (isDarkMode) Color.White else Color(0xFF5C2E3B)
    val bgColor = if (isDarkMode) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color(0xFFFADEE8).copy(alpha = 0.88f)
    }
    val borderColor = if (isDarkMode) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color(0xFFF099B3).copy(alpha = 0.48f)
    }

    Surface(
        modifier = modifier
            .height(height)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
