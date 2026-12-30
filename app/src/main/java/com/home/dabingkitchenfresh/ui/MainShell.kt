package com.home.dabingkitchenfresh.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.home.dabingkitchenfresh.AppContainer
import com.home.dabingkitchenfresh.BuildConfig
import com.home.dabingkitchenfresh.data.ActiveRoute
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeCategory
import com.home.dabingkitchenfresh.model.RecipeIngredient
import com.home.dabingkitchenfresh.model.RecipeTheme
import com.home.dabingkitchenfresh.ui.components.CookConfirmDialog
import com.home.dabingkitchenfresh.ui.components.FloatingTimerDock
import com.home.dabingkitchenfresh.ui.components.FullScreenImageDialog
import com.home.dabingkitchenfresh.ui.components.KitchenTimerSheet
import com.home.dabingkitchenfresh.ui.components.PreviewPhotoItem
import com.home.dabingkitchenfresh.ui.components.ToastUndoBanner
import com.home.dabingkitchenfresh.ui.rig.CookingCelebrationOverlay
import com.home.dabingkitchenfresh.ui.rig.LaunchSplashOverlay
import com.home.dabingkitchenfresh.ui.screens.AddStockSheet
import com.home.dabingkitchenfresh.ui.screens.CameraVegetableScannerSheet
import com.home.dabingkitchenfresh.ui.screens.ChefDiscoveryScreen
import com.home.dabingkitchenfresh.ui.screens.CookingHistoryScreen
import com.home.dabingkitchenfresh.ui.screens.CookingModeScreen
import com.home.dabingkitchenfresh.ui.screens.DailyReminderPopupDialog
import com.home.dabingkitchenfresh.ui.screens.FridgeScreen
import com.home.dabingkitchenfresh.ui.screens.RecipeDetailScreen
import com.home.dabingkitchenfresh.ui.screens.RecipeEditorSheet
import com.home.dabingkitchenfresh.ui.screens.RecipesScreen
import com.home.dabingkitchenfresh.ui.screens.SettingsScreen
import com.home.dabingkitchenfresh.ui.screens.SettingsSubpage
import com.home.dabingkitchenfresh.ui.screens.ShoppingScreen
import com.home.dabingkitchenfresh.ui.screens.TodayScreen
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.roundToInt

/**
 * 底部 5 Tab 导航枚举
 */
enum class MainTab(
    val label: String,
    val headerTitle: String,
    val icon: ImageVector
) {
    TODAY("今日", "大饼鲜厨记", Icons.Rounded.AutoAwesome),
    FRIDGE("冰箱", "冰箱库存", Icons.Rounded.Kitchen),
    RECIPES("菜谱", "菜谱", Icons.Rounded.MenuBook),
    CHEF("大厨", "大厨灵感", Icons.Rounded.RestaurantMenu),
    SHOPPING("清单", "买菜清单", Icons.Rounded.ShoppingCart)
}

private data class CookRequest(
    val recipe: Recipe,
    val scaleFactor: Double = 1.0,
    val isPreview: Boolean = false,
    val isFromGuidedFinish: Boolean = false
)

private data class ActiveCookingModeRequest(
    val recipe: Recipe,
    val initialServings: Int,
    val hasAlreadyDeductedStock: Boolean
)

/**
 * 「大饼鲜厨记」主框架总装（清爽降噪版）：
 * - 底部 5 Tab（今日 / 冰箱 / 菜谱 / 大厨 / 清单）+ 统一顶栏承载页面主操作按钮，彻底消除双重标题
 * - 取消跨 5 Tab 红橙大横幅，临期收敛为冰箱红点角标与今日首页单条提醒
 * - 商店版零后台同步/自更新探测，动态通知权限严格按需（开启计时器/提醒时）附用途说明申请
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    container: AppContainer,
    openDailyReminderSignal: Int,
    onSplashFinished: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onKeepScreenOnChange: (token: String, enabled: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val semantic = KitchenTheme.colors

    val uiState by container.repository.state.collectAsState()
    val timers by container.timerEngine.timers.collectAsState()
    val showingTimerSheet by container.timerEngine.showingSheet.collectAsState()
    val syncState by container.syncEngine.syncState.collectAsState()
    val routeStatus by container.dualRouteClient.routeStatus.collectAsState()
    val updateState by container.updateEngine.updateState.collectAsState()
    val cookingAnimEnabled by container.prefs.cookingAnimationEnabledFlow.collectAsState()

    // 主导航与二级页状态
    var selectedTab by remember { mutableStateOf(MainTab.TODAY) }
    var activeRecipeDetailId by remember { mutableStateOf<String?>(null) }
    var showingCookingHistory by remember { mutableStateOf(false) }
    var showingSettings by remember { mutableStateOf(false) }
    var settingsInitialSubpage by remember { mutableStateOf(SettingsSubpage.HOME) }
    var preselectedIngredientIdForRecipes by remember { mutableStateOf<String?>(null) }
    var chefInDetail by remember { mutableStateOf(false) }
    var chefInGuided by remember { mutableStateOf(false) }

    // 顶栏主操作信号（直接触发菜谱新建 / 清单添加弹窗）
    var createRecipeTrigger by remember { mutableIntStateOf(0) }
    var createShoppingTrigger by remember { mutableIntStateOf(0) }

    val isChefGuided = selectedTab == MainTab.CHEF && chefInGuided
    val isChefDetail = selectedTab == MainTab.CHEF && chefInDetail && !chefInGuided
    val isChefSubpage = selectedTab == MainTab.CHEF && (chefInDetail || chefInGuided)

    // 全局弹窗与沉浸浮层状态
    var showingLaunchSplash by remember { mutableStateOf(true) }
    var hasDoneInitialLaunchJobs by remember { mutableStateOf(false) }

    var cookRequest by remember { mutableStateOf<CookRequest?>(null) }
    var pendingCelebrationRequest by remember { mutableStateOf<CookRequest?>(null) }
    var celebratingRequest by remember { mutableStateOf<CookRequest?>(null) }
    var celebratingPreviewIngredients by remember { mutableStateOf<List<Ingredient>?>(null) }
    var activeCookingMode by remember { mutableStateOf<ActiveCookingModeRequest?>(null) }

    var showingQuickAddStock by remember { mutableStateOf(false) }
    var showingCameraScanner by remember { mutableStateOf(false) }
    var editingRecipeFromDetail by remember { mutableStateOf<Recipe?>(null) }
    var previewPhoto by remember { mutableStateOf<PreviewPhotoItem?>(null) }
    var showingDailyReminderPopup by remember { mutableStateOf(false) }

    val hasBlockingOverlay = showingLaunchSplash ||
        cookRequest != null ||
        celebratingRequest != null ||
        activeCookingMode != null ||
        isChefGuided ||
        showingTimerSheet ||
        showingQuickAddStock ||
        showingCameraScanner ||
        editingRecipeFromDetail != null ||
        previewPhoto != null ||
        showingDailyReminderPopup

    // 响应通知点击直达每日推荐弹窗
    LaunchedEffect(openDailyReminderSignal) {
        if (openDailyReminderSignal > 0) {
            showingDailyReminderPopup = true
        }
    }

    // 每日到点（有效窗口 4.5 小时内，且无其他模态遮挡）自动弹出今日晚餐推荐
    LaunchedEffect(
        hasBlockingOverlay,
        uiState.reminderSettings.isEnabled,
        uiState.reminderSettings.hour,
        uiState.reminderSettings.minute,
        uiState.reminderSettings.lastAutoShownDateKey,
        uiState.todayDate
    ) {
        if (hasBlockingOverlay) return@LaunchedEffect
        val settings = uiState.reminderSettings
        if (!settings.isEnabled) return@LaunchedEffect
        val todayKey = IsoTime.todayDateKey(uiState.todayDate)
        if (settings.lastAutoShownDateKey == todayKey) return@LaunchedEffect

        val now = LocalTime.now()
        val nowMin = now.hour * 60 + now.minute
        val targetMin = settings.hour * 60 + settings.minute
        val elapsedMin = nowMin - targetMin
        if (elapsedMin in 0..270) {
            container.repository.markDailyPopupShown(todayKey)
            showingDailyReminderPopup = true
        }
    }

    fun requestCook(recipe: Recipe, scaleFactor: Double = 1.0, isFromGuidedFinish: Boolean = false) {
        cookRequest = CookRequest(
            recipe = recipe,
            scaleFactor = scaleFactor,
            isPreview = false,
            isFromGuidedFinish = isFromGuidedFinish
        )
    }

    fun openSettings(subpage: SettingsSubpage = SettingsSubpage.HOME) {
        settingsInitialSubpage = subpage
        showingSettings = true
    }

    fun openTimerSheetWithPermissionCheck() {
        container.timerEngine.showingSheet.value = true
        if (!container.superIslandNotifier.hasNotificationPermission()) {
            onRequestNotificationPermission()
        }
    }

    fun triggerPreviewCookingCelebration() {
        val existingFirst = uiState.recipes.firstOrNull()
        if (existingFirst != null) {
            celebratingPreviewIngredients = null
            celebratingRequest = CookRequest(recipe = existingFirst, scaleFactor = 1.0, isPreview = true)
        } else {
            val demoTomato = Ingredient(name = "西红柿", category = IngredientCategory.FRUIT_VEG, unit = "个", defaultShelfLifeDays = 5, emoji = "🍅")
            val demoEgg = Ingredient(name = "鸡蛋", category = IngredientCategory.PROTEIN, unit = "个", defaultShelfLifeDays = 14, emoji = "🥚")
            val demoGreen = Ingredient(name = "青菜", category = IngredientCategory.LEAFY_GREEN, unit = "把", defaultShelfLifeDays = 3, emoji = "🥬")
            val demoRecipe = Recipe(
                name = "番茄炒蛋",
                category = RecipeCategory.MEAT_AND_VEG,
                cookMinutes = 10,
                servings = 2,
                emoji = "🍳",
                theme = RecipeTheme.TOMATO,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = demoTomato.id, amount = 2.0),
                    RecipeIngredient(ingredientId = demoEgg.id, amount = 3.0)
                ),
                steps = listOf("西红柿切块，鸡蛋打散。", "热锅滑炒鸡蛋盛出，下番茄炒出汁。", "倒回鸡蛋大火翻匀出锅。")
            )
            celebratingPreviewIngredients = listOf(demoTomato, demoEgg, demoGreen)
            celebratingRequest = CookRequest(recipe = demoRecipe, scaleFactor = 1.0, isPreview = true)
        }
    }

    val urgentOneDayItems = remember(uiState.ingredients, uiState.stockBatches, uiState.todayDate) {
        container.repository.urgentOneDaySummaries(uiState.todayDate)
    }
    val pendingShoppingCount = remember(uiState.shoppingItems) {
        uiState.shoppingItems.count { !it.isChecked }
    }

    val saveableStateHolder = rememberSaveableStateHolder()

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 主界面框架：菜谱详情 / 做饭历史 / 分级设置页 / 5 Tab Scaffold
        when {
            activeRecipeDetailId != null -> {
                RecipeDetailScreen(
                    recipeId = activeRecipeDetailId!!,
                    repository = container.repository,
                    imageStorage = container.imageStorage,
                    timerEngine = container.timerEngine,
                    onNavigateBack = { activeRecipeDetailId = null },
                    onEditRecipe = { recipe -> editingRecipeFromDetail = recipe },
                    onStartCookingMode = { recipe, servings ->
                        activeCookingMode = ActiveCookingModeRequest(
                            recipe = recipe,
                            initialServings = servings,
                            hasAlreadyDeductedStock = false
                        )
                    },
                    onCookRecipe = { recipe, scale ->
                        requestCook(recipe, scale, isFromGuidedFinish = false)
                    },
                    onInspectPhoto = { filename, title ->
                        previewPhoto = PreviewPhotoItem(filename, title)
                    },
                    onKeepScreenOnChange = onKeepScreenOnChange
                )
            }

            showingCookingHistory -> {
                saveableStateHolder.SaveableStateProvider(key = "cooking_history_screen") {
                    CookingHistoryScreen(
                        repository = container.repository,
                        imageStorage = container.imageStorage,
                        onNavigateBack = {
                            showingCookingHistory = false
                            saveableStateHolder.removeState("cooking_history_screen")
                        },
                        onOpenRecipeDetail = { recipeId -> activeRecipeDetailId = recipeId },
                        onInspectPhoto = { previewPhoto = it }
                    )
                }
            }

            showingSettings -> {
                SettingsScreen(
                    container = container,
                    initialSubpage = settingsInitialSubpage,
                    onNavigateBack = { showingSettings = false },
                    onOpenCookingHistory = {
                        settingsInitialSubpage = SettingsSubpage.HOME
                        showingCookingHistory = true
                    },
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onPreviewCookingAnimation = { triggerPreviewCookingCelebration() },
                    onPreviewLaunchSplash = { showingLaunchSplash = true },
                    onPreviewDailyReminder = { showingDailyReminderPopup = true }
                )
            }

            else -> {
                Scaffold(
                    containerColor = semantic.groupedBackground,
                    contentWindowInsets = if (isChefSubpage) {
                        WindowInsets(0, 0, 0, 0)
                    } else {
                        ScaffoldDefaults.contentWindowInsets
                    },
                    topBar = {
                        if (!isChefSubpage) {
                            MainGlobalTopBar(
                                selectedTab = selectedTab,
                                timerCount = timers.size,
                                hasFinishedTimer = timers.any { it.isFinished },
                                hasUpdateBadge = BuildConfig.ENABLE_SELF_UPDATE && updateState.hasUpdate,
                                activeRoute = if (BuildConfig.ENABLE_NAS_SYNC) {
                                    if (syncState.activeRoute != ActiveRoute.NONE) syncState.activeRoute else routeStatus.route
                                } else {
                                    ActiveRoute.NONE
                                },
                                hasPendingSync = BuildConfig.ENABLE_NAS_SYNC && syncState.hasPendingLocalChanges,
                                onPrimaryTabAction = {
                                    when (selectedTab) {
                                        MainTab.FRIDGE -> showingQuickAddStock = true
                                        MainTab.RECIPES -> createRecipeTrigger += 1
                                        MainTab.SHOPPING -> createShoppingTrigger += 1
                                        else -> Unit
                                    }
                                },
                                onOpenHistory = { showingCookingHistory = true },
                                onOpenTimers = { openTimerSheetWithPermissionCheck() },
                                onOpenSettings = { openSettings(SettingsSubpage.HOME) }
                            )
                        }
                    },
                    bottomBar = {
                        if (!isChefSubpage) {
                            MainBottomNavBar(
                                selectedTab = selectedTab,
                                pendingShoppingCount = pendingShoppingCount,
                                urgentCount = urgentOneDayItems.size,
                                onSelectTab = { selectedTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            MainTab.TODAY -> TodayScreen(
                                repository = container.repository,
                                imageStorage = container.imageStorage,
                                prefs = container.prefs,
                                onOpenRecipeDetail = { recipeId -> activeRecipeDetailId = recipeId },
                                onCookRecipe = { recipe, scale -> requestCook(recipe, scale) },
                                onQuickAddStock = { showingQuickAddStock = true },
                                onOpenCameraScanner = { showingCameraScanner = true },
                                onJumpToByVeggie = { ingId ->
                                    preselectedIngredientIdForRecipes = ingId
                                    selectedTab = MainTab.RECIPES
                                },
                                onInspectPhoto = { previewPhoto = it },
                                onNavigateToFridge = { selectedTab = MainTab.FRIDGE },
                                onNavigateToRecipes = { selectedTab = MainTab.RECIPES }
                            )

                            MainTab.FRIDGE -> FridgeScreen(
                                repository = container.repository,
                                imageStorage = container.imageStorage,
                                onQuickAddStock = { showingQuickAddStock = true },
                                onOpenCameraScanner = { showingCameraScanner = true },
                                onInspectPhoto = { previewPhoto = it },
                                onCookRecipe = { recipe -> requestCook(recipe, 1.0) }
                            )

                            MainTab.RECIPES -> RecipesScreen(
                                repository = container.repository,
                                imageStorage = container.imageStorage,
                                onOpenRecipeDetail = { recipeId -> activeRecipeDetailId = recipeId },
                                onCookRecipe = { recipe -> requestCook(recipe, 1.0) },
                                onQuickAddStock = { showingQuickAddStock = true },
                                onInspectPhoto = { previewPhoto = it },
                                externalCreateTrigger = createRecipeTrigger,
                                preselectedIngredientId = preselectedIngredientIdForRecipes,
                                onConsumePreselectedIngredient = { preselectedIngredientIdForRecipes = null }
                            )

                            MainTab.CHEF -> ChefDiscoveryScreen(
                                repository = container.repository,
                                imageStorage = container.imageStorage,
                                timerEngine = container.timerEngine,
                                aiCoordinator = container.aiCoordinator,
                                prefs = container.prefs,
                                onOpenAiSettings = { openSettings(SettingsSubpage.AI) },
                                onCookRecipe = { recipe, scale, isFromGuided ->
                                    requestCook(recipe, scale, isFromGuidedFinish = isFromGuided)
                                },
                                onInspectPhoto = { filename, title ->
                                    previewPhoto = PreviewPhotoItem(filename, title)
                                },
                                onKeepScreenOnChange = onKeepScreenOnChange,
                                onSubpageStateChange = { inDetail, inGuided ->
                                    chefInDetail = inDetail
                                    chefInGuided = inGuided
                                }
                            )

                            MainTab.SHOPPING -> ShoppingScreen(
                                repository = container.repository,
                                imageStorage = container.imageStorage,
                                onInspectPhoto = { previewPhoto = it },
                                externalAddTrigger = createShoppingTrigger
                            )
                        }
                    }
                }
            }
        }

        // 2. 全局底部悬浮层：ToastUndoBanner + FloatingTimerDock
        val showBottomDockHere = activeCookingMode == null && !isChefGuided && celebratingRequest == null && !showingLaunchSplash
        if (showBottomDockHere) {
            val bottomOffset = if (activeRecipeDetailId == null && !showingCookingHistory && !showingSettings && !isChefDetail) 84.dp else 14.dp
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = bottomOffset)
                    .zIndex(40f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToastUndoBanner(
                    message = uiState.toastMessage,
                    undoLogId = uiState.toastUndoLogId,
                    onUndo = { logId -> container.repository.revertCookingLog(logId) },
                    onDismiss = { container.repository.dismissToast() }
                )
                FloatingTimerDock(
                    timerEngine = container.timerEngine,
                    onOpenSheet = { openTimerSheetWithPermissionCheck() }
                )
            }
        }

        // 3. 全屏大字跟做模式
        val modeReq = activeCookingMode
        if (modeReq != null) {
            Box(modifier = Modifier.fillMaxSize().zIndex(80f)) {
                CookingModeScreen(
                    recipe = modeReq.recipe,
                    initialServings = modeReq.initialServings,
                    hasAlreadyDeductedStock = modeReq.hasAlreadyDeductedStock,
                    repository = container.repository,
                    timerEngine = container.timerEngine,
                    onKeepScreenOnChange = onKeepScreenOnChange,
                    onOpenTimerSheet = { openTimerSheetWithPermissionCheck() },
                    onFinishCook = { finishedRecipe, finalScale ->
                        activeCookingMode = null
                        requestCook(finishedRecipe, finalScale, isFromGuidedFinish = true)
                    },
                    onDismiss = { activeCookingMode = null },
                    floatingTimerDockSlot = {
                        FloatingTimerDock(
                            timerEngine = container.timerEngine,
                            onOpenSheet = { openTimerSheetWithPermissionCheck() }
                        )
                    }
                )
            }
        }

        // 4. 5 选 1 开火做菜庆祝动画浮层
        val celeb = celebratingRequest
        AnimatedVisibility(
            visible = celeb != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(150f)
        ) {
            if (celeb != null) {
                val matchedFromStore = remember(celeb.recipe, uiState.ingredients) {
                    val map = uiState.ingredients.associateBy { it.id }
                    celeb.recipe.ingredients.mapNotNull { map[it.ingredientId] }
                }
                val matchedIngredients = celebratingPreviewIngredients ?: matchedFromStore
                CookingCelebrationOverlay(
                    recipe = celeb.recipe,
                    ingredients = matchedIngredients,
                    prefs = container.prefs,
                    soundPlayer = container.soundPlayer,
                    isPreview = celeb.isPreview,
                    showStartCookingButton = !celeb.isPreview && !celeb.isFromGuidedFinish,
                    onStartCookingMode = {
                        val target = celeb
                        celebratingRequest = null
                        celebratingPreviewIngredients = null
                        val scaledServings = (maxOf(1, target.recipe.servings) * target.scaleFactor)
                            .roundToInt()
                            .coerceIn(1, 12)
                        activeCookingMode = ActiveCookingModeRequest(
                            recipe = target.recipe,
                            initialServings = scaledServings,
                            hasAlreadyDeductedStock = true
                        )
                    },
                    onDismiss = {
                        celebratingRequest = null
                        celebratingPreviewIngredients = null
                    }
                )
            }
        }

        // 5. 5 选 1 启动开屏动画浮层（仅自用版退场后静默触发极空间同步与更新检测）
        AnimatedVisibility(
            visible = showingLaunchSplash,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(200f)
        ) {
            LaunchSplashOverlay(
                prefs = container.prefs,
                onFinish = {
                    showingLaunchSplash = false
                    onSplashFinished()
                    if (!hasDoneInitialLaunchJobs) {
                        hasDoneInitialLaunchJobs = true
                        if (BuildConfig.ENABLE_NAS_SYNC || BuildConfig.ENABLE_SELF_UPDATE) {
                            scope.launch {
                                delay(400L)
                                if (BuildConfig.ENABLE_NAS_SYNC) {
                                    container.syncEngine.syncOnLaunch()
                                }
                                if (BuildConfig.ENABLE_SELF_UPDATE) {
                                    launch { container.updateEngine.checkForUpdate(silent = true) }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    // MARK: - 全局二级弹窗与 ModalBottomSheet

    val activeCookReq = cookRequest
    if (activeCookReq != null) {
        CookConfirmDialog(
            recipe = activeCookReq.recipe,
            repository = container.repository,
            imageStorage = container.imageStorage,
            initialScaleFactor = activeCookReq.scaleFactor,
            onConfirmedCook = { confirmedRecipe ->
                if (cookingAnimEnabled) {
                    pendingCelebrationRequest = CookRequest(
                        recipe = confirmedRecipe,
                        scaleFactor = activeCookReq.scaleFactor,
                        isPreview = false,
                        isFromGuidedFinish = activeCookReq.isFromGuidedFinish
                    )
                }
            },
            onDismiss = {
                cookRequest = null
                val nextCeleb = pendingCelebrationRequest
                if (nextCeleb != null) {
                    pendingCelebrationRequest = null
                    celebratingPreviewIngredients = null
                    celebratingRequest = nextCeleb
                }
            }
        )
    }

    if (showingTimerSheet) {
        KitchenTimerSheet(
            timerEngine = container.timerEngine,
            onDismiss = { container.timerEngine.showingSheet.value = false }
        )
    }

    if (showingQuickAddStock) {
        AddStockSheet(
            repository = container.repository,
            imageStorage = container.imageStorage,
            onInspectPhoto = { previewPhoto = it },
            onDismiss = { showingQuickAddStock = false }
        )
    }

    if (showingCameraScanner) {
        CameraVegetableScannerSheet(
            repository = container.repository,
            imageStorage = container.imageStorage,
            aiCoordinator = container.aiCoordinator,
            prefs = container.prefs,
            onDismiss = { showingCameraScanner = false }
        )
    }

    val editingTarget = editingRecipeFromDetail
    if (editingTarget != null) {
        RecipeEditorSheet(
            existingRecipe = editingTarget,
            repository = container.repository,
            imageStorage = container.imageStorage,
            onInspectPhoto = { previewPhoto = it },
            onDeleted = {
                editingRecipeFromDetail = null
                activeRecipeDetailId = null
            },
            onDismiss = { editingRecipeFromDetail = null }
        )
    }

    if (showingDailyReminderPopup) {
        DailyReminderPopupDialog(
            repository = container.repository,
            imageStorage = container.imageStorage,
            onSelectCook = { recipe ->
                showingDailyReminderPopup = false
                requestCook(recipe, 1.0, isFromGuidedFinish = false)
            },
            onInspectPhoto = { previewPhoto = it },
            onDismiss = { showingDailyReminderPopup = false }
        )
    }

    val activePreview = previewPhoto
    if (activePreview != null) {
        FullScreenImageDialog(
            item = activePreview,
            imageStorage = container.imageStorage,
            onDismiss = { previewPhoto = null }
        )
    }
}

// MARK: - 全局顶栏与底栏

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainGlobalTopBar(
    selectedTab: MainTab,
    timerCount: Int,
    hasFinishedTimer: Boolean,
    hasUpdateBadge: Boolean,
    activeRoute: ActiveRoute,
    hasPendingSync: Boolean,
    onPrimaryTabAction: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTimers: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val syncDotColor = when {
        hasUpdateBadge -> semantic.coralRed
        activeRoute == ActiveRoute.LAN -> semantic.freshGreen
        activeRoute == ActiveRoute.IPV6 -> Color(0xFF2196F3)
        hasPendingSync -> semantic.amberWarning
        else -> null
    }

    val primaryActionSpec: Pair<String, Color>? = when (selectedTab) {
        MainTab.FRIDGE -> "入库" to semantic.freshGreen
        MainTab.RECIPES -> "新建" to semantic.warmOrange
        MainTab.SHOPPING -> "记一项" to semantic.freshGreen
        else -> null
    }

    TopAppBar(
        title = {
            Text(
                text = selectedTab.headerTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
        },
        actions = {
            if (primaryActionSpec != null) {
                Button(
                    onClick = onPrimaryTabAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryActionSpec.second,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = primaryActionSpec.first,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(onClick = onOpenHistory) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "做饭历史",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(onClick = onOpenTimers) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "厨房计时器",
                        tint = when {
                            hasFinishedTimer -> semantic.coralRed
                            timerCount > 0 -> semantic.warmOrange
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (timerCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (hasFinishedTimer) semantic.coralRed else semantic.warmOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = timerCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onOpenSettings) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "设置"
                    )
                    if (syncDotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(syncDotColor)
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = semantic.groupedBackground
        )
    )
}

@Composable
private fun MainBottomNavBar(
    selectedTab: MainTab,
    pendingShoppingCount: Int,
    urgentCount: Int,
    onSelectTab: (MainTab) -> Unit
) {
    val semantic = KitchenTheme.colors
    Column {
        HorizontalDivider(color = semantic.cardBorder)
        NavigationBar(
            containerColor = semantic.cardSurface,
            tonalElevation = 0.dp
        ) {
            MainTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                val badgeCount = when (tab) {
                    MainTab.SHOPPING -> pendingShoppingCount
                    MainTab.FRIDGE -> urgentCount
                    else -> 0
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(23.dp)
                            )
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (tab == MainTab.FRIDGE) semantic.coralRed else semantic.warmOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = semantic.warmOrange,
                        selectedTextColor = semantic.warmOrange,
                        indicatorColor = semantic.warmOrange.copy(alpha = 0.14f),
                        unselectedIconColor = semantic.secondaryText,
                        unselectedTextColor = semantic.secondaryText
                    )
                )
            }
        }
    }
}
