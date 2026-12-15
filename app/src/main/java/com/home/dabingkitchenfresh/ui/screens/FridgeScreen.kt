package com.home.dabingkitchenfresh.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.home.dabingkitchenfresh.data.AppPrefs
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenAiCoordinator
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.data.VegetableRecognitionResult
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.IngredientStockSummary
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.StockBatch
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import com.home.dabingkitchenfresh.ui.components.EmptyKitchenCard
import com.home.dabingkitchenfresh.ui.components.FreshnessBadge
import com.home.dabingkitchenfresh.ui.components.FreshnessRing
import com.home.dabingkitchenfresh.ui.components.IngredientAvatarView
import com.home.dabingkitchenfresh.ui.components.KitchenCard
import com.home.dabingkitchenfresh.ui.components.KitchenPermissionRationales
import com.home.dabingkitchenfresh.ui.components.PermissionRationaleDialog
import com.home.dabingkitchenfresh.ui.components.PreviewPhotoItem
import com.home.dabingkitchenfresh.ui.components.resolveOrCreateIngredientUsingCatalog
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

private val shortDayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)

/**
 * 冰箱库存主屏：
 * 按最早到期升序分组展示在库食材（带保鲜环与 48dp +/- 快捷微调）、过期预警清理条与无库存档案管理
 */
@Composable
fun FridgeScreen(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onQuickAddStock: () -> Unit,
    onOpenCameraScanner: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onCookRecipe: (Recipe) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate
    val haptic = LocalHapticFeedback.current

    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<IngredientCategory?>(null) }
    var onlyExpiringSoon by remember { mutableStateOf(false) }
    var showOutOfStockCatalog by remember { mutableStateOf(false) }
    var detailIngredientId by remember { mutableStateOf<String?>(null) }

    val allSummaries = remember(uiState.ingredients, uiState.stockBatches, today) {
        repository.stockSummaries(today)
    }
    val expiringCount = remember(allSummaries, today) {
        allSummaries.count { it.earliestDaysRemaining(today) <= 2 }
    }
    val expiredCount = remember(allSummaries, today) {
        allSummaries.count { it.earliestDaysRemaining(today) < 0 }
    }
    val outOfStock = remember(uiState.ingredients, uiState.stockBatches) {
        repository.outOfStockIngredients()
    }

    val query = searchText.trim()
    val filteredInStock = remember(allSummaries, query, selectedCategory, onlyExpiringSoon, today) {
        allSummaries.filter { summary ->
            val matchQuery = query.isEmpty() || VegetableShelfLifeCatalog.matches(summary.ingredient.name, query)
            val matchCat = selectedCategory == null || summary.ingredient.category == selectedCategory
            val matchExp = !onlyExpiringSoon || summary.earliestDaysRemaining(today) <= 2
            matchQuery && matchCat && matchExp
        }
    }
    val filteredOutOfStock = remember(outOfStock, query, selectedCategory) {
        outOfStock.filter { ing ->
            val matchQuery = query.isEmpty() || VegetableShelfLifeCatalog.matches(ing.name, query)
            val matchCat = selectedCategory == null || ing.category == selectedCategory
            matchQuery && matchCat
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(KitchenTheme.colors.groupedBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 紧致搜索栏（内嵌拍照识菜入口，去掉冗余大标题与重复统计卡）
        item(key = "fridge_search") {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("搜食材名或别称（番茄、包菜、上海青…）") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { searchText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空搜索")
                            }
                        }
                        IconButton(onClick = onOpenCameraScanner) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "拍照识菜入库",
                                tint = KitchenTheme.colors.warmOrange
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 带实时计数的横向筛选胶囊（替代原先占屏 3 张大统计卡 + 筛选条双层堆叠）
        item(key = "fridge_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FridgeFilterChip(
                    title = "全部在库 (${allSummaries.size})",
                    selected = selectedCategory == null && !onlyExpiringSoon && !showOutOfStockCatalog,
                    accent = KitchenTheme.colors.freshGreen,
                    onClick = {
                        selectedCategory = null
                        onlyExpiringSoon = false
                        showOutOfStockCatalog = false
                    }
                )
                FridgeFilterChip(
                    title = "⏰ 临期 ($expiringCount)",
                    selected = onlyExpiringSoon,
                    accent = KitchenTheme.colors.warmOrange,
                    onClick = { onlyExpiringSoon = !onlyExpiringSoon }
                )
                FridgeFilterChip(
                    title = "📦 无库存 (${outOfStock.size})",
                    selected = showOutOfStockCatalog,
                    accent = KitchenTheme.colors.indigoAccent,
                    onClick = { showOutOfStockCatalog = !showOutOfStockCatalog }
                )
                IngredientCategory.entries.forEach { cat ->
                    FridgeFilterChip(
                        title = cat.rawValue,
                        selected = selectedCategory == cat,
                        accent = Color(cat.colorHex),
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }
        }

        // 过期预警清理条
        if (expiredCount > 0) {
            item(key = "fridge_expired_bar") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KitchenTheme.colors.coralRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, KitchenTheme.colors.coralRed.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = KitchenTheme.colors.coralRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "冰箱里有 $expiredCount 样已过期食材，建议清理",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = KitchenTheme.colors.coralRed
                            )
                        }
                        Button(
                            onClick = { repository.clearExpiredBatches(today) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KitchenTheme.colors.coralRed,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("一键清理", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 在库食材列表
        if (filteredInStock.isEmpty() && (!showOutOfStockCatalog || filteredOutOfStock.isEmpty())) {
            item(key = "fridge_empty") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.Kitchen,
                    title = if (allSummaries.isEmpty()) "冰箱目前空空如也" else "没有符合条件的蔬菜",
                    description = if (allSummaries.isEmpty()) {
                        "点击「扫菜」或「买菜入库」，自动套用权威冰箱保鲜倒计时"
                    } else {
                        "试试切换其他分类、清空搜索词，或打开「无库存档案」管理已有蔬菜"
                    },
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onOpenCameraScanner, shape = CircleShape) {
                                Text("拍照扫菜")
                            }
                            Button(onClick = onQuickAddStock, shape = CircleShape) {
                                Text("买菜入库")
                            }
                        }
                    }
                )
            }
        } else {
            items(items = filteredInStock, key = { "stock_${it.id}" }) { summary ->
                FridgeItemCard(
                    summary = summary,
                    today = today,
                    imageStorage = imageStorage,
                    onDecrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        repository.quickAdjustStock(summary.ingredient.id, -1.0)
                    },
                    onIncrement = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        repository.quickAdjustStock(summary.ingredient.id, 1.0)
                    },
                    onOpenDetail = { detailIngredientId = summary.ingredient.id },
                    onInspectPhoto = onInspectPhoto
                )
            }

            if (showOutOfStockCatalog && filteredOutOfStock.isNotEmpty()) {
                item(key = "out_of_stock_title") {
                    Text(
                        text = "已建档但当前无库存（点卡片可改名、换图、补货或删除）",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KitchenTheme.colors.secondaryText,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(items = filteredOutOfStock, key = { "oos_${it.id}" }) { ing ->
                    KitchenCard(
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.clickable { detailIngredientId = ing.id }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IngredientAvatarView(
                                ingredient = ing,
                                imageStorage = imageStorage,
                                size = 46.dp,
                                onInspectPhoto = onInspectPhoto
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ing.category.rawValue} · 默认保鲜 ${ing.defaultShelfLifeDays} 天",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                            }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    repository.quickAdjustStock(ing.id, 1.0)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KitchenTheme.colors.freshGreen,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("+1${ing.unit}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    val targetDetailId = detailIngredientId
    if (targetDetailId != null) {
        IngredientDetailSheet(
            ingredientId = targetDetailId,
            repository = repository,
            imageStorage = imageStorage,
            onCookRecipe = { recipe ->
                detailIngredientId = null
                onCookRecipe(recipe)
            },
            onInspectPhoto = onInspectPhoto,
            onDismiss = { detailIngredientId = null }
        )
    }
}

@Composable
private fun FridgeFilterChip(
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

@Composable
private fun FridgeItemCard(
    summary: IngredientStockSummary,
    today: LocalDate,
    imageStorage: ImageStorage,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onOpenDetail: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit
) {
    val days = summary.earliestDaysRemaining(today)
    val status = summary.status(today)
    val semantic = KitchenTheme.colors

    // 单行紧致高清布局（~80dp 高，一屏可扫 6 样食材，点卡片调批次，右侧单手顺手 +/-）
    KitchenCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IngredientAvatarView(
                ingredient = summary.ingredient,
                imageStorage = imageStorage,
                size = 46.dp,
                onInspectPhoto = onInspectPhoto
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = summary.ingredient.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FreshnessBadge(daysRemaining = days, status = status)
                    if (summary.batches.size > 1) {
                        Text(
                            text = "${summary.batches.size}批",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.secondaryText
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = onDecrement,
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.subtleFill,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "减少库存",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(min = 38.dp)
                ) {
                    Text(
                        text = QuantityFormatter.format(summary.totalQuantity),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Text(
                        text = summary.ingredient.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.secondaryText,
                        maxLines = 1
                    )
                }

                Surface(
                    onClick = onIncrement,
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.freshGreen,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "增加库存",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 快速买菜入库弹窗：
 * 153 种权威蔬菜词库搜索与按分类点选、连续批量入库、自定义新蔬菜与实拍图选图、重名防重复预警
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStockSheet(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var isCustomMode by remember { mutableStateOf(false) }
    var filterText by remember { mutableStateOf("") }
    var browseExpanded by remember { mutableStateOf(false) }
    var browseCategory by remember { mutableStateOf(IngredientCategory.LEAFY_GREEN) }
    var selectedIngredientId by remember { mutableStateOf(uiState.ingredients.firstOrNull()?.id) }

    // 自定义新蔬菜字段
    var customName by remember { mutableStateOf("") }
    var customEmoji by remember { mutableStateOf("🥬") }
    var customCategory by remember { mutableStateOf(IngredientCategory.LEAFY_GREEN) }
    var customUnit by remember { mutableStateOf("把") }
    var customShelfDays by remember { mutableIntStateOf(4) }
    var hasManuallyEditedShelfDays by remember { mutableStateOf(false) }
    var customImageFilename by remember { mutableStateOf<String?>(null) }
    val uploadedSessionFilenames = remember { mutableStateListOf<String>() }
    val committedFilenames = remember { mutableStateListOf<String>() }

    // 入库批次参数
    var quantity by remember { mutableDoubleStateOf(2.0) }
    var shelfLifeDaysForBatch by remember {
        mutableIntStateOf(
            uiState.ingredients.firstOrNull()?.defaultShelfLifeDays ?: 4
        )
    }
    var batchNote by remember { mutableStateOf("") }
    var addedCountInSession by remember { mutableIntStateOf(0) }
    var duplicateAlertMessage by remember { mutableStateOf<String?>(null) }
    var pendingDismissAfterAlert by remember { mutableStateOf(false) }

    val emojiChoices = remember {
        listOf("🥬", "🍅", "🥦", "🥒", "🫑", "🍆", "🥔", "🥕", "🍄", "🧈", "🥚", "🥩", "🍗", "🍤", "🧄", "🧅", "🌽", "🫛")
    }
    val unitChoices = remember {
        listOf("个", "把", "颗", "根", "盒", "袋", "份", "块", "节", "头")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { imageStorage.saveImageFromUri(uri) }
                if (saved != null) {
                    uploadedSessionFilenames.add(saved)
                    customImageFilename = saved
                }
            }
        }
    }

    // 退出时自动清理未提交的临时图片
    DisposableEffect(Unit) {
        onDispose {
            uploadedSessionFilenames.forEach { fn ->
                if (fn !in committedFilenames) {
                    imageStorage.deleteImage(fn)
                }
            }
        }
    }

    val selectedIngredient = remember(selectedIngredientId, uiState.ingredients) {
        selectedIngredientId?.let { id -> uiState.ingredients.firstOrNull { it.id == id } }
    }
    val currentUnit = if (!isCustomMode) {
        selectedIngredient?.unit ?: "份"
    } else {
        customUnit.trim().ifEmpty { "份" }
    }

    val canSave = duplicateAlertMessage == null && quantity > 0.0 && if (!isCustomMode) {
        selectedIngredient != null
    } else {
        customName.trim().isNotEmpty()
    }

    fun selectExisting(ing: Ingredient) {
        selectedIngredientId = ing.id
        shelfLifeDaysForBatch = max(1, ing.defaultShelfLifeDays)
    }

    fun resetForNextEntry() {
        quantity = 2.0
        batchNote = ""
        filterText = ""
        if (isCustomMode) {
            customName = ""
            customImageFilename = null
            hasManuallyEditedShelfDays = false
            shelfLifeDaysForBatch = customShelfDays
        }
    }

    fun saveStock(dismissAfter: Boolean) {
        val targetIngredient: Ingredient
        var dupNames: List<String> = emptyList()

        if (!isCustomMode && selectedIngredient != null) {
            targetIngredient = selectedIngredient
        } else {
            val trimmed = customName.trim()
            if (trimmed.isEmpty()) return
            val dups = uiState.ingredients.filter {
                VegetableShelfLifeCatalog.isSameCanonicalIngredient(it.name, trimmed)
            }
            val unitToUse = customUnit.trim().ifEmpty { "份" }
            if (dups.isNotEmpty()) {
                dupNames = dups.map { it.name }
                targetIngredient = repository.upsertIngredient(
                    Ingredient(
                        name = trimmed,
                        category = customCategory,
                        unit = unitToUse,
                        defaultShelfLifeDays = max(1, customShelfDays),
                        emoji = customEmoji,
                        imageFilename = customImageFilename
                    )
                )
            } else {
                targetIngredient = repository.findOrCreateIngredient(
                    name = trimmed,
                    emoji = customEmoji,
                    category = customCategory,
                    unit = unitToUse,
                    defaultShelfLifeDays = max(1, customShelfDays),
                    imageFilename = customImageFilename
                )
            }
            customImageFilename?.let { committedFilenames.add(it) }
        }

        val expiryDate = today.plusDays(max(0, shelfLifeDaysForBatch).toLong())
        repository.addStockBatch(
            ingredientId = targetIngredient.id,
            quantity = quantity,
            purchaseDate = today,
            expirationDate = expiryDate,
            note = batchNote.trim()
        )
        addedCountInSession += 1

        if (dupNames.isNotEmpty()) {
            repository.showToast("已添加重复菜品：${targetIngredient.name}")
            duplicateAlertMessage = "食材库中已存在「${dupNames.joinToString("、")}」，已按你的操作继续添加重复菜品「${targetIngredient.name}」并入库。"
            pendingDismissAfterAlert = dismissAfter
            if (!dismissAfter) resetForNextEntry()
        } else {
            repository.showToast("已将 ${QuantityFormatter.format(quantity)}${targetIngredient.unit} ${targetIngredient.name} 放进冰箱")
            if (dismissAfter) {
                onDismiss()
            } else {
                resetForNextEntry()
            }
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
                    TextButton(onClick = onDismiss) {
                        Text(if (addedCountInSession > 0) "完成" else "取消")
                    }
                    Text(
                        text = if (addedCountInSession > 0) "买菜入库（已录 ${addedCountInSession} 样）" else "买菜入库",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { saveStock(dismissAfter = true) },
                        enabled = canSave,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KitchenTheme.colors.freshGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("放进冰箱", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                // 模式切换
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isCustomMode,
                        onClick = {
                            isCustomMode = false
                            selectedIngredient?.let { shelfLifeDaysForBatch = it.defaultShelfLifeDays }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("已有 / 常见蔬菜", fontWeight = FontWeight.Bold) }
                    SegmentedButton(
                        selected = isCustomMode,
                        onClick = {
                            isCustomMode = true
                            shelfLifeDaysForBatch = customShelfDays
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("自定义新蔬菜", fontWeight = FontWeight.Bold) }
                }

                if (!isCustomMode) {
                    // 已有 / 权威保质期词库选择
                    val q = filterText.trim()
                    val matchingExisting = remember(uiState.ingredients, q) {
                        uiState.ingredients.filter { VegetableShelfLifeCatalog.matches(it.name, q) }
                    }
                    val existingNames = remember(matchingExisting) { matchingExisting.map { it.name }.toSet() }
                    val catalogHits = remember(q, existingNames) {
                        if (q.isEmpty()) emptyList()
                        else VegetableShelfLifeCatalog.search(q, limit = 24).filter { it.name !in existingNames }
                    }

                    KitchenCard {
                        OutlinedTextField(
                            value = filterText,
                            onValueChange = { filterText = it },
                            placeholder = { Text("搜菜名或别称（番茄、包菜、上海青、五花肉）") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (filterText.isNotEmpty()) {
                                    IconButton(onClick = { filterText = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "清空")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (matchingExisting.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            matchingExisting.chunked(3).forEachIndexed { rIdx, rowItems ->
                                if (rIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { ing ->
                                        val active = selectedIngredientId == ing.id
                                        Surface(
                                            onClick = { selectExisting(ing) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (active) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(ing.emoji, fontSize = 14.sp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = ing.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }
                        }

                        if (catalogHits.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "权威保质期词库命中（点选自动建档并带入保质期）",
                                style = MaterialTheme.typography.labelSmall,
                                color = KitchenTheme.colors.freshGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            catalogHits.chunked(2).forEachIndexed { rIdx, rowItems ->
                                if (rIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { tpl ->
                                        Surface(
                                            onClick = {
                                                val created = resolveOrCreateIngredientUsingCatalog(repository, tpl.name)
                                                selectExisting(created)
                                                repository.showToast("已选中「${created.name}」（默认保鲜 ${created.defaultShelfLifeDays} 天）")
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = KitchenTheme.colors.freshGreen.copy(alpha = 0.10f),
                                            border = BorderStroke(1.dp, KitchenTheme.colors.freshGreen.copy(alpha = 0.30f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(tpl.emoji, fontSize = 14.sp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = tpl.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${tpl.defaultShelfLifeDays}天",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = KitchenTheme.colors.freshGreen,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        if (q.isNotEmpty() && matchingExisting.isEmpty() && catalogHits.isEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "词库中暂未收录「$q」",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                                OutlinedButton(
                                    onClick = {
                                        customName = q
                                        isCustomMode = true
                                    },
                                    shape = CircleShape
                                ) {
                                    Text("转为自定义新蔬菜")
                                }
                            }
                        }

                        // 可折叠 153 种权威保质期库浏览器
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = KitchenTheme.colors.cardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { browseExpanded = !browseExpanded }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "权威常见食材冷藏保质期库（${VegetableShelfLifeCatalog.all.size} 种 · 按分类点选）",
                                style = MaterialTheme.typography.labelLarge,
                                color = KitchenTheme.colors.freshGreen
                            )
                            Icon(
                                imageVector = if (browseExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = KitchenTheme.colors.freshGreen
                            )
                        }

                        if (browseExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IngredientCategory.entries.forEach { cat ->
                                    val active = browseCategory == cat
                                    Surface(
                                        onClick = { browseCategory = cat },
                                        shape = CircleShape,
                                        color = if (active) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill
                                    ) {
                                        Text(
                                            text = cat.rawValue,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val catItems = remember(browseCategory) {
                                VegetableShelfLifeCatalog.all.filter { it.category == browseCategory }
                            }
                            catItems.chunked(2).forEachIndexed { rIdx, rowItems ->
                                if (rIdx > 0) Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { tpl ->
                                        val isPicked = selectedIngredient != null &&
                                            VegetableShelfLifeCatalog.isSameCanonicalIngredient(selectedIngredient.name, tpl.name)
                                        Surface(
                                            onClick = {
                                                val created = resolveOrCreateIngredientUsingCatalog(repository, tpl.name)
                                                selectExisting(created)
                                                repository.showToast("已选中「${created.name}」（默认保鲜 ${created.defaultShelfLifeDays} 天）")
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isPicked) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(tpl.emoji, fontSize = 13.sp)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = tpl.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isPicked) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${tpl.defaultShelfLifeDays}天",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isPicked) Color.White.copy(alpha = 0.9f) else KitchenTheme.colors.freshGreen
                                                )
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        // 保鲜贴士
                        val tip = selectedIngredient?.let { ing ->
                            VegetableShelfLifeCatalog.lookup(ing.name)?.storageTip ?: ing.notes.takeIf { it.isNotBlank() }
                        }
                        if (tip != null && selectedIngredient != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = KitchenTheme.colors.tealAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "保鲜参考（默认 ${selectedIngredient.defaultShelfLifeDays} 天）：$tip",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                            }
                        }
                    }
                } else {
                    // 自定义新蔬菜档案表单
                    val matchedCatalog = remember(customName) { VegetableShelfLifeCatalog.lookup(customName) }
                    val duplicates = remember(customName, uiState.ingredients) {
                        val trimmed = customName.trim()
                        if (trimmed.isEmpty()) emptyList()
                        else uiState.ingredients.filter {
                            VegetableShelfLifeCatalog.isSameCanonicalIngredient(it.name, trimmed)
                        }
                    }

                    KitchenCard {
                        Text(
                            text = "自定义蔬菜档案（输入菜名自动匹配权威保质期）",
                            style = MaterialTheme.typography.labelLarge,
                            color = KitchenTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = customName,
                            onValueChange = { newVal ->
                                customName = newVal
                                if (newVal.trim().isEmpty()) {
                                    hasManuallyEditedShelfDays = false
                                }
                                VegetableShelfLifeCatalog.lookup(newVal)?.let { m ->
                                    customCategory = m.category
                                    customUnit = m.defaultUnit
                                    customEmoji = m.emoji
                                    if (!hasManuallyEditedShelfDays) {
                                        customShelfDays = m.defaultShelfLifeDays
                                        shelfLifeDaysForBatch = m.defaultShelfLifeDays
                                    }
                                }
                            },
                            placeholder = { Text("蔬菜/食材名称（如：娃娃菜、口蘑、秋葵）") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (duplicates.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = KitchenTheme.colors.warmOrange.copy(alpha = 0.11f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "⚠️ 检测到已有重复菜品卡片（点选可直接选用，无需重复创建）",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KitchenTheme.colors.warmOrange
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        duplicates.forEach { dup ->
                                            Surface(
                                                onClick = {
                                                    isCustomMode = false
                                                    selectExisting(dup)
                                                    customName = ""
                                                    customImageFilename = null
                                                    hasManuallyEditedShelfDays = false
                                                    repository.showToast("已切换至已有菜品「${dup.name}」")
                                                },
                                                shape = CircleShape,
                                                color = KitchenTheme.colors.warmOrange
                                            ) {
                                                Text(
                                                    text = "${dup.emoji} 点选已有「${dup.name}」(${dup.defaultShelfLifeDays}天)",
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

                        if (matchedCatalog != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${matchedCatalog.emoji} 已自动匹配参考保质期：${matchedCatalog.defaultShelfLifeDays} 天 · ${matchedCatalog.storageTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KitchenTheme.colors.freshGreen
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("食材分类", style = MaterialTheme.typography.labelMedium, color = KitchenTheme.colors.secondaryText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IngredientCategory.entries.forEach { cat ->
                                val active = customCategory == cat
                                Surface(
                                    onClick = {
                                        customCategory = cat
                                        customUnit = cat.defaultUnit
                                        if (!hasManuallyEditedShelfDays) {
                                            customShelfDays = cat.defaultShelfLifeDays
                                            shelfLifeDaysForBatch = cat.defaultShelfLifeDays
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (active) Color(cat.colorHex) else KitchenTheme.colors.subtleFill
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

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("计量单位", style = MaterialTheme.typography.labelMedium)
                            OutlinedTextField(
                                value = customUnit,
                                onValueChange = { customUnit = it },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.width(90.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                unitChoices.forEach { u ->
                                    Surface(
                                        onClick = { customUnit = u },
                                        shape = CircleShape,
                                        color = if (customUnit == u) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill
                                    ) {
                                        Text(
                                            text = u,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (customUnit == u) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("默认保鲜天数", style = MaterialTheme.typography.labelLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    hasManuallyEditedShelfDays = true
                                    customShelfDays = max(1, customShelfDays - 1)
                                    shelfLifeDaysForBatch = customShelfDays
                                }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = "减少天数") }
                                Text(
                                    text = "${customShelfDays} 天",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.widthIn(min = 50.dp),
                                    textAlign = TextAlign.Center
                                )
                                IconButton(onClick = {
                                    hasManuallyEditedShelfDays = true
                                    customShelfDays = (customShelfDays + 1).coerceAtMost(60)
                                    shelfLifeDaysForBatch = customShelfDays
                                }) {
                                    Icon(
                                        Icons.Rounded.AddCircle,
                                        contentDescription = "增加天数",
                                        tint = KitchenTheme.colors.freshGreen
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            emojiChoices.forEach { e ->
                                Surface(
                                    onClick = { customEmoji = e },
                                    shape = CircleShape,
                                    color = if (customEmoji == e) KitchenTheme.colors.freshGreen.copy(alpha = 0.22f) else Color.Transparent
                                ) {
                                    Text(text = e, fontSize = 22.sp, modifier = Modifier.padding(6.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val previewFile = customImageFilename?.let { imageStorage.getImageFile(it) }
                            if (previewFile != null && customImageFilename != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(previewFile).build(),
                                    contentDescription = "食材预览图",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onInspectPhoto(
                                                PreviewPhotoItem(
                                                    imageFilename = customImageFilename!!,
                                                    title = customName.ifBlank { "蔬菜预览图" }
                                                )
                                            )
                                        }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (previewFile != null) "更换实拍图" else "上传实拍图（可选）")
                            }
                            if (customImageFilename != null) {
                                TextButton(onClick = { customImageFilename = null }) {
                                    Text("移除", color = KitchenTheme.colors.coralRed)
                                }
                            }
                        }
                    }
                }

                // 批次数量与保鲜倒计时
                KitchenCard {
                    Text(
                        text = "入库数量与保鲜倒计时",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("买回数量", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    quantity = max(0.5, ((quantity - 0.5) * 10.0).roundToLong() / 10.0)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.RemoveCircle, contentDescription = "减少数量", modifier = Modifier.size(28.dp))
                            }
                            Text(
                                text = "${QuantityFormatter.format(quantity)} $currentUnit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 68.dp)
                            )
                            IconButton(
                                onClick = {
                                    quantity = ((quantity + 0.5) * 10.0).roundToLong() / 10.0
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AddCircle,
                                    contentDescription = "增加数量",
                                    tint = KitchenTheme.colors.freshGreen,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    val expiryDate = today.plusDays(shelfLifeDaysForBatch.toLong())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("保鲜时长与预计到期", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "预计 ${shortDayFormatter.format(expiryDate)} 到期",
                                style = MaterialTheme.typography.labelSmall,
                                color = KitchenTheme.colors.freshGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { shelfLifeDaysForBatch = max(0, shelfLifeDaysForBatch - 1) },
                                modifier = Modifier.size(44.dp)
                            ) { Icon(Icons.Rounded.RemoveCircle, contentDescription = "减少天数") }
                            Text(
                                text = "${shelfLifeDaysForBatch} 天",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 48.dp)
                            )
                            IconButton(
                                onClick = { shelfLifeDaysForBatch = (shelfLifeDaysForBatch + 1).coerceAtMost(60) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AddCircle,
                                    contentDescription = "增加天数",
                                    tint = KitchenTheme.colors.warmOrange
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 3, 5, 7, 14).forEach { days ->
                            val active = shelfLifeDaysForBatch == days
                            Surface(
                                onClick = { shelfLifeDaysForBatch = days },
                                shape = CircleShape,
                                color = if (active) KitchenTheme.colors.warmOrange else KitchenTheme.colors.subtleFill,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${days}天",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = batchNote,
                        onValueChange = { batchNote = it },
                        placeholder = { Text("备注（可选，如：超市打折、放冷藏下层）") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 连续批量入库主按钮
                Button(
                    onClick = { saveStock(dismissAfter = false) },
                    enabled = canSave,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KitchenTheme.colors.freshGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.AddCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("放进冰箱，继续录下一菜", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Text(
                    text = if (addedCountInSession > 0) {
                        "本次已连续入库 $addedCountInSession 样食材，录完点左上角「完成」即可。"
                    } else {
                        "逛完菜市场买回多种菜时，点上方按钮可连续快速录入，无需反复开关弹窗。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = KitchenTheme.colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    val dupMsg = duplicateAlertMessage
    if (dupMsg != null) {
        AlertDialog(
            onDismissRequest = {
                duplicateAlertMessage = null
                if (pendingDismissAfterAlert) {
                    pendingDismissAfterAlert = false
                    onDismiss()
                }
            },
            title = { Text("已添加重复菜品") },
            text = { Text(dupMsg) },
            confirmButton = {
                TextButton(onClick = {
                    duplicateAlertMessage = null
                    if (pendingDismissAfterAlert) {
                        pendingDismissAfterAlert = false
                        onDismiss()
                    }
                }) { Text("知道了") }
            }
        )
    }
}

/**
 * 单种食材详情弹窗：改名/换图/批次增删改/查关联菜谱/删除档案
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientDetailSheet(
    ingredientId: String,
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onCookRecipe: (Recipe) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate
    val scope = rememberCoroutineScope()

    val ingredient = remember(ingredientId, uiState.ingredients) {
        uiState.ingredients.firstOrNull { it.id == ingredientId }
    }
    val batches = remember(ingredientId, uiState.stockBatches) {
        repository.batchesFor(ingredientId)
    }
    val linkedRecipes = remember(ingredientId, uiState.recipes) {
        repository.recipesUsing(ingredientId)
    }

    var isEditingInfo by remember { mutableStateOf(false) }
    var editName by remember(ingredient?.id) { mutableStateOf(ingredient?.name.orEmpty()) }
    var editUnit by remember(ingredient?.id) { mutableStateOf(ingredient?.unit.orEmpty()) }
    var editCategory by remember(ingredient?.id) { mutableStateOf(ingredient?.category ?: IngredientCategory.LEAFY_GREEN) }
    var editShelfDays by remember(ingredient?.id) { mutableIntStateOf(ingredient?.defaultShelfLifeDays ?: 5) }
    var editNotes by remember(ingredient?.id) { mutableStateOf(ingredient?.notes.orEmpty()) }

    var newBatchQty by remember { mutableDoubleStateOf(2.0) }
    var newBatchShelfDays by remember(ingredient?.id) { mutableIntStateOf(ingredient?.defaultShelfLifeDays ?: 5) }
    var showingDeleteConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { imageStorage.saveImageFromUri(uri) }
                if (saved != null) {
                    val latest = repository.ingredientById(ingredientId)
                    if (latest != null) {
                        repository.upsertIngredient(latest.copy(imageFilename = saved))
                        repository.showToast("已更新「${latest.name}」实拍预览图")
                    } else {
                        imageStorage.deleteImage(saved)
                    }
                }
            }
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
            Surface(color = KitchenTheme.colors.cardSurface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = ingredient?.name ?: "食材详情",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onDismiss) {
                        Text("完成", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (ingredient == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("该食材档案不存在或已删除", color = KitchenTheme.colors.secondaryText)
                }
            } else {
                val hasPhoto = imageStorage.hasImage(ingredient.imageFilename)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 基本信息与图片操作
                    KitchenCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            IngredientAvatarView(
                                ingredient = ingredient,
                                imageStorage = imageStorage,
                                size = 70.dp,
                                onInspectPhoto = onInspectPhoto
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = ingredient.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${ingredient.category.rawValue} · 默认保鲜 ${ingredient.defaultShelfLifeDays} 天",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                                if (hasPhoto) {
                                    Text(
                                        text = "点击左侧图片可看高清大图",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KitchenTheme.colors.freshGreen
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (hasPhoto) "更换实拍图" else "上传实拍图")
                            }
                            if (hasPhoto) {
                                TextButton(onClick = {
                                    repository.upsertIngredient(ingredient.copy(imageFilename = null))
                                    repository.showToast("已移除实拍预览图")
                                }) {
                                    Text("移除图片", color = KitchenTheme.colors.coralRed)
                                }
                            }
                        }

                        HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isEditingInfo = !isEditingInfo }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("修改名称 / 单位 / 默认保鲜期", style = MaterialTheme.typography.labelLarge)
                            }
                            Icon(
                                imageVector = if (isEditingInfo) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (isEditingInfo) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = editName,
                                onValueChange = { editName = it },
                                label = { Text("自定义名称") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IngredientCategory.entries.forEach { cat ->
                                    Surface(
                                        onClick = { editCategory = cat },
                                        shape = CircleShape,
                                        color = if (editCategory == cat) Color(cat.colorHex) else KitchenTheme.colors.subtleFill
                                    ) {
                                        Text(
                                            text = cat.rawValue,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (editCategory == cat) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = editUnit,
                                    onValueChange = { editUnit = it },
                                    label = { Text("单位") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(100.dp)
                                )
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text("默认保鲜", style = MaterialTheme.typography.bodySmall)
                                    IconButton(onClick = { editShelfDays = max(1, editShelfDays - 1) }) {
                                        Icon(Icons.Rounded.RemoveCircle, contentDescription = null)
                                    }
                                    Text("${editShelfDays}天", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { editShelfDays = (editShelfDays + 1).coerceAtMost(60) }) {
                                        Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = editNotes,
                                onValueChange = { editNotes = it },
                                label = { Text("储存贴士") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val latest = repository.ingredientById(ingredientId) ?: return@Button
                                    val updated = latest.copy(
                                        name = editName.trim().ifEmpty { latest.name },
                                        unit = editUnit.trim().ifEmpty { latest.unit },
                                        category = editCategory,
                                        defaultShelfLifeDays = max(1, editShelfDays),
                                        notes = editNotes.trim()
                                    )
                                    repository.upsertIngredient(updated)
                                    repository.showToast("已更新「${updated.name}」档案")
                                    isEditingInfo = false
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("保存档案修改", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // 现有保鲜批次
                    KitchenCard {
                        Text(
                            text = "冰箱现有批次（共 ${batches.size} 批，按到期先后自动消耗）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (batches.isEmpty()) {
                            Text(
                                text = "冰箱目前没有 ${ingredient.name} 库存",
                                style = MaterialTheme.typography.bodySmall,
                                color = KitchenTheme.colors.secondaryText
                            )
                        } else {
                            batches.forEachIndexed { idx, batch ->
                                if (idx > 0) {
                                    HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
                                }
                                BatchEditorRow(
                                    batch = batch,
                                    unit = ingredient.unit,
                                    today = today,
                                    onUpdate = { repository.updateStockBatch(it) },
                                    onDelete = { repository.deleteStockBatch(batch.id) }
                                )
                            }
                        }
                    }

                    // 快捷补新批次
                    KitchenCard {
                        Text(
                            text = "快速补录一批新的 ${ingredient.name}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("数量：${QuantityFormatter.format(newBatchQty)} ${ingredient.unit}", fontWeight = FontWeight.SemiBold)
                            Row {
                                IconButton(onClick = {
                                    newBatchQty = max(0.5, ((newBatchQty - 0.5) * 10.0).roundToLong() / 10.0)
                                }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = null) }
                                IconButton(onClick = {
                                    newBatchQty = ((newBatchQty + 0.5) * 10.0).roundToLong() / 10.0
                                }) { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen) }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val expDate = today.plusDays(newBatchShelfDays.toLong())
                            Text("保鲜 ${newBatchShelfDays} 天（${shortDayFormatter.format(expDate)} 到期）", style = MaterialTheme.typography.bodySmall)
                            Row {
                                IconButton(onClick = { newBatchShelfDays = max(1, newBatchShelfDays - 1) }) {
                                    Icon(Icons.Rounded.RemoveCircle, contentDescription = null)
                                }
                                IconButton(onClick = { newBatchShelfDays = (newBatchShelfDays + 1).coerceAtMost(60) }) {
                                    Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.warmOrange)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                repository.addStockBatch(
                                    ingredientId = ingredient.id,
                                    quantity = newBatchQty,
                                    purchaseDate = today,
                                    expirationDate = today.plusDays(newBatchShelfDays.toLong()),
                                    note = "详情页快捷补货"
                                )
                                repository.showToast("已补充 ${QuantityFormatter.format(newBatchQty)}${ingredient.unit} ${ingredient.name}")
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KitchenTheme.colors.freshGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("添加这批入库", fontWeight = FontWeight.Bold)
                        }
                    }

                    // 关联拿手菜
                    if (linkedRecipes.isNotEmpty()) {
                        KitchenCard {
                            Text(
                                text = "能用到「${ingredient.name}」的拿手菜",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            linkedRecipes.forEachIndexed { idx, recipe ->
                                if (idx > 0) {
                                    HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 6.dp))
                                }
                                val rec = repository.recommendation(recipe, today)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(recipe.emoji, fontSize = 22.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(recipe.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (rec.canCookNow) "✅ 食材齐全可直接做" else "还差 ${rec.requiredMissingCount} 样食材",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rec.canCookNow) KitchenTheme.colors.freshGreen else KitchenTheme.colors.warmOrange
                                        )
                                    }
                                    Button(
                                        onClick = { onCookRecipe(recipe) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text("去做", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }

                    // 删除档案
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
                        Text("删除「${ingredient.name}」食材档案", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (showingDeleteConfirm) {
                    AlertDialog(
                        onDismissRequest = { showingDeleteConfirm = false },
                        title = { Text("确定永久删除「${ingredient.name}」吗？") },
                        text = { Text("删除后将同步移除该食材的库存批次与菜谱绑定关系。") },
                        confirmButton = {
                            TextButton(onClick = {
                                showingDeleteConfirm = false
                                repository.deleteIngredient(ingredient.id)
                                onDismiss()
                            }) { Text("确认删除", color = KitchenTheme.colors.coralRed, fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showingDeleteConfirm = false }) { Text("取消") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchEditorRow(
    batch: StockBatch,
    unit: String,
    today: LocalDate,
    onUpdate: (StockBatch) -> Unit,
    onDelete: () -> Unit
) {
    val days = batch.daysRemaining(today)
    val status = batch.freshnessStatus(today)
    val expDate = IsoTime.parseLocalDate(batch.expirationDate)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FreshnessBadge(daysRemaining = days, status = status)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val next = max(0.0, ((batch.quantity - 0.5) * 10.0).roundToLong() / 10.0)
                        onUpdate(batch.copy(quantity = next))
                    },
                    modifier = Modifier.size(44.dp)
                ) { Icon(Icons.Rounded.RemoveCircle, contentDescription = "减少数量") }

                Text(
                    text = "${QuantityFormatter.format(batch.quantity)} $unit",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.widthIn(min = 52.dp),
                    textAlign = TextAlign.Center
                )

                IconButton(
                    onClick = {
                        val next = ((batch.quantity + 0.5) * 10.0).roundToLong() / 10.0
                        onUpdate(batch.copy(quantity = next))
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        Icons.Rounded.AddCircle,
                        contentDescription = "增加数量",
                        tint = KitchenTheme.colors.freshGreen
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "到期：${shortDayFormatter.format(expDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = KitchenTheme.colors.secondaryText
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = {
                        onUpdate(batch.copy(expirationDate = IsoTime.localDateToIso(expDate.minusDays(1))))
                    },
                    shape = CircleShape,
                    color = KitchenTheme.colors.subtleFill
                ) {
                    Text("-1天", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                }
                Surface(
                    onClick = {
                        onUpdate(batch.copy(expirationDate = IsoTime.localDateToIso(expDate.plusDays(1))))
                    },
                    shape = CircleShape,
                    color = KitchenTheme.colors.subtleFill
                ) {
                    Text("+1天", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                }
                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("删除此批", color = KitchenTheme.colors.coralRed, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (batch.note.isNotBlank()) {
            Text(
                text = "备注：${batch.note}",
                style = MaterialTheme.typography.labelSmall,
                color = KitchenTheme.colors.secondaryText
            )
        }
    }
}

/**
 * 拍照扫菜入库弹窗：
 * 调用系统相机 TakePicture / 相册选图 + GeminiKitchenService.recognizeVegetables 识别入库；
 * 未配置 API Key 或需要纠错时内置离线 153 种权威蔬菜搜索快捷入库。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraVegetableScannerSheet(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    aiCoordinator: KitchenAiCoordinator,
    prefs: AppPrefs,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    val openAiConfig by prefs.openAiConfigFlow.collectAsState()
    val today = uiState.todayDate
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var recognitionResult by remember { mutableStateOf<VegetableRecognitionResult?>(null) }
    var showCameraRationale by remember { mutableStateOf(false) }

    var confirmedName by remember { mutableStateOf("") }
    var confirmedQuantity by remember { mutableDoubleStateOf(1.0) }
    var confirmedShelfDays by remember { mutableIntStateOf(4) }
    var savePhotoAsAvatar by remember { mutableStateOf(uiState.visionSettings.autoSaveCapturedPhoto) }
    var scannedCount by remember { mutableIntStateOf(0) }
    var manualSearchText by remember { mutableStateOf("") }

    fun applySelectedName(name: String) {
        confirmedName = name
        val existing = uiState.ingredients.firstOrNull {
            VegetableShelfLifeCatalog.isSameCanonicalIngredient(it.name, name)
        }
        confirmedShelfDays = existing?.defaultShelfLifeDays
            ?: VegetableShelfLifeCatalog.lookup(name)?.defaultShelfLifeDays
            ?: 4
    }

    fun analyzeUri(uri: Uri) {
        isAnalyzing = true
        recognitionResult = null
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                imageStorage.decodeBitmapFromUri(uri, maxDimension = 1280)
            }
            if (bmp == null) {
                isAnalyzing = false
                repository.showToast("读取照片失败，请重试")
                return@launch
            }
            capturedBitmap = bmp
            val result = aiCoordinator.recognizeVegetables(bmp, uiState.visionSettings)
            isAnalyzing = false
            recognitionResult = result
            confirmedQuantity = result.estimatedQuantity
            applySelectedName(result.primaryName)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            analyzeUri(uri)
        }
    }

    fun launchSystemCamera() {
        val cacheDir = File(context.cacheDir, "camera_scans").apply { if (!exists()) mkdirs() }
        val photoFile = File(cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchSystemCamera()
        } else {
            repository.showToast("未授予相机权限，可使用相册识图或下方离线搜菜入库")
        }
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            analyzeUri(uri)
        }
    }

    fun commitStockAndReset(name: String, qty: Double, shelfDays: Int) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val savedFilename = if (savePhotoAsAvatar && capturedBitmap != null) {
            imageStorage.saveImage(capturedBitmap!!)
        } else {
            null
        }
        val ing = resolveOrCreateIngredientUsingCatalog(
            repository = repository,
            rawName = trimmed,
            imageFilename = savedFilename,
            overrideShelfLifeDays = shelfDays
        )
        repository.addStockBatch(
            ingredientId = ing.id,
            quantity = qty,
            purchaseDate = today,
            expirationDate = today.plusDays(max(1, shelfDays).toLong()),
            note = "拍照识菜入库"
        )
        scannedCount += 1
        repository.showToast("已入库 ${QuantityFormatter.format(qty)}${ing.unit} ${ing.name}（保鲜 ${shelfDays} 天）")
        capturedBitmap = null
        recognitionResult = null
        confirmedName = ""
        confirmedQuantity = 1.0
        manualSearchText = ""
    }

    val badgeLabel = aiCoordinator.activeVisionBadge(uiState.visionSettings, openAiConfig)
    val badgeHighlighted = aiCoordinator.isStoreEdition || uiState.visionSettings.hasGeminiKey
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (scannedCount > 0) "拍照识菜（已入库 $scannedCount 样）" else "拍照识菜入库",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = if (badgeHighlighted) {
                                KitchenTheme.colors.freshGreen.copy(alpha = 0.14f)
                            } else {
                                KitchenTheme.colors.subtleFill
                            }
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (badgeHighlighted) KitchenTheme.colors.freshGreen else KitchenTheme.colors.secondaryText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        TextButton(onClick = onDismiss) {
                            Text(if (scannedCount > 0) "完成" else "关闭", fontWeight = FontWeight.Bold)
                        }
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
                // 拍照 / 相册入口大按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                launchSystemCamera()
                            } else {
                                showCameraRationale = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KitchenTheme.colors.freshGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("拍一张识菜", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            pickPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("相册识图", fontWeight = FontWeight.Bold)
                    }
                }

                // 预览图与识别状态
                val bmp = capturedBitmap
                if (bmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "待识别蔬菜照片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (isAnalyzing) {
                    KitchenCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = KitchenTheme.colors.freshGreen,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 3.dp
                            )
                            Column {
                                Text(
                                    text = if (aiCoordinator.isStoreEdition && !openAiConfig.hasVisionCapability) {
                                        "本机离线视觉模型正在识别食材…"
                                    } else {
                                        "AI 正在精准识别蔬菜…"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "识别完成将自动套用权威冰箱保质期供你确认",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                            }
                        }
                    }
                }

                // 识别结果确认卡
                val result = recognitionResult
                if (!isAnalyzing && result != null) {
                    val catalogEntry = VegetableShelfLifeCatalog.lookup(confirmedName)
                    val displayUnit = uiState.ingredients.firstOrNull {
                        VegetableShelfLifeCatalog.isSameCanonicalIngredient(it.name, confirmedName)
                    }?.unit ?: catalogEntry?.defaultUnit ?: "份"
                    val displayEmoji = catalogEntry?.emoji ?: "🥬"

                    KitchenCard(borderColor = KitchenTheme.colors.freshGreen.copy(alpha = 0.4f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(KitchenTheme.colors.freshGreen.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(displayEmoji, fontSize = 30.sp)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = confirmedName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = result.engineLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KitchenTheme.colors.freshGreen,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(KitchenTheme.colors.freshGreen.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (catalogEntry != null) {
                                    Text(
                                        text = catalogEntry.storageTip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KitchenTheme.colors.secondaryText,
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        if (!result.fallbackNotice.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = result.fallbackNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = KitchenTheme.colors.warmOrange
                            )
                        }

                        if (result.candidates.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "相近候选（点一下快速切换）：",
                                style = MaterialTheme.typography.labelSmall,
                                color = KitchenTheme.colors.secondaryText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                result.candidates.forEach { cand ->
                                    val active = cand == confirmedName
                                    Surface(
                                        onClick = { applySelectedName(cand) },
                                        shape = CircleShape,
                                        color = if (active) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill
                                    ) {
                                        Text(
                                            text = cand,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("数量（$displayUnit）", style = MaterialTheme.typography.labelSmall, color = KitchenTheme.colors.secondaryText)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        confirmedQuantity = max(0.5, ((confirmedQuantity - 0.5) * 10.0).roundToLong() / 10.0)
                                    }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = null) }
                                    Text(QuantityFormatter.format(confirmedQuantity), fontWeight = FontWeight.Bold)
                                    IconButton(onClick = {
                                        confirmedQuantity = ((confirmedQuantity + 0.5) * 10.0).roundToLong() / 10.0
                                    }) { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen) }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("默认保质期（天）", style = MaterialTheme.typography.labelSmall, color = KitchenTheme.colors.secondaryText)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { confirmedShelfDays = max(1, confirmedShelfDays - 1) }) {
                                        Icon(Icons.Rounded.RemoveCircle, contentDescription = null)
                                    }
                                    Text("${confirmedShelfDays}天", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { confirmedShelfDays = (confirmedShelfDays + 1).coerceAtMost(60) }) {
                                        Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.warmOrange)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("顺手存为该蔬菜实拍图", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = savePhotoAsAvatar, onCheckedChange = { savePhotoAsAvatar = it })
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                commitStockAndReset(confirmedName, confirmedQuantity, confirmedShelfDays)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KitchenTheme.colors.freshGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("确认正确 · 入库并继续扫", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 离线词库快捷搜索入库（未配 Key 或人工纠错时一秒选中入库）
                KitchenCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = KitchenTheme.colors.warmOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (uiState.visionSettings.hasGeminiKey) "识别不准？手动搜菜快捷入库" else "离线词库快捷搜菜入库（153 种）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = manualSearchText,
                        onValueChange = { manualSearchText = it },
                        placeholder = { Text("输入菜名或别称（如：油麦菜、青椒、土豆）") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val manualHits = remember(manualSearchText) {
                        VegetableShelfLifeCatalog.search(manualSearchText, limit = 16)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    manualHits.chunked(2).forEachIndexed { rIdx, rowItems ->
                        if (rIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { entry ->
                                Surface(
                                    onClick = {
                                        commitStockAndReset(
                                            name = entry.name,
                                            qty = 1.0,
                                            shelfDays = entry.defaultShelfLifeDays
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = KitchenTheme.colors.subtleFill,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(entry.emoji, fontSize = 15.sp)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "+1${entry.defaultUnit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KitchenTheme.colors.freshGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    val trimmedManual = manualSearchText.trim()
                    if (trimmedManual.isNotEmpty() && manualHits.none { it.name == trimmedManual }) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val shelf = VegetableShelfLifeCatalog.lookup(trimmedManual)?.defaultShelfLifeDays ?: 4
                                commitStockAndReset(trimmedManual, 1.0, shelf)
                            },
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("直接将「$trimmedManual」入库冰箱", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showCameraRationale) {
        PermissionRationaleDialog(
            icon = KitchenPermissionRationales.cameraIcon,
            title = KitchenPermissionRationales.CAMERA_TITLE,
            purpose = KitchenPermissionRationales.CAMERA_PURPOSE,
            onConfirm = {
                showCameraRationale = false
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onDismiss = { showCameraRationale = false }
        )
    }
}
