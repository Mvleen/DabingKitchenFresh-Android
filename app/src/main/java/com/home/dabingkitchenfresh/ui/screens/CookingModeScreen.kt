package com.home.dabingkitchenfresh.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.IngredientMatch
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.StepDurationParser
import com.home.dabingkitchenfresh.service.KitchenTimerEngine
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.delay

/**
 * 全屏沉浸式大字跟做模式：
 * - 进入自动开启 `FLAG_KEEP_SCREEN_ON` 防息屏令牌，退出自动释放
 * - 智能横竖屏自适应：
 *   - 小米 18 Pro 横屏架支架：左 36% 常驻备料打勾清单（含 1~12 人份换算）+ 右 64% 超大字步骤舞台
 *   - 竖屏单手：顶部可折叠备料清单 + 中央超大字当前步骤舞台
 * - 顶部进度条 + 第 X / N 步 + 标准/超大字一键切换 + 右上角计时器快捷入口 + 关闭
 * - 底部 62dp+ 湿手大热区上一步/下一步/最后一步（根据 `hasAlreadyDeductedStock` 防二次扣库存！）
 * - 内嵌 `floatingTimerDockSlot`（挂载全局 `FloatingTimerDock`）
 */
@Composable
fun CookingModeScreen(
    recipe: Recipe,
    initialServings: Int,
    hasAlreadyDeductedStock: Boolean,
    repository: KitchenRepository,
    timerEngine: KitchenTimerEngine,
    onKeepScreenOnChange: (token: String, enabled: Boolean) -> Unit,
    onOpenTimerSheet: () -> Unit,
    onFinishCook: (recipe: Recipe, scaleFactor: Double) -> Unit,
    onDismiss: () -> Unit,
    floatingTimerDockSlot: @Composable () -> Unit = {}
) {
    BackHandler { onDismiss() }

    // 自动持有防息屏令牌，离开立即恢复
    DisposableEffect(Unit) {
        onKeepScreenOnChange("cookingMode", true)
        onDispose { onKeepScreenOnChange("cookingMode", false) }
    }

    val uiState by repository.state.collectAsState()
    val timers by timerEngine.timers.collectAsState()
    val semantic = KitchenTheme.colors
    val config = LocalConfiguration.current
    val isLandscapeWide = config.orientation == Configuration.ORIENTATION_LANDSCAPE || config.screenWidthDp >= 700

    val baseServings = maxOf(1, recipe.servings)
    var currentServings by remember(recipe.id) { mutableIntStateOf(initialServings.coerceIn(1, 12)) }
    val scaleFactor = currentServings.toDouble() / baseServings.toDouble()

    var currentStepIndex by remember(recipe.id) { mutableIntStateOf(0) }
    var isExtraLargeFont by remember { mutableStateOf(true) }
    var checkedMatchIds by remember(recipe.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showCompactIngredients by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var localBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(localBanner) {
        if (localBanner != null) {
            delay(2200L)
            localBanner = null
        }
    }

    val rec = remember(recipe, uiState.ingredients, uiState.stockBatches, uiState.cookingLogs, uiState.todayDate) {
        repository.recommendation(recipe)
    }

    val hasSteps = recipe.steps.isNotEmpty()
    val safeStepIdx = if (hasSteps) currentStepIndex.coerceIn(0, recipe.steps.lastIndex) else 0
    val isLastStep = !hasSteps || safeStepIdx >= recipe.steps.lastIndex

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = semantic.groupedBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (isLandscapeWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // 左 36% 常驻备料打勾清单
                    CookingModeIngredientsPane(
                        matches = rec.matches,
                        currentServings = currentServings,
                        baseServings = baseServings,
                        scaleFactor = scaleFactor,
                        checkedIds = checkedMatchIds,
                        onServingsChange = { currentServings = it },
                        onToggleId = { id ->
                            checkedMatchIds = if (id in checkedMatchIds) checkedMatchIds - id else checkedMatchIds + id
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.36f)
                            .background(semantic.cardSurface)
                    )
                    VerticalDivider(color = semantic.cardBorder)
                    // 右 64% 超大字当前步骤舞台
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.64f)
                    ) {
                        CookingModeTopBar(
                            recipe = recipe,
                            safeStepIdx = safeStepIdx,
                            hasAlreadyDeductedStock = hasAlreadyDeductedStock,
                            isLandscapeWide = true,
                            checkedCount = checkedMatchIds.size,
                            totalMatches = rec.matches.size,
                            showCompactIngredients = showCompactIngredients,
                            isExtraLargeFont = isExtraLargeFont,
                            timerCount = timers.size,
                            hasFinishedTimer = timers.any { it.isFinished },
                            onToggleCompactIngredients = { showCompactIngredients = !showCompactIngredients },
                            onToggleFont = { isExtraLargeFont = !isExtraLargeFont },
                            onOpenTimerSheet = onOpenTimerSheet,
                            onDismiss = onDismiss
                        )
                        CookingModeStageBody(
                            recipe = recipe,
                            safeStepIdx = safeStepIdx,
                            hasAlreadyDeductedStock = hasAlreadyDeductedStock,
                            isExtraLargeFont = isExtraLargeFont,
                            showNotes = showNotes,
                            onSelectStep = { currentStepIndex = it },
                            onToggleNotes = { showNotes = !showNotes },
                            onStartTimer = { title, sec, toast ->
                                timerEngine.startTimer(title, sec)
                                localBanner = toast
                            },
                            onOpenTimerSheet = onOpenTimerSheet,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        floatingTimerDockSlot()
                        CookingModeBottomBar(
                            hasSteps = hasSteps,
                            safeStepIdx = safeStepIdx,
                            isLastStep = isLastStep,
                            hasAlreadyDeductedStock = hasAlreadyDeductedStock,
                            onPrev = { if (safeStepIdx > 0) currentStepIndex = safeStepIdx - 1 },
                            onNext = { if (hasSteps) currentStepIndex = minOf(recipe.steps.lastIndex, safeStepIdx + 1) },
                            onFinish = {
                                if (hasAlreadyDeductedStock) {
                                    repository.showToast("🍽 「${recipe.name}」大功告成，快端上桌趁热吃吧！")
                                    onDismiss()
                                } else {
                                    onFinishCook(recipe, scaleFactor)
                                }
                            }
                        )
                    }
                }
            } else {
                // 竖屏单手模式
                Column(modifier = Modifier.fillMaxSize()) {
                    CookingModeTopBar(
                        recipe = recipe,
                        safeStepIdx = safeStepIdx,
                        hasAlreadyDeductedStock = hasAlreadyDeductedStock,
                        isLandscapeWide = false,
                        checkedCount = checkedMatchIds.size,
                        totalMatches = rec.matches.size,
                        showCompactIngredients = showCompactIngredients,
                        isExtraLargeFont = isExtraLargeFont,
                        timerCount = timers.size,
                        hasFinishedTimer = timers.any { it.isFinished },
                        onToggleCompactIngredients = { showCompactIngredients = !showCompactIngredients },
                        onToggleFont = { isExtraLargeFont = !isExtraLargeFont },
                        onOpenTimerSheet = onOpenTimerSheet,
                        onDismiss = onDismiss
                    )

                    AnimatedVisibility(visible = showCompactIngredients) {
                        Column {
                            CookingModeIngredientsPane(
                                matches = rec.matches,
                                currentServings = currentServings,
                                baseServings = baseServings,
                                scaleFactor = scaleFactor,
                                checkedIds = checkedMatchIds,
                                onServingsChange = { currentServings = it },
                                onToggleId = { id ->
                                    checkedMatchIds = if (id in checkedMatchIds) checkedMatchIds - id else checkedMatchIds + id
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 270.dp)
                                    .background(semantic.cardSurface)
                            )
                            HorizontalDivider(color = semantic.cardBorder)
                        }
                    }

                    CookingModeStageBody(
                        recipe = recipe,
                        safeStepIdx = safeStepIdx,
                        hasAlreadyDeductedStock = hasAlreadyDeductedStock,
                        isExtraLargeFont = isExtraLargeFont,
                        showNotes = showNotes,
                        onSelectStep = { currentStepIndex = it },
                        onToggleNotes = { showNotes = !showNotes },
                        onStartTimer = { title, sec, toast ->
                            timerEngine.startTimer(title, sec)
                            localBanner = toast
                        },
                        onOpenTimerSheet = onOpenTimerSheet,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    floatingTimerDockSlot()

                    CookingModeBottomBar(
                        hasSteps = hasSteps,
                        safeStepIdx = safeStepIdx,
                        isLastStep = isLastStep,
                        hasAlreadyDeductedStock = hasAlreadyDeductedStock,
                        onPrev = { if (safeStepIdx > 0) currentStepIndex = safeStepIdx - 1 },
                        onNext = { if (hasSteps) currentStepIndex = minOf(recipe.steps.lastIndex, safeStepIdx + 1) },
                        onFinish = {
                            if (hasAlreadyDeductedStock) {
                                repository.showToast("🍽 「${recipe.name}」大功告成，快端上桌趁热吃吧！")
                                onDismiss()
                            } else {
                                onFinishCook(recipe, scaleFactor)
                            }
                        }
                    )
                }
            }

            // 顶部轻提示横幅
            AnimatedVisibility(
                visible = localBanner != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.84f)
                ) {
                    Text(
                        text = localBanner.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CookingModeTopBar(
    recipe: Recipe,
    safeStepIdx: Int,
    hasAlreadyDeductedStock: Boolean,
    isLandscapeWide: Boolean,
    checkedCount: Int,
    totalMatches: Int,
    showCompactIngredients: Boolean,
    isExtraLargeFont: Boolean,
    timerCount: Int,
    hasFinishedTimer: Boolean,
    onToggleCompactIngredients: () -> Unit,
    onToggleFont: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val stepCount = recipe.steps.size
    val progress = if (stepCount > 0) (safeStepIdx + 1f) / stepCount.toFloat() else 1f
    val statusSuffix = if (hasAlreadyDeductedStock) " · 已扣库存 · 防息屏常亮" else " · 防息屏常亮中"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(recipe.emoji, fontSize = 20.sp)
                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (stepCount > 0) "第 ${safeStepIdx + 1} / $stepCount 步$statusSuffix" else "自由掌勺模式$statusSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText
                )
            }

            if (!isLandscapeWide) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (showCompactIngredients) semantic.freshGreen.copy(alpha = 0.16f) else semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleCompactIngredients)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = if (showCompactIngredients) semantic.freshGreen else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "备料 $checkedCount/$totalMatches",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (showCompactIngredients) semantic.freshGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (stepCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isExtraLargeFont) semantic.warmOrange.copy(alpha = 0.16f) else semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleFont)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FormatSize,
                            contentDescription = null,
                            tint = if (isExtraLargeFont) semantic.warmOrange else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isExtraLargeFont) "超大字" else "标准字",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isExtraLargeFont) semantic.warmOrange else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    hasFinishedTimer -> semantic.coralRed.copy(alpha = 0.16f)
                    timerCount > 0 -> semantic.warmOrange.copy(alpha = 0.16f)
                    else -> semantic.cardSurface
                },
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenTimerSheet)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "计时器",
                        tint = if (hasFinishedTimer) semantic.coralRed else if (timerCount > 0) semantic.warmOrange else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    if (timerCount > 0) {
                        Text(
                            text = "$timerCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasFinishedTimer) semantic.coralRed else semantic.warmOrange
                        )
                    }
                }
            }

            IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "关闭跟做模式")
            }
        }

        if (stepCount > 0) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = semantic.warmOrange,
                trackColor = semantic.subtleFill
            )
        }
    }
}

@Composable
private fun CookingModeIngredientsPane(
    matches: List<IngredientMatch>,
    currentServings: Int,
    baseServings: Int,
    scaleFactor: Double,
    checkedIds: Set<String>,
    onServingsChange: (Int) -> Unit,
    onToggleId: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KitchenTheme.colors
    Column(
        modifier = modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("备料打勾清单", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (matches.isNotEmpty()) {
                Text(
                    text = "已备 ${checkedIds.size}/${matches.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = semantic.freshGreen
                )
            }
        }

        ServingsScalerBar(
            currentServings = currentServings,
            baseServings = baseServings,
            onChange = onServingsChange
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (matches.isEmpty()) {
                Text(
                    text = "这道菜暂未关联蔬菜清单",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.secondaryText,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                matches.forEach { match ->
                    val checked = match.id in checkedIds
                    val scaledAmount = match.recipeIngredient.amount * scaleFactor
                    val unit = match.ingredient.unit
                    val satisfied = match.availableQuantity + 0.0001 >= scaledAmount

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) semantic.freshGreen.copy(alpha = 0.10f) else semantic.groupedBackground,
                        border = BorderStroke(1.dp, if (checked) semantic.freshGreen.copy(alpha = 0.36f) else semantic.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleId(match.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) semantic.freshGreen else semantic.secondaryText,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(match.ingredient.emoji, fontSize = 20.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = match.ingredient.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (checked) semantic.secondaryText else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "冰箱现存 ${QuantityFormatter.format(match.availableQuantity)} $unit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (satisfied) semantic.secondaryText else semantic.warmOrange
                                )
                            }
                            Text(
                                text = "${QuantityFormatter.format(scaledAmount)} $unit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (checked) semantic.secondaryText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CookingModeStageBody(
    recipe: Recipe,
    safeStepIdx: Int,
    hasAlreadyDeductedStock: Boolean,
    isExtraLargeFont: Boolean,
    showNotes: Boolean,
    onSelectStep: (Int) -> Unit,
    onToggleNotes: () -> Unit,
    onStartTimer: (title: String, seconds: Int, toast: String) -> Unit,
    onOpenTimerSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KitchenTheme.colors
    val hasSteps = recipe.steps.isNotEmpty()

    if (!hasSteps) {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(recipe.emoji, fontSize = 68.sp)
            Text("这道菜暂未填写分步做法", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = if (hasAlreadyDeductedStock) {
                    "你可以对照备料清单自由掌勺，或使用下方快捷计时控制火候；做好后点击底部按钮即可开饭！"
                } else {
                    "你可以对照备料清单自由掌勺，或使用下方快捷计时控制火候；做好后点击底部绿色按钮扣减库存。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.secondaryText,
                textAlign = TextAlign.Center
            )
            if (recipe.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("📝 我的做菜心得", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = semantic.warmOrange)
                        Text(recipe.notes, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            CookingQuickPresetsRow(
                recipeName = recipe.name,
                onStartTimer = onStartTimer,
                onOpenTimerSheet = onOpenTimerSheet
            )
        }
        return
    }

    val currentStep = recipe.steps[safeStepIdx]
    val parsedDurations = remember(currentStep) { StepDurationParser.parse(currentStep) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 步骤直达指示点
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            recipe.steps.indices.forEach { idx ->
                val isCurrent = idx == safeStepIdx
                val isPassed = idx < safeStepIdx
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isCurrent -> semantic.warmOrange
                        isPassed -> semantic.freshGreen.copy(alpha = 0.18f)
                        else -> semantic.cardSurface
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectStep(idx) }
                ) {
                    Text(
                        text = if (isPassed) "✓ 第${idx + 1}步" else "第${idx + 1}步",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isCurrent -> Color.White
                            isPassed -> semantic.freshGreen
                            else -> semantic.secondaryText
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // 超大字步骤展示卡
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardSurface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd)))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "STEP ${safeStepIdx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    if (recipe.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.subtleFill,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleNotes)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (showNotes) "收起心得" else "查看心得",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = currentStep,
                    fontSize = if (isExtraLargeFont) 30.sp else 22.sp,
                    lineHeight = if (isExtraLargeFont) 42.sp else 32.sp,
                    fontWeight = FontWeight.Bold
                )

                AnimatedVisibility(visible = showNotes && recipe.notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.warmOrange.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "💡 ${recipe.notes}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // 本步自动识别的倒计时大按钮
        if (parsedDurations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "⚡ 本步自动识别倒计时 · 一键开启（同步超级岛）",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = semantic.warmOrange
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    parsedDurations.forEach { item ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd)))
                                .clickable {
                                    onStartTimer(
                                        "${recipe.name} · 第${safeStepIdx + 1}步(${item.label})",
                                        item.seconds,
                                        "⏱ 已开始 ${item.label} 倒计时"
                                    )
                                }
                                .padding(horizontal = 18.dp, vertical = 13.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color.White)
                                Column {
                                    Text("开始计时 · ${item.label}", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("来自「${item.matchedText}」", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        CookingQuickPresetsRow(
            recipeName = recipe.name,
            onStartTimer = onStartTimer,
            onOpenTimerSheet = onOpenTimerSheet
        )
    }
}

@Composable
private fun CookingQuickPresetsRow(
    recipeName: String,
    onStartTimer: (title: String, seconds: Int, toast: String) -> Unit,
    onOpenTimerSheet: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("快捷预设计时", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(60 to "1分钟", 180 to "3分钟", 300 to "5分钟", 600 to "10分钟").forEach { (sec, label) ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            onStartTimer("$recipeName · $label", sec, "⏱ 已开始 $label 快捷计时")
                        }
                ) {
                    Text(
                        text = "+ $label",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = semantic.warmOrange.copy(alpha = 0.14f),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenTimerSheet)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(16.dp))
                    Text("自定义计时", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = semantic.warmOrange)
                }
            }
        }
    }
}

@Composable
private fun CookingModeBottomBar(
    hasSteps: Boolean,
    safeStepIdx: Int,
    isLastStep: Boolean,
    hasAlreadyDeductedStock: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        color = semantic.cardSurface,
        tonalElevation = 3.dp
    ) {
        Column {
            HorizontalDivider(color = semantic.cardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasSteps) {
                    OutlinedButton(
                        onClick = onPrev,
                        enabled = safeStepIdx > 0,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(0.40f)
                            .height(64.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                        Text("上一步", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }

                if (isLastStep) {
                    Box(
                        modifier = Modifier
                            .weight(if (hasSteps) 0.60f else 1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF22B862), Color(0xFF108A47))))
                            .clickable(onClick = onFinish),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (hasAlreadyDeductedStock) "✨ 完成烹饪 · 开饭啦！" else "✅ 我做好了 · 扣库存",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(0.60f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd)))
                            .clickable(onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("下一步", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
