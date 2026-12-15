package com.home.dabingkitchenfresh.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.FreshnessStatus
import com.home.dabingkitchenfresh.model.IngredientMatch
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.StepDurationParser
import com.home.dabingkitchenfresh.service.KitchenTimerEngine
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * 菜谱详情页：
 * - 高清菜谱封面（点击全屏缩放）+ 分类/耗时/人份胶囊
 * - 醒目操作条：「🔥 开始跟做」「我做好了 · 扣库存」「缺料加清单」「防息屏开关」
 * - 1~12 人份实时换算器，食材库存核对实时按倍率重算并标红不足
 * - 做法步骤列表（点击打勾 + 自动调用 StepDurationParser 生成一键超级岛倒计时胶囊）+ 心得卡片 + 收藏/编辑/删除
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    recipeId: String,
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    timerEngine: KitchenTimerEngine,
    onNavigateBack: () -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    onStartCookingMode: (recipe: Recipe, servings: Int) -> Unit,
    onCookRecipe: (recipe: Recipe, scaleFactor: Double) -> Unit,
    onInspectPhoto: (imageFilename: String, title: String) -> Unit,
    onKeepScreenOnChange: (token: String, enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val uiState by repository.state.collectAsState()
    val semantic = KitchenTheme.colors
    val liveRecipe = uiState.recipes.firstOrNull { it.id == recipeId }
    var lastValidRecipe by remember(recipeId) { mutableStateOf(liveRecipe) }
    LaunchedEffect(liveRecipe) {
        if (liveRecipe != null) lastValidRecipe = liveRecipe
    }

    val activeRecipe = liveRecipe ?: lastValidRecipe
    var keepScreenAwake by remember(recipeId) { mutableStateOf(false) }
    var completedSteps by remember(recipeId) { mutableStateOf<Set<Int>>(emptySet()) }
    var selectedServings by remember(recipeId) { mutableIntStateOf(activeRecipe?.servings?.coerceIn(1, 12) ?: 2) }
    var hasInitializedServings by remember(recipeId) { mutableStateOf(activeRecipe != null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(activeRecipe?.id) {
        if (activeRecipe != null && !hasInitializedServings) {
            selectedServings = activeRecipe.servings.coerceIn(1, 12)
            hasInitializedServings = true
        }
    }

    DisposableEffect(recipeId) {
        onDispose {
            if (keepScreenAwake) {
                onKeepScreenOnChange("recipeDetail", false)
            }
        }
    }

    if (activeRecipe == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = semantic.groupedBackground,
            topBar = {
                TopAppBar(
                    title = { Text("菜谱详情") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = semantic.groupedBackground)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("菜谱已被删除", style = MaterialTheme.typography.titleMedium, color = semantic.secondaryText)
            }
        }
        return
    }

    val baseServings = maxOf(1, activeRecipe.servings)
    val scaleFactor = selectedServings.toDouble() / baseServings.toDouble()
    val rec = remember(activeRecipe, uiState.ingredients, uiState.stockBatches, uiState.cookingLogs, uiState.todayDate) {
        repository.recommendation(activeRecipe)
    }

    val scaledMissingItems = remember(rec, scaleFactor) {
        rec.matches.mapNotNull { match ->
            if (match.recipeIngredient.isOptional) return@mapNotNull null
            val needed = match.recipeIngredient.amount * scaleFactor
            val missing = needed - match.availableQuantity
            if (missing > 0.0001) {
                val rounded = ((missing * 100.0).roundToLong() / 100.0)
                match.ingredient.id to rounded
            } else null
        }
    }
    val scaledCanCookNow = rec.matches.isNotEmpty() && scaledMissingItems.isEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = semantic.groupedBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activeRecipe.name,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { repository.toggleFavorite(activeRecipe.id) }) {
                        Icon(
                            imageVector = if (activeRecipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "收藏",
                            tint = if (activeRecipe.isFavorite) semantic.sakuraPink else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { onEditRecipe(activeRecipe) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "编辑菜谱")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除菜谱", tint = semantic.coralRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = semantic.groupedBackground)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 高清菜谱封面 Hero
            item(key = "hero_cover") {
                RecipeDetailHeroCover(
                    recipe = activeRecipe,
                    displayServings = selectedServings,
                    imageStorage = imageStorage,
                    onInspectPhoto = onInspectPhoto
                )
            }

            // 2. 醒目核心操作条（🔥 开始跟做 / 我做好了 · 扣库存 / 缺料加清单 / 防息屏开关）
            item(key = "action_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 主按钮：🔥 开始跟做
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd)))
                                .clickable { onStartCookingMode(activeRecipe, selectedServings) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color.White)
                                Text("开始跟做", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                        }

                        // 我做好了 · 扣库存
                        Button(
                            onClick = { onCookRecipe(activeRecipe, scaleFactor) },
                            modifier = Modifier
                                .weight(1.15f)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (scaledCanCookNow) semantic.freshGreen else semantic.warmOrange
                            )
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (scaledCanCookNow) "做好了 · 扣库存" else "做好了 · 扣已有",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!scaledCanCookNow && scaledMissingItems.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { repository.addBatchToShoppingList(scaledMissingItems) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("缺料加清单 (${scaledMissingItems.size})", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                keepScreenAwake = !keepScreenAwake
                                onKeepScreenOnChange("recipeDetail", keepScreenAwake)
                                repository.showToast(
                                    if (keepScreenAwake) "☀️ 已开启烹饪常亮，炒菜不息屏" else "已关闭烹饪常亮"
                                )
                            },
                            modifier = Modifier
                                .weight(if (!scaledCanCookNow && scaledMissingItems.isNotEmpty()) 0.75f else 1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (keepScreenAwake) semantic.warmOrange else semantic.cardBorder
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (keepScreenAwake) semantic.warmOrange.copy(alpha = 0.14f) else Color.Transparent,
                                contentColor = if (keepScreenAwake) semantic.warmOrange else MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (keepScreenAwake) "防息屏常亮中" else "开启防息屏", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. 1~12 人份换算器 + 所需食材库存核对卡
            item(key = "ingredients_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("所需食材与库存联动", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = when {
                                    rec.matches.isEmpty() -> "尚未关联蔬菜"
                                    scaledCanCookNow -> "✅ 全部齐全"
                                    else -> "还差 ${scaledMissingItems.size} 样"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    rec.matches.isEmpty() -> semantic.secondaryText
                                    scaledCanCookNow -> semantic.freshGreen
                                    else -> semantic.coralRed
                                }
                            )
                        }

                        ServingsScalerBar(
                            currentServings = selectedServings,
                            baseServings = baseServings,
                            onChange = { selectedServings = it }
                        )

                        if (rec.matches.isEmpty()) {
                            Text(
                                text = "暂未绑定食材，点右上角「编辑」关联所需蔬菜后就能自动扣库存。",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText
                            )
                        } else {
                            rec.matches.forEachIndexed { idx, match ->
                                RecipeScaledIngredientRow(
                                    match = match,
                                    scaleFactor = scaleFactor,
                                    imageStorage = imageStorage,
                                    onInspectPhoto = onInspectPhoto
                                )
                                if (idx < rec.matches.lastIndex) {
                                    HorizontalDivider(color = semantic.cardBorder)
                                }
                            }
                        }
                    }
                }
            }

            // 4. 做法步骤列表（带打勾 + 自动步骤倒计时胶囊）
            item(key = "steps_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "做法步骤（点击每步打勾）",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (completedSteps.isNotEmpty()) {
                                TextButton(onClick = { completedSteps = emptySet() }) {
                                    Text("重置进度")
                                }
                            }
                        }

                        if (activeRecipe.steps.isEmpty()) {
                            Text(
                                text = "尚未填写具体步骤，点右上角「编辑」补充步骤，或直接点「🔥 开始跟做」边备料边计时。",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText
                            )
                        } else {
                            activeRecipe.steps.forEachIndexed { idx, step ->
                                val isDone = idx in completedSteps
                                val durations = remember(step) { StepDurationParser.parse(step) }
                                StepWithTimersItem(
                                    index = idx,
                                    step = step,
                                    isDone = isDone,
                                    durations = durations,
                                    accentColor = semantic.freshGreen,
                                    onToggleDone = {
                                        completedSteps = if (isDone) completedSteps - idx else completedSteps + idx
                                    },
                                    onStartDuration = { duration ->
                                        val title = "${activeRecipe.name} · 第${idx + 1}步(${duration.label})"
                                        timerEngine.startTimer(title = title, seconds = duration.seconds)
                                        repository.showToast("⏱ 已开始「${duration.label}」厨房倒计时，并推上超级岛")
                                    }
                                )
                                if (idx < activeRecipe.steps.lastIndex) {
                                    HorizontalDivider(color = semantic.cardBorder)
                                }
                            }
                        }
                    }
                }
            }

            // 5. 做菜心得卡片
            if (activeRecipe.notes.isNotBlank()) {
                item(key = "notes_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = semantic.cardSurface,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.NoteAlt, contentDescription = null, tint = semantic.warmOrange)
                                Text("我的做菜心得", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = activeRecipe.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("确定删除「${activeRecipe.name}」吗？", fontWeight = FontWeight.Bold) },
            text = { Text("删除后将从「我的菜谱」移除，历史做菜记录仍会保留。") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        val deletedName = activeRecipe.name
                        repository.deleteRecipe(activeRecipe.id)
                        repository.showToast("已删除菜谱「$deletedName」")
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.coralRed)
                ) {
                    Text("删除菜谱")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun RecipeDetailHeroCover(
    recipe: Recipe,
    displayServings: Int,
    imageStorage: ImageStorage,
    onInspectPhoto: (String, String) -> Unit
) {
    val startColor = Color(recipe.theme.gradientStartHex)
    val endColor = Color(recipe.theme.gradientEndHex)
    val imageFile = remember(recipe.imageFilename) {
        recipe.imageFilename?.let { imageStorage.getImageFile(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .then(
                if (imageFile != null && recipe.imageFilename != null) {
                    Modifier.clickable { onInspectPhoto(recipe.imageFilename, recipe.name) }
                } else Modifier
            )
    ) {
        if (imageFile != null) {
            AsyncImage(
                model = imageFile,
                contentDescription = recipe.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                        )
                    )
            )
        } else {
            Text(
                text = recipe.emoji,
                fontSize = 84.sp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoverMetaBadge(recipe.category.rawValue)
                CoverMetaBadge("⏱ ${recipe.cookMinutes} 分钟")
                CoverMetaBadge("👥 $displayServings 人份")
            }
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        if (imageFile != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text(
                    text = "🔍 点击看大图",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CoverMetaBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.34f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun RecipeScaledIngredientRow(
    match: IngredientMatch,
    scaleFactor: Double,
    imageStorage: ImageStorage,
    onInspectPhoto: (String, String) -> Unit
) {
    val semantic = KitchenTheme.colors
    val scaledRequired = match.recipeIngredient.amount * scaleFactor
    val isSatisfied = match.availableQuantity + 0.0001 >= scaledRequired
    val availText = QuantityFormatter.format(match.availableQuantity)
    val reqText = QuantityFormatter.format(scaledRequired)
    val unit = match.ingredient.unit
    val imageFile = remember(match.ingredient.imageFilename) {
        match.ingredient.imageFilename?.let { imageStorage.getImageFile(it) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(match.ingredient.category.colorHex).copy(alpha = 0.14f))
                .then(
                    if (imageFile != null && match.ingredient.imageFilename != null) {
                        Modifier.clickable { onInspectPhoto(match.ingredient.imageFilename, match.ingredient.name) }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (imageFile != null) {
                AsyncImage(
                    model = imageFile,
                    contentDescription = match.ingredient.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(match.ingredient.emoji, fontSize = 22.sp)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(match.ingredient.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (match.recipeIngredient.isOptional) {
                    Surface(shape = RoundedCornerShape(999.dp), color = semantic.subtleFill) {
                        Text(
                            "可选",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.secondaryText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                val days = match.earliestDaysRemaining
                if (days != null && days <= 2 && match.availableQuantity > 0.0001) {
                    val status = FreshnessStatus.fromDaysRemaining(days)
                    val color = Color(status.colorHex)
                    Surface(shape = RoundedCornerShape(999.dp), color = color.copy(alpha = 0.15f)) {
                        Text(
                            text = FreshnessStatus.badgeText(days),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = color,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = "冰箱可用：$availText $unit",
                style = MaterialTheme.typography.bodySmall,
                color = if (isSatisfied) semantic.secondaryText else semantic.coralRed,
                fontWeight = if (isSatisfied) FontWeight.Normal else FontWeight.SemiBold
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "需 $reqText $unit",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (abs(scaleFactor - 1.0) > 0.01) semantic.warmOrange else MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = if (isSatisfied) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (isSatisfied) semantic.freshGreen else semantic.coralRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
