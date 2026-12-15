package com.home.dabingkitchenfresh.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.IngredientMatch
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * 「确认食材用量」二级确认与实耗量微调弹窗：
 * - 右上角配备暖阳金橙 → 炽焰珊瑚红渐变胶囊 + 细腻白描边 + 柔和外发光 + 持续轻盈呼吸缩放动画（1.0f ~ 1.035f）的「🔥 确定做这个菜」主操作按钮
 * - 按 initialScaleFactor 自动换算并预填实耗量（上限取未过期库存），支持 48dp 大热区 - / + 微调并提示已过期批次
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookConfirmDialog(
    recipe: Recipe,
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    initialScaleFactor: Double = 1.0,
    onConfirmedCook: (Recipe) -> Unit,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val safeScale = initialScaleFactor.coerceIn(0.25, 12.0)
    val isScaled = abs(safeScale - 1.0) > 0.01
    val scaledServingsCount = max(1, (max(1, recipe.servings) * safeScale).roundToInt())

    val recommendation = remember(recipe, uiState.ingredients, uiState.stockBatches, uiState.todayDate) {
        repository.recommendation(recipe, uiState.todayDate)
    }

    fun scaledAmount(baseAmount: Double): Double =
        ((baseAmount * safeScale) * 100.0).roundToLong() / 100.0

    // 预填每种食材本次实际扣减量（上限取未过期可用库存）
    val amountsByIngredientId = remember(recipe.id, safeScale) {
        mutableStateMapOf<String, Double>().apply {
            for (req in recipe.ingredients) {
                val freshAvailable = repository.availableQuantity(
                    ingredientId = req.ingredientId,
                    includeExpired = false,
                    now = uiState.todayDate
                )
                this[req.ingredientId] = if (freshAvailable > 0.0001) {
                    min(scaledAmount(req.amount), freshAvailable)
                } else {
                    0.0
                }
            }
        }
    }

    fun currentAmountFor(match: IngredientMatch): Double {
        val ingId = match.ingredient.id
        amountsByIngredientId[ingId]?.let { return it }
        val fresh = repository.availableQuantity(ingId, includeExpired = false, now = uiState.todayDate)
        return min(scaledAmount(match.recipeIngredient.amount), fresh)
    }

    fun adjustAmount(match: IngredientMatch, delta: Double) {
        val ingId = match.ingredient.id
        val next = max(0.0, currentAmountFor(match) + delta)
        amountsByIngredientId[ingId] = (next * 100.0).roundToLong() / 100.0
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KitchenTheme.colors.groupedBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // 顶部导航条：左「取消」 · 中「确认食材用量」 · 右「🔥 确定做这个菜」呼吸高亮按钮
            Surface(
                color = KitchenTheme.colors.cardSurface,
                shadowElevation = if (KitchenTheme.colors.isDark) 0.dp else 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.titleSmall,
                            color = KitchenTheme.colors.secondaryText
                        )
                    }

                    Text(
                        text = "确认食材用量",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )

                    ConfirmCookHighlightButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val finalMap = buildMap<String, Double> {
                                for (match in recommendation.matches) {
                                    put(match.ingredient.id, currentAmountFor(match))
                                }
                            }
                            repository.cookRecipe(recipe, finalMap)
                            onConfirmedCook(recipe)
                            onDismiss()
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 菜品摘要卡片
                KitchenCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        RecipeCoverView(
                            recipe = recipe,
                            imageStorage = imageStorage,
                            height = 72.dp,
                            cornerRadius = 16.dp,
                            modifier = Modifier.width(92.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = recipe.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isScaled) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        KitchenTheme.colors.flameStart,
                                                        KitchenTheme.colors.flameEnd
                                                    )
                                                )
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "已按 ${scaledServingsCount} 人份换算",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "点击右上角高亮按钮「确定做这个菜」后，将按「先过期先消耗」自动扣减下方蔬菜库存",
                                style = MaterialTheme.typography.bodySmall,
                                color = KitchenTheme.colors.secondaryText
                            )
                        }
                    }
                }

                // 本次实际消耗食材列表
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "本次实际消耗蔬菜（可微调）",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KitchenTheme.colors.secondaryText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    KitchenCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                        if (recommendation.matches.isEmpty()) {
                            Text(
                                text = "这道菜尚未关联蔬菜食材，确认后仅记录烹饪历史并播放开火动画。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KitchenTheme.colors.secondaryText,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            recommendation.matches.forEachIndexed { idx, match ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = KitchenTheme.colors.cardBorder,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                val freshInFridge = repository.availableQuantity(
                                    ingredientId = match.ingredient.id,
                                    includeExpired = false,
                                    now = uiState.todayDate
                                )
                                val expiredInFridge = repository.expiredQuantity(
                                    ingredientId = match.ingredient.id,
                                    now = uiState.todayDate
                                )
                                CookIngredientAdjustRow(
                                    match = match,
                                    imageStorage = imageStorage,
                                    scaledRequired = scaledAmount(match.recipeIngredient.amount),
                                    freshInFridge = freshInFridge,
                                    expiredInFridge = expiredInFridge,
                                    currentVal = currentAmountFor(match),
                                    onDecrement = { adjustAmount(match, -0.5) },
                                    onIncrement = { adjustAmount(match, 0.5) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

/**
 * 右上角高亮呼吸「🔥 确定做这个菜」胶囊按钮：
 * 暖阳金橙 → 炽焰珊瑚红高对比渐变 + 细腻白描边 + 柔和外发光 + 1.0f ~ 1.035f 呼吸缩放动画
 */
@Composable
fun ConfirmCookHighlightButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "确定做这个菜"
) {
    val transition = rememberInfiniteTransition(label = "confirm_cook_breathing")
    val breathProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "confirm_cook_progress"
    )

    val scale = 1.0f + 0.035f * breathProgress
    val borderAlpha = 0.34f + 0.42f * breathProgress
    val glowAlpha = 0.24f + 0.32f * breathProgress
    val shadowDp = (6f + 7f * breathProgress).dp

    val flameStart = Color(0xFFFF8F1F)
    val flameEnd = Color(0xFFF24C2E)
    val glowColor = Color(0xFFFA6A24).copy(alpha = glowAlpha)

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = shadowDp,
                shape = CircleShape,
                ambientColor = glowColor,
                spotColor = glowColor
            )
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(flameStart, flameEnd)
                )
            )
            .border(
                border = BorderStroke(1.4.dp, Color.White.copy(alpha = borderAlpha)),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CookIngredientAdjustRow(
    match: IngredientMatch,
    imageStorage: ImageStorage,
    scaledRequired: Double,
    freshInFridge: Double,
    expiredInFridge: Double,
    currentVal: Double,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val unit = match.ingredient.unit
    val sufficient = freshInFridge + 0.0001 >= currentVal && currentVal > 0.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IngredientAvatarView(
            ingredient = match.ingredient,
            imageStorage = imageStorage,
            size = 44.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = match.ingredient.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (match.recipeIngredient.isOptional) {
                    Text(
                        text = "可选",
                        style = MaterialTheme.typography.labelSmall,
                        color = KitchenTheme.colors.secondaryText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(KitchenTheme.colors.subtleFill)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "菜谱需 ${QuantityFormatter.format(scaledRequired)}$unit · 新鲜可用 ${QuantityFormatter.format(freshInFridge)}$unit",
                style = MaterialTheme.typography.bodySmall,
                color = if (sufficient) KitchenTheme.colors.secondaryText else KitchenTheme.colors.warmOrange
            )

            if (expiredInFridge > 0.0001) {
                Text(
                    text = "另有 ${QuantityFormatter.format(expiredInFridge)} $unit 已过期（默认不计入）",
                    style = MaterialTheme.typography.labelSmall,
                    color = KitchenTheme.colors.coralRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 48dp 大热区 - / + 步进微调
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RemoveCircle,
                    contentDescription = "减少用量",
                    tint = KitchenTheme.colors.secondaryText,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "${QuantityFormatter.format(currentVal)}$unit",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 50.dp)
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddCircle,
                    contentDescription = "增加用量",
                    tint = KitchenTheme.colors.freshGreen,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
