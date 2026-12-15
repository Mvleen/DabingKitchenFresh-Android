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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.ArrowCircleRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeCategory
import com.home.dabingkitchenfresh.model.ShoppingItem
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import com.home.dabingkitchenfresh.ui.components.EmptyKitchenCard
import com.home.dabingkitchenfresh.ui.components.IngredientAvatarView
import com.home.dabingkitchenfresh.ui.components.KitchenCard
import com.home.dabingkitchenfresh.ui.components.PreviewPhotoItem
import com.home.dabingkitchenfresh.ui.components.resolveOrCreateIngredientUsingCatalog
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

private data class AggregatedShoppingNeed(
    val ingredient: Ingredient,
    val totalRequired: Double,
    val availableFresh: Double,
    val expiredInFridge: Double,
    val toBuyAmount: Double,
    val sourceRecipeNames: List<String>
)

/**
 * 买菜清单主屏：
 * 顶部紧凑分段切换「买菜清单」与「按谱买菜」
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    externalAddTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    var activeSegment by remember { mutableIntStateOf(0) } // 0=买菜清单, 1=按谱买菜
    var showingAddSheet by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(externalAddTrigger) {
        if (externalAddTrigger > 0) {
            showingAddSheet = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KitchenTheme.colors.groupedBackground)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SegmentedButton(
                selected = activeSegment == 0,
                onClick = { activeSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) { Text("🛒 买菜清单", fontWeight = FontWeight.Bold) }
            SegmentedButton(
                selected = activeSegment == 1,
                onClick = { activeSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) { Text("📋 按谱买菜", fontWeight = FontWeight.Bold) }
        }

        if (activeSegment == 0) {
            ShoppingListTabContent(
                repository = repository,
                imageStorage = imageStorage,
                onOpenAddSheet = { showingAddSheet = true },
                onInspectPhoto = onInspectPhoto,
                modifier = Modifier.weight(1f)
            )
        } else {
            MealPlanShoppingTabContent(
                repository = repository,
                imageStorage = imageStorage,
                onInspectPhoto = onInspectPhoto,
                onNavigateToShoppingList = { activeSegment = 0 },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showingAddSheet) {
        AddShoppingItemSheet(
            repository = repository,
            onDismiss = { showingAddSheet = false }
        )
    }
}

@Composable
private fun ShoppingListTabContent(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onOpenAddSheet: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val pending = remember(uiState.shoppingItems) { uiState.shoppingItems.filter { !it.isChecked } }
    val checked = remember(uiState.shoppingItems) { uiState.shoppingItems.filter { it.isChecked } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 已勾选一键入库横幅
        if (checked.isNotEmpty()) {
            item(key = "shopping_checkin_banner") {
                Surface(
                    onClick = { repository.moveCheckedShoppingToFridge() },
                    shape = RoundedCornerShape(20.dp),
                    color = KitchenTheme.colors.freshGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Kitchen,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "把已勾选的 ${checked.size} 样菜一键放进冰箱",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "自动按各类蔬菜默认保鲜天数开启倒计时",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ArrowCircleRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        if (uiState.shoppingItems.isEmpty()) {
            item(key = "shopping_empty") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.ShoppingCart,
                    title = "买菜清单是空的",
                    description = "在菜谱详情点「缺料加清单」、用「按谱买菜」一键生成，或点右上角「记一项菜」",
                    action = {
                        Button(onClick = onOpenAddSheet, shape = CircleShape) {
                            Text("记一项要买的菜")
                        }
                    }
                )
            }
        } else {
            if (pending.isNotEmpty()) {
                item(key = "pending_header") {
                    Text(
                        text = "待购买（${pending.size}）",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = KitchenTheme.colors.secondaryText
                    )
                }
                item(key = "pending_card") {
                    KitchenCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        pending.forEachIndexed { idx, item ->
                            val ing = uiState.ingredients.firstOrNull { it.id == item.ingredientId }
                            if (ing != null) {
                                if (idx > 0) HorizontalDivider(color = KitchenTheme.colors.cardBorder)
                                ShoppingItemRow(
                                    item = item,
                                    ingredient = ing,
                                    imageStorage = imageStorage,
                                    onToggle = { repository.toggleShoppingItem(item.id) },
                                    onDecrement = { repository.updateShoppingItemQuantity(item.id, -0.5) },
                                    onIncrement = { repository.updateShoppingItemQuantity(item.id, 0.5) },
                                    onDelete = { repository.deleteShoppingItem(item.id) },
                                    onInspectPhoto = onInspectPhoto
                                )
                            }
                        }
                    }
                }
            }

            if (checked.isNotEmpty()) {
                item(key = "checked_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "已买好（${checked.size}）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.secondaryText
                        )
                        TextButton(onClick = { repository.clearCheckedShoppingItems() }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = KitchenTheme.colors.coralRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("清空已购", color = KitchenTheme.colors.coralRed, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                item(key = "checked_card") {
                    KitchenCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        checked.forEachIndexed { idx, item ->
                            val ing = uiState.ingredients.firstOrNull { it.id == item.ingredientId }
                            if (ing != null) {
                                if (idx > 0) HorizontalDivider(color = KitchenTheme.colors.cardBorder)
                                ShoppingItemRow(
                                    item = item,
                                    ingredient = ing,
                                    imageStorage = imageStorage,
                                    onToggle = { repository.toggleShoppingItem(item.id) },
                                    onDecrement = { repository.updateShoppingItemQuantity(item.id, -0.5) },
                                    onIncrement = { repository.updateShoppingItemQuantity(item.id, 0.5) },
                                    onDelete = { repository.deleteShoppingItem(item.id) },
                                    onInspectPhoto = onInspectPhoto
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    ingredient: Ingredient,
    imageStorage: ImageStorage,
    onToggle: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onDelete: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (item.isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (item.isChecked) "取消勾选" else "标记已买",
                tint = if (item.isChecked) KitchenTheme.colors.freshGreen else KitchenTheme.colors.secondaryText,
                modifier = Modifier.size(26.dp)
            )
        }

        IngredientAvatarView(
            ingredient = ingredient,
            imageStorage = imageStorage,
            size = 40.dp,
            onInspectPhoto = onInspectPhoto
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = ingredient.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (item.isChecked) KitchenTheme.colors.secondaryText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "入库保鲜 ${ingredient.defaultShelfLifeDays} 天",
                style = MaterialTheme.typography.labelSmall,
                color = KitchenTheme.colors.secondaryText
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.RemoveCircle, contentDescription = "减少", tint = KitchenTheme.colors.secondaryText, modifier = Modifier.size(22.dp))
            }
            Text(
                text = "${QuantityFormatter.format(item.quantity)}${ingredient.unit}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (item.isChecked) KitchenTheme.colors.secondaryText else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 46.dp)
            )
            IconButton(onClick = onIncrement, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.AddCircle, contentDescription = "增加", tint = KitchenTheme.colors.freshGreen, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = KitchenTheme.colors.coralRed, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun MealPlanShoppingTabContent(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onNavigateToShoppingList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate
    val clipboardManager = LocalClipboardManager.current

    var selectedRecipeIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val multipliers = remember { mutableStateMapOf<String, Int>() }
    var searchText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<RecipeCategory?>(null) }
    var deductFridgeStock by remember { mutableStateOf(true) }
    var includeOptional by remember { mutableStateOf(false) }

    val validIds = remember(uiState.recipes) { uiState.recipes.map { it.id }.toSet() }
    val activeSelectedIds = selectedRecipeIds.intersect(validIds)
    val selectedRecipes = remember(uiState.recipes, activeSelectedIds) {
        uiState.recipes.filter { it.id in activeSelectedIds }
    }

    val aggregated = remember(selectedRecipes, multipliers.toMap(), deductFridgeStock, includeOptional, uiState.ingredients, uiState.stockBatches, today) {
        computeAggregatedNeeds(
            recipes = selectedRecipes,
            multipliers = multipliers,
            deductFridgeStock = deductFridgeStock,
            includeOptional = includeOptional,
            repository = repository,
            today = today
        )
    }
    val needToBuy = remember(aggregated) { aggregated.filter { it.toBuyAmount > 0.0001 } }
    val alreadyCovered = remember(aggregated) { aggregated.filter { it.toBuyAmount <= 0.0001 } }

    val q = searchText.trim()
    val filteredRecipes = remember(uiState.recipes, q, selectedCategory, uiState.ingredients) {
        uiState.recipes.filter { recipe ->
            val catOk = selectedCategory == null || recipe.category == selectedCategory
            if (!catOk) return@filter false
            if (q.isEmpty()) return@filter true
            if (recipe.name.contains(q, ignoreCase = true)) return@filter true
            recipe.ingredients.any { spec ->
                val ing = uiState.ingredients.firstOrNull { it.id == spec.ingredientId } ?: return@any false
                VegetableShelfLifeCatalog.matches(ing.name, q)
            }
        }
    }

    val indigo = KitchenTheme.colors.indigoAccent

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 第一步：选定想做的菜谱
        item(key = "plan_step1_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("第一步：选定想做的菜谱（可多选）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("自动汇总同类食材并扣除冰箱已有新鲜库存", style = MaterialTheme.typography.bodySmall, color = KitchenTheme.colors.secondaryText)
                    }
                    if (activeSelectedIds.isNotEmpty()) {
                        TextButton(onClick = {
                            selectedRecipeIds = emptySet()
                            multipliers.clear()
                        }) { Text("清空 (${activeSelectedIds.size})") }
                    }
                }

                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text("搜想做的菜名或食材…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { selectedCategory = null },
                        shape = CircleShape,
                        color = if (selectedCategory == null) indigo else KitchenTheme.colors.cardSurface,
                        border = if (selectedCategory == null) null else BorderStroke(1.dp, KitchenTheme.colors.cardBorder)
                    ) {
                        Text(
                            text = "全部 (${uiState.recipes.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedCategory == null) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    RecipeCategory.entries.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = if (active) null else cat },
                            shape = CircleShape,
                            color = if (active) indigo else KitchenTheme.colors.cardSurface,
                            border = if (active) null else BorderStroke(1.dp, KitchenTheme.colors.cardBorder)
                        ) {
                            Text(
                                text = cat.rawValue,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredRecipes.isEmpty()) {
            item(key = "plan_no_recipes") {
                EmptyKitchenCard(
                    icon = Icons.Rounded.ShoppingBag,
                    title = if (uiState.recipes.isEmpty()) "还没有可选择的菜谱" else "没有找到符合条件的菜谱",
                    description = if (uiState.recipes.isEmpty()) "请先到「菜谱」新建几道拿手菜，再来一键生成采购清单" else "换个关键词或切换分类看看"
                )
            }
        } else {
            items(items = filteredRecipes.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowRecipes ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowRecipes.forEach { recipe ->
                        val isSel = recipe.id in activeSelectedIds
                        val mult = multipliers[recipe.id] ?: 1
                        val rec = repository.recommendation(recipe, today)
                        PlanRecipeSelectCard(
                            recipe = recipe,
                            canCookNow = rec.canCookNow,
                            missingCount = rec.requiredMissingCount,
                            isSelected = isSel,
                            multiplier = mult,
                            accent = indigo,
                            onToggle = {
                                if (isSel) {
                                    selectedRecipeIds = selectedRecipeIds - recipe.id
                                    multipliers.remove(recipe.id)
                                } else {
                                    selectedRecipeIds = selectedRecipeIds + recipe.id
                                    multipliers[recipe.id] = 1
                                }
                            },
                            onMultiplierChange = { next -> multipliers[recipe.id] = next.coerceIn(1, 6) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowRecipes.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // 第二步：汇总采购结果
        if (selectedRecipes.isNotEmpty()) {
            val recipeNamesLine = selectedRecipes.joinToString("、") { r ->
                val m = multipliers[r.id] ?: 1
                if (m > 1) "${r.name}×$m" else r.name
            }

            item(key = "plan_step2_controls") {
                KitchenCard {
                    Text("第二步：自动生成采购清单", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "已选菜谱：$recipeNamesLine",
                        style = MaterialTheme.typography.bodySmall,
                        color = KitchenTheme.colors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("自动扣减冰箱现有可用库存", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = deductFridgeStock, onCheckedChange = { deductFridgeStock = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("包含可选配菜", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = includeOptional, onCheckedChange = { includeOptional = it })
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val pairs = needToBuy.map { it.ingredient.id to it.toBuyAmount }
                            repository.addBatchToShoppingList(pairs)
                        },
                        enabled = needToBuy.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = indigo, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (needToBuy.isEmpty()) "无需采购" else "一键加入买菜清单（${needToBuy.size} 样）",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("【大饼鲜厨记 · 采购清单】")
                                    appendLine("计划菜谱：$recipeNamesLine")
                                    appendLine()
                                    needToBuy.forEach { need ->
                                        appendLine("□ ${need.ingredient.name}：${QuantityFormatter.format(need.toBuyAmount)} ${need.ingredient.unit}")
                                    }
                                }
                                clipboardManager.setText(AnnotatedString(text))
                                repository.showToast("已复制 ${needToBuy.size} 样采购清单，可直接粘贴发微信")
                            },
                            enabled = needToBuy.isNotEmpty(),
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("复制发微信", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onNavigateToShoppingList,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowCircleRight, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("去买菜清单", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 需要采购清单卡
            item(key = "plan_need_to_buy") {
                if (needToBuy.isEmpty()) {
                    KitchenCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen, modifier = Modifier.size(28.dp))
                            Column {
                                Text(
                                    text = if (alreadyCovered.isEmpty()) "所选菜谱暂未关联具体食材" else "冰箱现有食材已全部够用，无需采购！",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (alreadyCovered.isEmpty()) KitchenTheme.colors.secondaryText else KitchenTheme.colors.freshGreen
                                )
                                Text(
                                    text = if (alreadyCovered.isEmpty()) "可以去「我的菜谱」关联所需食材" else "可直接开火做菜，或关闭「自动扣减冰箱库存」查看全量备料",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KitchenTheme.colors.secondaryText
                                )
                            }
                        }
                    }
                } else {
                    KitchenCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🛍️ 需要采购（${needToBuy.size} 样）",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = KitchenTheme.colors.coralRed
                            )
                            Text(
                                text = "同种食材已合并",
                                style = MaterialTheme.typography.labelSmall,
                                color = KitchenTheme.colors.secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        needToBuy.forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
                            ProcurementNeedRow(
                                item = item,
                                isNeeded = true,
                                imageStorage = imageStorage,
                                onAddSingle = {
                                    repository.addToShoppingList(item.ingredient.id, item.toBuyAmount)
                                    repository.showToast("已将 ${QuantityFormatter.format(item.toBuyAmount)}${item.ingredient.unit}${item.ingredient.name} 加入清单")
                                },
                                onInspectPhoto = onInspectPhoto
                            )
                        }
                    }
                }
            }

            if (alreadyCovered.isNotEmpty()) {
                item(key = "plan_already_covered") {
                    KitchenCard {
                        Text(
                            text = "✅ 冰箱已有且够用 · 无需购买（${alreadyCovered.size} 样）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = KitchenTheme.colors.freshGreen
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        alreadyCovered.forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider(color = KitchenTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
                            ProcurementNeedRow(
                                item = item,
                                isNeeded = false,
                                imageStorage = imageStorage,
                                onAddSingle = {},
                                onInspectPhoto = onInspectPhoto
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanRecipeSelectCard(
    recipe: Recipe,
    canCookNow: Boolean,
    missingCount: Int,
    isSelected: Boolean,
    multiplier: Int,
    accent: Color,
    onToggle: () -> Unit,
    onMultiplierChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accent else KitchenTheme.colors.cardSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) accent else KitchenTheme.colors.cardBorder
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) Color.White.copy(alpha = 0.22f) else KitchenTheme.colors.subtleFill),
                    contentAlignment = Alignment.Center
                ) {
                    Text(recipe.emoji, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recipe.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            recipe.ingredients.isEmpty() -> "未关联食材"
                            canCookNow -> "冰箱齐全"
                            else -> "缺 ${missingCount} 样"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Color.White.copy(alpha = 0.88f) else if (canCookNow) KitchenTheme.colors.freshGreen else KitchenTheme.colors.warmOrange
                    )
                }
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else KitchenTheme.colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (isSelected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("份数", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onMultiplierChange(multiplier - 1) },
                            enabled = multiplier > 1,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.RemoveCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text("×$multiplier", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = { onMultiplierChange(multiplier + 1) },
                            enabled = multiplier < 6,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProcurementNeedRow(
    item: AggregatedShoppingNeed,
    isNeeded: Boolean,
    imageStorage: ImageStorage,
    onAddSingle: () -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit
) {
    val unit = item.ingredient.unit
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IngredientAvatarView(
            ingredient = item.ingredient,
            imageStorage = imageStorage,
            size = 42.dp,
            onInspectPhoto = onInspectPhoto
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.ingredient.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "用于：${item.sourceRecipeNames.joinToString("、")}",
                style = MaterialTheme.typography.labelSmall,
                color = KitchenTheme.colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "共需 ${QuantityFormatter.format(item.totalRequired)}$unit · 冰箱可用 ${QuantityFormatter.format(item.availableFresh)}$unit",
                style = MaterialTheme.typography.labelSmall,
                color = if (item.availableFresh > 0) KitchenTheme.colors.freshGreen else KitchenTheme.colors.secondaryText
            )
            if (item.expiredInFridge > 0.0001) {
                Text(
                    text = "另有过期 ${QuantityFormatter.format(item.expiredInFridge)}$unit 已排除",
                    style = MaterialTheme.typography.labelSmall,
                    color = KitchenTheme.colors.coralRed
                )
            }
        }
        if (isNeeded) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "买 ${QuantityFormatter.format(item.toBuyAmount)}$unit",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = KitchenTheme.colors.coralRed
                )
                Surface(
                    onClick = onAddSingle,
                    shape = CircleShape,
                    color = KitchenTheme.colors.indigoAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "+ 加入",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KitchenTheme.colors.indigoAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        } else {
            Text(
                text = "已够用",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = KitchenTheme.colors.freshGreen,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(KitchenTheme.colors.freshGreen.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

private fun computeAggregatedNeeds(
    recipes: List<Recipe>,
    multipliers: Map<String, Int>,
    deductFridgeStock: Boolean,
    includeOptional: Boolean,
    repository: KitchenRepository,
    today: LocalDate
): List<AggregatedShoppingNeed> {
    val requiredByIng = LinkedHashMap<String, Double>()
    val sourcesByIng = LinkedHashMap<String, MutableList<String>>()

    for (recipe in recipes) {
        val mult = max(1, multipliers[recipe.id] ?: 1).toDouble()
        for (spec in recipe.ingredients) {
            if (spec.isOptional && !includeOptional) continue
            requiredByIng[spec.ingredientId] = (requiredByIng[spec.ingredientId] ?: 0.0) + spec.amount * mult
            val list = sourcesByIng.getOrPut(spec.ingredientId) { mutableListOf() }
            if (recipe.name !in list) list.add(recipe.name)
        }
    }

    return requiredByIng.mapNotNull { (ingId, totalReq) ->
        val ing = repository.ingredientById(ingId) ?: return@mapNotNull null
        val avail = repository.availableQuantity(ingId, includeExpired = false, now = today)
        val expired = repository.expiredQuantity(ingId, now = today)
        val rawBuy = if (deductFridgeStock) max(0.0, totalReq - avail) else totalReq
        val roundedBuy = if (rawBuy > 0.0001) max(0.5, ceil(rawBuy * 2.0) / 2.0) else 0.0
        AggregatedShoppingNeed(
            ingredient = ing,
            totalRequired = totalReq,
            availableFresh = avail,
            expiredInFridge = expired,
            toBuyAmount = roundedBuy,
            sourceRecipeNames = sourcesByIng[ingId].orEmpty()
        )
    }.sortedWith { lhs, rhs ->
        val lNeed = lhs.toBuyAmount > 0.0001
        val rNeed = rhs.toBuyAmount > 0.0001
        if (lNeed != rNeed) if (lNeed) -1 else 1
        else if (lhs.ingredient.category.rawValue != rhs.ingredient.category.rawValue) {
            lhs.ingredient.category.rawValue.compareTo(rhs.ingredient.category.rawValue)
        } else {
            lhs.ingredient.name.compareTo(rhs.ingredient.name)
        }
    }
}

/**
 * 手动添加买菜清单项弹窗
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddShoppingItemSheet(
    repository: KitchenRepository,
    onDismiss: () -> Unit
) {
    val uiState by repository.state.collectAsState()
    var selectedIngredientId by remember { mutableStateOf(uiState.ingredients.firstOrNull()?.id) }
    var customName by remember { mutableStateOf("") }
    var addQuantity by remember { mutableDoubleStateOf(2.0) }

    val selectedIng = selectedIngredientId?.let { id -> uiState.ingredients.firstOrNull { it.id == id } }
    val displayUnit = if (customName.trim().isNotEmpty()) {
        VegetableShelfLifeCatalog.lookup(customName.trim())?.defaultUnit ?: "份"
    } else {
        selectedIng?.unit ?: "份"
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
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Text(
                        text = "添加到买菜清单",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val trimmed = customName.trim()
                            if (trimmed.isNotEmpty()) {
                                val created = resolveOrCreateIngredientUsingCatalog(repository, trimmed)
                                repository.addToShoppingList(created.id, addQuantity)
                                repository.showToast("已将「${created.name}」加入买菜清单")
                                onDismiss()
                            } else if (selectedIngredientId != null) {
                                repository.addToShoppingList(selectedIngredientId!!, addQuantity)
                                repository.showToast("已将「${selectedIng?.name.orEmpty()}」加入买菜清单")
                                onDismiss()
                            }
                        },
                        enabled = customName.trim().isNotEmpty() || selectedIngredientId != null,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KitchenTheme.colors.freshGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(38.dp)
                    ) { Text("加入清单", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                KitchenCard {
                    Text("直接输入蔬菜名（填写后优先使用，自动匹配词库）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = { Text("如：娃娃菜、山药、五花肉（留空则用下方所选）") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                KitchenCard {
                    Text("或从已有蔬菜点选", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    uiState.ingredients.take(24).chunked(3).forEachIndexed { rIdx, rowItems ->
                        if (rIdx > 0) Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowItems.forEach { ing ->
                                val active = selectedIngredientId == ing.id && customName.trim().isEmpty()
                                Surface(
                                    onClick = {
                                        customName = ""
                                        selectedIngredientId = ing.id
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) KitchenTheme.colors.freshGreen else KitchenTheme.colors.subtleFill,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${ing.emoji} ${ing.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp)
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }

                KitchenCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("计划购买数量", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                addQuantity = max(0.5, ((addQuantity - 0.5) * 10.0).roundToLong() / 10.0)
                            }) { Icon(Icons.Rounded.RemoveCircle, contentDescription = null) }
                            Text(
                                text = "${QuantityFormatter.format(addQuantity)} $displayUnit",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(min = 60.dp)
                            )
                            IconButton(onClick = {
                                addQuantity = ((addQuantity + 0.5) * 10.0).roundToLong() / 10.0
                            }) { Icon(Icons.Rounded.AddCircle, contentDescription = null, tint = KitchenTheme.colors.freshGreen) }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
