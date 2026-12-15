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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.home.dabingkitchenfresh.data.AppPrefs
import com.home.dabingkitchenfresh.data.ChefDishAIException
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenAiCoordinator
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.ChefDishMatchResult
import com.home.dabingkitchenfresh.model.ChefDishRecommendation
import com.home.dabingkitchenfresh.model.ChefIngredientSpec
import com.home.dabingkitchenfresh.model.ChefRecommendedCatalog
import com.home.dabingkitchenfresh.model.ParsedStepDuration
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeCategory
import com.home.dabingkitchenfresh.model.StepDurationParser
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import com.home.dabingkitchenfresh.service.KitchenTimer
import com.home.dabingkitchenfresh.service.KitchenTimerEngine
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 「大厨家常菜推荐」发现页（内含详情页与全屏大字横竖屏跟做指引）：
 * - 自动过滤用户「我的菜谱」已有菜，可选打开「含已收录」
 * - 支持搜索（含南北方蔬菜同义词展开）、快手/冰箱最搭/五大分类筛选、「换一批灵感」与 Gemini AI 大厨现查
 */
@Composable
fun ChefDiscoveryScreen(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    timerEngine: KitchenTimerEngine,
    aiCoordinator: KitchenAiCoordinator,
    prefs: AppPrefs,
    onOpenAiSettings: () -> Unit,
    onCookRecipe: (recipe: Recipe, scaleFactor: Double, isFromGuidedFinish: Boolean) -> Unit,
    onInspectPhoto: (imageFilename: String, title: String) -> Unit,
    onKeepScreenOnChange: (token: String, enabled: Boolean) -> Unit,
    onSubpageStateChange: (inDetail: Boolean, inGuided: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val openAiConfig by prefs.openAiConfigFlow.collectAsState()
    val scope = rememberCoroutineScope()
    val semantic = KitchenTheme.colors
    val config = LocalConfiguration.current
    val isWideScreen = config.screenWidthDp >= 640

    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<RecipeCategory?>(null) }
    var onlyQuick by remember { mutableStateOf(false) }
    var onlyFridgeMatched by remember { mutableStateOf(false) }
    var includeCollected by remember { mutableStateOf(false) }
    var shuffleSeed by remember { mutableIntStateOf(0) }

    // AI 大厨现查缓存
    var aiDishes by remember { mutableStateOf<List<ChefDishRecommendation>>(emptyList()) }
    var isQueryingAi by remember { mutableStateOf(false) }
    var aiErrorMessage by remember { mutableStateOf<String?>(null) }
    var activeAiJob by remember { mutableStateOf<Job?>(null) }

    // 内嵌详情与全屏跟做指引状态
    var selectedDish by remember { mutableStateOf<ChefDishRecommendation?>(null) }
    var guidedCookingRequest by remember { mutableStateOf<Pair<ChefDishRecommendation, Int>?>(null) }

    val inDetail = selectedDish != null
    val inGuided = guidedCookingRequest != null
    LaunchedEffect(inDetail, inGuided) {
        onSubpageStateChange(inDetail, inGuided)
    }

    DisposableEffect(Unit) {
        onDispose {
            activeAiJob?.cancel()
            onSubpageStateChange(false, false)
        }
    }

    val allPool = remember(aiDishes) { aiDishes + ChefRecommendedCatalog.all }
    val evaluatedAll = remember(allPool, uiState.ingredients, uiState.stockBatches, uiState.recipes, uiState.todayDate) {
        allPool.map { ChefRecommendedCatalog.evaluateMatch(it, uiState) }
    }
    val uncollectedCount = remember(evaluatedAll) { evaluatedAll.count { !it.isAlreadyCollected } }
    val trimmedQuery = searchText.trim()

    val filteredResults = remember(
        evaluatedAll,
        trimmedQuery,
        selectedCategory,
        onlyQuick,
        onlyFridgeMatched,
        includeCollected,
        shuffleSeed
    ) {
        filterAndRankChefDishes(
            items = evaluatedAll,
            query = trimmedQuery,
            selectedCategory = selectedCategory,
            onlyQuick = onlyQuick,
            onlyFridgeMatched = onlyFridgeMatched,
            includeCollected = includeCollected,
            shuffleSeed = shuffleSeed
        )
    }

    val shouldShowAiCard = remember(trimmedQuery, allPool) {
        if (trimmedQuery.length < 2) false
        else {
            val normQuery = ChefRecommendedCatalog.normalizeDishName(trimmedQuery)
            normQuery.isNotEmpty() && allPool.none { dish ->
                val names = (listOf(dish.name) + dish.aliases).map(ChefRecommendedCatalog::normalizeDishName)
                normQuery in names
            }
        }
    }

    // 1. 全屏大字跟做指引优先展示
    val activeGuided = guidedCookingRequest
    if (activeGuided != null) {
        ChefGuidedCookingOverlay(
            dish = activeGuided.first,
            initialServings = activeGuided.second,
            repository = repository,
            timerEngine = timerEngine,
            onKeepScreenOnChange = onKeepScreenOnChange,
            onFinishAndCook = { recipe, scale ->
                guidedCookingRequest = null
                onCookRecipe(recipe, scale, true)
            },
            onDismiss = { guidedCookingRequest = null }
        )
        return
    }

    // 2. 大厨菜品详情页
    val detailDish = selectedDish
    if (detailDish != null) {
        BackHandler { selectedDish = null }
        ChefDiscoveryDetailScreen(
            dish = detailDish,
            repository = repository,
            imageStorage = imageStorage,
            timerEngine = timerEngine,
            onBack = { selectedDish = null },
            onStartGuided = { servings ->
                guidedCookingRequest = detailDish to servings
            },
            onCookRecipe = { recipe, scale ->
                onCookRecipe(recipe, scale, false)
            },
            onInspectPhoto = onInspectPhoto
        )
        return
    }

    // 3. 发现页主网格列表
    val columns = if (isWideScreen) GridCells.Fixed(2) else GridCells.Fixed(1)

    LazyVerticalGrid(
        columns = columns,
        modifier = modifier
            .fillMaxSize()
            .background(semantic.groupedBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 搜索框
        item(span = { GridItemSpan(maxLineSpan) }, key = "search_bar") {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    aiErrorMessage = null
                },
                placeholder = { Text("搜家常菜名、食材或口味（如：土豆、快手、锅包肉）") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = {
                            searchText = ""
                            aiErrorMessage = null
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空搜索")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 横向筛选胶囊 + 含已收录开关
        item(span = { GridItemSpan(maxLineSpan) }, key = "filter_bar") {
            ChefDiscoveryFilterBar(
                uncollectedCount = uncollectedCount,
                totalCount = evaluatedAll.size,
                selectedCategory = selectedCategory,
                onlyQuick = onlyQuick,
                onlyFridgeMatched = onlyFridgeMatched,
                includeCollected = includeCollected,
                onResetAll = {
                    selectedCategory = null
                    onlyQuick = false
                    onlyFridgeMatched = false
                },
                onToggleQuick = { onlyQuick = !onlyQuick },
                onToggleFridge = { onlyFridgeMatched = !onlyFridgeMatched },
                onSelectCategory = { cat ->
                    selectedCategory = if (selectedCategory == cat) null else cat
                },
                onToggleIncludeCollected = { includeCollected = !includeCollected }
            )
        }

        // 统计与「换一批灵感」引导条
        item(span = { GridItemSpan(maxLineSpan) }, key = "guidance_banner") {
            val cookableCount = filteredResults.count { it.canCookNow }
            val urgentCount = filteredResults.count { it.urgentIngredients.isNotEmpty() }
            ChefGuidanceBanner(
                displayedCount = filteredResults.size,
                cookableCount = cookableCount,
                urgentMatchCount = urgentCount,
                includeCollected = includeCollected,
                onShuffle = { shuffleSeed += 1 }
            )
        }

        // 菜品列表或空态
        if (filteredResults.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "empty_state") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = semantic.cardSurface,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("🍳", fontSize = 44.sp)
                        Text(
                            text = if (trimmedQuery.isEmpty()) "当前筛选条件下暂无推荐菜" else "内置口碑库暂未找到「$trimmedQuery」",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (trimmedQuery.isEmpty()) {
                                "可重置筛选条件，或开启「含已收录」浏览全部 45 道口碑家常菜。"
                            } else {
                                "可换个食材词试试，或点击下方「AI 大厨现查」实时获取这道菜的做法。"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.secondaryText
                        )
                        if (selectedCategory != null || onlyQuick || onlyFridgeMatched || !includeCollected) {
                            FilledTonalButton(onClick = {
                                selectedCategory = null
                                onlyQuick = false
                                onlyFridgeMatched = false
                                includeCollected = true
                            }) {
                                Text("重置筛选条件")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredResults, key = { it.id }) { result ->
                ChefDishGridCard(
                    result = result,
                    onClick = { selectedDish = result.dish }
                )
            }
        }

        // 未命中时「✨ 让 AI 大厨现查」卡片
        if (shouldShowAiCard) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "ai_search_card") {
                val aiReady = aiCoordinator.isChefAiReady(uiState.visionSettings, openAiConfig)
                ChefAiSearchCard(
                    query = trimmedQuery,
                    isStoreEdition = aiCoordinator.isStoreEdition,
                    hasAiKey = aiReady,
                    isLoading = isQueryingAi,
                    errorMessage = aiErrorMessage,
                    onOpenAiSettings = onOpenAiSettings,
                    onRequestAi = {
                        if (isQueryingAi) return@ChefAiSearchCard
                        activeAiJob?.cancel()
                        aiErrorMessage = null
                        isQueryingAi = true
                        val fridgeNames = repository.stockSummaries().map { it.ingredient.name }
                        val settingsSnapshot = uiState.visionSettings
                        activeAiJob = scope.launch {
                            try {
                                val generated = aiCoordinator.generateChefDish(
                                    query = trimmedQuery,
                                    fridgeIngredientNames = fridgeNames,
                                    visionSettings = settingsSnapshot
                                )
                                isQueryingAi = false
                                aiErrorMessage = null
                                val normNew = ChefRecommendedCatalog.normalizeDishName(generated.name)
                                aiDishes = listOf(generated) + aiDishes.filterNot {
                                    ChefRecommendedCatalog.normalizeDishName(it.name) == normNew
                                }
                                repository.showToast("✨ AI 大厨已为你查好「${generated.name}」的做法")
                            } catch (e: ChefDishAIException) {
                                isQueryingAi = false
                                aiErrorMessage = e.message
                            } catch (e: Exception) {
                                isQueryingAi = false
                                aiErrorMessage = e.message ?: "AI 现查暂时失败，请稍后重试"
                            }
                        }
                    }
                )
            }
        }
    }
}

// MARK: - 大厨推荐菜品详情页

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChefDiscoveryDetailScreen(
    dish: ChefDishRecommendation,
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    timerEngine: KitchenTimerEngine,
    onBack: () -> Unit,
    onStartGuided: (currentServings: Int) -> Unit,
    onCookRecipe: (recipe: Recipe, scaleFactor: Double) -> Unit,
    onInspectPhoto: (imageFilename: String, title: String) -> Unit
) {
    val uiState by repository.state.collectAsState()
    val semantic = KitchenTheme.colors
    val matchResult = remember(dish, uiState.ingredients, uiState.stockBatches, uiState.recipes, uiState.todayDate) {
        ChefRecommendedCatalog.evaluateMatch(dish, uiState)
    }

    val baseServings = maxOf(1, dish.servings)
    var currentServings by remember(dish.id) { mutableIntStateOf(baseServings.coerceIn(1, 12)) }
    val scaleFactor = currentServings.toDouble() / baseServings.toDouble()
    var completedSteps by remember(dish.id) { mutableStateOf<Set<Int>>(emptySet()) }

    val missingCountAtScale = matchResult.requiredStatuses.count { !it.isSatisfied(scaleFactor) }

    Scaffold(
        containerColor = semantic.groupedBackground,
        topBar = {
            TopAppBar(
                title = { Text(dish.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    val timers by timerEngine.timers.collectAsState()
                    IconButton(onClick = { timerEngine.showingSheet.value = true }) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = "厨房计时器",
                                tint = if (timers.isNotEmpty()) semantic.warmOrange else MaterialTheme.colorScheme.onSurface
                            )
                            if (timers.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(semantic.warmOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = timers.size.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero 渐变封面卡
            item(key = "hero") {
                val startColor = Color(dish.theme.gradientStartHex)
                val endColor = Color(dish.theme.gradientEndHex)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(startColor, endColor)))
                        .padding(20.dp)
                ) {
                    Text(
                        text = dish.emoji,
                        fontSize = 72.sp,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.76f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            HeroPill(text = dish.popularityTag, bg = Color.Black.copy(alpha = 0.28f))
                            if (matchResult.isAlreadyCollected) {
                                HeroPill(text = "已在我的菜谱", bg = semantic.freshGreen.copy(alpha = 0.90f))
                            }
                            if (matchResult.urgentIngredients.isNotEmpty()) {
                                HeroPill(text = "🔥 可消临期菜", bg = semantic.warmOrange.copy(alpha = 0.92f))
                            }
                        }
                        Text(
                            text = dish.name,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = dish.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.94f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            HeroPill(text = dish.category.rawValue, bg = Color.White.copy(alpha = 0.22f))
                            HeroPill(text = dish.difficulty, bg = Color.White.copy(alpha = 0.22f))
                            HeroPill(text = "${dish.cookMinutes}分钟", bg = Color.White.copy(alpha = 0.22f))
                            HeroPill(text = "${currentServings}人份", bg = Color.White.copy(alpha = 0.22f))
                        }
                    }
                }
            }

            // 2. 核心操作按钮区（开始跟做指引 / 🔥 就做这道 / 收入我的菜谱 / 缺料加清单）
            item(key = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd))
                                )
                                .clickable { onStartGuided(currentServings) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                                Text("开始跟做指引", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF24B864), Color(0xFF148A49)))
                                )
                                .clickable {
                                    val imported = ChefRecommendedCatalog.importDishToMyRecipes(dish, repository)
                                    onCookRecipe(imported, scaleFactor)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text("就做这道", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ChefRecommendedCatalog.importDishToMyRecipes(dish, repository)
                                repository.showToast("已将「${dish.name}」收入我的菜谱")
                            },
                            enabled = !matchResult.isAlreadyCollected,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (matchResult.isAlreadyCollected) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(if (matchResult.isAlreadyCollected) "已在我的菜谱" else "收入我的菜谱", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val added = ChefRecommendedCatalog.addMissingToShoppingList(dish, repository, scaleFactor)
                                if (added > 0) {
                                    repository.showToast("已将 $added 样缺少的主料加入买菜清单")
                                } else {
                                    repository.showToast("「${dish.name}」所需主料冰箱里都齐全啦")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (missingCountAtScale > 0) "缺料加清单($missingCountAtScale)" else "主料已齐全",
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 3. 1~12 人份换算器 + 所需主料冰箱实时对照卡
            item(key = "main_ingredients") {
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
                            Text("所需主料 · 冰箱实时对照", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (missingCountAtScale == 0) "✅ 全部齐全" else "🟠 缺 $missingCountAtScale 样",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (missingCountAtScale == 0) semantic.freshGreen else semantic.warmOrange
                            )
                        }

                        ServingsScalerBar(
                            currentServings = currentServings,
                            baseServings = baseServings,
                            onChange = { currentServings = it }
                        )

                        if (matchResult.mainStatuses.isEmpty()) {
                            Text(
                                text = "本菜无需生鲜主料，用常备调料即可制作。",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText
                            )
                        } else {
                            matchResult.mainStatuses.forEachIndexed { idx, status ->
                                ChefMainIngredientRow(
                                    status = status,
                                    scaleFactor = scaleFactor,
                                    imageStorage = imageStorage,
                                    onInspectPhoto = onInspectPhoto
                                )
                                if (idx < matchResult.mainStatuses.lastIndex) {
                                    HorizontalDivider(color = semantic.cardBorder)
                                }
                            }
                        }
                    }
                }
            }

            // 4. 独立调料分组卡
            if (dish.seasonings.isNotEmpty()) {
                item(key = "seasonings") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = semantic.cardSurface,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🧂 所需调料用量", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("常备不扣库存", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                            }
                            val chunked = dish.seasonings.chunked(2)
                            chunked.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { spec ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = semantic.subtleFill,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(spec.emoji, fontSize = 18.sp)
                                                Column {
                                                    Text(spec.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    Text(
                                                        text = spec.formattedAmount(scaleFactor) + if (spec.isOptional) "（可选）" else "",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = semantic.secondaryText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. 分步做法 + 自动步骤倒计时胶囊
            item(key = "steps") {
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
                            Text("做法步骤（点击打勾跟做）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (completedSteps.isNotEmpty()) {
                                TextButton(onClick = { completedSteps = emptySet() }) {
                                    Text("重置进度", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        dish.steps.forEachIndexed { idx, step ->
                            val isDone = idx in completedSteps
                            val durations = remember(step) { StepDurationParser.parse(step) }
                            StepWithTimersItem(
                                index = idx,
                                step = step,
                                isDone = isDone,
                                durations = durations,
                                accentColor = semantic.warmOrange,
                                onToggleDone = {
                                    completedSteps = if (isDone) completedSteps - idx else completedSteps + idx
                                },
                                onStartDuration = { duration ->
                                    val title = "${dish.name} · 第${idx + 1}步(${duration.label})"
                                    timerEngine.startTimer(title = title, seconds = duration.seconds)
                                    repository.showToast("⏱ 已开始「${duration.label}」厨房倒计时，并同步超级岛")
                                }
                            )
                            if (idx < dish.steps.lastIndex) {
                                HorizontalDivider(color = semantic.cardBorder)
                            }
                        }
                    }
                }
            }

            // 6. 大厨秘诀卡片
            if (dish.chefTips.isNotBlank()) {
                item(key = "chef_tips") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = semantic.warmOrange.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, semantic.warmOrange.copy(alpha = 0.25f)),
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
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = semantic.warmOrange)
                                Text("大厨秘诀 · 避坑指南", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = semantic.warmOrange)
                            }
                            Text(dish.chefTips, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 全屏沉浸式大厨跟做指引（自动防息屏 + 横竖屏自适应 + 备料打勾 + 实时多路计时）

@Composable
fun ChefGuidedCookingOverlay(
    dish: ChefDishRecommendation,
    initialServings: Int,
    repository: KitchenRepository,
    timerEngine: KitchenTimerEngine,
    onKeepScreenOnChange: (token: String, enabled: Boolean) -> Unit,
    onFinishAndCook: (recipe: Recipe, scaleFactor: Double) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    // 自动持有防息屏令牌，离开立即释放
    DisposableEffect(Unit) {
        onKeepScreenOnChange("chefGuidedCooking", true)
        onDispose { onKeepScreenOnChange("chefGuidedCooking", false) }
    }

    val uiState by repository.state.collectAsState()
    val timers by timerEngine.timers.collectAsState()
    val semantic = KitchenTheme.colors
    val config = LocalConfiguration.current
    val isLandscapeWide = config.orientation == Configuration.ORIENTATION_LANDSCAPE || config.screenWidthDp >= 700

    val baseServings = maxOf(1, dish.servings)
    var currentServings by remember(dish.id) { mutableIntStateOf(initialServings.coerceIn(1, 12)) }
    val scaleFactor = currentServings.toDouble() / baseServings.toDouble()

    var currentStepIndex by remember(dish.id) { mutableIntStateOf(0) }
    var isExtraLargeFont by remember { mutableStateOf(true) }
    var checkedSpecIds by remember(dish.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showCompactIngredients by remember { mutableStateOf(false) }
    var showChefTips by remember { mutableStateOf(false) }
    var showTimerTray by remember { mutableStateOf(false) }
    var localBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(localBanner) {
        if (localBanner != null) {
            delay(2200L)
            localBanner = null
        }
    }

    val matchResult = remember(dish, uiState.ingredients, uiState.stockBatches, uiState.recipes, uiState.todayDate) {
        ChefRecommendedCatalog.evaluateMatch(dish, uiState)
    }

    val hasSteps = dish.steps.isNotEmpty()
    val safeStepIdx = if (hasSteps) currentStepIndex.coerceIn(0, dish.steps.lastIndex) else 0
    val isLastStep = !hasSteps || safeStepIdx >= dish.steps.lastIndex
    val totalCheckable = dish.mainIngredients.size + dish.seasonings.size
    val hasFinishedTimer = timers.any { it.isFinished }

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
                    // 左 36% 常驻备料打勾面板
                    ChefGuidedIngredientsPane(
                        matchResult = matchResult,
                        seasonings = dish.seasonings,
                        currentServings = currentServings,
                        baseServings = baseServings,
                        scaleFactor = scaleFactor,
                        checkedSpecIds = checkedSpecIds,
                        onServingsChange = { currentServings = it },
                        onToggleSpec = { specId ->
                            checkedSpecIds = if (specId in checkedSpecIds) checkedSpecIds - specId else checkedSpecIds + specId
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
                        ChefGuidedTopBar(
                            dish = dish,
                            safeStepIdx = safeStepIdx,
                            isLandscapeWide = true,
                            checkedCount = checkedSpecIds.size,
                            totalCheckable = totalCheckable,
                            showCompactIngredients = showCompactIngredients,
                            isExtraLargeFont = isExtraLargeFont,
                            timers = timers,
                            showTimerTray = showTimerTray,
                            onToggleCompactIngredients = { showCompactIngredients = !showCompactIngredients },
                            onToggleFont = { isExtraLargeFont = !isExtraLargeFont },
                            onToggleTimerTray = { showTimerTray = !showTimerTray },
                            onDismiss = onDismiss
                        )
                        ChefGuidedStageBody(
                            dish = dish,
                            safeStepIdx = safeStepIdx,
                            isExtraLargeFont = isExtraLargeFont,
                            showChefTips = showChefTips,
                            timers = timers,
                            showTimerTray = showTimerTray || hasFinishedTimer,
                            onSelectStep = { currentStepIndex = it },
                            onToggleTips = { showChefTips = !showChefTips },
                            onStartTimer = { title, sec, toast ->
                                timerEngine.startTimer(title, sec)
                                localBanner = toast
                            },
                            onOpenTimerSheet = { timerEngine.showingSheet.value = true },
                            onTogglePauseTimer = { timerEngine.togglePause(it) },
                            onAddOneMinTimer = { timerEngine.addOneMinute(it) },
                            onDismissTimer = { timerEngine.dismissTimer(it) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        ChefGuidedBottomBar(
                            hasSteps = hasSteps,
                            safeStepIdx = safeStepIdx,
                            isLastStep = isLastStep,
                            onPrev = { if (safeStepIdx > 0) currentStepIndex = safeStepIdx - 1 },
                            onNext = { if (hasSteps) currentStepIndex = minOf(dish.steps.lastIndex, safeStepIdx + 1) },
                            onFinish = {
                                val recipe = ChefRecommendedCatalog.importDishToMyRecipes(dish, repository)
                                onFinishAndCook(recipe, scaleFactor)
                            }
                        )
                    }
                }
            } else {
                // 竖屏单手布局
                Column(modifier = Modifier.fillMaxSize()) {
                    ChefGuidedTopBar(
                        dish = dish,
                        safeStepIdx = safeStepIdx,
                        isLandscapeWide = false,
                        checkedCount = checkedSpecIds.size,
                        totalCheckable = totalCheckable,
                        showCompactIngredients = showCompactIngredients,
                        isExtraLargeFont = isExtraLargeFont,
                        timers = timers,
                        showTimerTray = showTimerTray,
                        onToggleCompactIngredients = { showCompactIngredients = !showCompactIngredients },
                        onToggleFont = { isExtraLargeFont = !isExtraLargeFont },
                        onToggleTimerTray = { showTimerTray = !showTimerTray },
                        onDismiss = onDismiss
                    )

                    AnimatedVisibility(visible = showCompactIngredients) {
                        Column {
                            ChefGuidedIngredientsPane(
                                matchResult = matchResult,
                                seasonings = dish.seasonings,
                                currentServings = currentServings,
                                baseServings = baseServings,
                                scaleFactor = scaleFactor,
                                checkedSpecIds = checkedSpecIds,
                                onServingsChange = { currentServings = it },
                                onToggleSpec = { specId ->
                                    checkedSpecIds = if (specId in checkedSpecIds) checkedSpecIds - specId else checkedSpecIds + specId
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .background(semantic.cardSurface)
                            )
                            HorizontalDivider(color = semantic.cardBorder)
                        }
                    }

                    ChefGuidedStageBody(
                        dish = dish,
                        safeStepIdx = safeStepIdx,
                        isExtraLargeFont = isExtraLargeFont,
                        showChefTips = showChefTips,
                        timers = timers,
                        showTimerTray = showTimerTray || hasFinishedTimer,
                        onSelectStep = { currentStepIndex = it },
                        onToggleTips = { showChefTips = !showChefTips },
                        onStartTimer = { title, sec, toast ->
                            timerEngine.startTimer(title, sec)
                            localBanner = toast
                        },
                        onOpenTimerSheet = { timerEngine.showingSheet.value = true },
                        onTogglePauseTimer = { timerEngine.togglePause(it) },
                        onAddOneMinTimer = { timerEngine.addOneMinute(it) },
                        onDismissTimer = { timerEngine.dismissTimer(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    ChefGuidedBottomBar(
                        hasSteps = hasSteps,
                        safeStepIdx = safeStepIdx,
                        isLastStep = isLastStep,
                        onPrev = { if (safeStepIdx > 0) currentStepIndex = safeStepIdx - 1 },
                        onNext = { if (hasSteps) currentStepIndex = minOf(dish.steps.lastIndex, safeStepIdx + 1) },
                        onFinish = {
                            val recipe = ChefRecommendedCatalog.importDishToMyRecipes(dish, repository)
                            onFinishAndCook(recipe, scaleFactor)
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

// MARK: - 发现页筛选与卡片子组件

@Composable
private fun ChefDiscoveryFilterBar(
    uncollectedCount: Int,
    totalCount: Int,
    selectedCategory: RecipeCategory?,
    onlyQuick: Boolean,
    onlyFridgeMatched: Boolean,
    includeCollected: Boolean,
    onResetAll: () -> Unit,
    onToggleQuick: () -> Unit,
    onToggleFridge: () -> Unit,
    onSelectCategory: (RecipeCategory) -> Unit,
    onToggleIncludeCollected: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val isAll = selectedCategory == null && !onlyQuick && !onlyFridgeMatched

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterPillChip(
            label = if (includeCollected) "全部 ($totalCount)" else "全部未收录 ($uncollectedCount)",
            selected = isAll,
            accent = semantic.warmOrange,
            onClick = onResetAll
        )
        FilterPillChip(
            label = "⚡ 15分钟快手",
            selected = onlyQuick,
            accent = semantic.warmOrange,
            onClick = onToggleQuick
        )
        FilterPillChip(
            label = "🧊 冰箱最搭",
            selected = onlyFridgeMatched,
            accent = semantic.tealAccent,
            onClick = onToggleFridge
        )
        RecipeCategory.entries.forEach { cat ->
            FilterPillChip(
                label = cat.rawValue,
                selected = selectedCategory == cat,
                accent = semantic.sakuraPink,
                onClick = { onSelectCategory(cat) }
            )
        }
        FilterPillChip(
            label = if (includeCollected) "☑ 含已收录" else "☐ 含已收录",
            selected = includeCollected,
            accent = semantic.freshGreen,
            onClick = onToggleIncludeCollected
        )
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else semantic.cardSurface,
        border = if (selected) null else BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ChefGuidanceBanner(
    displayedCount: Int,
    cookableCount: Int,
    urgentMatchCount: Int,
    includeCollected: Boolean,
    onShuffle: () -> Unit
) {
    val semantic = KitchenTheme.colors
    // 精简为单行状态条，去掉外框大卡片释放首屏视野
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val headline = buildString {
                append(if (includeCollected) "共 $displayedCount 道家常菜" else "未收录好菜 $displayedCount 道")
                if (cookableCount > 0) append(" · 现能做 $cookableCount")
                if (urgentMatchCount > 0) append(" · 消临期 $urgentMatchCount")
            }
            Text(
                text = headline,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = semantic.warmOrange.copy(alpha = 0.12f),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onShuffle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(14.dp))
                Text("换一批", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = semantic.warmOrange)
            }
        }
    }
}

@Composable
private fun ChefDishGridCard(
    result: ChefDishMatchResult,
    onClick: () -> Unit
) {
    val dish = result.dish
    val semantic = KitchenTheme.colors
    val startColor = Color(dish.theme.gradientStartHex)
    val endColor = Color(dish.theme.gradientEndHex)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = semantic.cardSurface,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(startColor, endColor)))
                    .padding(11.dp)
            ) {
                Text(
                    text = dish.emoji,
                    fontSize = 54.sp,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroPill(text = dish.popularityTag, bg = Color.Black.copy(alpha = 0.30f))
                        if (result.isAlreadyCollected) {
                            HeroPill(text = "已收录", bg = semantic.freshGreen.copy(alpha = 0.90f))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroPill(text = "⏱ ${dish.cookMinutes}分钟", bg = Color.White.copy(alpha = 0.24f))
                        HeroPill(text = dish.difficulty, bg = Color.White.copy(alpha = 0.24f))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(999.dp), color = semantic.subtleFill) {
                        Text(
                            text = dish.category.rawValue,
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.secondaryText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = dish.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeColor = when {
                    result.canCookNow -> semantic.freshGreen
                    result.inStockRequiredCount > 0 -> semantic.tealAccent
                    else -> semantic.secondaryText
                }
                Text(
                    text = result.statusBadgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val firstUrgent = result.urgentIngredients.firstOrNull()
                if (firstUrgent != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = semantic.warmOrange.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "🔥 消临期:${firstUrgent.spec.name}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.warmOrange,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Text(
                        text = "查看做法 ›",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = semantic.warmOrange
                    )
                }
            }
        }
    }
}

@Composable
private fun ChefAiSearchCard(
    query: String,
    isStoreEdition: Boolean,
    hasAiKey: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onOpenAiSettings: () -> Unit,
    onRequestAi: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = semantic.cardSurface,
        border = BorderStroke(1.dp, semantic.purpleAccent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(semantic.purpleAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = semantic.purpleAccent)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "✨ AI 大厨现查《$query》",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            hasAiKey -> "实时生成主料用量、带倒计时步骤与大厨避坑秘诀，查完可直接跟做"
                            isStoreEdition -> "支持配置国内兼容 OpenAI 接口的 API Key（可选），解锁任意家常菜现查"
                            else -> "尚未配置 Gemini API Key，可前往设置开启 AI 大厨现查"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText
                    )
                }
            }
            if (hasAiKey) {
                Button(
                    onClick = onRequestAi,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.purpleAccent)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("大厨正在整理菜谱…", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("现查这道菜", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onOpenAiSettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text(
                        text = if (isStoreEdition) "前往配置 AI 扩展接口" else "前往配置 Gemini Key",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = "⚠️ $errorMessage",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.coralRed
                )
            }
        }
    }
}

// MARK: - 详情页 & 跟做页共享辅助子组件

@Composable
private fun HeroPill(text: String, bg: Color) {
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun ServingsScalerBar(
    currentServings: Int,
    baseServings: Int,
    onChange: (Int) -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = semantic.subtleFill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("份量换算", style = MaterialTheme.typography.labelLarge, color = semantic.secondaryText)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (currentServings != baseServings) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = semantic.warmOrange.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onChange(baseServings) }
                    ) {
                        Text(
                            text = "复位 ${baseServings}人",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.warmOrange,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { if (currentServings > 1) onChange(currentServings - 1) },
                    enabled = currentServings > 1,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Rounded.RemoveCircle,
                        contentDescription = "减少份量",
                        tint = if (currentServings > 1) semantic.warmOrange else semantic.secondaryText.copy(alpha = 0.4f)
                    )
                }
                Text(
                    text = "${currentServings} 人份",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = { if (currentServings < 12) onChange(currentServings + 1) },
                    enabled = currentServings < 12,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Rounded.AddCircle,
                        contentDescription = "增加份量",
                        tint = if (currentServings < 12) semantic.freshGreen else semantic.secondaryText.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChefMainIngredientRow(
    status: ChefDishMatchResult.IngredientStatus,
    scaleFactor: Double,
    imageStorage: ImageStorage,
    onInspectPhoto: (String, String) -> Unit
) {
    val semantic = KitchenTheme.colors
    val satisfied = status.isSatisfied(scaleFactor)
    val availText = QuantityFormatter.format(status.availableQuantity)
    val matched = status.matchedIngredient
    val imageFile = remember(matched?.imageFilename) {
        matched?.imageFilename?.let { imageStorage.getImageFile(it) }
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
                .background(Color(status.spec.category.colorHex).copy(alpha = 0.14f))
                .then(
                    if (imageFile != null && matched?.imageFilename != null) {
                        Modifier.clickable { onInspectPhoto(matched.imageFilename, matched.name) }
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (imageFile != null) {
                AsyncImage(
                    model = imageFile,
                    contentDescription = status.spec.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(status.spec.emoji, fontSize = 22.sp)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(status.spec.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (status.spec.isOptional) {
                    Surface(shape = RoundedCornerShape(999.dp), color = semantic.subtleFill) {
                        Text(
                            "可选",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.secondaryText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                if (status.isUrgentStock && status.earliestDaysRemaining != null) {
                    val d = status.earliestDaysRemaining
                    Surface(shape = RoundedCornerShape(999.dp), color = semantic.warmOrange.copy(alpha = 0.14f)) {
                        Text(
                            text = if (d == 0) "🔥 今天到期" else "🔥 剩${d}天",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.warmOrange,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = if (status.availableQuantity > 0.0001) {
                    "冰箱可用：$availText ${status.effectiveUnit}"
                } else {
                    "冰箱暂无库存"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (satisfied || status.spec.isOptional) semantic.secondaryText else semantic.warmOrange
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "需 ${status.formattedEffectiveAmount(scaleFactor)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    satisfied -> "齐全 ✅"
                    status.spec.isOptional -> "可选配料"
                    else -> "缺料 🟠"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = when {
                    satisfied -> semantic.freshGreen
                    status.spec.isOptional -> semantic.secondaryText
                    else -> semantic.warmOrange
                }
            )
        }
    }
}

@Composable
internal fun StepWithTimersItem(
    index: Int,
    step: String,
    isDone: Boolean,
    durations: List<ParsedStepDuration>,
    accentColor: Color,
    onToggleDone: () -> Unit,
    onStartDuration: (ParsedStepDuration) -> Unit
) {
    val semantic = KitchenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleDone)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isDone) semantic.freshGreen else accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }
            Text(
                text = step,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                color = if (isDone) semantic.secondaryText else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        if (durations.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                durations.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = semantic.warmOrange.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, semantic.warmOrange.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onStartDuration(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(15.dp))
                            Text(
                                text = "计时 ${item.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantic.warmOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 跟做指引内部组件

@Composable
private fun ChefGuidedTopBar(
    dish: ChefDishRecommendation,
    safeStepIdx: Int,
    isLandscapeWide: Boolean,
    checkedCount: Int,
    totalCheckable: Int,
    showCompactIngredients: Boolean,
    isExtraLargeFont: Boolean,
    timers: List<KitchenTimer>,
    showTimerTray: Boolean,
    onToggleCompactIngredients: () -> Unit,
    onToggleFont: () -> Unit,
    onToggleTimerTray: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val stepCount = dish.steps.size
    val progress = if (stepCount > 0) (safeStepIdx + 1f) / stepCount.toFloat() else 1f
    val hasFinished = timers.any { it.isFinished }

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
                    Text(dish.emoji, fontSize = 20.sp)
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (stepCount > 0) "第 ${safeStepIdx + 1} / $stepCount 步 · 防息屏常亮中" else "自由掌勺模式 · 防息屏常亮中",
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
                            text = "$checkedCount/$totalCheckable",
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
                    hasFinished -> semantic.coralRed.copy(alpha = 0.18f)
                    timers.isNotEmpty() || showTimerTray -> semantic.warmOrange.copy(alpha = 0.16f)
                    else -> semantic.cardSurface
                },
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleTimerTray)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "计时条",
                        tint = if (hasFinished) semantic.coralRed else if (timers.isNotEmpty()) semantic.warmOrange else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    if (timers.isNotEmpty()) {
                        Text(
                            text = "${timers.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasFinished) semantic.coralRed else semantic.warmOrange
                        )
                    }
                }
            }

            IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "关闭跟做")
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
private fun ChefGuidedIngredientsPane(
    matchResult: ChefDishMatchResult,
    seasonings: List<ChefIngredientSpec>,
    currentServings: Int,
    baseServings: Int,
    scaleFactor: Double,
    checkedSpecIds: Set<String>,
    onServingsChange: (Int) -> Unit,
    onToggleSpec: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KitchenTheme.colors
    Column(
        modifier = modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
            if (matchResult.mainStatuses.isNotEmpty()) {
                Text("生鲜主料", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                matchResult.mainStatuses.forEach { st ->
                    val checked = st.id in checkedSpecIds
                    GuidedCheckItemRow(
                        emoji = st.spec.emoji,
                        name = st.spec.name,
                        amountText = st.formattedEffectiveAmount(scaleFactor),
                        subText = if (st.availableQuantity > 0.0001) {
                            "冰箱 ${QuantityFormatter.format(st.availableQuantity)}${st.effectiveUnit}"
                        } else "暂无库存",
                        isChecked = checked,
                        onClick = { onToggleSpec(st.id) }
                    )
                }
            }
            if (seasonings.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("常备调料", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                seasonings.forEach { spec ->
                    val checked = spec.id in checkedSpecIds
                    GuidedCheckItemRow(
                        emoji = spec.emoji,
                        name = spec.name,
                        amountText = spec.formattedAmount(scaleFactor),
                        subText = if (spec.isOptional) "可选调料" else "常备调料",
                        isChecked = checked,
                        onClick = { onToggleSpec(spec.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedCheckItemRow(
    emoji: String,
    name: String,
    amountText: String,
    subText: String,
    isChecked: Boolean,
    onClick: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isChecked) semantic.freshGreen.copy(alpha = 0.11f) else semantic.groupedBackground,
        border = BorderStroke(1.dp, if (isChecked) semantic.freshGreen.copy(alpha = 0.35f) else semantic.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isChecked) semantic.freshGreen else semantic.secondaryText,
                modifier = Modifier.size(22.dp)
            )
            Text(emoji, fontSize = 20.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isChecked) semantic.secondaryText else MaterialTheme.colorScheme.onSurface
                )
                Text(subText, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isChecked) semantic.secondaryText else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ChefGuidedStageBody(
    dish: ChefDishRecommendation,
    safeStepIdx: Int,
    isExtraLargeFont: Boolean,
    showChefTips: Boolean,
    timers: List<KitchenTimer>,
    showTimerTray: Boolean,
    onSelectStep: (Int) -> Unit,
    onToggleTips: () -> Unit,
    onStartTimer: (title: String, seconds: Int, toast: String) -> Unit,
    onOpenTimerSheet: () -> Unit,
    onTogglePauseTimer: (String) -> Unit,
    onAddOneMinTimer: (String) -> Unit,
    onDismissTimer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KitchenTheme.colors
    val hasSteps = dish.steps.isNotEmpty()
    val currentStep = if (hasSteps) dish.steps[safeStepIdx] else "对照备料清单自由掌控火候翻炒出锅。"
    val parsedDurations = remember(currentStep) { if (hasSteps) StepDurationParser.parse(currentStep) else emptyList() }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 活跃计时器快捷条
        if (showTimerTray && timers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                timers.forEach { timer ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (timer.isFinished) semantic.coralRed.copy(alpha = 0.14f) else semantic.cardSurface,
                        border = BorderStroke(
                            1.dp,
                            if (timer.isFinished) semantic.coralRed else semantic.warmOrange.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(timer.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (timer.isFinished) "⏰ 到点啦！" else if (timer.isPaused) "已暂停 ${timer.formattedRemaining}" else timer.formattedRemaining,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (timer.isFinished) semantic.coralRed else semantic.warmOrange
                                )
                            }
                            if (!timer.isFinished) {
                                IconButton(onClick = { onTogglePauseTimer(timer.id) }) {
                                    Icon(
                                        imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = "暂停或继续"
                                    )
                                }
                            }
                            TextButton(onClick = { onAddOneMinTimer(timer.id) }) {
                                Text("+1分", fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onDismissTimer(timer.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "关闭计时")
                            }
                        }
                    }
                }
            }
        }

        // 步骤序号导航胶囊
        if (hasSteps) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dish.steps.indices.forEach { idx ->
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
        }

        // 超大字步骤主卡
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardSurface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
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
                            text = if (hasSteps) "STEP ${safeStepIdx + 1}" else "大厨指引",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    if (dish.chefTips.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.warmOrange.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleTips)
                        ) {
                            Text(
                                text = if (showChefTips) "收起大厨秘诀" else "💡 大厨秘诀",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantic.warmOrange,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Text(
                    text = currentStep,
                    fontSize = if (isExtraLargeFont) 28.sp else 21.sp,
                    lineHeight = if (isExtraLargeFont) 40.sp else 30.sp,
                    fontWeight = FontWeight.Bold
                )

                AnimatedVisibility(visible = showChefTips && dish.chefTips.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.warmOrange.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "💡 ${dish.chefTips}",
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
                                        "${dish.name} · 第${safeStepIdx + 1}步(${item.label})",
                                        item.seconds,
                                        "⏱ 已开启 ${item.label} 倒计时"
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color.White)
                                Column {
                                    Text("开始计时 · ${item.label}", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("来自「${item.matchedText}」", color = Color.White.copy(alpha = 0.86f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 快捷预设倒计时条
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
                            onStartTimer("${dish.name} · $label", sec, "⏱ 已开启 $label 快捷计时")
                        }
                ) {
                    Text(
                        text = "+ $label",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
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
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(15.dp))
                    Text("自定义计时", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = semantic.warmOrange)
                }
            }
        }
    }
}

@Composable
private fun ChefGuidedBottomBar(
    hasSteps: Boolean,
    safeStepIdx: Int,
    isLastStep: Boolean,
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
                            .height(62.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                        Text("上一步", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                if (isLastStep) {
                    Box(
                        modifier = Modifier
                            .weight(if (hasSteps) 0.60f else 1f)
                            .height(62.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF22B862), Color(0xFF108A47))))
                            .clickable(onClick = onFinish),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✅ 我做好了 · 收入菜谱并扣库存",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(0.60f)
                            .height(62.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd)))
                            .clickable(onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("下一步", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 发现页筛选与确定性灵感排序算法

private fun filterAndRankChefDishes(
    items: List<ChefDishMatchResult>,
    query: String,
    selectedCategory: RecipeCategory?,
    onlyQuick: Boolean,
    onlyFridgeMatched: Boolean,
    includeCollected: Boolean,
    shuffleSeed: Int
): List<ChefDishMatchResult> {
    val expandedTokens = if (query.isEmpty()) emptyList() else VegetableShelfLifeCatalog.expandedCanonicalTokens(query)

    val matched = items.filter { result ->
        if (!includeCollected && result.isAlreadyCollected) return@filter false
        if (onlyQuick && result.dish.cookMinutes > 15) return@filter false
        if (onlyFridgeMatched && result.inStockRequiredCount == 0) return@filter false
        if (selectedCategory != null && result.dish.category != selectedCategory) return@filter false
        if (query.isNotEmpty()) {
            return@filter matchesDishSearch(result.dish, query, expandedTokens)
        }
        true
    }

    return matched.sortedWith { lhs, rhs ->
        if (lhs.dish.isAIGenerated != rhs.dish.isAIGenerated) {
            return@sortedWith if (lhs.dish.isAIGenerated) -1 else 1
        }
        if (shuffleSeed == 0) {
            val scoreDiff = rhs.fridgePriorityScore.compareTo(lhs.fridgePriorityScore)
            if (scoreDiff != 0) return@sortedWith scoreDiff
            val timeDiff = lhs.dish.cookMinutes.compareTo(rhs.dish.cookMinutes)
            if (timeDiff != 0) return@sortedWith timeDiff
            lhs.dish.id.compareTo(rhs.dish.id)
        } else {
            val lTier = inspirationTier(lhs)
            val rTier = inspirationTier(rhs)
            if (lTier != rTier) return@sortedWith rTier.compareTo(lTier)
            deterministicHash(lhs.dish.id, shuffleSeed).compareTo(deterministicHash(rhs.dish.id, shuffleSeed))
        }
    }
}

private fun matchesDishSearch(
    dish: ChefDishRecommendation,
    query: String,
    expandedTokens: List<String>
): Boolean {
    if (dish.name.contains(query, ignoreCase = true) ||
        dish.summary.contains(query, ignoreCase = true) ||
        dish.popularityTag.contains(query, ignoreCase = true) ||
        dish.difficulty.contains(query, ignoreCase = true) ||
        dish.category.rawValue.contains(query, ignoreCase = true) ||
        dish.aliases.any { it.contains(query, ignoreCase = true) }
    ) {
        return true
    }
    return dish.ingredients.any { spec ->
        spec.name.contains(query, ignoreCase = true) ||
            expandedTokens.any { token -> spec.name.contains(token, ignoreCase = true) }
    }
}

private fun inspirationTier(result: ChefDishMatchResult): Int = when {
    result.canCookNow && result.urgentIngredients.isNotEmpty() -> 4
    result.canCookNow -> 3
    result.urgentIngredients.isNotEmpty() || result.inStockRequiredCount >= 2 -> 2
    result.inStockRequiredCount >= 1 -> 1
    else -> 0
}

private fun deterministicHash(id: String, seed: Int): ULong {
    val seedMix = seed.toLong().toULong() * 2654435761uL
    var hash = 14695981039346656037uL xor seedMix
    for (b in id.encodeToByteArray()) {
        hash = hash xor b.toUByte().toULong()
        hash *= 1099511628211uL
    }
    return hash
}
