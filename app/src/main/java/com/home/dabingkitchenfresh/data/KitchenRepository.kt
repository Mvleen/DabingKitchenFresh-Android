package com.home.dabingkitchenfresh.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.home.dabingkitchenfresh.model.BatchDeductionRecord
import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.IngredientStockSummary
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.KitchenDatabaseSnapshot
import com.home.dabingkitchenfresh.model.LongUncookedRecipePick
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeRecommendation
import com.home.dabingkitchenfresh.model.ReminderSettings
import com.home.dabingkitchenfresh.model.ShoppingItem
import com.home.dabingkitchenfresh.model.StockBatch
import com.home.dabingkitchenfresh.model.SyncJson
import com.home.dabingkitchenfresh.model.VisionSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

/**
 * 全局不可变厨房业务状态快照（驱动 Compose 全部页面高效重组）。
 */
@Immutable
data class KitchenUiState(
    val ingredients: List<Ingredient> = emptyList(),
    val stockBatches: List<StockBatch> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val cookingLogs: List<CookingLog> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val visionSettings: VisionSettings = VisionSettings(),
    val todayDate: LocalDate = LocalDate.now(),
    val toastMessage: String? = null,
    val toastUndoLogId: String? = null
)

/**
 * 全局厨房数据仓库（1:1 完整移植 iOS KitchenStore）：
 * - 管理食材档案、FIFO 批次库存、菜谱、烹饪日志、买菜清单与原子 JSON 落盘
 * - 内置同步隐私隔离（剥离本机 Gemini Key 与提醒设置）与远端落盘门闩（防死循环）
 */
class KitchenRepository(
    private val context: Context,
    private val imageStorage: ImageStorage
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dataLock = Any()
    private val dataFile = File(context.filesDir, "KitchenFreshData.json")

    @OptIn(ExperimentalSerializationApi::class)
    private val prettyExportJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
        explicitNulls = false
    }

    private val _state = MutableStateFlow(KitchenUiState())
    val state: StateFlow<KitchenUiState> = _state.asStateFlow()

    /** 用户业务数据发生写操作时回调（供 NasSyncEngine 防抖自动推送） */
    @Volatile
    var onUserMutationForSync: (() -> Unit)? = null

    /** 数据或日期发生变动时回调（供每日 16:00 通知更新文案） */
    @Volatile
    var onDataChanged: (() -> Unit)? = null

    @Volatile
    private var isApplyingRemoteSync: Boolean = false

    private var toastJob: Job? = null

    init {
        loadFromDisk()
    }

    /** 跨午夜自动刷新当日日期锚点 */
    fun refreshTodayDateIfNeeded(now: LocalDate = LocalDate.now()) {
        if (_state.value.todayDate != now) {
            _state.update { it.copy(todayDate = now) }
            onDataChanged?.invoke()
        }
    }

    // MARK: - 库存与关联查询

    fun ingredientById(id: String): Ingredient? =
        _state.value.ingredients.firstOrNull { it.id == id }

    fun batchesFor(ingredientId: String): List<StockBatch> =
        _state.value.stockBatches
            .filter { it.ingredientId == ingredientId && it.quantity > 0.0001 }
            .sortedBy { IsoTime.parseLocalDate(it.expirationDate) }

    fun recipesUsing(ingredientId: String): List<Recipe> =
        _state.value.recipes.filter { recipe ->
            recipe.ingredients.any { it.ingredientId == ingredientId }
        }

    fun availableQuantity(
        ingredientId: String,
        includeExpired: Boolean = false,
        now: LocalDate = _state.value.todayDate
    ): Double {
        return batchesFor(ingredientId)
            .filter { includeExpired || it.daysRemaining(now) >= 0 }
            .sumOf { it.quantity }
    }

    fun expiredQuantity(
        ingredientId: String,
        now: LocalDate = _state.value.todayDate
    ): Double {
        return batchesFor(ingredientId)
            .filter { it.daysRemaining(now) < 0 }
            .sumOf { it.quantity }
    }

    /** 冰箱当前在库的所有食材摘要（按最早到期天数升序排列） */
    fun stockSummaries(now: LocalDate = _state.value.todayDate): List<IngredientStockSummary> {
        val snap = _state.value
        val byId = snap.ingredients.associateBy { it.id }
        val grouped = snap.stockBatches
            .filter { it.quantity > 0.0001 }
            .groupBy { it.ingredientId }

        return grouped.mapNotNull { (ingredientId, list) ->
            val ingredient = byId[ingredientId] ?: return@mapNotNull null
            val sorted = list.sortedBy { IsoTime.parseLocalDate(it.expirationDate) }
            val total = sorted.sumOf { it.quantity }
            if (total <= 0.0001) return@mapNotNull null
            IngredientStockSummary(
                ingredient = ingredient,
                batches = sorted,
                totalQuantity = total,
                earliestBatch = sorted.firstOrNull()
            )
        }.sortedWith { lhs, rhs ->
            val lDays = lhs.earliestDaysRemaining(now)
            val rDays = rhs.earliestDaysRemaining(now)
            if (lDays != rDays) lDays.compareTo(rDays) else lhs.ingredient.name.compareTo(rhs.ingredient.name)
        }
    }

    /** 无库存的食材档案列表 */
    fun outOfStockIngredients(): List<Ingredient> {
        val snap = _state.value
        val inStockIds = snap.stockBatches
            .asSequence()
            .filter { it.quantity > 0.0001 }
            .map { it.ingredientId }
            .toSet()
        return snap.ingredients
            .filter { it.id !in inStockIds }
            .sortedBy { it.name }
    }

    /** 即将过期或已过期的食材摘要（默认 2 天内） */
    fun expiringSoonSummaries(
        withinDays: Int = 2,
        now: LocalDate = _state.value.todayDate
    ): List<IngredientStockSummary> {
        return stockSummaries(now).filter { it.earliestDaysRemaining(now) <= withinDays }
    }

    /** 临近保质期 1 天内（仅限今天或明天到期：0 <= days <= 1，排除已过期） */
    fun urgentOneDaySummaries(now: LocalDate = _state.value.todayDate): List<IngredientStockSummary> {
        return stockSummaries(now).filter {
            val days = it.earliestDaysRemaining(now)
            days in 0..1
        }
    }

    fun expiredSummaries(now: LocalDate = _state.value.todayDate): List<IngredientStockSummary> {
        return stockSummaries(now).filter { it.earliestDaysRemaining(now) < 0 }
    }

    // MARK: - 推荐引擎

    fun recommendations(now: LocalDate = _state.value.todayDate): List<RecipeRecommendation> {
        val snap = _state.value
        return RecommendationEngine.evaluateAll(
            recipes = snap.recipes,
            ingredientsById = snap.ingredients.associateBy { it.id },
            batchesByIngredientId = snap.stockBatches
                .filter { it.quantity > 0.0001 }
                .groupBy { it.ingredientId },
            recentLogs = snap.cookingLogs,
            now = now
        )
    }

    fun recommendation(
        recipe: Recipe,
        now: LocalDate = _state.value.todayDate
    ): RecipeRecommendation {
        val snap = _state.value
        return RecommendationEngine.evaluateAll(
            recipes = listOf(recipe),
            ingredientsById = snap.ingredients.associateBy { it.id },
            batchesByIngredientId = snap.stockBatches
                .filter { it.quantity > 0.0001 }
                .groupBy { it.ingredientId },
            recentLogs = snap.cookingLogs,
            now = now
        ).firstOrNull() ?: RecipeRecommendation(
            recipe = recipe,
            matches = emptyList(),
            urgentIngredientsUsed = emptyList(),
            score = -40.0,
            reasonTag = "尚未关联所需蔬菜"
        )
    }

    /** 从「从未做过」或「最久没做过」的菜谱池中按日期种子随机挑选 1 道 */
    fun pickLongUncookedRecipe(
        excluding: Set<String> = emptySet(),
        seedOffset: Int = 0,
        now: LocalDate = _state.value.todayDate
    ): LongUncookedRecipePick? {
        val snap = _state.value
        if (snap.recipes.isEmpty()) return null

        val lastCookedByRecipe = mutableMapOf<String, Instant>()
        for (log in snap.cookingLogs) {
            if (log.isReverted) continue
            val cookedInstant = IsoTime.parseInstant(log.cookedAt) ?: continue
            val prev = lastCookedByRecipe[log.recipeId]
            if (prev == null || cookedInstant.isAfter(prev)) {
                lastCookedByRecipe[log.recipeId] = cookedInstant
            }
        }

        fun daysSince(recipeId: String): Int? {
            val last = lastCookedByRecipe[recipeId] ?: return null
            val lastDate = IsoTime.parseLocalDate(IsoTime.toIso(last))
            return maxOf(0, ChronoUnit.DAYS.between(lastDate, now).toInt())
        }

        val filtered = snap.recipes.filter { it.id !in excluding }
        val basePool = if (filtered.isEmpty()) snap.recipes else filtered

        val longAgoPool = basePool.filter { recipe ->
            val d = daysSince(recipe.id)
            d == null || d >= 7
        }

        val candidatePool = if (longAgoPool.isNotEmpty()) {
            longAgoPool.sortedBy { it.id }
        } else {
            val sortedOldest = basePool.sortedWith { lhs, rhs ->
                val dl = daysSince(lhs.id) ?: Int.MAX_VALUE
                val dr = daysSince(rhs.id) ?: Int.MAX_VALUE
                if (dl != dr) dr.compareTo(dl) else lhs.id.compareTo(rhs.id)
            }
            val takeCount = maxOf(1, (sortedOldest.size + 1) / 2)
            sortedOldest.take(takeCount)
        }

        val dayNum = now.year * 10000L + now.monthValue * 100L + now.dayOfMonth
        val baseHash = ((dayNum * 2654435761L) xor (dayNum ushr 3)).toULong()
        val index = ((baseHash + maxOf(0, seedOffset).toULong()) % candidatePool.size.toULong()).toInt()
        val picked = candidatePool[index]
        return LongUncookedRecipePick(
            recipe = picked,
            daysSinceLastCooked = daysSince(picked.id)
        )
    }

    // MARK: - 食材档案 CRUD

    fun findDuplicateIngredient(name: String, excludingId: String? = null): Ingredient? {
        val target = name.trim()
        if (target.isEmpty()) return null
        return _state.value.ingredients.firstOrNull {
            it.id != excludingId && it.name.trim().equals(target, ignoreCase = true)
        }
    }

    fun upsertIngredient(ingredient: Ingredient): Ingredient {
        val normalized = ingredient.copy(
            name = ingredient.name.trim(),
            unit = ingredient.unit.trim().ifEmpty { ingredient.category.defaultUnit },
            defaultShelfLifeDays = maxOf(1, ingredient.defaultShelfLifeDays),
            emoji = ingredient.emoji.ifBlank { "🥬" }
        )
        synchronized(dataLock) {
            val list = _state.value.ingredients.toMutableList()
            val idx = list.indexOfFirst { it.id == normalized.id }
            if (idx >= 0) {
                val oldImg = list[idx].imageFilename
                if (oldImg != normalized.imageFilename) {
                    imageStorage.deleteImage(oldImg)
                }
                list[idx] = normalized
            } else {
                list.add(normalized)
            }
            _state.update { it.copy(ingredients = list) }
            persistAndNotifyLocked()
        }
        return normalized
    }

    fun deleteIngredient(id: String) {
        var deletedName: String? = null
        synchronized(dataLock) {
            val current = _state.value
            val existing = current.ingredients.firstOrNull { it.id == id }
            if (existing != null) {
                deletedName = existing.name
                imageStorage.deleteImage(existing.imageFilename)
            }
            val nextIngredients = current.ingredients.filterNot { it.id == id }
            val nextBatches = current.stockBatches.filterNot { it.ingredientId == id }
            val nextShopping = current.shoppingItems.filterNot { it.ingredientId == id }
            val nextRecipes = current.recipes.map { recipe ->
                if (recipe.ingredients.any { it.ingredientId == id }) {
                    recipe.copy(ingredients = recipe.ingredients.filterNot { it.ingredientId == id })
                } else {
                    recipe
                }
            }
            _state.update {
                it.copy(
                    ingredients = nextIngredients,
                    stockBatches = nextBatches,
                    shoppingItems = nextShopping,
                    recipes = nextRecipes
                )
            }
            persistAndNotifyLocked()
        }
        if (deletedName != null) {
            showToast("已删除「$deletedName」食材档案")
        }
    }

    fun findOrCreateIngredient(
        name: String,
        emoji: String,
        category: IngredientCategory,
        unit: String,
        defaultShelfLifeDays: Int,
        imageFilename: String? = null,
        notes: String = ""
    ): Ingredient {
        val trimmed = name.trim()
        synchronized(dataLock) {
            val list = _state.value.ingredients.toMutableList()
            val idx = list.indexOfFirst { it.name.trim().equals(trimmed, ignoreCase = true) }
            if (idx >= 0) {
                val existing = list[idx]
                if (!imageFilename.isNullOrBlank() && existing.imageFilename != imageFilename) {
                    imageStorage.deleteImage(existing.imageFilename)
                    val updated = existing.copy(imageFilename = imageFilename)
                    list[idx] = updated
                    _state.update { it.copy(ingredients = list) }
                    persistAndNotifyLocked()
                    return updated
                }
                return existing
            }
            val created = Ingredient(
                name = trimmed,
                category = category,
                unit = unit.trim().ifEmpty { category.defaultUnit },
                defaultShelfLifeDays = maxOf(1, defaultShelfLifeDays),
                emoji = emoji.ifBlank { "🥬" },
                imageFilename = imageFilename,
                notes = notes
            )
            list.add(created)
            _state.update { it.copy(ingredients = list) }
            persistAndNotifyLocked()
            return created
        }
    }

    // MARK: - 冰箱批次库存管理（FIFO）

    fun addStockBatch(
        ingredientId: String,
        quantity: Double,
        purchaseDate: String = IsoTime.nowIso(),
        expirationDate: String,
        note: String = ""
    ) {
        if (quantity <= 0.0001) return
        val batch = StockBatch(
            ingredientId = ingredientId,
            quantity = quantity,
            purchaseDate = purchaseDate,
            expirationDate = expirationDate,
            note = note
        )
        synchronized(dataLock) {
            _state.update { it.copy(stockBatches = it.stockBatches + batch) }
            persistAndNotifyLocked()
        }
    }

    fun addStockBatch(
        ingredientId: String,
        quantity: Double,
        purchaseDate: LocalDate,
        expirationDate: LocalDate,
        note: String = ""
    ) {
        addStockBatch(
            ingredientId = ingredientId,
            quantity = quantity,
            purchaseDate = IsoTime.localDateToIso(purchaseDate),
            expirationDate = IsoTime.localDateToIso(expirationDate),
            note = note
        )
    }

    fun updateStockBatch(batch: StockBatch) {
        synchronized(dataLock) {
            val list = _state.value.stockBatches.toMutableList()
            val idx = list.indexOfFirst { it.id == batch.id }
            if (idx < 0) return
            if (batch.quantity <= 0.0001) {
                list.removeAt(idx)
            } else {
                list[idx] = batch
            }
            _state.update { it.copy(stockBatches = list) }
            persistAndNotifyLocked()
        }
    }

    fun deleteStockBatch(id: String) {
        synchronized(dataLock) {
            _state.update { it.copy(stockBatches = it.stockBatches.filterNot { b -> b.id == id }) }
            persistAndNotifyLocked()
        }
    }

    fun clearExpiredBatches(now: LocalDate = LocalDate.now()) {
        var removedCount = 0
        synchronized(dataLock) {
            val current = _state.value.stockBatches
            removedCount = current.count { it.daysRemaining(now) < 0 }
            if (removedCount <= 0) return
            _state.update { it.copy(stockBatches = current.filter { b -> b.daysRemaining(now) >= 0 }) }
            persistAndNotifyLocked()
        }
        showToast("已清理 $removedCount 批过期食材")
    }

    /** 冰箱卡片快捷 +/- 调整：+ 优先补最新未过期批或新建默认保鲜批，- 按 FIFO 扣最早批次 */
    fun quickAdjustStock(ingredientId: String, delta: Double) {
        if (abs(delta) <= 0.0001) return
        val today = LocalDate.now()
        var ranOutName: String? = null

        synchronized(dataLock) {
            val batches = _state.value.stockBatches.toMutableList()
            if (delta > 0) {
                val latestIdx = batches.indices
                    .filter { batches[it].ingredientId == ingredientId && batches[it].daysRemaining(today) >= 0 }
                    .maxByOrNull { IsoTime.parseLocalDate(batches[it].expirationDate) }
                if (latestIdx != null) {
                    val b = batches[latestIdx]
                    batches[latestIdx] = b.copy(quantity = b.quantity + delta)
                } else {
                    val shelfDays = ingredientById(ingredientId)?.defaultShelfLifeDays ?: 5
                    batches.add(
                        StockBatch(
                            ingredientId = ingredientId,
                            quantity = delta,
                            purchaseDate = IsoTime.nowIso(),
                            expirationDate = IsoTime.localDateToIso(today.plusDays(shelfDays.toLong()))
                        )
                    )
                }
            } else {
                deductFifoInPlace(batches, ingredientId, -delta, today)
            }
            val cleaned = batches.filter { it.quantity > 0.0001 }
            _state.update { it.copy(stockBatches = cleaned) }
            persistAndNotifyLocked()

            if (delta < 0 && cleaned.none { it.ingredientId == ingredientId }) {
                ranOutName = ingredientById(ingredientId)?.name
            }
        }

        if (ranOutName != null) {
            showToast("「$ranOutName」已用完，可在无库存档案或买菜入库中补货")
        }
    }

    /**
     * 按先进先出（FIFO）规则原地扣减指定食材库存并返回扣减明细：
     * - 未过期批次始终优先于已过期批次，同组内优先扣减最早到期的批次；
     * - 记录每批原始购买/过期日期与备注，供 [revertCookingLog] 无损撤销还原。
     */
    private fun deductFifoInPlace(
        batches: MutableList<StockBatch>,
        ingredientId: String,
        amount: Double,
        now: LocalDate
    ): List<BatchDeductionRecord> {
        if (amount <= 0.0001) return emptyList()
        val ing = ingredientById(ingredientId)
        val ingName = ing?.name ?: "食材"
        val unit = ing?.unit ?: "份"

        val matchingIndices = batches.indices
            .filter { batches[it].ingredientId == ingredientId && batches[it].quantity > 0.0001 }
            .sortedWith { lhs, rhs ->
                val lExpired = batches[lhs].daysRemaining(now) < 0
                val rExpired = batches[rhs].daysRemaining(now) < 0
                if (lExpired != rExpired) {
                    if (!lExpired) -1 else 1
                } else {
                    IsoTime.parseLocalDate(batches[lhs].expirationDate)
                        .compareTo(IsoTime.parseLocalDate(batches[rhs].expirationDate))
                }
            }

        var remaining = amount
        val records = mutableListOf<BatchDeductionRecord>()
        for (idx in matchingIndices) {
            if (remaining <= 0.0001) break
            val batch = batches[idx]
            val take = minOf(batch.quantity, remaining)
            if (take <= 0.0001) continue
            batches[idx] = batch.copy(quantity = maxOf(0.0, batch.quantity - take))
            remaining -= take
            records.add(
                BatchDeductionRecord(
                    ingredientId = ingredientId,
                    ingredientName = ingName,
                    unit = unit,
                    batchId = batch.id,
                    deductedAmount = take,
                    originalPurchaseDate = batch.purchaseDate,
                    originalExpirationDate = batch.expirationDate,
                    originalNote = batch.note
                )
            )
        }
        return records
    }

    // MARK: - 菜谱 CRUD

    fun findDuplicateRecipe(name: String, excludingId: String? = null): Recipe? {
        val target = name.trim()
        if (target.isEmpty()) return null
        return _state.value.recipes.firstOrNull {
            it.id != excludingId && it.name.trim().equals(target, ignoreCase = true)
        }
    }

    fun addRecipe(recipe: Recipe) {
        val normalized = recipe.copy(name = recipe.name.trim())
        synchronized(dataLock) {
            _state.update { it.copy(recipes = listOf(normalized) + it.recipes) }
            persistAndNotifyLocked()
        }
    }

    fun updateRecipe(updated: Recipe) {
        val normalized = updated.copy(name = updated.name.trim())
        synchronized(dataLock) {
            val list = _state.value.recipes.toMutableList()
            val idx = list.indexOfFirst { it.id == normalized.id }
            if (idx < 0) return
            val oldImg = list[idx].imageFilename
            if (oldImg != normalized.imageFilename) {
                imageStorage.deleteImage(oldImg)
            }
            list[idx] = normalized
            _state.update { it.copy(recipes = list) }
            persistAndNotifyLocked()
        }
    }

    fun deleteRecipe(id: String) {
        synchronized(dataLock) {
            val existing = _state.value.recipes.firstOrNull { it.id == id }
            if (existing != null) {
                imageStorage.deleteImage(existing.imageFilename)
            }
            _state.update { it.copy(recipes = it.recipes.filterNot { r -> r.id == id }) }
            persistAndNotifyLocked()
        }
    }

    fun toggleFavorite(recipeId: String) {
        synchronized(dataLock) {
            val list = _state.value.recipes.toMutableList()
            val idx = list.indexOfFirst { it.id == recipeId }
            if (idx < 0) return
            list[idx] = list[idx].copy(isFavorite = !list[idx].isFavorite)
            _state.update { it.copy(recipes = list) }
            persistAndNotifyLocked()
        }
    }

    // MARK: - 做菜扣库存与一键撤销

    /** 原子执行做菜扣库存（FIFO）并写入烹饪日志，返回可一键撤销的日志条目 */
    fun cookRecipe(
        recipe: Recipe,
        actualAmountsByIngredientId: Map<String, Double>
    ): CookingLog {
        val today = LocalDate.now()
        val log: CookingLog
        synchronized(dataLock) {
            val batches = _state.value.stockBatches.toMutableList()
            val allDeductions = mutableListOf<BatchDeductionRecord>()
            for ((ingredientId, amount) in actualAmountsByIngredientId) {
                if (amount > 0.0001) {
                    allDeductions.addAll(deductFifoInPlace(batches, ingredientId, amount, today))
                }
            }
            val cleanedBatches = batches.filter { it.quantity > 0.0001 }
            log = CookingLog(
                recipeId = recipe.id,
                recipeName = recipe.name,
                recipeEmoji = recipe.emoji,
                cookedAt = IsoTime.nowIso(),
                deductions = allDeductions,
                isReverted = false
            )
            _state.update {
                it.copy(
                    stockBatches = cleanedBatches,
                    cookingLogs = CookingHistoryIndex.sortLogsDescending(listOf(log) + it.cookingLogs)
                )
            }
            persistAndNotifyLocked()
        }

        val summary = if (log.deductions.isEmpty()) {
            "已完成「${recipe.name}」（无库存变动）"
        } else {
            "已完成「${recipe.name}」，已自动扣减 ${log.deductions.size} 批食材库存"
        }
        showToast(summary, undoLogId = log.id)
        return log
    }

    /**
     * 补记过去或今天做过的菜：
     * - 不扣减当前冰箱库存（deductions 为空），自动按时间倒序归档并触发跨端同步；
     * - 自动限制不晚于当前时刻，防未来时间戳污染推荐与日历。
     */
    fun addManualCookingLog(
        recipeId: String?,
        recipeName: String,
        recipeEmoji: String,
        cookedDate: LocalDate,
        hour: Int = 18,
        minute: Int = 30
    ): CookingLog? {
        val trimmedName = recipeName.trim()
        if (trimmedName.isEmpty()) return null
        val emoji = recipeEmoji.trim().ifEmpty { "🍳" }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val clampedDate = if (cookedDate.isAfter(today)) today else cookedDate
        val nowInstant = Instant.now()
        val candidateInstant = clampedDate
            .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            .atZone(zone)
            .toInstant()
        val finalInstant = if (candidateInstant.isAfter(nowInstant)) nowInstant else candidateInstant

        val log = CookingLog(
            recipeId = recipeId?.trim()?.takeIf { it.isNotEmpty() } ?: IsoTime.newUuid(),
            recipeName = trimmedName,
            recipeEmoji = emoji,
            cookedAt = IsoTime.toIso(finalInstant),
            deductions = emptyList(),
            isReverted = false
        )
        synchronized(dataLock) {
            _state.update {
                it.copy(
                    cookingLogs = CookingHistoryIndex.sortLogsDescending(it.cookingLogs + log)
                )
            }
            persistAndNotifyLocked()
        }
        showToast("已补记「$trimmedName」（不扣减当前库存）", undoLogId = log.id)
        return log
    }

    /**
     * 幂等撤销指定烹饪日志并按原始 batchId 精确还原库存：
     * 若原批次已扣空被清理则按历史元数据重建；若对应食材档案已被删除则安全跳过。
     */
    fun revertCookingLog(logId: String) {
        var toastMsg: String? = null
        synchronized(dataLock) {
            val current = _state.value
            val logs = current.cookingLogs.toMutableList()
            val idx = logs.indexOfFirst { it.id == logId }
            if (idx < 0 || logs[idx].isReverted) return

            val log = logs[idx]
            val batches = current.stockBatches.toMutableList()
            val validIngIds = current.ingredients.map { it.id }.toSet()
            var skippedDeletedCount = 0

            for (record in log.deductions) {
                if (record.ingredientId !in validIngIds) {
                    skippedDeletedCount++
                    continue
                }
                val batchIdx = batches.indexOfFirst { it.id == record.batchId }
                if (batchIdx >= 0) {
                    val existing = batches[batchIdx]
                    batches[batchIdx] = existing.copy(quantity = existing.quantity + record.deductedAmount)
                } else {
                    batches.add(
                        StockBatch(
                            id = record.batchId,
                            ingredientId = record.ingredientId,
                            quantity = record.deductedAmount,
                            purchaseDate = record.originalPurchaseDate,
                            expirationDate = record.originalExpirationDate,
                            note = record.originalNote
                        )
                    )
                }
            }

            logs[idx] = log.copy(isReverted = true)
            _state.update {
                it.copy(
                    stockBatches = batches,
                    cookingLogs = logs
                )
            }
            persistAndNotifyLocked()
            toastMsg = when {
                log.deductions.isEmpty() -> "已移除「${log.recipeName}」的做菜记录"
                skippedDeletedCount > 0 -> "已撤销「${log.recipeName}」（已跳过 $skippedDeletedCount 项已删食材）"
                else -> "已撤销「${log.recipeName}」，对应蔬菜库存已恢复"
            }
        }
        if (toastMsg != null) {
            showToast(toastMsg!!)
        }
    }

    // MARK: - 买菜清单

    fun addToShoppingList(ingredientId: String, quantity: Double) {
        val qty = maxOf(0.5, quantity)
        synchronized(dataLock) {
            val list = _state.value.shoppingItems.toMutableList()
            val idx = list.indexOfFirst { it.ingredientId == ingredientId && !it.isChecked }
            if (idx >= 0) {
                list[idx] = list[idx].copy(quantity = list[idx].quantity + qty)
            } else {
                list.add(0, ShoppingItem(ingredientId = ingredientId, quantity = qty))
            }
            _state.update { it.copy(shoppingItems = list) }
            persistAndNotifyLocked()
        }
    }

    fun addBatchToShoppingList(items: List<Pair<String, Double>>) {
        val valid = items.filter { it.second > 0.0001 }
        if (valid.isEmpty()) {
            showToast("当前没有需要采购的食材")
            return
        }
        synchronized(dataLock) {
            val list = _state.value.shoppingItems.toMutableList()
            for ((ingredientId, rawQty) in valid) {
                val qty = maxOf(0.5, rawQty)
                val idx = list.indexOfFirst { it.ingredientId == ingredientId && !it.isChecked }
                if (idx >= 0) {
                    list[idx] = list[idx].copy(quantity = list[idx].quantity + qty)
                } else {
                    list.add(0, ShoppingItem(ingredientId = ingredientId, quantity = qty))
                }
            }
            _state.update { it.copy(shoppingItems = list) }
            persistAndNotifyLocked()
        }
        showToast("已将 ${valid.size} 样采购食材一键加入买菜清单")
    }

    fun updateShoppingItemQuantity(id: String, delta: Double) {
        synchronized(dataLock) {
            val list = _state.value.shoppingItems.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return
            val next = ((list[idx].quantity + delta) * 10.0).roundToLong() / 10.0
            if (next <= 0.0001) {
                list.removeAt(idx)
            } else {
                list[idx] = list[idx].copy(quantity = next)
            }
            _state.update { it.copy(shoppingItems = list) }
            persistAndNotifyLocked()
        }
    }

    fun addMissingIngredientsToShoppingList(
        rec: RecipeRecommendation,
        scaleFactor: Double = 1.0
    ) {
        val factor = maxOf(0.1, scaleFactor)
        val missingPairs = rec.matches.mapNotNull { match ->
            if (match.recipeIngredient.isOptional) return@mapNotNull null
            val neededTotal = match.recipeIngredient.amount * factor
            val deficit = neededTotal - match.availableQuantity
            if (deficit > 0.0001) {
                match.ingredient.id to maxOf(1.0, ceil(deficit))
            } else {
                null
            }
        }
        if (missingPairs.isEmpty()) {
            showToast("「${rec.recipe.name}」所需食材已齐全")
            return
        }
        synchronized(dataLock) {
            val list = _state.value.shoppingItems.toMutableList()
            for ((ingredientId, need) in missingPairs) {
                val idx = list.indexOfFirst { it.ingredientId == ingredientId && !it.isChecked }
                if (idx >= 0) {
                    list[idx] = list[idx].copy(quantity = list[idx].quantity + need)
                } else {
                    list.add(0, ShoppingItem(ingredientId = ingredientId, quantity = need))
                }
            }
            _state.update { it.copy(shoppingItems = list) }
            persistAndNotifyLocked()
        }
        showToast("已将 ${missingPairs.size} 样缺少的食材加入买菜清单")
    }

    fun toggleShoppingItem(id: String) {
        synchronized(dataLock) {
            val list = _state.value.shoppingItems.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx < 0) return
            list[idx] = list[idx].copy(isChecked = !list[idx].isChecked)
            _state.update { it.copy(shoppingItems = list) }
            persistAndNotifyLocked()
        }
    }

    fun deleteShoppingItem(id: String) {
        synchronized(dataLock) {
            _state.update { it.copy(shoppingItems = it.shoppingItems.filterNot { item -> item.id == id }) }
            persistAndNotifyLocked()
        }
    }

    fun clearCheckedShoppingItems() {
        var cleared = 0
        synchronized(dataLock) {
            val current = _state.value.shoppingItems
            cleared = current.count { it.isChecked }
            if (cleared <= 0) return
            _state.update { it.copy(shoppingItems = current.filterNot { item -> item.isChecked }) }
            persistAndNotifyLocked()
        }
        showToast("已清除 $cleared 项已购清单记录")
    }

    fun moveCheckedShoppingToFridge() {
        var movedCount = 0
        synchronized(dataLock) {
            val current = _state.value
            val purchased = current.shoppingItems.filter { it.isChecked }
            if (purchased.isEmpty()) return
            movedCount = purchased.size

            val nowIso = IsoTime.nowIso()
            val today = LocalDate.now()
            val ingById = current.ingredients.associateBy { it.id }
            val newBatches = purchased.map { item ->
                val days = ingById[item.ingredientId]?.defaultShelfLifeDays ?: 5
                StockBatch(
                    ingredientId = item.ingredientId,
                    quantity = item.quantity,
                    purchaseDate = nowIso,
                    expirationDate = IsoTime.localDateToIso(today.plusDays(days.toLong())),
                    note = "来自买菜清单入库"
                )
            }
            _state.update {
                it.copy(
                    stockBatches = it.stockBatches + newBatches,
                    shoppingItems = it.shoppingItems.filterNot { item -> item.isChecked }
                )
            }
            persistAndNotifyLocked()
        }
        showToast("已将 $movedCount 样已买食材自动入库冰箱")
    }

    // MARK: - 提醒、AI 配置与轻提示

    fun updateReminderSettings(settings: ReminderSettings) {
        synchronized(dataLock) {
            _state.update { it.copy(reminderSettings = settings) }
            saveToDiskLocked(triggersSync = false)
        }
        onDataChanged?.invoke()
    }

    fun markDailyPopupShown(dateKey: String = IsoTime.todayDateKey()) {
        synchronized(dataLock) {
            _state.update {
                it.copy(reminderSettings = it.reminderSettings.copy(lastAutoShownDateKey = dateKey))
            }
            saveToDiskLocked(triggersSync = false)
        }
    }

    fun updateVisionSettings(settings: VisionSettings) {
        synchronized(dataLock) {
            _state.update { it.copy(visionSettings = settings) }
            saveToDiskLocked(triggersSync = false)
        }
    }

    fun showToast(msg: String, undoLogId: String? = null) {
        toastJob?.cancel()
        _state.update { it.copy(toastMessage = msg, toastUndoLogId = undoLogId) }
        toastJob = scope.launch {
            delay(4_500L)
            _state.update { it.copy(toastMessage = null, toastUndoLogId = null) }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _state.update { it.copy(toastMessage = null, toastUndoLogId = null) }
    }

    // MARK: - JSON 本地备份导入导出、重置与清空

    fun exportJsonBackup(): String {
        val current = _state.value
        val snapshot = KitchenDatabaseSnapshot(
            schemaVersion = 2,
            ingredients = current.ingredients,
            stockBatches = current.stockBatches,
            recipes = current.recipes,
            cookingLogs = current.cookingLogs,
            shoppingItems = current.shoppingItems,
            reminderSettings = current.reminderSettings,
            // 导出备份时自动脱敏清除 Gemini API Key，严防凭据外泄
            visionSettings = current.visionSettings.copy(geminiApiKey = "")
        )
        return runCatching { prettyExportJson.encodeToString(snapshot) }.getOrDefault("{}")
    }

    /** 导入本地 JSON 备份：当备份已脱敏未含 API Key 时自动保留本机原 Key，并清理孤立图片 */
    fun importJsonBackup(jsonText: String): Result<Unit> {
        return runCatching {
            val decoded = SyncJson.decodeFromString<KitchenDatabaseSnapshot>(jsonText)
            synchronized(dataLock) {
                val preservedKey = _state.value.visionSettings.geminiApiKey
                val finalVision = if (decoded.visionSettings.geminiApiKey.isBlank() && preservedKey.isNotBlank()) {
                    decoded.visionSettings.copy(geminiApiKey = preservedKey)
                } else {
                    decoded.visionSettings
                }
                _state.update {
                    it.copy(
                        ingredients = decoded.ingredients,
                        stockBatches = decoded.stockBatches,
                        recipes = decoded.recipes,
                        cookingLogs = decoded.cookingLogs,
                        shoppingItems = decoded.shoppingItems,
                        reminderSettings = decoded.reminderSettings,
                        visionSettings = finalVision
                    )
                }
                val activeImages = referencedImages(decoded)
                imageStorage.cleanupOrphanedImages(activeImages)
                persistAndNotifyLocked()
            }
            showToast("已成功导入备份数据")
        }
    }

    fun clearUserInventoryAndRecipes() {
        synchronized(dataLock) {
            cleanupAllSavedImagesLocked()
            _state.update {
                it.copy(
                    stockBatches = emptyList(),
                    recipes = emptyList(),
                    cookingLogs = emptyList(),
                    shoppingItems = emptyList()
                )
            }
            persistAndNotifyLocked()
        }
        showToast("已清空示例菜谱与库存，可开始录入自己的菜")
    }

    fun resetToSampleData() {
        synchronized(dataLock) {
            cleanupAllSavedImagesLocked()
            val preservedVision = _state.value.visionSettings
            val preservedReminder = _state.value.reminderSettings
            val starter = SampleData.makeStarterSnapshot()
            _state.update {
                it.copy(
                    ingredients = starter.ingredients,
                    stockBatches = starter.stockBatches,
                    recipes = starter.recipes,
                    cookingLogs = starter.cookingLogs,
                    shoppingItems = starter.shoppingItems,
                    reminderSettings = preservedReminder,
                    visionSettings = preservedVision
                )
            }
            persistAndNotifyLocked()
        }
        showToast("已恢复精美示例菜谱与库存")
    }

    private fun cleanupAllSavedImagesLocked() {
        val current = _state.value
        current.recipes.forEach { imageStorage.deleteImage(it.imageFilename) }
        current.ingredients.forEach { imageStorage.deleteImage(it.imageFilename) }
    }

    // MARK: - 极空间跨端同步安全载荷与远端落盘

    /** 导出同步业务快照：刻意剥离本机 Gemini API Key 与本机提醒配置 */
    fun exportSyncSnapshot(): KitchenDatabaseSnapshot {
        val current = _state.value
        return KitchenDatabaseSnapshot(
            schemaVersion = 2,
            ingredients = current.ingredients,
            stockBatches = current.stockBatches,
            recipes = current.recipes,
            cookingLogs = current.cookingLogs,
            shoppingItems = current.shoppingItems,
            reminderSettings = ReminderSettings(),
            visionSettings = VisionSettings()
        )
    }

    /** 应用远端拉取或无损合并后的业务数据：100% 保留本机 visionSettings 与 reminderSettings，且绝不反向触发同步 */
    fun applyMergedBusinessSnapshot(snapshot: KitchenDatabaseSnapshot) {
        synchronized(dataLock) {
            isApplyingRemoteSync = true
            try {
                _state.update {
                    it.copy(
                        ingredients = snapshot.ingredients,
                        stockBatches = snapshot.stockBatches,
                        recipes = snapshot.recipes,
                        cookingLogs = snapshot.cookingLogs,
                        shoppingItems = snapshot.shoppingItems
                    )
                }
                saveToDiskLocked(triggersSync = false)
            } finally {
                isApplyingRemoteSync = false
            }
        }
        onDataChanged?.invoke()
    }

    // MARK: - 原子落盘与初始化加载

    /** 冷启动加载本地数据库：首次运行注入新手示例，JSON 损坏时先时间戳备份再安全回退 */
    private fun loadFromDisk() {
        synchronized(dataLock) {
            if (!dataFile.exists()) {
                val starter = SampleData.makeStarterSnapshot()
                applyFullSnapshotLocked(starter)
                saveToDiskLocked(triggersSync = false)
                return
            }
            val parsed = runCatching {
                val raw = dataFile.readText(Charsets.UTF_8)
                SyncJson.decodeFromString<KitchenDatabaseSnapshot>(raw)
            }.getOrNull()

            if (parsed != null) {
                applyFullSnapshotLocked(parsed)
            } else {
                // 解码异常时先完整备份原文件，绝不直接销毁旧数据
                runCatching {
                    val ts = System.currentTimeMillis() / 1000L
                    val backup = File(context.filesDir, "KitchenFreshData.backup-$ts.json")
                    dataFile.copyTo(backup, overwrite = true)
                }
                val starter = SampleData.makeStarterSnapshot()
                applyFullSnapshotLocked(starter)
                saveToDiskLocked(triggersSync = false)
            }
        }
    }

    private fun applyFullSnapshotLocked(snapshot: KitchenDatabaseSnapshot) {
        _state.update {
            it.copy(
                ingredients = snapshot.ingredients,
                stockBatches = snapshot.stockBatches,
                recipes = snapshot.recipes,
                cookingLogs = snapshot.cookingLogs,
                shoppingItems = snapshot.shoppingItems,
                reminderSettings = snapshot.reminderSettings,
                visionSettings = snapshot.visionSettings
            )
        }
    }

    private fun persistAndNotifyLocked() {
        saveToDiskLocked(triggersSync = true)
        onDataChanged?.invoke()
    }

    /**
     * 崩溃安全原子落盘（调用方需持有 [dataLock]）：
     * 写入隐藏临时文件并 `fd.sync()` 刷盘后原子替换目标文件，并通过 [isApplyingRemoteSync] 门闩防止远端同步反向触发推送死循环。
     */
    private fun saveToDiskLocked(triggersSync: Boolean) {
        val current = _state.value
        val snapshot = KitchenDatabaseSnapshot(
            schemaVersion = 2,
            ingredients = current.ingredients,
            stockBatches = current.stockBatches,
            recipes = current.recipes,
            cookingLogs = current.cookingLogs,
            shoppingItems = current.shoppingItems,
            reminderSettings = current.reminderSettings,
            visionSettings = current.visionSettings
        )
        runCatching {
            val encoded = SyncJson.encodeToString(snapshot)
            val tmp = File(context.filesDir, ".KitchenFreshData.${System.nanoTime()}.tmp")
            FileOutputStream(tmp).use { fos ->
                fos.write(encoded.toByteArray(Charsets.UTF_8))
                fos.fd.sync()
            }
            if (dataFile.exists()) {
                dataFile.delete()
            }
            if (!tmp.renameTo(dataFile)) {
                tmp.copyTo(dataFile, overwrite = true)
                tmp.delete()
            }
        }
        if (triggersSync && !isApplyingRemoteSync) {
            onUserMutationForSync?.invoke()
        }
    }

    private fun referencedImages(snapshot: KitchenDatabaseSnapshot): Set<String> {
        val set = mutableSetOf<String>()
        snapshot.recipes.mapNotNullTo(set) { it.imageFilename?.takeIf(ImageStorage::isSafeFilename) }
        snapshot.ingredients.mapNotNullTo(set) { it.imageFilename?.takeIf(ImageStorage::isSafeFilename) }
        return set
    }
}
