package com.home.dabingkitchenfresh.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.data.AppPrefs
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.FreshnessStatus
import com.home.dabingkitchenfresh.model.IngredientStockSummary
import com.home.dabingkitchenfresh.model.LongUncookedRecipePick
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeRecommendation
import com.home.dabingkitchenfresh.ui.components.EmptyKitchenCard
import com.home.dabingkitchenfresh.ui.components.FreshnessRing
import com.home.dabingkitchenfresh.ui.components.IngredientAvatarView
import com.home.dabingkitchenfresh.ui.components.KitchenCard
import com.home.dabingkitchenfresh.ui.components.MetricPillCard
import com.home.dabingkitchenfresh.ui.components.PreviewPhotoItem
import com.home.dabingkitchenfresh.ui.components.RecipeCoverView
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val todayDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)

/**
 * 今日厨房主屏（瘦身降噪版）：
 * 紧凑问候与快捷双按钮（识菜/入库）→ 单条临期优先吃提醒 → 首屏直达「今日推荐做」→ 轻量「换换口味」灵感条
 */
@Composable
fun TodayScreen(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    prefs: AppPrefs,
    onOpenRecipeDetail: (String) -> Unit,
    onCookRecipe: (Recipe, Double) -> Unit,
    onQuickAddStock: () -> Unit,
    onOpenCameraScanner: () -> Unit,
    onJumpToByVeggie: (String?) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onNavigateToFridge: () -> Unit,
    onNavigateToRecipes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val dismissedSampleBanner by prefs.dismissedSampleBannerFlow.collectAsState()
    val today = uiState.todayDate

    var onlyCookableNow by remember { mutableStateOf(false) }
    var longUncookedSeedOffset by remember { mutableIntStateOf(0) }
    var selectedIngredientIdForDetail by remember { mutableStateOf<String?>(null) }

    val allStock = remember(uiState.ingredients, uiState.stockBatches, today) {
        repository.stockSummaries(today)
    }
    val expiringSoon = remember(allStock, today) {
        allStock.filter { it.earliestDaysRemaining(today) <= 2 }
    }
    val expiredCount = remember(allStock, today) {
        allStock.count { it.earliestDaysRemaining(today) < 0 }
    }
    val allRecs = remember(uiState.recipes, uiState.ingredients, uiState.stockBatches, uiState.cookingLogs, today) {
        repository.recommendations(today)
    }
    val cookableCount = remember(allRecs) { allRecs.count { it.canCookNow } }
    val filteredRecs = remember(allRecs, onlyCookableNow) {
        if (onlyCookableNow) allRecs.filter { it.canCookNow } else allRecs
    }
    val longUncookedPick = remember(allRecs, uiState.recipes, uiState.cookingLogs, longUncookedSeedOffset, today) {
        val excluded = allRecs.take(3).map { it.recipe.id }.toSet()
        repository.pickLongUncookedRecipe(
            excluding = excluded,
            seedOffset = longUncookedSeedOffset,
            now = today
        )
    }

    val showSampleTip = !dismissedSampleBanner && uiState.cookingLogs.isEmpty() && allStock.isNotEmpty()
    val topRecs = remember(filteredRecs) { filteredRecs.take(2) }
    val restRecs = remember(filteredRecs) { filteredRecs.drop(2) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(KitchenTheme.colors.groupedBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 紧凑状态摘要 + 高频双动作（识菜 / 入库）
        item(key = "today_header") {
            TodayCompactHeaderBar(
                today = today,
                inStockCount = allStock.size,
                cookableCount = cookableCount,
                expiringCount = expiringSoon.size,
                onTapSummary = onNavigateToFridge,
                onOpenCameraScanner = onOpenCameraScanner,
                onQuickAddStock = onQuickAddStock
            )
        }

        // 2. 首次体验示例数据温和提示条（可一键清空或收起）
        if (showSampleTip) {
            item(key = "sample_guide_strip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KitchenTheme.colors.indigoAccent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, KitchenTheme.colors.indigoAccent.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "当前为体验示例，可随时清空录入自家食材",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                prefs.dismissedSampleBanner = true
                                repository.clearUserInventoryAndRecipes()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("清空", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = { prefs.dismissedSampleBanner = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("知道了", style = MaterialTheme.typography.labelMedium, color = KitchenTheme.colors.secondaryText)
                        }
                    }
                }
            }
        }

        // 3. 紧凑保鲜临期条（全首页仅此一处展示临期，避免三处重复预警）
        if (expiringSoon.isNotEmpty()) {
            item(key = "expiring_banner") {
                CompactExpiringStrip(
                    items = expiringSoon,
                    today = today,
                    onOpenIngredient = { selectedIngredientIdForDetail = it },
                    onJumpToByVeggie = { onJumpToByVeggie(expiringSoon.firstOrNull()?.id) }
                )
            }
        }

        // 4. 首屏直达：今日推荐做 + 只看能做切换
        item(key = "today_recs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "今日推荐做",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )

                FilterChip(
                    selected = onlyCookableNow,
                    onClick = { onlyCookableNow = !onlyCookableNow },
                    label = {
                        Text(
                            text = "只看能做 ($cookableCount)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KitchenTheme.colors.freshGreen,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // 5. 推荐菜谱卡片列表（前 2 道优先露出）
        if (filteredRecs.isEmpty()) {
            item(key = "today_empty") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.Restaurant,
                    title = if (allRecs.isEmpty()) "还没有录入拿手菜" else "当前没有食材完全齐全的菜",
                    description = if (allRecs.isEmpty()) {
                        "去「菜谱」录入你会做的家常菜，或到「大厨」挑一道收藏进来"
                    } else {
                        "关闭「只看能做」即可查看只差 1 样食材的菜谱，或去冰箱补录蔬菜"
                    },
                    action = {
                        if (allRecs.isEmpty()) {
                            Button(onClick = onNavigateToRecipes, shape = CircleShape) {
                                Text("去录入拿手菜")
                            }
                        } else {
                            OutlinedButton(onClick = { onlyCookableNow = false }, shape = CircleShape) {
                                Text("查看全部推荐")
                            }
                        }
                    }
                )
            }
        } else {
            items(items = topRecs, key = { it.id }) { rec ->
                TodayRecommendationCard(
                    recommendation = rec,
                    imageStorage = imageStorage,
                    onOpenDetail = { onOpenRecipeDetail(rec.recipe.id) },
                    onCook = { onCookRecipe(rec.recipe, 1.0) },
                    onAddMissing = { repository.addMissingIngredientsToShoppingList(rec) }
                )
            }

            // 轻量「换换口味」灵感条，放在前 2 道主力推荐之后不抢首屏焦点
            if (longUncookedPick != null) {
                item(key = "long_uncooked") {
                    val pickRec = remember(longUncookedPick.recipe, uiState.ingredients, uiState.stockBatches, today) {
                        repository.recommendation(longUncookedPick.recipe, today)
                    }
                    CompactInspirationStrip(
                        pick = longUncookedPick,
                        recommendation = pickRec,
                        onOpenDetail = { onOpenRecipeDetail(longUncookedPick.recipe.id) },
                        onShuffle = { longUncookedSeedOffset += 1 },
                        onCook = { onCookRecipe(longUncookedPick.recipe, 1.0) }
                    )
                }
            }

            items(items = restRecs, key = { it.id }) { rec ->
                TodayRecommendationCard(
                    recommendation = rec,
                    imageStorage = imageStorage,
                    onOpenDetail = { onOpenRecipeDetail(rec.recipe.id) },
                    onCook = { onCookRecipe(rec.recipe, 1.0) },
                    onAddMissing = { repository.addMissingIngredientsToShoppingList(rec) }
                )
            }
        }
    }

    // 点击临期抢救条食材打开食材详情弹窗
    val detailId = selectedIngredientIdForDetail
    if (detailId != null) {
        IngredientDetailSheet(
            ingredientId = detailId,
            repository = repository,
            imageStorage = imageStorage,
            onCookRecipe = { recipe ->
                selectedIngredientIdForDetail = null
                onCookRecipe(recipe, 1.0)
            },
            onInspectPhoto = onInspectPhoto,
            onDismiss = { selectedIngredientIdForDetail = null }
        )
    }
}

@Composable
private fun TodayCompactHeaderBar(
    today: LocalDate,
    inStockCount: Int,
    cookableCount: Int,
    expiringCount: Int,
    onTapSummary: () -> Unit,
    onOpenCameraScanner: () -> Unit,
    onQuickAddStock: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onTapSummary)
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = todayDateFormatter.format(today),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            val statusLine = buildString {
                append("在库 $inStockCount 样 · 能做 $cookableCount 道")
                if (expiringCount > 0) append(" · 临期 $expiringCount")
            }
            Text(
                text = statusLine,
                style = MaterialTheme.typography.labelSmall,
                color = if (expiringCount > 0) semantic.warmOrange else semantic.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onOpenCameraScanner,
            shape = CircleShape,
            color = semantic.cardSurface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier.height(38.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "拍照识菜",
                    tint = semantic.warmOrange,
                    modifier = Modifier.size(16.dp)
                )
                Text("识菜", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }

        Surface(
            onClick = onQuickAddStock,
            shape = CircleShape,
            color = semantic.freshGreen,
            modifier = Modifier.height(38.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 13.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddCircle,
                    contentDescription = "买菜入库",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text("入库", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun CompactExpiringStrip(
    items: List<IngredientStockSummary>,
    today: LocalDate,
    onOpenIngredient: (String) -> Unit,
    onJumpToByVeggie: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = semantic.cardSurface,
        border = BorderStroke(1.dp, semantic.warmOrange.copy(alpha = 0.24f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = semantic.warmOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "优先消耗（${items.size} 样临期）",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = semantic.warmOrange
                    )
                }
                Text(
                    text = "按菜选谱 ›",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = semantic.warmOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onJumpToByVeggie)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items.forEach { summary ->
                    val days = summary.earliestDaysRemaining(today)
                    val status = summary.status(today)
                    val statusColor = Color(status.colorHex)
                    Surface(
                        onClick = { onOpenIngredient(summary.ingredient.id) },
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(summary.ingredient.emoji, fontSize = 13.sp)
                            Text(
                                text = summary.ingredient.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = FreshnessStatus.badgeText(days),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactInspirationStrip(
    pick: LongUncookedRecipePick,
    recommendation: RecipeRecommendation,
    onOpenDetail: () -> Unit,
    onShuffle: () -> Unit,
    onCook: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val purple = semantic.purpleAccent
    Surface(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(18.dp),
        color = semantic.cardSurface,
        border = BorderStroke(1.dp, purple.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .background(Brush.horizontalGradient(listOf(purple.copy(alpha = 0.08f), Color.Transparent)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = pick.recipe.emoji, fontSize = 26.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "换换口味",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = purple
                    )
                    Text(
                        text = pick.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.secondaryText
                    )
                }
                Text(
                    text = pick.recipe.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onShuffle,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "换一道", modifier = Modifier.size(15.dp), tint = purple)
            }
            Button(
                onClick = onCook,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (recommendation.canCookNow) semantic.freshGreen else purple,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text("就做它", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TodayRecommendationCard(
    recommendation: RecipeRecommendation,
    imageStorage: ImageStorage,
    onOpenDetail: () -> Unit,
    onCook: () -> Unit,
    onAddMissing: () -> Unit
) {
    val recipe = recommendation.recipe
    val hasUrgent = recommendation.urgentIngredientsUsed.isNotEmpty()
    val semantic = KitchenTheme.colors

    KitchenCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenDetail)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            RecipeCoverView(
                recipe = recipe,
                imageStorage = imageStorage,
                height = 136.dp,
                cornerRadius = 16.dp,
                onInspectPhoto = null
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(9.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasUrgent) Color(0xFFF06C1F).copy(alpha = 0.94f)
                        else Color.Black.copy(alpha = 0.60f)
                    )
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (hasUrgent) Icons.Rounded.LocalFireDepartment else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = recommendation.reasonTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${recipe.cookMinutes}分钟 · ${recipe.servings}人份",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.secondaryText
            )
        }

        if (recommendation.matches.isNotEmpty()) {
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                recommendation.matches.forEach { m ->
                    val bgColor = if (m.isSatisfied) {
                        semantic.freshGreen.copy(alpha = 0.11f)
                    } else {
                        semantic.coralRed.copy(alpha = 0.10f)
                    }
                    val fgColor = if (m.isSatisfied) MaterialTheme.colorScheme.onSurface else semantic.coralRed

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bgColor)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(text = m.ingredient.emoji, fontSize = 11.sp)
                        Text(
                            text = "${m.ingredient.name} ${QuantityFormatter.format(m.recipeIngredient.amount)}${m.ingredient.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = fgColor
                        )
                        if (m.isUrgentOrWarning && m.earliestDaysRemaining != null) {
                            val d = m.earliestDaysRemaining
                            Text(
                                text = if (d == 0) "今到期" else "剩${d}天",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.warmOrange
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onCook,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (recommendation.canCookNow) semantic.freshGreen else semantic.warmOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (recommendation.canCookNow) "记做了 · 扣库存" else "就做这道",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            if (!recommendation.canCookNow && recommendation.requiredMissingMatches.isNotEmpty()) {
                OutlinedButton(
                    onClick = onAddMissing,
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = "缺料加清单",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("加清单", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * 每天下午 16:00 自动弹出的「今日晚餐推荐」弹窗（也支持在今日厨房顶栏或设置页手动预览）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReminderPopupDialog(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onSelectCook: (Recipe) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate
    var longUncookedSeedOffset by remember { mutableIntStateOf(0) }

    val expiring = remember(uiState.ingredients, uiState.stockBatches, today) {
        repository.expiringSoonSummaries(withinDays = 2, now = today)
    }
    val topRecs = remember(uiState.recipes, uiState.ingredients, uiState.stockBatches, uiState.cookingLogs, today) {
        repository.recommendations(today).take(3)
    }
    val longUncookedPick = remember(topRecs, uiState.recipes, uiState.cookingLogs, longUncookedSeedOffset, today) {
        repository.pickLongUncookedRecipe(
            excluding = topRecs.map { it.recipe.id }.toSet(),
            seedOffset = longUncookedSeedOffset,
            now = today
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KitchenTheme.colors.groupedBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "今日晚餐推荐",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                TextButton(onClick = onDismiss) {
                    Text("知道了", fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 顶部绿青暖阳横幅
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF24AD6B), Color(0xFF147A75))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "下午 ${uiState.reminderSettings.formattedTime} · 今日做菜提醒",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                            Text(
                                text = "今晚吃点什么？优先消灭临期蔬菜",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // 告急蔬菜横向胶囊
                if (expiring.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "⏰ 以下 ${expiring.size} 样蔬菜保鲜告急",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.warmOrange
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            expiring.forEach { item ->
                                val days = item.earliestDaysRemaining(today)
                                val status = item.status(today)
                                val color = Color(status.colorHex)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(color.copy(alpha = 0.11f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IngredientAvatarView(
                                        ingredient = item.ingredient,
                                        imageStorage = imageStorage,
                                        size = 34.dp,
                                        onInspectPhoto = onInspectPhoto
                                    )
                                    Column {
                                        Text(
                                            text = item.ingredient.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${QuantityFormatter.format(item.totalQuantity)}${item.ingredient.unit} · ${FreshnessStatus.badgeText(days)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = color
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // TOP 3 推荐菜
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "今天最推荐做的 ${topRecs.size} 道菜",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (topRecs.isEmpty()) {
                        EmptyKitchenCard(
                            icon = Icons.Rounded.Restaurant,
                            title = "还没有录入拿手菜",
                            description = "去「菜谱」添加几道拿手菜，每天下午就能为你自动挑选晚餐啦"
                        )
                    } else {
                        topRecs.forEachIndexed { idx, rec ->
                            DailyPopupRecipeRow(
                                badgeText = "TOP ${idx + 1}",
                                badgeColor = if (idx == 0) KitchenTheme.colors.warmOrange else KitchenTheme.colors.freshGreen,
                                recommendation = rec,
                                imageStorage = imageStorage,
                                onSelectCook = {
                                    onSelectCook(rec.recipe)
                                    onDismiss()
                                },
                                onInspectPhoto = onInspectPhoto
                            )
                        }
                    }
                }

                // 久未做换口味区
                if (longUncookedPick != null) {
                    val pickRec = remember(longUncookedPick.recipe, uiState.ingredients, uiState.stockBatches, today) {
                        repository.recommendation(longUncookedPick.recipe, today)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🎲 换换口味 · 很久没做的菜",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = KitchenTheme.colors.purpleAccent
                            )
                            TextButton(onClick = { longUncookedSeedOffset += 1 }) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = KitchenTheme.colors.purpleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("换一道", color = KitchenTheme.colors.purpleAccent)
                            }
                        }

                        DailyPopupRecipeRow(
                            badgeText = longUncookedPick.badgeText,
                            badgeColor = KitchenTheme.colors.purpleAccent,
                            recommendation = pickRec,
                            imageStorage = imageStorage,
                            onSelectCook = {
                                onSelectCook(longUncookedPick.recipe)
                                onDismiss()
                            },
                            onInspectPhoto = onInspectPhoto
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun DailyPopupRecipeRow(
    badgeText: String,
    badgeColor: Color,
    recommendation: RecipeRecommendation,
    imageStorage: ImageStorage,
    onSelectCook: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit
) {
    val recipe = recommendation.recipe
    val statusText = when {
        recommendation.matches.isEmpty() -> "未关联蔬菜"
        recommendation.canCookNow -> "✅ 食材齐全"
        else -> "还差 ${recommendation.requiredMissingCount} 样"
    }

    KitchenCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RecipeCoverView(
                recipe = recipe,
                imageStorage = imageStorage,
                height = 76.dp,
                cornerRadius = 13.dp,
                onInspectPhoto = onInspectPhoto,
                modifier = Modifier.width(92.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeColor)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = recommendation.reasonTag,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (recommendation.urgentIngredientsUsed.isNotEmpty()) {
                        KitchenTheme.colors.warmOrange
                    } else {
                        KitchenTheme.colors.secondaryText
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = KitchenTheme.colors.secondaryText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${recipe.cookMinutes}分钟",
                            style = MaterialTheme.typography.labelSmall,
                            color = KitchenTheme.colors.secondaryText
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (recommendation.canCookNow) KitchenTheme.colors.freshGreen else KitchenTheme.colors.warmOrange
                    )
                }
            }

            Button(
                onClick = onSelectCook,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = badgeColor, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text("就做", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
