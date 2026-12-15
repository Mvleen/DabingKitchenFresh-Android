package com.home.dabingkitchenfresh.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.DishSuggestion
import com.home.dabingkitchenfresh.model.DishSuggestionCatalog
import com.home.dabingkitchenfresh.model.FreshnessStatus
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.IngredientMatch
import com.home.dabingkitchenfresh.model.IngredientStockSummary
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeCategory
import com.home.dabingkitchenfresh.model.RecipeIngredient
import com.home.dabingkitchenfresh.model.RecipeRecommendation
import com.home.dabingkitchenfresh.model.RecipeTheme
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import com.home.dabingkitchenfresh.ui.components.EmptyKitchenCard
import com.home.dabingkitchenfresh.ui.components.IngredientAvatarView
import com.home.dabingkitchenfresh.ui.components.KitchenCard
import com.home.dabingkitchenfresh.ui.components.PreviewPhotoItem
import com.home.dabingkitchenfresh.ui.components.RecipeCoverView
import com.home.dabingkitchenfresh.ui.components.resolveOrCreateIngredientUsingCatalog
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

private val recipeAliasPairs = listOf(
    "番茄" to "西红柿",
    "包菜" to "圆白菜",
    "卷心菜" to "圆白菜",
    "马铃薯" to "土豆",
    "洋芋" to "土豆",
    "上海青" to "小油菜",
    "地瓜" to "红薯",
    "西蓝花" to "西兰花",
    "菜花" to "花菜",
    "角瓜" to "西葫芦",
    "凉瓜" to "苦瓜",
    "通菜" to "空心菜"
)

private fun normalizeRecipeTitle(raw: String): String {
    var s = raw.filterNot { it.isWhitespace() }.lowercase()
    for ((alias, canonical) in recipeAliasPairs) {
        s = s.replace(alias, canonical)
    }
    return s
}

/**
 * 菜谱中心主屏：
 * 顶部紧凑分段切换「我的菜谱」与「按菜选谱」
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onOpenRecipeDetail: (String) -> Unit,
    onCookRecipe: (Recipe) -> Unit,
    onQuickAddStock: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    externalCreateTrigger: Int = 0,
    preselectedIngredientId: String? = null,
    onConsumePreselectedIngredient: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeSegment by remember { mutableIntStateOf(0) } // 0=我的菜谱, 1=按菜选谱
    var showingNewRecipe by remember { mutableStateOf(false) }
    var editingRecipe by remember { mutableStateOf<Recipe?>(null) }
    var recipePendingDelete by remember { mutableStateOf<Recipe?>(null) }

    LaunchedEffect(externalCreateTrigger) {
        if (externalCreateTrigger > 0) {
            showingNewRecipe = true
        }
    }

    // 外部从临期横幅跳转时自动切到「按菜选谱」
    LaunchedEffect(preselectedIngredientId) {
        if (!preselectedIngredientId.isNullOrBlank()) {
            activeSegment = 1
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KitchenTheme.colors.groupedBackground)
    ) {
        // 顶部紧凑分段切换（重复大标题与新建按钮已上提至全局顶栏）
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SegmentedButton(
                selected = activeSegment == 0,
                onClick = { activeSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text("📖 我的菜谱", fontWeight = FontWeight.Bold) }
            SegmentedButton(
                selected = activeSegment == 1,
                onClick = { activeSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text("🥬 按菜选谱", fontWeight = FontWeight.Bold) }
        }

        if (activeSegment == 0) {
            MyRecipesTabContent(
                repository = repository,
                imageStorage = imageStorage,
                onOpenRecipeDetail = onOpenRecipeDetail,
                onCookRecipe = onCookRecipe,
                onCreateNew = { showingNewRecipe = true },
                onEditRecipe = { editingRecipe = it },
                onDeleteRecipe = { recipePendingDelete = it },
                onInspectPhoto = onInspectPhoto,
                modifier = Modifier.weight(1f)
            )
        } else {
            ByVegetableTabContent(
                repository = repository,
                imageStorage = imageStorage,
                preselectedIngredientId = preselectedIngredientId,
                onConsumePreselectedIngredient = onConsumePreselectedIngredient,
                onOpenRecipeDetail = onOpenRecipeDetail,
                onCookRecipe = onCookRecipe,
                onEditRecipe = { editingRecipe = it },
                onDeleteRecipe = { recipePendingDelete = it },
                onQuickAddStock = onQuickAddStock,
                onInspectPhoto = onInspectPhoto,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showingNewRecipe) {
        RecipeEditorSheet(
            existingRecipe = null,
            repository = repository,
            imageStorage = imageStorage,
            onInspectPhoto = onInspectPhoto,
            onDismiss = { showingNewRecipe = false }
        )
    }

    val editTarget = editingRecipe
    if (editTarget != null) {
        RecipeEditorSheet(
            existingRecipe = editTarget,
            repository = repository,
            imageStorage = imageStorage,
            onInspectPhoto = onInspectPhoto,
            onDismiss = { editingRecipe = null }
        )
    }

    val deleteTarget = recipePendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { recipePendingDelete = null },
            title = { Text("确定删除「${deleteTarget.name}」吗？") },
            text = { Text("删除后将从「我的菜谱」移除，历史做菜记录仍会保留。") },
            confirmButton = {
                TextButton(onClick = {
                    repository.deleteRecipe(deleteTarget.id)
                    repository.showToast("已删除菜谱「${deleteTarget.name}」")
                    recipePendingDelete = null
                }) { Text("删除菜谱", color = KitchenTheme.colors.coralRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { recipePendingDelete = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun MyRecipesTabContent(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onOpenRecipeDetail: (String) -> Unit,
    onCookRecipe: (Recipe) -> Unit,
    onCreateNew: () -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    onDeleteRecipe: (Recipe) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate

    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<RecipeCategory?>(null) }
    var onlyCookable by remember { mutableStateOf(false) }
    var onlyFavorites by remember { mutableStateOf(false) }

    val allRecs = remember(uiState.recipes, uiState.ingredients, uiState.stockBatches, uiState.cookingLogs, today) {
        repository.recommendations(today)
    }
    val q = searchText.trim()
    val filtered = remember(allRecs, q, selectedCategory, onlyCookable, onlyFavorites) {
        allRecs.filter { rec ->
            val matchQ = q.isEmpty() ||
                rec.recipe.name.contains(q, ignoreCase = true) ||
                rec.matches.any { VegetableShelfLifeCatalog.matches(it.ingredient.name, q) }
            val matchCat = selectedCategory == null || rec.recipe.category == selectedCategory
            val matchCookable = !onlyCookable || rec.canCookNow
            val matchFav = !onlyFavorites || rec.recipe.isFavorite
            matchQ && matchCat && matchCookable && matchFav
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "recipes_search") {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("搜菜名，或搜蔬菜名（如：西红柿）") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { searchText = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "recipes_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecipeChip(
                    title = "全部 (${allRecs.size})",
                    selected = selectedCategory == null && !onlyCookable && !onlyFavorites,
                    accent = KitchenTheme.colors.freshGreen,
                    onClick = {
                        selectedCategory = null
                        onlyCookable = false
                        onlyFavorites = false
                    }
                )
                RecipeChip(
                    title = "✅ 现在能做",
                    selected = onlyCookable,
                    accent = KitchenTheme.colors.freshGreen,
                    onClick = { onlyCookable = !onlyCookable }
                )
                RecipeChip(
                    title = "⭐️ 收藏",
                    selected = onlyFavorites,
                    accent = KitchenTheme.colors.warmOrange,
                    onClick = { onlyFavorites = !onlyFavorites }
                )
                RecipeCategory.entries.forEach { cat ->
                    RecipeChip(
                        title = cat.rawValue,
                        selected = selectedCategory == cat,
                        accent = KitchenTheme.colors.sakuraPink,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "recipes_empty") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.MenuBook,
                    title = if (allRecs.isEmpty()) "还没有录入拿手菜" else "没有找到符合条件的菜谱",
                    description = if (allRecs.isEmpty()) {
                        "点击右上角「新建拿手菜」，把你会做的菜名、实拍图和所需蔬菜都记下来"
                    } else {
                        "换个关键词或关闭筛选条件试试"
                    },
                    action = {
                        Button(onClick = onCreateNew, shape = CircleShape) {
                            Text("新建拿手菜")
                        }
                    }
                )
            }
        } else {
            items(items = filtered, key = { it.id }) { rec ->
                MyRecipeCard(
                    recommendation = rec,
                    imageStorage = imageStorage,
                    onOpenDetail = { onOpenRecipeDetail(rec.recipe.id) },
                    onCook = { onCookRecipe(rec.recipe) },
                    onEdit = { onEditRecipe(rec.recipe) },
                    onDelete = { onDeleteRecipe(rec.recipe) },
                    onToggleFavorite = { repository.toggleFavorite(rec.recipe.id) },
                    onInspectPhoto = onInspectPhoto
                )
            }
        }
    }
}

@Composable
private fun MyRecipeCard(
    recommendation: RecipeRecommendation,
    imageStorage: ImageStorage,
    onOpenDetail: () -> Unit,
    onCook: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit
) {
    val recipe = recommendation.recipe
    val semantic = KitchenTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    // 整张卡片可点击进入详情，编辑/删除收进右上角「⋯」避免误触和视觉噪音
    KitchenCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenDetail)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            RecipeCoverView(
                recipe = recipe,
                imageStorage = imageStorage,
                height = 128.dp,
                cornerRadius = 15.dp,
                onInspectPhoto = null
            )

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.40f))
            ) {
                Icon(
                    imageVector = if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "收藏",
                    tint = if (recipe.isFavorite) semantic.sakuraPink else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.40f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "更多操作",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("编辑菜谱") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("删除菜谱", color = semantic.coralRed) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = semantic.coralRed) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${recipe.cookMinutes}分钟 · ${recipe.category.rawValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.secondaryText
                    )
                    if (recommendation.matches.isNotEmpty()) {
                        Text(
                            text = if (recommendation.canCookNow) "✅ 食材齐全" else "缺 ${recommendation.requiredMissingCount} 样",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (recommendation.canCookNow) semantic.freshGreen else semantic.warmOrange
                        )
                    }
                    if (recommendation.urgentIngredientsUsed.isNotEmpty()) {
                        Text(
                            text = "🔥 消临期",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.warmOrange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onCook,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (recommendation.canCookNow) semantic.freshGreen else semantic.warmOrange,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Text("做这道", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ByVegetableTabContent(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    preselectedIngredientId: String?,
    onConsumePreselectedIngredient: () -> Unit,
    onOpenRecipeDetail: (String) -> Unit,
    onCookRecipe: (Recipe) -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    onDeleteRecipe: (Recipe) -> Unit,
    onQuickAddStock: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate

    val inStockSummaries = remember(uiState.ingredients, uiState.stockBatches, today) {
        repository.stockSummaries(today)
    }
    val inStockIds = remember(inStockSummaries) { inStockSummaries.map { it.ingredient.id }.toSet() }

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var requireAllSelected by remember { mutableStateOf(false) } // false=包含任一, true=同时包含

    // 同步预选（外部临期直达或自动预选首个未过期菜）
    LaunchedEffect(preselectedIngredientId, inStockIds) {
        val valid = selectedIds.intersect(inStockIds)
        if (!preselectedIngredientId.isNullOrBlank()) {
            selectedIds = if (preselectedIngredientId in inStockIds) setOf(preselectedIngredientId) else valid
            onConsumePreselectedIngredient()
        } else if (valid.isEmpty() && inStockSummaries.isNotEmpty()) {
            val firstFresh = inStockSummaries.firstOrNull { it.earliestDaysRemaining(today) >= 0 }
                ?: inStockSummaries.first()
            selectedIds = setOf(firstFresh.ingredient.id)
        } else {
            selectedIds = valid
        }
    }

    val activeSelectedIds = selectedIds.intersect(inStockIds)
    val matchingRecs = remember(activeSelectedIds, requireAllSelected, uiState.recipes, uiState.ingredients, uiState.stockBatches, uiState.cookingLogs, today) {
        if (activeSelectedIds.isEmpty()) {
            emptyList()
        } else {
            val all = repository.recommendations(today)
            all.mapNotNull { rec ->
                val recipeIngIds = rec.recipe.ingredients.map { it.ingredientId }.toSet()
                val hits = activeSelectedIds.intersect(recipeIngIds).size
                if (hits == 0) return@mapNotNull null
                if (activeSelectedIds.size >= 2 && requireAllSelected && hits < activeSelectedIds.size) {
                    return@mapNotNull null
                }
                rec to hits
            }.sortedWith { lhs, rhs ->
                if (lhs.second != rhs.second) rhs.second.compareTo(lhs.second)
                else if (abs(lhs.first.score - rhs.first.score) > 0.01) rhs.first.score.compareTo(lhs.first.score)
                else lhs.first.recipe.name.compareTo(rhs.first.recipe.name)
            }.map { it.first }
        }
    }

    val selectedNames = remember(activeSelectedIds, uiState.ingredients) {
        activeSelectedIds.mapNotNull { id -> uiState.ingredients.firstOrNull { it.id == id }?.name }
            .sorted()
            .joinToString("、")
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 冰箱现有蔬菜多选区
        item(key = "by_veg_selector") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "选择冰箱现有蔬菜（支持多选）",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "点选在库蔬菜，下方即刻匹配菜谱并标红缺料或过期配菜",
                            style = MaterialTheme.typography.bodySmall,
                            color = KitchenTheme.colors.secondaryText
                        )
                    }
                    if (activeSelectedIds.isNotEmpty()) {
                        TextButton(onClick = { selectedIds = emptySet() }) {
                            Text("清空 (${activeSelectedIds.size})")
                        }
                    }
                }

                if (inStockSummaries.isEmpty()) {
                    EmptyKitchenCard(
                        icon = Icons.Rounded.TouchApp,
                        title = "冰箱暂无已入库蔬菜",
                        description = "先录入买回来的蔬菜，就能按手头现有食材一键找菜谱",
                        action = {
                            Button(onClick = onQuickAddStock, shape = CircleShape) {
                                Text("买菜入库")
                            }
                        }
                    )
                } else {
                    inStockSummaries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { summary ->
                                val isSel = summary.ingredient.id in activeSelectedIds
                                VeggieSelectTile(
                                    summary = summary,
                                    today = today,
                                    recipeCount = repository.recipesUsing(summary.ingredient.id).size,
                                    isSelected = isSel,
                                    imageStorage = imageStorage,
                                    onClick = {
                                        selectedIds = if (isSel) {
                                            selectedIds - summary.ingredient.id
                                        } else {
                                            selectedIds + summary.ingredient.id
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. 匹配模式切换与标题
        if (inStockSummaries.isNotEmpty()) {
            item(key = "by_veg_match_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (selectedNames.isEmpty()) {
                            "请先在上方点选蔬菜"
                        } else {
                            "包含「$selectedNames」的菜谱（${matchingRecs.size} 道）"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (activeSelectedIds.size >= 2) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !requireAllSelected,
                                onClick = { requireAllSelected = false },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) { Text("包含任一") }
                            SegmentedButton(
                                selected = requireAllSelected,
                                onClick = { requireAllSelected = true },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) { Text("同时包含") }
                        }
                    }
                }
            }
        }

        // 3. 匹配结果卡片
        if (inStockSummaries.isNotEmpty() && activeSelectedIds.isEmpty()) {
            item(key = "by_veg_pick_prompt") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.TouchApp,
                    title = "点选上方任意蔬菜开始筛选",
                    description = "点击你现在最想吃或快过期的蔬菜，系统会列出所有相关拿手菜"
                )
            }
        } else if (activeSelectedIds.isNotEmpty() && matchingRecs.isEmpty()) {
            item(key = "by_veg_no_match") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.MenuBook,
                    title = if (requireAllSelected) "暂无同时包含「$selectedNames」的拿手菜" else "暂无关联「$selectedNames」的拿手菜",
                    description = if (requireAllSelected) {
                        "试试切换为「包含任一」，或新建组合菜谱"
                    } else {
                        "可以点击右上角「新建拿手菜」，输入「$selectedNames」还能一键联想家常菜"
                    }
                )
            }
        } else {
            items(items = matchingRecs, key = { "byveg_${it.id}" }) { rec ->
                ByVegetableRecipeCard(
                    recommendation = rec,
                    selectedIngredientIds = activeSelectedIds,
                    repository = repository,
                    imageStorage = imageStorage,
                    today = today,
                    onOpenDetail = { onOpenRecipeDetail(rec.recipe.id) },
                    onCook = { onCookRecipe(rec.recipe) },
                    onAddMissing = { repository.addMissingIngredientsToShoppingList(rec) },
                    onInspectPhoto = onInspectPhoto
                )
            }
        }
    }
}

@Composable
private fun VeggieSelectTile(
    summary: IngredientStockSummary,
    today: LocalDate,
    recipeCount: Int,
    isSelected: Boolean,
    imageStorage: ImageStorage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ing = summary.ingredient
    val days = summary.earliestDaysRemaining(today)
    val status = summary.status(today)
    val statusColor = Color(status.colorHex)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) KitchenTheme.colors.freshGreen else KitchenTheme.colors.cardSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) KitchenTheme.colors.freshGreen else statusColor.copy(alpha = if (days <= 1) 0.55f else 0.16f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IngredientAvatarView(ingredient = ing, imageStorage = imageStorage, size = 38.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = ing.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "${QuantityFormatter.format(summary.totalQuantity)}${ing.unit} · ${recipeCount}道菜",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.White.copy(alpha = 0.88f) else KitchenTheme.colors.secondaryText,
                    maxLines = 1
                )
                Text(
                    text = FreshnessStatus.badgeText(days),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else statusColor
                )
            }
        }
    }
}

@Composable
private fun ByVegetableRecipeCard(
    recommendation: RecipeRecommendation,
    selectedIngredientIds: Set<String>,
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    today: LocalDate,
    onOpenDetail: () -> Unit,
    onCook: () -> Unit,
    onAddMissing: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit
) {
    val recipe = recommendation.recipe

    KitchenCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        RecipeCoverView(
            recipe = recipe,
            imageStorage = imageStorage,
            height = 144.dp,
            cornerRadius = 16.dp,
            onInspectPhoto = onInspectPhoto
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDetail),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${recipe.cookMinutes} 分钟",
                style = MaterialTheme.typography.labelMedium,
                color = KitchenTheme.colors.secondaryText
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            recommendation.matches.forEach { match ->
                ByVegIngredientStatusRow(
                    match = match,
                    isPicked = match.ingredient.id in selectedIngredientIds,
                    expiredQty = repository.expiredQuantity(match.ingredient.id, today)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCook,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (recommendation.canCookNow) KitchenTheme.colors.freshGreen else KitchenTheme.colors.warmOrange,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (recommendation.canCookNow) "我做好了 · 扣库存" else "做了这道 · 扣已有",
                    fontWeight = FontWeight.Bold
                )
            }

            if (!recommendation.canCookNow && recommendation.requiredMissingMatches.isNotEmpty()) {
                OutlinedButton(
                    onClick = onAddMissing,
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = "缺料加清单")
                }
            }
        }
    }
}

@Composable
private fun ByVegIngredientStatusRow(
    match: IngredientMatch,
    isPicked: Boolean,
    expiredQty: Double
) {
    val hasOnlyExpired = match.availableQuantity <= 0.0001 && expiredQty > 0.0001
    val isOptional = match.recipeIngredient.isOptional
    val isRequiredRed = !isOptional && (!match.isSatisfied || hasOnlyExpired)
    val isOptionalMissing = isOptional && !match.isSatisfied
    val hasExtraExpiredHint = match.isSatisfied && expiredQty > 0.0001
    val unit = match.ingredient.unit

    val statusText = when {
        hasOnlyExpired -> if (isOptional) "可选 · 已过期" else "已过期（需补新）"
        !match.isSatisfied -> {
            val missStr = QuantityFormatter.format(match.missingQuantity)
            val availStr = QuantityFormatter.format(match.availableQuantity)
            if (match.availableQuantity <= 0.0001) {
                if (isOptional) "可选 · 无库存" else "无库存（缺 ${QuantityFormatter.format(match.recipeIngredient.amount)}$unit）"
            } else {
                if (isOptional) "可选 · 现存$availStr" else "不足（现存$availStr，缺$missStr$unit）"
            }
        }
        hasExtraExpiredHint -> "充足（现存${QuantityFormatter.format(match.availableQuantity)}，另有过期）"
        else -> "充足（现存 ${QuantityFormatter.format(match.availableQuantity)}$unit）"
    }

    val statusColor = when {
        isRequiredRed -> KitchenTheme.colors.coralRed
        isOptionalMissing -> KitchenTheme.colors.warmOrange
        else -> KitchenTheme.colors.freshGreen
    }
    val icon = when {
        isRequiredRed -> Icons.Rounded.WarningAmber
        isOptionalMissing -> Icons.Rounded.Info
        else -> Icons.Rounded.CheckCircle
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(statusColor.copy(alpha = if (isRequiredRed) 0.12f else 0.08f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(match.ingredient.emoji, fontSize = 14.sp)
        Text(
            text = match.ingredient.name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isPicked) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (isRequiredRed) KitchenTheme.colors.coralRed else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "需${QuantityFormatter.format(match.recipeIngredient.amount)}$unit",
            style = MaterialTheme.typography.labelSmall,
            color = if (isRequiredRed) KitchenTheme.colors.coralRed.copy(alpha = 0.85f) else KitchenTheme.colors.secondaryText
        )
        Spacer(modifier = Modifier.weight(1f))
        Icon(imageVector = icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(13.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecipeChip(
    title: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accent else KitchenTheme.colors.cardSurface,
        border = if (selected) null else BorderStroke(1.dp, KitchenTheme.colors.cardBorder)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

/**
 * 新建 / 编辑拿手菜弹窗：
 * 185 家常菜名联想、重名检测、相册选封面、关联食材与用量、步骤编辑、心得与删除确认
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorSheet(
    existingRecipe: Recipe?,
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onDeleted: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var activeEditingRecipe by remember { mutableStateOf(existingRecipe) }
    var name by remember { mutableStateOf(existingRecipe?.name.orEmpty()) }
    var category by remember { mutableStateOf(existingRecipe?.category ?: RecipeCategory.QUICK_VEG) }
    var cookMinutes by remember { mutableIntStateOf(existingRecipe?.cookMinutes ?: 15) }
    var servings by remember { mutableIntStateOf(existingRecipe?.servings ?: 2) }
    var emoji by remember { mutableStateOf(existingRecipe?.emoji ?: "🍳") }
    var theme by remember { mutableStateOf(existingRecipe?.theme ?: RecipeTheme.EMERALD) }
    var imageFilename by remember { mutableStateOf(existingRecipe?.imageFilename) }
    var isFavorite by remember { mutableStateOf(existingRecipe?.isFavorite ?: false) }
    var notes by remember { mutableStateOf(existingRecipe?.notes.orEmpty()) }

    val ingredients = remember {
        mutableStateListOf<RecipeIngredient>().apply {
            if (existingRecipe != null) addAll(existingRecipe.ingredients)
        }
    }
    val steps = remember {
        mutableStateListOf<String>().apply {
            if (existingRecipe != null && existingRecipe.steps.isNotEmpty()) {
                addAll(existingRecipe.steps)
            } else {
                add("")
            }
        }
    }

    val newlySavedFilenames = remember { mutableStateListOf<String>() }
    var didCommitSave by remember { mutableStateOf(false) }

    var ingredientPickerExpanded by remember { mutableStateOf(false) }
    var ingredientPickerSearch by remember { mutableStateOf("") }
    var pendingDishOverwrite by remember { mutableStateOf<DishSuggestion?>(null) }
    var showingDeleteConfirm by remember { mutableStateOf(false) }
    var duplicateSavedAlertMessage by remember { mutableStateOf<String?>(null) }

    // 现场新建自定义蔬菜弹窗状态
    var showingInlineNewIngredient by remember { mutableStateOf(false) }
    var inlineName by remember { mutableStateOf("") }
    var inlineUnit by remember { mutableStateOf("个") }
    var inlineCategory by remember { mutableStateOf(IngredientCategory.FRUIT_VEG) }
    var inlineShelfDays by remember { mutableIntStateOf(5) }
    var inlineEmoji by remember { mutableStateOf("🥬") }

    val dishEmojis = remember {
        listOf("🍳", "🍅", "🥬", "🥦", "🫑", "🥔", "🍄", "🥘", "🍲", "🍜", "🥗", "🥩", "🍗", "🍤", "🥟", "🍚")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { imageStorage.saveImageFromUri(uri) }
                if (saved != null) {
                    newlySavedFilenames.add(saved)
                    imageFilename = saved
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!didCommitSave) {
                newlySavedFilenames.forEach { imageStorage.deleteImage(it) }
            }
        }
    }

    val duplicateRecipes = remember(name, uiState.recipes, activeEditingRecipe?.id) {
        val normQuery = normalizeRecipeTitle(name)
        if (normQuery.isEmpty()) emptyList()
        else uiState.recipes.filter { r ->
            r.id != activeEditingRecipe?.id && normalizeRecipeTitle(r.name) == normQuery
        }
    }

    val selectedIngNames = ingredients.mapNotNull { req ->
        uiState.ingredients.firstOrNull { it.id == req.ingredientId }?.name
    }
    val matchedDishes = remember(name, selectedIngNames) {
        DishSuggestionCatalog.suggest(query = name, selectedIngredientNames = selectedIngNames, limit = 16)
    }

    val hasContentWorthConfirmingOverwrite = ingredients.isNotEmpty() ||
        steps.any { it.trim().isNotEmpty() } ||
        notes.trim().isNotEmpty()

    fun applyDishSuggestion(dish: DishSuggestion) {
        name = dish.name
        category = dish.category
        cookMinutes = dish.cookMinutes
        servings = dish.servings
        emoji = dish.emoji
        theme = dish.theme
        notes = dish.notes
        steps.clear()
        if (dish.steps.isEmpty()) steps.add("") else steps.addAll(dish.steps)
        ingredients.clear()
        for (spec in dish.ingredients) {
            val ing = resolveOrCreateIngredientUsingCatalog(repository, spec.name)
            ingredients.add(RecipeIngredient(ingredientId = ing.id, amount = spec.amount, isOptional = spec.isOptional))
        }
        repository.showToast("已一键填入「${dish.name}」，可直接微调后保存")
    }

    fun switchToExistingRecipe(r: Recipe) {
        newlySavedFilenames.forEach { imageStorage.deleteImage(it) }
        newlySavedFilenames.clear()
        activeEditingRecipe = r
        name = r.name
        category = r.category
        cookMinutes = r.cookMinutes
        servings = r.servings
        emoji = r.emoji
        theme = r.theme
        imageFilename = r.imageFilename
        isFavorite = r.isFavorite
        notes = r.notes
        ingredients.clear()
        ingredients.addAll(r.ingredients)
        steps.clear()
        if (r.steps.isEmpty()) steps.add("") else steps.addAll(r.steps)
        repository.showToast("已打开已有菜谱「${r.name}」，可直接修改保存")
    }

    fun saveRecipe() {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return

        newlySavedFilenames.filter { it != imageFilename }.forEach { imageStorage.deleteImage(it) }
        val cleanedSteps = steps.map { it.trim() }.filter { it.isNotEmpty() }
        didCommitSave = true

        val editing = activeEditingRecipe
        if (editing != null) {
            repository.updateRecipe(
                editing.copy(
                    name = trimmed,
                    category = category,
                    cookMinutes = cookMinutes,
                    servings = servings,
                    emoji = emoji,
                    theme = theme,
                    imageFilename = imageFilename,
                    ingredients = ingredients.toList(),
                    steps = cleanedSteps,
                    notes = notes.trim(),
                    isFavorite = isFavorite
                )
            )
        } else {
            repository.addRecipe(
                Recipe(
                    id = IsoTime.newUuid(),
                    name = trimmed,
                    category = category,
                    cookMinutes = cookMinutes,
                    servings = servings,
                    emoji = emoji,
                    theme = theme,
                    imageFilename = imageFilename,
                    ingredients = ingredients.toList(),
                    steps = cleanedSteps,
                    notes = notes.trim(),
                    isFavorite = isFavorite
                )
            )
        }

        if (duplicateRecipes.isNotEmpty()) {
            repository.showToast("已添加重复菜谱：$trimmed")
            duplicateSavedAlertMessage = "「我的菜谱」中已存在「${duplicateRecipes.joinToString("、") { it.name }}」，已按你的操作继续保存重复菜谱「$trimmed」。"
        } else {
            repository.showToast(if (editing == null) "已添加新拿手菜「$trimmed」" else "已保存「$trimmed」")
            onDismiss()
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            // 顶栏
            Surface(color = KitchenTheme.colors.cardSurface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Text(
                        text = if (activeEditingRecipe == null) "新建拿手菜" else "编辑菜谱",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { saveRecipe() },
                        enabled = name.trim().isNotEmpty() && duplicateSavedAlertMessage == null,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KitchenTheme.colors.freshGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("保存菜谱", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. 菜品封面图
                KitchenCard {
                    Text("菜品封面预览图", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    val coverFile = imageFilename?.let { imageStorage.getImageFile(it) }
                    if (coverFile != null && imageFilename != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(coverFile).build(),
                            contentDescription = "菜品封面",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onInspectPhoto(PreviewPhotoItem(imageFilename!!, name.ifBlank { "菜品预览图" }))
                                }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(116.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(theme.gradientStartHex), Color(theme.gradientEndHex))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(emoji, fontSize = 42.sp)
                                Text("未上传实拍图时使用渐变封面", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (coverFile != null) "更换成品图" else "从相册选成品图")
                        }
                        if (imageFilename != null) {
                            TextButton(onClick = { imageFilename = null }) {
                                Text("移除图片", color = KitchenTheme.colors.coralRed)
                            }
                        }
                    }
                }

                // 2. 菜名与 185 家常菜智能联想
                KitchenCard {
                    Text("自定义菜名与信息", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("输入菜名或蔬菜关键词（如：青椒、西红柿）") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (duplicateRecipes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = KitchenTheme.colors.warmOrange.copy(alpha = 0.11f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "⚠️ 检测到已有重复菜谱（点选可直接打开编辑）",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = KitchenTheme.colors.warmOrange
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    duplicateRecipes.forEach { dup ->
                                        Surface(
                                            onClick = { switchToExistingRecipe(dup) },
                                            shape = CircleShape,
                                            color = KitchenTheme.colors.warmOrange
                                        ) {
                                            Text(
                                                text = "${dup.emoji} 点选打开「${dup.name}」",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (matchedDishes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = KitchenTheme.colors.warmOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "常见家常菜联想（找到 ${matchedDishes.size} 道，点一下一键填充）",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = KitchenTheme.colors.warmOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            matchedDishes.forEach { dish ->
                                Surface(
                                    onClick = {
                                        if (hasContentWorthConfirmingOverwrite) {
                                            pendingDishOverwrite = dish
                                        } else {
                                            applyDishSuggestion(dish)
                                        }
                                    },
                                    shape = RoundedCornerShape(13.dp),
                                    color = KitchenTheme.colors.warmOrange.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, KitchenTheme.colors.warmOrange.copy(alpha = 0.30f))
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
                                        Text("${dish.emoji} ${dish.name}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${dish.cookMinutes}分钟 · ${dish.ingredients.take(3).joinToString("·") { it.name }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KitchenTheme.colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecipeCategory.entries.forEach { cat ->
                            val active = category == cat
                            Surface(
                                onClick = { category = cat },
                                shape = CircleShape,
                                color = if (active) KitchenTheme.colors.sakuraPink else KitchenTheme.colors.subtleFill
                            ) {
                                Text(
                                    text = cat.rawValue,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("预计耗时：${cookMinutes} 分钟", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            IconButton(onClick = { cookMinutes = max(3, cookMinutes - 5) }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = null) }
                            IconButton(onClick = { cookMinutes = (cookMinutes + 5).coerceAtMost(180) }) { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.warmOrange) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("份量：${servings} 人份", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            IconButton(onClick = { servings = max(1, servings - 1) }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = null) }
                            IconButton(onClick = { servings = (servings + 1).coerceAtMost(12) }) { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen) }
                        }
                    }

                    if (!imageStorage.hasImage(imageFilename)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dishEmojis.forEach { e ->
                                Surface(
                                    onClick = { emoji = e },
                                    shape = CircleShape,
                                    color = if (emoji == e) KitchenTheme.colors.freshGreen.copy(alpha = 0.22f) else Color.Transparent
                                ) { Text(e, fontSize = 22.sp, modifier = Modifier.padding(5.dp)) }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RecipeTheme.entries.forEach { t ->
                                val active = theme == t
                                Surface(
                                    onClick = { theme = t },
                                    shape = CircleShape,
                                    color = if (active) Color(t.gradientStartHex) else KitchenTheme.colors.subtleFill
                                ) {
                                    Text(
                                        text = t.rawValue,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. 关联蔬菜与消耗量
                KitchenCard {
                    Text("已关联蔬菜与消耗数量（做菜后自动按此扣减）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (ingredients.isEmpty()) {
                        Text("还没有选择蔬菜，展开下方快速多选或新建蔬菜。", style = MaterialTheme.typography.bodySmall, color = KitchenTheme.colors.secondaryText)
                    } else {
                        ingredients.forEachIndexed { idx, req ->
                            val ing = uiState.ingredients.firstOrNull { it.id == req.ingredientId }
                            if (ing != null) {
                                if (idx > 0) HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${ing.emoji} ${ing.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        IconButton(onClick = {
                                            val next = max(0.5, ((req.amount - 0.5) * 10.0).roundToLong() / 10.0)
                                            ingredients[idx] = req.copy(amount = next)
                                        }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = null) }
                                        Text("${QuantityFormatter.format(req.amount)}${ing.unit}", fontWeight = FontWeight.Bold)
                                        IconButton(onClick = {
                                            val next = ((req.amount + 0.5) * 10.0).roundToLong() / 10.0
                                            ingredients[idx] = req.copy(amount = next)
                                        }) { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen) }
                                        IconButton(onClick = { ingredients.removeAt(idx) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "移除", tint = KitchenTheme.colors.coralRed)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("可选配菜（缺了也不影响推荐）", style = MaterialTheme.typography.labelSmall, color = KitchenTheme.colors.secondaryText)
                                        Switch(
                                            checked = req.isOptional,
                                            onCheckedChange = { ingredients[idx] = req.copy(isOptional = it) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { ingredientPickerExpanded = !ingredientPickerExpanded }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "快速点选 / 多选食材（已选 ${ingredients.size} 样）",
                            style = MaterialTheme.typography.labelLarge,
                            color = KitchenTheme.colors.freshGreen
                        )
                        Icon(
                            imageVector = if (ingredientPickerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = KitchenTheme.colors.freshGreen
                        )
                    }

                    if (ingredientPickerExpanded) {
                        OutlinedTextField(
                            value = ingredientPickerSearch,
                            onValueChange = { ingredientPickerSearch = it },
                            placeholder = { Text("搜蔬菜/肉蛋名或别称（番茄、包菜、五花肉）") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val q = ingredientPickerSearch.trim()
                        val candidates = uiState.ingredients.filter { VegetableShelfLifeCatalog.matches(it.name, q) }
                        val existingNames = candidates.map { it.name }.toSet()
                        val catalogHits = if (q.isEmpty()) emptyList() else VegetableShelfLifeCatalog.search(q, limit = 16).filter { it.name !in existingNames }

                        candidates.chunked(3).forEachIndexed { rIdx, rowItems ->
                            if (rIdx > 0) Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowItems.forEach { ing ->
                                    val sel = ingredients.any { it.ingredientId == ing.id }
                                    Surface(
                                        onClick = {
                                            if (sel) ingredients.removeAll { it.ingredientId == ing.id }
                                            else ingredients.add(RecipeIngredient(ingredientId = ing.id, amount = 1.0))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (sel) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(ing.emoji, fontSize = 13.sp)
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = ing.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (sel) {
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }

                        if (catalogHits.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("自带词库命中（点选自动建档并关联）", style = MaterialTheme.typography.labelSmall, color = KitchenTheme.colors.freshGreen)
                            Spacer(modifier = Modifier.height(6.dp))
                            catalogHits.chunked(2).forEachIndexed { rIdx, rowItems ->
                                if (rIdx > 0) Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowItems.forEach { entry ->
                                        Surface(
                                            onClick = {
                                                val created = resolveOrCreateIngredientUsingCatalog(repository, entry.name)
                                                if (ingredients.none { it.ingredientId == created.id }) {
                                                    ingredients.add(RecipeIngredient(ingredientId = created.id, amount = 1.0))
                                                }
                                                repository.showToast("已关联「${created.name}」")
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = KitchenTheme.colors.freshGreen.copy(alpha = 0.11f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "${entry.emoji} ${entry.name} +",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                    if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(onClick = { showingInlineNewIngredient = true }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("食材库里没有？现场自定义新蔬菜")
                    }
                }

                // 4. 做法步骤
                KitchenCard {
                    Text("做法步骤（可选）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    steps.forEachIndexed { idx, stepText ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KitchenTheme.colors.secondaryText,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                            OutlinedTextField(
                                value = stepText,
                                onValueChange = { steps[idx] = it },
                                placeholder = { Text("输入第 ${idx + 1} 步做法…") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            if (steps.size > 1) {
                                IconButton(onClick = { steps.removeAt(idx) }) {
                                    Icon(Icons.Rounded.RemoveCircle, contentDescription = "删除步骤", tint = KitchenTheme.colors.coralRed)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { steps.add("") }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("添加一步做法")
                    }
                }

                // 5. 做菜心得
                KitchenCard {
                    Text("做菜心得 / 备注", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("比如：少盐多醋、大火快炒 30 秒") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (activeEditingRecipe != null) {
                    OutlinedButton(
                        onClick = { showingDeleteConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, KitchenTheme.colors.coralRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = KitchenTheme.colors.coralRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("删除「${activeEditingRecipe?.name}」菜谱", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // 套用模板覆盖确认
    val dishToApply = pendingDishOverwrite
    if (dishToApply != null) {
        AlertDialog(
            onDismissRequest = { pendingDishOverwrite = null },
            title = { Text("套用家常菜模板「${dishToApply.name}」？") },
            text = { Text("将覆盖当前已填写的配料和步骤。") },
            confirmButton = {
                TextButton(onClick = {
                    applyDishSuggestion(dishToApply)
                    pendingDishOverwrite = null
                }) { Text("确认覆盖填充", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDishOverwrite = null }) { Text("取消") }
            }
        )
    }

    // 删除菜谱确认
    val editingTarget = activeEditingRecipe
    if (showingDeleteConfirm && editingTarget != null) {
        AlertDialog(
            onDismissRequest = { showingDeleteConfirm = false },
            title = { Text("确定删除「${editingTarget.name}」吗？") },
            text = { Text("删除后将从「我的菜谱」移除，历史做菜记录仍会保留。") },
            confirmButton = {
                TextButton(onClick = {
                    showingDeleteConfirm = false
                    repository.deleteRecipe(editingTarget.id)
                    repository.showToast("已删除菜谱「${editingTarget.name}」")
                    if (editingTarget.id == existingRecipe?.id) onDeleted?.invoke()
                    onDismiss()
                }) { Text("删除菜谱", color = KitchenTheme.colors.coralRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showingDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    // 重复菜谱提示
    val dupAlert = duplicateSavedAlertMessage
    if (dupAlert != null) {
        AlertDialog(
            onDismissRequest = {
                duplicateSavedAlertMessage = null
                onDismiss()
            },
            title = { Text("已添加重复菜谱") },
            text = { Text(dupAlert) },
            confirmButton = {
                TextButton(onClick = {
                    duplicateSavedAlertMessage = null
                    onDismiss()
                }) { Text("知道了") }
            }
        )
    }

    // 现场新建自定义蔬菜弹窗
    if (showingInlineNewIngredient) {
        AlertDialog(
            onDismissRequest = { showingInlineNewIngredient = false },
            title = { Text("新建自定义蔬菜") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = inlineName,
                        onValueChange = { v ->
                            inlineName = v
                            VegetableShelfLifeCatalog.lookup(v)?.let { m ->
                                inlineCategory = m.category
                                inlineUnit = m.defaultUnit
                                inlineShelfDays = m.defaultShelfLifeDays
                                inlineEmoji = m.emoji
                            }
                        },
                        placeholder = { Text("蔬菜/食材名（如：空心菜、五花肉）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inlineUnit,
                            onValueChange = { inlineUnit = it },
                            label = { Text("单位") },
                            singleLine = true,
                            modifier = Modifier.width(88.dp)
                        )
                        Text("默认保鲜：${inlineShelfDays}天", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = inlineName.trim().isNotEmpty(),
                    onClick = {
                        val trimmed = inlineName.trim()
                        val created = repository.findOrCreateIngredient(
                            name = trimmed,
                            emoji = inlineEmoji,
                            category = inlineCategory,
                            unit = inlineUnit.trim().ifEmpty { "份" },
                            defaultShelfLifeDays = max(1, inlineShelfDays)
                        )
                        if (ingredients.none { it.ingredientId == created.id }) {
                            ingredients.add(RecipeIngredient(ingredientId = created.id, amount = 1.0))
                        }
                        inlineName = ""
                        showingInlineNewIngredient = false
                        repository.showToast("已新建并关联「${created.name}」")
                    }
                ) { Text("添加并关联", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showingInlineNewIngredient = false }) { Text("取消") }
            }
        )
    }
}
