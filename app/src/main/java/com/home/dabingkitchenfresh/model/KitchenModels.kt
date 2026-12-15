package com.home.dabingkitchenfresh.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * 跨端同步与本地持久化统一 JSON 序列化实例：
 * 必须开启 encodeDefaults = true 与 ignoreUnknownKeys = true，
 * 保证与 iPadOS Swift 合成 Codable 100% 双向无损互通。
 */
@OptIn(ExperimentalSerializationApi::class)
val SyncJson: Json = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

/**
 * 数量格式化工具：去除末尾多余小数零，对齐 iOS QuantityFormatter 表现。
 */
object QuantityFormatter {
    fun format(value: Double): String {
        val rounded = (value * 100.0).roundToLong() / 100.0
        val nearestInt = rounded.roundToLong()
        if (abs(rounded - nearestInt.toDouble()) < 0.001) {
            return nearestInt.toString()
        }
        val text = String.format(Locale.US, "%.2f", rounded)
        return text.trimEnd('0').trimEnd('.')
    }
}

/**
 * 跨端 ISO8601 时间与标准大写 UUID 工具（完全对齐 Swift UUID 与 ISO8601DateFormatter）。
 */
object IsoTime {
    private val utcSecondFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC)

    private val shortDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.CHINA)

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MM月dd日", Locale.CHINA)

    /** 生成标准大写 UUID，与 Swift UUID().uuidString 格式一致 */
    fun newUuid(): String = UUID.randomUUID().toString().uppercase(Locale.US)

    /** 返回当前 UTC 整秒 ISO8601 字符串 */
    fun nowIso(): String = utcSecondFormatter.format(Instant.now())

    /** 将 Instant 转为 UTC 整秒 ISO8601 字符串 */
    fun toIso(instant: Instant): String = utcSecondFormatter.format(instant)

    /** 将本地日期零点转为 UTC ISO8601 字符串（与 Swift startOfDay + iso8601 对齐） */
    fun localDateToIso(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val instant = date.atStartOfDay(zoneId).toInstant()
        return utcSecondFormatter.format(instant)
    }

    /** 兼容整秒、小数毫秒、带时区偏移与纯日期前缀的 ISO8601 解析 */
    fun parseInstant(raw: String): Instant? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching { Instant.parse(trimmed) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(trimmed).toInstant() }.getOrNull()
            ?: runCatching {
                LocalDate.parse(trimmed.take(10))
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
            }.getOrNull()
    }

    /** 将 ISO8601 字符串转换为本机时区 LocalDate（用于按自然日计算保鲜倒计时） */
    fun parseLocalDate(raw: String, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        val instant = parseInstant(raw)
        if (instant != null) {
            return instant.atZone(zoneId).toLocalDate()
        }
        return runCatching { LocalDate.parse(raw.trim().take(10)) }
            .getOrDefault(LocalDate.now(zoneId))
    }

    /** 返回 YYYY-MM-DD 形式的当日键（用于每日 16:00 弹窗去重） */
    fun todayDateKey(date: LocalDate = LocalDate.now()): String = date.toString()

    /** 将 ISO8601 字符串格式化为易读短日期时间（如 12-06 18:30） */
    fun formatShortDateTime(raw: String, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val instant = parseInstant(raw) ?: return raw
        return shortDateTimeFormatter.format(instant.atZone(zoneId))
    }

    /** 将 ISO8601 字符串格式化为易读短日期（如 12月06日） */
    fun formatShortDate(raw: String, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = parseLocalDate(raw, zoneId)
        return shortDateFormatter.format(date)
    }
}

// MARK: - 食材分类

@Serializable(with = IngredientCategorySerializer::class)
enum class IngredientCategory(
    val rawValue: String,
    val defaultShelfLifeDays: Int,
    val defaultUnit: String,
    val colorHex: Long
) {
    LEAFY_GREEN("绿叶菜", 3, "把", 0xFF2EAD5CL),
    FRUIT_VEG("瓜果蔬菜", 5, "个", 0xFFF07329L),
    ROOT_VEG("根茎薯芋", 14, "个", 0xFFA37040L),
    MUSHROOM("菌菇豆品", 4, "盒", 0xFF1F9E9EL),
    PROTEIN("肉蛋禽鱼", 4, "份", 0xFFE04752L),
    AROMATICS("葱姜蒜配菜", 10, "头", 0xFFD99E1FL);

    val label: String get() = rawValue

    companion object {
        fun fromRaw(raw: String): IngredientCategory =
            entries.firstOrNull { it.rawValue == raw || it.name.equals(raw, ignoreCase = true) }
                ?: LEAFY_GREEN
    }
}

object IngredientCategorySerializer : KSerializer<IngredientCategory> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("IngredientCategory", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: IngredientCategory) {
        encoder.encodeString(value.rawValue)
    }

    override fun deserialize(decoder: Decoder): IngredientCategory {
        return IngredientCategory.fromRaw(decoder.decodeString())
    }
}

// MARK: - 保鲜状态

enum class FreshnessStatus(
    val label: String,
    val colorHex: Long
) {
    EXPIRED("已过期", 0xFFE53935L),
    URGENT("临期急用", 0xFFF5523DL),
    WARNING("尽快食用", 0xFFFF9800L),
    FRESH("新鲜", 0xFF2EB866L);

    companion object {
        fun fromDaysRemaining(daysRemaining: Int): FreshnessStatus = when {
            daysRemaining < 0 -> EXPIRED
            daysRemaining <= 1 -> URGENT
            daysRemaining <= 3 -> WARNING
            else -> FRESH
        }

        fun badgeText(daysRemaining: Int): String = when {
            daysRemaining < 0 -> "已过期 ${-daysRemaining} 天"
            daysRemaining == 0 -> "今天到期"
            daysRemaining == 1 -> "明天到期"
            else -> "剩 $daysRemaining 天"
        }
    }
}

// MARK: - 菜谱分类与主题

@Serializable(with = RecipeCategorySerializer::class)
enum class RecipeCategory(val rawValue: String) {
    QUICK_VEG("快手素菜"),
    MEAT_AND_VEG("荤素搭配"),
    SOUP("暖胃汤羹"),
    STAPLE("主食拌饭"),
    COLD_DISH("凉拌小菜");

    val label: String get() = rawValue

    companion object {
        fun fromRaw(raw: String): RecipeCategory =
            entries.firstOrNull { it.rawValue == raw || it.name.equals(raw, ignoreCase = true) }
                ?: QUICK_VEG
    }
}

object RecipeCategorySerializer : KSerializer<RecipeCategory> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("RecipeCategory", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: RecipeCategory) {
        encoder.encodeString(value.rawValue)
    }

    override fun deserialize(decoder: Decoder): RecipeCategory {
        return RecipeCategory.fromRaw(decoder.decodeString())
    }
}

@Serializable(with = RecipeThemeSerializer::class)
enum class RecipeTheme(
    val rawValue: String,
    val gradientStartHex: Long,
    val gradientEndHex: Long
) {
    EMERALD("鲜蔬绿", 0xFF29B873L, 0xFF14805CL),
    TOMATO("番茄红", 0xFFF56647L, 0xFFCC3338L),
    AMBER("暖阳橙", 0xFFFA9E2EL, 0xFFE0661FL),
    TEAL("青瓷蓝", 0xFF26A8C2L, 0xFF17709EL),
    BERRY("浆果紫", 0xFFA857D1L, 0xFF70339EL),
    OLIVE("橄榄金", 0xFF94AD3DL, 0xFF5C802EL);

    val label: String get() = rawValue

    companion object {
        fun fromRaw(raw: String): RecipeTheme =
            entries.firstOrNull { it.rawValue == raw || it.name.equals(raw, ignoreCase = true) }
                ?: EMERALD
    }
}

object RecipeThemeSerializer : KSerializer<RecipeTheme> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("RecipeTheme", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: RecipeTheme) {
        encoder.encodeString(value.rawValue)
    }

    override fun deserialize(decoder: Decoder): RecipeTheme {
        return RecipeTheme.fromRaw(decoder.decodeString())
    }
}

// MARK: - 核心持久化与跨端同步数据模型（字段名 100% 对齐 iOS KitchenDatabaseSnapshot）

@Serializable
data class Ingredient(
    val id: String = IsoTime.newUuid(),
    val name: String,
    val category: IngredientCategory,
    val unit: String,
    val defaultShelfLifeDays: Int,
    val emoji: String,
    val imageFilename: String? = null,
    val notes: String = ""
)

@Serializable
data class StockBatch(
    val id: String = IsoTime.newUuid(),
    val ingredientId: String,
    val quantity: Double,
    val purchaseDate: String = IsoTime.nowIso(),
    val expirationDate: String,
    val note: String = ""
) {
    fun daysRemaining(now: LocalDate = LocalDate.now()): Int {
        val expiry = IsoTime.parseLocalDate(expirationDate)
        return ChronoUnit.DAYS.between(now, expiry).toInt()
    }

    fun freshnessStatus(now: LocalDate = LocalDate.now()): FreshnessStatus {
        return FreshnessStatus.fromDaysRemaining(daysRemaining(now))
    }

    fun freshnessProgress(now: LocalDate = LocalDate.now()): Float {
        val start = IsoTime.parseLocalDate(purchaseDate)
        val end = IsoTime.parseLocalDate(expirationDate)
        val totalDays = maxOf(1L, ChronoUnit.DAYS.between(start, end))
        val remainingDays = ChronoUnit.DAYS.between(now, end)
        if (remainingDays <= 0L) return 0f
        return (remainingDays.toFloat() / totalDays.toFloat()).coerceIn(0.06f, 1.0f)
    }
}

@Serializable
data class RecipeIngredient(
    val id: String = IsoTime.newUuid(),
    val ingredientId: String,
    val amount: Double,
    val isOptional: Boolean = false
)

@Serializable
data class Recipe(
    val id: String = IsoTime.newUuid(),
    val name: String,
    val category: RecipeCategory,
    val cookMinutes: Int = 15,
    val servings: Int = 2,
    val emoji: String = "🍳",
    val theme: RecipeTheme = RecipeTheme.EMERALD,
    val imageFilename: String? = null,
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val notes: String = "",
    val isFavorite: Boolean = false,
    val createdAt: String = IsoTime.nowIso()
)

@Serializable
data class BatchDeductionRecord(
    val id: String = IsoTime.newUuid(),
    val ingredientId: String,
    val ingredientName: String,
    val unit: String,
    val batchId: String,
    val deductedAmount: Double,
    val originalPurchaseDate: String,
    val originalExpirationDate: String,
    val originalNote: String = ""
)

@Serializable
data class CookingLog(
    val id: String = IsoTime.newUuid(),
    val recipeId: String,
    val recipeName: String,
    val recipeEmoji: String,
    val cookedAt: String = IsoTime.nowIso(),
    val deductions: List<BatchDeductionRecord> = emptyList(),
    val isReverted: Boolean = false
)

@Serializable
data class ShoppingItem(
    val id: String = IsoTime.newUuid(),
    val ingredientId: String,
    val quantity: Double,
    val isChecked: Boolean = false,
    val addedAt: String = IsoTime.nowIso()
)

@Serializable
data class ReminderSettings(
    val isEnabled: Boolean = true,
    val hour: Int = 16,
    val minute: Int = 0,
    val lastAutoShownDateKey: String = ""
) {
    val formattedTime: String
        get() = String.format(Locale.US, "%02d:%02d", hour, minute)
}

@Serializable
data class VisionSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash-lite",
    val autoSaveCapturedPhoto: Boolean = true
) {
    val hasGeminiKey: Boolean
        get() = geminiApiKey.filterNot { it.isWhitespace() }.isNotEmpty()
}

@Serializable
data class KitchenDatabaseSnapshot(
    val schemaVersion: Int = 2,
    val ingredients: List<Ingredient> = emptyList(),
    val stockBatches: List<StockBatch> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val cookingLogs: List<CookingLog> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val visionSettings: VisionSettings = VisionSettings()
)

// MARK: - 派生视图模型

data class IngredientStockSummary(
    val ingredient: Ingredient,
    val batches: List<StockBatch>,
    val totalQuantity: Double,
    val earliestBatch: StockBatch?
) {
    val id: String get() = ingredient.id

    fun earliestDaysRemaining(now: LocalDate = LocalDate.now()): Int {
        return earliestBatch?.daysRemaining(now) ?: 999
    }

    fun status(now: LocalDate = LocalDate.now()): FreshnessStatus {
        return earliestBatch?.freshnessStatus(now) ?: FreshnessStatus.FRESH
    }

    fun progress(now: LocalDate = LocalDate.now()): Float {
        return earliestBatch?.freshnessProgress(now) ?: 1.0f
    }
}

data class IngredientMatch(
    val id: String,
    val recipeIngredient: RecipeIngredient,
    val ingredient: Ingredient,
    val availableQuantity: Double,
    val earliestDaysRemaining: Int?
) {
    val isSatisfied: Boolean
        get() = availableQuantity + 0.0001 >= recipeIngredient.amount

    val missingQuantity: Double
        get() = maxOf(0.0, recipeIngredient.amount - availableQuantity)

    val isUrgentOrWarning: Boolean
        get() {
            val days = earliestDaysRemaining ?: return false
            return availableQuantity > 0.0 && days in 0..2
        }
}

data class RecipeRecommendation(
    val recipe: Recipe,
    val matches: List<IngredientMatch>,
    val urgentIngredientsUsed: List<IngredientMatch>,
    val score: Double,
    val reasonTag: String
) {
    val id: String get() = recipe.id

    val requiredMissingMatches: List<IngredientMatch>
        get() = matches.filter { !it.recipeIngredient.isOptional && !it.isSatisfied }

    val requiredMissingCount: Int
        get() = requiredMissingMatches.size

    val canCookNow: Boolean
        get() = matches.isNotEmpty() && requiredMissingCount == 0

    val rescuedIngredientNames: List<String>
        get() = urgentIngredientsUsed.map { it.ingredient.name }
}

data class LongUncookedRecipePick(
    val recipe: Recipe,
    val daysSinceLastCooked: Int?
) {
    val badgeText: String
        get() = when {
            daysSinceLastCooked == null -> "还从未做过"
            daysSinceLastCooked <= 0 -> "今天刚做过"
            daysSinceLastCooked == 1 -> "昨天做过"
            else -> "已经 $daysSinceLastCooked 天没做"
        }
}
