package com.home.dabingkitchenfresh.model

import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.data.KitchenUiState
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.round

/**
 * 大厨推荐菜品中的单样配料规格（明确区分需冰箱/买菜管理的主辅料与常备调料）
 */
@Serializable
data class ChefIngredientSpec(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val category: IngredientCategory,
    val emoji: String,
    val isOptional: Boolean = false,
    val isSeasoning: Boolean = false
) {
    /** 按份量倍率格式化展示用量（例如 "2 个"、"1.5 勺"） */
    fun formattedAmount(scale: Double = 1.0): String {
        val scaled = max(0.05, amount * scale)
        return "${QuantityFormatter.format(scaled)} $unit"
    }

    companion object {
        /** 快捷构造：主辅食材（参与冰箱库存比对与买菜清单） */
        fun main(
            name: String,
            amount: Double,
            unit: String,
            category: IngredientCategory,
            emoji: String,
            optional: Boolean = false
        ): ChefIngredientSpec = ChefIngredientSpec(
            id = "m-$name-$unit",
            name = name,
            amount = amount,
            unit = unit,
            category = category,
            emoji = emoji,
            isOptional = optional,
            isSeasoning = false
        )

        /** 快捷构造：油盐酱醋等常备调料（不计入冰箱库存扣减） */
        fun seasoning(
            name: String,
            amount: Double,
            unit: String,
            emoji: String = "🧂",
            optional: Boolean = false
        ): ChefIngredientSpec = ChefIngredientSpec(
            id = "s-$name-$unit",
            name = name,
            amount = amount,
            unit = unit,
            category = IngredientCategory.AROMATICS,
            emoji = emoji,
            isOptional = optional,
            isSeasoning = true
        )
    }
}

/**
 * 单道精选家常菜推荐模型（支持内置 45 道口碑库与 AI 现查菜谱统一渲染）
 */
@Serializable
data class ChefDishRecommendation(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val category: RecipeCategory,
    val cookMinutes: Int,
    val servings: Int,
    val emoji: String,
    val theme: RecipeTheme,
    val difficulty: String,
    val popularityTag: String,
    val summary: String,
    val ingredients: List<ChefIngredientSpec>,
    val steps: List<String>,
    val chefTips: String,
    val isAIGenerated: Boolean = false
) {
    /** 需冰箱库存比对的主辅食材 */
    val mainIngredients: List<ChefIngredientSpec>
        get() = ingredients.filter { !it.isSeasoning }

    /** 必选主辅食材 */
    val requiredMainIngredients: List<ChefIngredientSpec>
        get() = ingredients.filter { !it.isSeasoning && !it.isOptional }

    /** 油盐酱醋等常备调料清单 */
    val seasonings: List<ChefIngredientSpec>
        get() = ingredients.filter { it.isSeasoning }
}

/**
 * 单道大厨推荐菜与用户当前冰箱库存的实时对照快照
 */
data class ChefDishMatchResult(
    val dish: ChefDishRecommendation,
    val mainStatuses: List<IngredientStatus>,
    val isAlreadyCollected: Boolean
) {
    data class IngredientStatus(
        val spec: ChefIngredientSpec,
        val matchedIngredient: Ingredient?,
        val effectiveAmount: Double,
        val effectiveUnit: String,
        val availableQuantity: Double,
        val earliestDaysRemaining: Int?
    ) {
        val id: String get() = spec.id

        fun isSatisfied(scale: Double = 1.0): Boolean =
            availableQuantity + 0.0001 >= effectiveAmount * scale

        fun missingQuantity(scale: Double = 1.0): Double =
            max(0.0, effectiveAmount * scale - availableQuantity)

        fun formattedEffectiveAmount(scale: Double = 1.0): String {
            val scaled = max(0.05, effectiveAmount * scale)
            return "${QuantityFormatter.format(scaled)} $effectiveUnit"
        }

        /** 0~2 天内到期且冰箱有货，属于建议优先消耗的临期菜 */
        val isUrgentStock: Boolean
            get() = availableQuantity > 0.0001 && earliestDaysRemaining != null && earliestDaysRemaining in 0..2
    }

    val id: String get() = dish.id

    val requiredStatuses: List<IngredientStatus>
        get() = mainStatuses.filter { !it.spec.isOptional }

    /** 冰箱里至少有一点现货的必选主料数量 */
    val inStockRequiredCount: Int
        get() = requiredStatuses.count { it.availableQuantity > 0.0001 }

    /** 用量完全满足的必选主料数量 */
    val satisfiedRequiredCount: Int
        get() = requiredStatuses.count { it.isSatisfied(scale = 1.0) }

    val totalRequiredCount: Int
        get() = requiredStatuses.size

    val missingRequiredCount: Int
        get() = requiredStatuses.count { !it.isSatisfied(scale = 1.0) }

    val canCookNow: Boolean
        get() = totalRequiredCount > 0 && missingRequiredCount == 0

    val urgentIngredients: List<IngredientStatus>
        get() = mainStatuses.filter { it.isUrgentStock }

    val matchRatio: Double
        get() = if (totalRequiredCount > 0) inStockRequiredCount.toDouble() / totalRequiredCount.toDouble() else 0.0

    /** 冰箱匹配优先级排序分（越高越靠前：可立刻开做 > 顺手消临期 > 冰箱现有主料多 > 快手省时） */
    val fridgePriorityScore: Double
        get() {
            var score = 0.0
            if (canCookNow) score += 120.0
            score += matchRatio * 60.0
            score += satisfiedRequiredCount * 14.0
            score += inStockRequiredCount * 8.0
            score += urgentIngredients.size * 28.0
            if (dish.cookMinutes <= 15) score += 6.0
            return score
        }

    /** 卡片状态提示文案 */
    val statusBadgeText: String
        get() = when {
            totalRequiredCount == 0 -> "常备调料即可做"
            canCookNow -> "主料全齐（$totalRequiredCount/$totalRequiredCount）"
            inStockRequiredCount > 0 -> "冰箱已有 $inStockRequiredCount/$totalRequiredCount 样主料"
            else -> "需备 $totalRequiredCount 样主料"
        }
}

/**
 * 45 道国民口碑家常菜 & 快手菜发现词库与冰箱匹配/入库桥接器
 */
object ChefRecommendedCatalog {

    private val weightOrVolumeUnits = setOf("克", "g", "ml", "毫升")
    private val stripCharsRegex = Regex("""[\s\p{P}\p{S}]+""")

    private val meatAndVegDishes: List<ChefDishRecommendation> = listOf(
        ChefDishRecommendation(
            id = "chef-gongbao-chicken",
            name = "宫保鸡丁",
            aliases = listOf("宫爆鸡丁", "家常宫保鸡丁"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 18,
            servings = 2,
            emoji = "🍗",
            theme = RecipeTheme.TOMATO,
            difficulty = "家常",
            popularityTag = "国民下饭王 · 99%好评",
            summary = "酸甜微辣带荔枝口，鸡丁滑嫩、花生香脆，拌饭连炫两碗。",
            ingredients = listOf(
                ChefIngredientSpec.main("鸡腿肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍗"),
                ChefIngredientSpec.main("黄瓜", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("花生米", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🥜"),
                ChefIngredientSpec.main("大葱", 1.0, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 1.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("干辣椒", 6.0, "个", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("淀粉", 1.5, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "鸡腿肉去骨切 1.5 厘米小丁，加 1 勺料酒、半勺生抽、半勺淀粉和少许油抓匀腌制 10 分钟。",
                "黄瓜、胡萝卜切同样大小方丁，大葱切小段；碗里调宫保汁：2 勺香醋、1.5 勺生抽、1.5 勺白糖、1 勺淀粉加 3 勺清水搅匀。",
                "冷锅冷油小火慢炸花生米 3 分钟至微黄飘香捞出晾凉，这样才酥脆。",
                "热锅宽油大火滑炒鸡丁 1 分 30 秒至变白断生盛出备用。",
                "底油小火煸香干辣椒、花椒与葱段 20 秒，下胡萝卜与黄瓜丁中火翻炒 1 分钟。",
                "倒回鸡丁与搅匀的宫保汁大火收汁 40 秒至油亮挂汁，关火前撒花生米兜匀出锅。"
            ),
            chefTips = "宫保汁提前在碗里调好再下锅，大火快炒才不会炒老；花生米务必最后出锅前 10 秒再放，保持咔嚓酥脆。"
        ),
        ChefDishRecommendation(
            id = "chef-yuxiang-pork",
            name = "鱼香肉丝",
            aliases = listOf("川味鱼香肉丝", "家常鱼香肉丝"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 18,
            servings = 2,
            emoji = "🥢",
            theme = RecipeTheme.TOMATO,
            difficulty = "家常",
            popularityTag = "川菜口碑榜首 · 99%好评",
            summary = "鱼香汁酸甜鲜辣层次分明，肉丝嫩滑、木耳脆爽，米饭杀手。",
            ingredients = listOf(
                ChefIngredientSpec.main("猪里脊", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("木耳", 1.0, "盒", category = IngredientCategory.MUSHROOM, emoji = "🍄"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("青椒", 2.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.seasoning("郫县豆瓣酱", 1.0, "勺", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("香醋", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 2.0, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("淀粉", 1.5, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "猪里脊顺纹切细丝，加 1 勺料酒、半勺生抽、半勺淀粉和 1 勺清水抓至吸收，淋油封锁腌制 10 分钟。",
                "木耳焯水 1 分钟切丝，胡萝卜、青椒切细丝；调鱼香汁：2 勺香醋、2 勺白糖、1.5 勺生抽、1 勺淀粉加 4 勺清水搅匀。",
                "锅烧热油，下肉丝中火滑散炒 1 分钟至刚变白立刻盛出。",
                "底油小火炒出 1 勺豆瓣酱红油，下姜蒜末炒香 20 秒。",
                "下胡萝卜丝、木耳丝和青椒丝大火翻炒 1 分 30 秒至断生。",
                "倒回肉丝并沿锅边淋入鱼香汁，大火快速翻匀收汁 30 秒即可出锅。"
            ),
            chefTips = "糖醋比例 1:1 是鱼香味不发酸也不腻的关键，豆瓣酱先剁细再用小火慢炒出红油，香气瞬间翻倍。"
        ),
        ChefDishRecommendation(
            id = "chef-nongjia-pork",
            name = "农家小炒肉",
            aliases = listOf("辣椒炒肉", "湖南辣椒炒肉", "小炒肉"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 15,
            servings = 2,
            emoji = "🌶️",
            theme = RecipeTheme.TOMATO,
            difficulty = "快手",
            popularityTag = "湘菜下饭天花板",
            summary = "先干煸出青椒虎皮焦香，再配焦脆五花肉与豆豉大火猛炒，满屋飘香。",
            ingredients = listOf(
                ChefIngredientSpec.main("五花肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥓"),
                ChefIngredientSpec.main("青椒", 4.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("小米辣", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🌶️", optional = true),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("豆豉", 1.0, "勺", emoji = "🫘", optional = true),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "五花肉切 2 毫米薄片，薄皮螺丝椒斜切滚刀块，大蒜拍扁切粗粒。",
                "锅烧热不放油，下青椒和半茶匙盐中火干煸 2 分钟，用铲子按压至起虎皮焦斑后盛出。",
                "锅内放极少底油，下五花肉中小火煸炒 2 分 30 秒至出油、肉片边缘微卷金黄。",
                "放拍蒜、小米辣和豆豉爆香 20 秒，淋半勺老抽与 2 勺生抽翻匀上色。",
                "倒回虎皮青椒加 1 勺蚝油，全程大火快炒 40 秒让肉香浸入辣椒即可出锅。"
            ),
            chefTips = "干煸青椒时加一小撮盐，既能让辣椒先入底味，又能逼出多余水汽，吃起来虎皮香脆不水塌。"
        ),
        ChefDishRecommendation(
            id = "chef-cola-wings",
            name = "可乐鸡翅",
            aliases = listOf("红烧可乐鸡翅", "家常可乐鸡翅"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 25,
            servings = 2,
            emoji = "🍗",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "厨房小白零失败神菜",
            summary = "色泽红亮油润、皮糯肉嫩微甜，大人小孩都抢着啃骨头。",
            ingredients = listOf(
                ChefIngredientSpec.main("鸡翅", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍗"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("可乐", 330.0, "毫升", emoji = "🥤"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("料酒", 1.5, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("白芝麻", 1.0, "勺", emoji = "✨", optional = true)
            ),
            steps = listOf(
                "鸡中翅洗净背面划两刀方便入味，冷水下锅加姜片和 1.5 勺料酒，大火煮开焯水 3 分钟捞出沥干。",
                "锅中放少许油，把鸡翅正面朝下中小火煎 3 分钟，翻面再煎 2 分钟至两面金黄。",
                "放姜片和葱结炒香，淋 2 勺生抽和半勺老抽翻炒均匀上色。",
                "倒入 1 罐可乐没过鸡翅，大火烧开后转中小火加盖焖煮 12 分钟。",
                "开盖挑出葱姜，转大火收汁 3 分钟至汤汁浓稠发亮裹满鸡翅，撒白芝麻装盘。"
            ),
            chefTips = "煎鸡翅前务必用厨房纸吸干表面水分防止溅油；收汁最后 1 分钟不停晃锅防糖分焦糊。"
        ),
        ChefDishRecommendation(
            id = "chef-sweet-sour-ribs",
            name = "糖醋排骨",
            aliases = listOf("家常糖醋排骨", "糖醋小排"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 40,
            servings = 2,
            emoji = "🍖",
            theme = RecipeTheme.TOMATO,
            difficulty = "进阶",
            popularityTag = "宴客硬菜 · 12345万能比例",
            summary = "红亮琥珀糖色包裹嫩滑小排，酸甜开胃不腻口，零翻车经典口诀。",
            ingredients = listOf(
                ChefIngredientSpec.main("排骨", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍖"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("冰糖", 3.0, "勺", emoji = "🍬"),
                ChefIngredientSpec.seasoning("香醋", 4.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白芝麻", 1.0, "勺", emoji = "✨", optional = true)
            ),
            steps = listOf(
                "猪肋排洗净冷水下锅，放姜片、葱结和 1 勺料酒，煮沸后撇浮沫焯水 4 分钟捞出沥干。",
                "热锅少油下排骨中火煎炒 3 分钟至表面微焦出香，放冰糖小火翻炒 1 分钟溶出浅枣红糖色。",
                "依次加入 2 勺生抽、3 勺香醋翻炒激香，再倒入没过排骨的开水（切忌冷水）。",
                "加盖转小火慢炖 25 分钟至排骨酥烂脱骨。",
                "转大火收汁 3 分钟至汤汁冒泡浓稠，关火前再沿锅边补 1 勺香醋提香，撒白芝麻出锅。"
            ),
            chefTips = "记住「1酒2酱3糖4醋5水」万能比例，出锅前补淋最后 1 勺醋能让果酸香气立体不发闷。"
        ),
        ChefDishRecommendation(
            id = "chef-potato-beef-stew",
            name = "土豆炖牛腩",
            aliases = listOf("番茄土豆炖牛腩", "红烧牛腩炖土豆"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 60,
            servings = 3,
            emoji = "🥘",
            theme = RecipeTheme.AMBER,
            difficulty = "进阶",
            popularityTag = "秋冬硬核暖锅 · 汤汁拌饭绝配",
            summary = "牛腩软烂弹糯，土豆绵密吸满牛肉原汤，一锅端上桌全家秒光。",
            ingredients = listOf(
                ChefIngredientSpec.main("牛腩", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("土豆", 2.0, "个", category = IngredientCategory.ROOT_VEG, emoji = "🥔"),
                ChefIngredientSpec.main("胡萝卜", 1.0, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("西红柿", 2.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🍅"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("大葱", 1.0, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("生抽", 2.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("老抽", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("冰糖", 4.0, "粒", emoji = "🍬"),
                ChefIngredientSpec.seasoning("八角", 2.0, "颗", emoji = "⭐"),
                ChefIngredientSpec.seasoning("盐", 1.0, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "牛腩切 3 厘米见方大块，冷水下锅加葱姜和料酒焯水 5 分钟，温水洗净浮沫沥干。",
                "热油放姜片、葱段、八角和一半切丁的西红柿，中火炒 2 分钟出浓红沙汁。",
                "下牛腩翻炒 2 分钟，加生抽、老抽、冰糖炒匀，倒入足量开水没过牛腩。",
                "加盖转小火慢炖 40 分钟至牛腩用筷子能轻松扎透。",
                "放入切块的土豆、胡萝卜和剩下一半西红柿，加盐再炖 15 分钟至土豆绵软、汤汁浓稠出锅。"
            ),
            chefTips = "炖牛肉全程必须加热水或开水，遇冷水肉纤维会骤然收缩变柴；土豆最后 15 分钟再放不会化成泥。"
        ),
        ChefDishRecommendation(
            id = "chef-mapo-tofu",
            name = "麻婆豆腐",
            aliases = listOf("肉末麻婆豆腐", "川味麻婆豆腐"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 15,
            servings = 2,
            emoji = "🌶️",
            theme = RecipeTheme.TOMATO,
            difficulty = "快手",
            popularityTag = "川菜镇店之宝 · 拌饭三碗",
            summary = "麻辣鲜香烫嫩酥，豆腐嫩滑不碎、红油亮泽挂汁，15 分钟复刻川菜馆。",
            ingredients = listOf(
                ChefIngredientSpec.main("嫩豆腐", 1.0, "盒", category = IngredientCategory.MUSHROOM, emoji = "🧈"),
                ChefIngredientSpec.main("肉末", 0.5, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.seasoning("郫县豆瓣酱", 1.5, "勺", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("花椒粉", 1.0, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("生抽", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("淀粉", 1.5, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "嫩豆腐切 2 厘米小块；锅中烧水加一小勺盐，水微沸后下豆腐小火焯水 2 分钟捞出沥干防碎去腥。",
                "热油下肉末中火煸炒 1 分 30 秒至吐油酥香。",
                "转小火放 1.5 勺豆瓣酱和姜蒜末炒出红油 30 秒，加 1 勺生抽和一碗开水烧沸。",
                "轻轻滑入豆腐块，用勺背轻推，中小火咕嘟炖煮 4 分钟让豆腐吃透汤汁。",
                "水淀粉分两次沿锅边淋入，轻轻晃锅收汁 1 分钟至浓亮裹汁，出锅撒葱花和花椒粉。"
            ),
            chefTips = "豆腐加盐焯水 2 分钟是嫩而不碎的秘诀；勾芡分两次淋入，汤汁才不容易泄水。"
        ),
        ChefDishRecommendation(
            id = "chef-twice-cooked-pork",
            name = "家常回锅肉",
            aliases = listOf("回锅肉", "蒜苗回锅肉"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 25,
            servings = 2,
            emoji = "🥓",
            theme = RecipeTheme.TOMATO,
            difficulty = "家常",
            popularityTag = "川菜之首 · 肥而不腻",
            summary = "五花肉煸出灯盏窝焦香，裹满豆瓣酱与青蒜苗清香，咸香下饭绝了。",
            ingredients = listOf(
                ChefIngredientSpec.main("五花肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥓"),
                ChefIngredientSpec.main("蒜苗", 1.0, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("青椒", 2.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.seasoning("郫县豆瓣酱", 1.5, "勺", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("甜面酱", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("生抽", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶")
            ),
            steps = listOf(
                "整块五花肉冷水下锅加姜片、料酒和花椒，大火煮开转中小火煮 15 分钟至筷子能扎透，捞出晾凉切薄片。",
                "蒜苗拍松斜切段（蒜白与蒜叶分开），青椒斜切块。",
                "热锅放少许底油，下五花肉片中小火煸炒 2 分 30 秒至吐油微卷起灯盏窝，盛出多余猪油。",
                "肉拨到锅边，小火放豆瓣酱、甜面酱炒香 30 秒，再与肉片翻炒裹匀红油。",
                "先下青椒与蒜白大火炒 40 秒，最后下蒜叶淋 1 勺生抽大火翻炒 20 秒断生立刻出锅。"
            ),
            chefTips = "煮好的五花肉稍晾凉再切更容易切出均匀薄片；蒜白和蒜叶分先后下锅，蒜叶碧绿清香不发黄。"
        ),
        ChefDishRecommendation(
            id = "chef-scallion-beef",
            name = "葱爆牛肉",
            aliases = listOf("大葱炒牛肉", "京葱爆牛肉"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 12,
            servings = 2,
            emoji = "🥩",
            theme = RecipeTheme.AMBER,
            difficulty = "快手",
            popularityTag = "12分钟馆子味 · 滑嫩爆香",
            summary = "京葱甜香撞上猛火滑嫩牛肉片，锅气十足，下班 12 分钟搞定硬菜。",
            ingredients = listOf(
                ChefIngredientSpec.main("牛肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("大葱", 2.0, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣"),
                ChefIngredientSpec.seasoning("黑胡椒粉", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "牛肉逆着纹理切薄片，加 1 勺生抽、半勺老抽、1 勺淀粉、2 勺清水抓至粘手，淋 1 勺食用油腌制 10 分钟。",
                "大葱斜切厚滚刀段，姜蒜切片备用。",
                "锅烧到微微冒烟放宽油，下牛肉片大火快速滑炒 30 秒至八分变色立即盛出。",
                "底油爆香姜蒜与大葱段，大火炒 1 分钟至葱边微焦飘出甜葱香。",
                "倒回牛肉片，淋 1 勺生抽、1 勺蚝油与黑胡椒，大火翻炒 20 秒出锅。"
            ),
            chefTips = "牛肉一定要「逆纹切、先抓水再锁油、热锅快滑 30 秒」，保证入口嫩如滑蛋绝不塞牙。"
        ),
        ChefDishRecommendation(
            id = "chef-shrimp-egg",
            name = "滑蛋虾仁",
            aliases = listOf("虾仁滑蛋", "广式滑蛋虾仁"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 10,
            servings = 2,
            emoji = "🍤",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "10分钟高蛋白快手 · 99%好评",
            summary = "广式茶餐厅招牌，蛋液如丝绸般嫩滑半凝，虾仁 Q 弹鲜甜，老人孩子最爱。",
            ingredients = listOf(
                ChefIngredientSpec.main("鲜虾仁", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍤"),
                ChefIngredientSpec.main("鸡蛋", 4.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("水淀粉", 2.0, "勺", emoji = "🥣"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "虾仁洗净吸干水分，加半勺料酒、少许盐和白胡椒抓匀腌制 5 分钟。",
                "4 个鸡蛋打散，加入 2 勺淡淀粉水（半勺淀粉兑 2 勺水）、少许盐和葱花搅匀，这是滑蛋嫩滑的关键。",
                "平底锅放油中火煎虾仁 1 分钟至两面变红卷曲盛出，晾 10 秒后拌入蛋液。",
                "锅中再放适量油烧至温热，倒入虾仁蛋液转中小火。",
                "待边缘微凝固用锅铲轻推向中心，反复轻推 40 秒至蛋液九分凝滑带水光时立即关火盛盘。"
            ),
            chefTips = "蛋液里加 2 勺淡淀粉水既锁水又防老，出锅前留一成余温靠盘子热气焖熟，口感宛如丝绒。"
        ),
        ChefDishRecommendation(
            id = "chef-steamed-bass",
            name = "清蒸鲈鱼",
            aliases = listOf("葱油清蒸鲈鱼", "广式清蒸鱼"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 15,
            servings = 2,
            emoji = "🐟",
            theme = RecipeTheme.TEAL,
            difficulty = "零失败",
            popularityTag = "鲜掉眉毛 · 零油烟硬菜",
            summary = "肉质蒜瓣雪白鲜甜，零油烟 8 分钟蒸好，浇上热油葱丝与蒸鱼豉油堪比大厨。",
            ingredients = listOf(
                ChefIngredientSpec.main("鲈鱼", 1.0, "条", category = IngredientCategory.PROTEIN, emoji = "🐟"),
                ChefIngredientSpec.main("大葱", 1.0, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("生姜", 1.0, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("蒸鱼豉油", 3.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶")
            ),
            steps = listOf(
                "鲈鱼刮净贴骨血块与黑膜，两面改花刀，用姜片、葱段与 1 勺料酒涂抹鱼身腌制 8 分钟去腥。",
                "大葱和生姜切极细的葱姜丝泡冷水卷曲；盘底架两根筷子放上鱼身，垫少许姜片。",
                "蒸锅水完全烧开上大汽后再放入鲈鱼，大火加盖蒸 8 分钟，关火虚蒸 2 分钟。",
                "取出鱼盘，务必倒掉盘中腥水并挑去旧葱姜，铺上新鲜葱姜丝。",
                "沿鱼身边缘淋 3 勺蒸鱼豉油，另起锅烧热 2 勺食用油至微冒烟，滋啦一声浇在葱丝上激香即成。"
            ),
            chefTips = "清蒸鱼不腥的三大铁律：洗净贴骨血、水开上汽再蒸、蒸完倒掉盘底腥水再淋热油和豉油。"
        ),
        ChefDishRecommendation(
            id = "chef-tomato-beef-brisket",
            name = "西红柿炖牛腩",
            aliases = listOf("番茄炖牛腩", "番茄牛腩煲"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 55,
            servings = 3,
            emoji = "🍅",
            theme = RecipeTheme.TOMATO,
            difficulty = "家常",
            popularityTag = "酸甜浓汤王 · 孩子连喝三碗",
            summary = "双倍番茄分批下锅炒出红润浓汤，牛腩酥软多汁，泡米饭或下面条都一绝。",
            ingredients = listOf(
                ChefIngredientSpec.main("牛腩", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("西红柿", 4.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🍅"),
                ChefIngredientSpec.main("洋葱", 0.5, "个", category = IngredientCategory.ROOT_VEG, emoji = "🧅"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("大葱", 1.0, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("番茄酱", 2.0, "勺", emoji = "🍅"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("冰糖", 3.0, "粒", emoji = "🍬"),
                ChefIngredientSpec.seasoning("盐", 1.0, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "牛腩切块冷水下锅加葱姜料酒焯水 5 分钟，温水冲净备用；西红柿划十字开水烫 1 分钟去皮切块。",
                "热油爆香洋葱丝与姜片，下三分之二西红柿加少许盐和 2 勺番茄酱中火炒 3 分钟成浓酱。",
                "倒入牛腩和 2 勺生抽翻炒 2 分钟，加足量开水没过食材并放几粒冰糖。",
                "转小火加盖慢炖 40 分钟至牛腩软烂。",
                "放入剩余三分之一西红柿块和盐，再炖 8 分钟至汤色红亮浓稠，撒葱花上桌。"
            ),
            chefTips = "西红柿分两次下锅：第一批化进汤里做浓底，最后 8 分钟放第二批保留果肉口感，汤鲜肉烂。"
        ),
        ChefDishRecommendation(
            id = "chef-jiangbao-chicken",
            name = "酱爆鸡丁",
            aliases = listOf("京酱鸡丁", "黄瓜酱爆鸡丁"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 15,
            servings = 2,
            emoji = "🍗",
            theme = RecipeTheme.AMBER,
            difficulty = "快手",
            popularityTag = "老北京家常名菜 · 甜咸浓郁",
            summary = "甜面酱裹满弹嫩鸡丁和爽脆黄瓜丁，酱香醇厚不辣口，全家老少皆宜。",
            ingredients = listOf(
                ChefIngredientSpec.main("鸡腿肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍗"),
                ChefIngredientSpec.main("黄瓜", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("大葱", 0.5, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("甜面酱", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("黄豆酱", 1.0, "勺", emoji = "🫙", optional = true),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "鸡腿肉切丁，加料酒、少许生抽、半勺淀粉和食用油抓匀腌制 8 分钟；黄瓜和胡萝卜切小丁。",
                "甜面酱加半勺白糖和 2 勺清水提前澥开，避免下锅结块糊底。",
                "热油滑炒鸡丁 1 分 30 秒至变色盛出，胡萝卜丁顺手煸炒 1 分钟盛出。",
                "锅留少许底油，小火倒入调好的甜面酱炒香冒泡 40 秒。",
                "倒回鸡丁、胡萝卜丁与黄瓜丁，大火快速翻炒 40 秒让每颗丁裹满亮泽酱汁出锅。"
            ),
            chefTips = "甜面酱提前加 2 勺水澥开再用小火炒出酱香，挂汁均匀又不发苦。"
        ),
        ChefDishRecommendation(
            id = "chef-garlic-bolt-pork",
            name = "蒜苔炒肉丝",
            aliases = listOf("蒜薹炒肉", "家常蒜苔炒肉"),
            category = RecipeCategory.MEAT_AND_VEG,
            cookMinutes = 14,
            servings = 2,
            emoji = "🥬",
            theme = RecipeTheme.EMERALD,
            difficulty = "快手",
            popularityTag = "下饭常青树 · 14分钟出锅",
            summary = "翠绿清甜的蒜苔段配上滑嫩酱香肉丝，做法简单零门槛，怎么炒都好吃。",
            ingredients = listOf(
                ChefIngredientSpec.main("蒜苔", 1.0, "把", category = IngredientCategory.FRUIT_VEG, emoji = "🥬"),
                ChefIngredientSpec.main("猪里脊", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("小米辣", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🌶️", optional = true),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "猪里脊切丝，加 1 勺料酒、半勺生抽、半勺老抽与淀粉抓匀腌制 8 分钟。",
                "蒜苔摘去尾部老尖洗净切 4 厘米段，热水加几滴油焯水 1 分钟捞出保持翠绿。",
                "热锅滑油下肉丝大火滑散炒 1 分钟盛出。",
                "底油爆香蒜片和小米辣，下蒜苔加半茶匙盐大火翻炒 1 分 30 秒至表面微皱。",
                "倒回肉丝淋 1 勺生抽大火翻匀 30 秒即可出锅。"
            ),
            chefTips = "蒜苔焯水 1 分钟能大幅缩短炒制时间，既不会外焦里生，又能锁住诱人翠绿色泽。"
        )
    )

    private val quickVegDishes: List<ChefDishRecommendation> = listOf(
        ChefDishRecommendation(
            id = "chef-disanxian",
            name = "家常地三鲜",
            aliases = listOf("地三鲜", "少油地三鲜"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 20,
            servings = 2,
            emoji = "🍆",
            theme = RecipeTheme.OLIVE,
            difficulty = "家常",
            popularityTag = "东北素菜之王 · 98%好评",
            summary = "不用宽油炸也能外焦里糯！茄子吸汁、土豆沙糯、青椒清香，素菜比肉还香。",
            ingredients = listOf(
                ChefIngredientSpec.main("土豆", 2.0, "个", category = IngredientCategory.ROOT_VEG, emoji = "🥔"),
                ChefIngredientSpec.main("茄子", 2.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🍆"),
                ChefIngredientSpec.main("青椒", 2.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "土豆、茄子、青椒全部切滚刀块；茄子喷少许清水拌 2 勺干淀粉锁油，避免吸油发腻。",
                "碗中调料汁：2 勺生抽、1 勺蚝油、半勺老抽、半勺白糖、1 勺淀粉加半碗清水搅匀。",
                "平底锅放比平时炒菜略多的油，中小火煎土豆块 4 分钟至边缘金黄熟透盛出。",
                "用余油煎茄子块 3 分钟至表皮微焦发软盛出，青椒过油翻炒 20 秒捞出。",
                "爆香一半蒜末，倒入料汁煮沸 20 秒至浓稠，倒回土豆、茄子、青椒和剩下一半蒜末大火翻匀 30 秒出锅。"
            ),
            chefTips = "茄子拌薄淀粉再煎，用油量减少一半还不油腻；蒜末分两次放，出锅前那把生蒜末是地三鲜的灵魂。"
        ),
        ChefDishRecommendation(
            id = "chef-hand-torn-cabbage",
            name = "手撕包菜",
            aliases = listOf("炝炒包菜", "干锅包菜", "手撕圆白菜"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 10,
            servings = 2,
            emoji = "🥬",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "10分钟脆爽下饭菜",
            summary = "手撕保留清脆菜汁，猛火爆炒出焦边锅气，微酸微辣爽口解腻。",
            ingredients = listOf(
                ChefIngredientSpec.main("圆白菜", 1.0, "颗", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("五花肉", 0.5, "份", category = IngredientCategory.PROTEIN, emoji = "🥓", optional = true),
                ChefIngredientSpec.seasoning("干辣椒", 5.0, "个", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("陈醋", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 0.5, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "圆白菜去掉中间硬梗，直接用手撕成巴掌大的片，洗净后务必彻底甩干或沥干水分。",
                "大蒜切片，干辣椒剪段；若有五花肉切薄片备用。",
                "热锅放油（有五花肉先小火煸出猪油 1 分钟），下蒜片和干辣椒爆香 15 秒。",
                "全程开最大火倒入包菜，快速翻炒 1 分 30 秒至叶片边缘微焦发亮。",
                "沿锅边烹入 1 勺陈醋激香，加生抽、蚝油和盐大火兜匀 30 秒立即出锅。"
            ),
            chefTips = "包菜一定要沥干水且全程大火，晚放盐防出水，这样炒出来的包菜焦脆甜嫩不水塌。"
        ),
        ChefDishRecommendation(
            id = "chef-oyster-lettuce",
            name = "蚝油生菜",
            aliases = listOf("白灼生菜", "蒜蓉蚝油生菜"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 6,
            servings = 2,
            emoji = "🥬",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "6分钟极速快手 · 清爽零油烟",
            summary = "碧绿脆嫩的生菜淋上热腾腾蒜香蚝油亮芡，6 分钟上桌，减脂解腻首选。",
            ingredients = listOf(
                ChefIngredientSpec.main("生菜", 2.0, "颗", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("蚝油", 2.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("生抽", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("淀粉", 0.5, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "生菜掰片洗净；大蒜切细末，碗中调汁：2 勺蚝油、1 勺生抽、少许白糖、半勺淀粉加 4 勺清水搅匀。",
                "烧一锅开水，滴几滴食用油和一小撮盐，下生菜大火焯烫 25 秒见翠绿变软立刻捞出码盘。",
                "另起锅放少许油，小火煸香蒜末 20 秒至微金黄。",
                "倒入调好的蚝油汁中火煮 30 秒至冒泡浓亮，直接趁热浇在生菜上即可开吃。"
            ),
            chefTips = "生菜焯水千万别超过 30 秒，水中加几滴油能让菜叶翠绿不发黑，口感咔嚓脆。"
        ),
        ChefDishRecommendation(
            id = "chef-garlic-water-spinach",
            name = "蒜蓉空心菜",
            aliases = listOf("蒜蓉通菜", "清炒空心菜"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 6,
            servings = 2,
            emoji = "🥬",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "6分钟夏令翠绿王",
            summary = "出锅碧绿不发黑！梗脆叶嫩裹满双倍蒜香，家常餐桌点单率超高。",
            ingredients = listOf(
                ChefIngredientSpec.main("空心菜", 2.0, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("大蒜", 1.0, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("小米辣", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🌶️", optional = true),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("蚝油", 0.5, "勺", emoji = "🦪", optional = true)
            ),
            steps = listOf(
                "空心菜洗净择成 5 厘米段，尽量把粗菜梗与嫩菜叶分开沥水；大蒜切末分成两份。",
                "锅烧极热放略宽的油，下第一份蒜末与小米辣大火爆香 10 秒。",
                "先下空心菜梗大火翻炒 30 秒，再倒入菜叶快速翻炒 45 秒至全部塌秧翠绿。",
                "加盐、少许蚝油和剩余一半生蒜末，大火翻匀 15 秒立刻关火装盘。"
            ),
            chefTips = "空心菜不发黑的秘诀就是「锅热油宽、全程最大火 2 分钟内出锅、出锅前再放盐」。"
        ),
        ChefDishRecommendation(
            id = "chef-tiger-pepper",
            name = "虎皮青椒",
            aliases = listOf("糖醋虎皮青椒", "虎皮尖椒"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 10,
            servings = 2,
            emoji = "🫑",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "10分钟开胃神菜 · 98%好评",
            summary = "薄皮青椒烙出香软虎皮，吸满蒜香糖醋酱汁，一口咬下爆汁开胃。",
            ingredients = listOf(
                ChefIngredientSpec.main("青椒", 6.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("白糖", 1.0, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("豆豉", 0.5, "勺", emoji = "🫘", optional = true)
            ),
            steps = listOf(
                "挑选薄皮螺丝椒或杭椒洗净擦干，用刀背轻轻拍裂方便入味。",
                "调糖醋料汁：2 勺生抽、1.5 勺香醋、1 勺蚝油、1 勺白糖加 3 勺清水搅匀。",
                "锅放少许油烧热，下青椒中小火煎 3 分钟，不断用锅铲按压并翻面，直至两面起均匀虎皮焦斑。",
                "把青椒推到锅边，下蒜末和豆豉爆香 20 秒。",
                "倒入料汁大火咕嘟收汁 1 分钟，让虎皮青椒饱吸酱汁后即可装盘。"
            ),
            chefTips = "买薄皮螺丝椒或牛角椒最容易起虎皮；煎的时候用锅铲紧压椒身，几分钟就能烙出饭店同款焦斑。"
        ),
        ChefDishRecommendation(
            id = "chef-dry-fried-beans",
            name = "干煸四季豆",
            aliases = listOf("干煸豆角", "川味干煸四季豆"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 16,
            servings = 2,
            emoji = "🫛",
            theme = RecipeTheme.OLIVE,
            difficulty = "家常",
            popularityTag = "川菜素菜王 · 焦香下饭",
            summary = "豆角煸出虎皮皱褶干香入味，配酥香肉末与花椒蒜香，下酒下饭两相宜。",
            ingredients = listOf(
                ChefIngredientSpec.main("豆角", 2.0, "把", category = IngredientCategory.FRUIT_VEG, emoji = "🫛"),
                ChefIngredientSpec.main("肉末", 0.5, "份", category = IngredientCategory.PROTEIN, emoji = "🥩", optional = true),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.seasoning("干辣椒", 5.0, "个", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("花椒", 1.0, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "豆角摘去老筋掰成 5 厘米段，洗净彻底沥干水分。",
                "热锅放略多一点油，下豆角中小火慢煸 5 分钟至表皮起皱微焦、彻底熟透后盛出。",
                "留少许底油下肉末煸香 1 分钟，再下姜蒜末、干辣椒段与花椒小火炒香 20 秒。",
                "倒回煸好的豆角，淋生抽并加盐与少许白糖提鲜，大火翻炒 1 分钟即可出锅。"
            ),
            chefTips = "豆角必须完全煸熟煸透才安全且最香，如果担心耗油，也可以先沸水焯 2 分钟沥干再下锅干煸。"
        ),
        ChefDishRecommendation(
            id = "chef-chive-egg",
            name = "韭菜炒鸡蛋",
            aliases = listOf("家常韭菜炒蛋", "春韭炒鸡蛋"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 8,
            servings = 2,
            emoji = "🍳",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "8分钟国民快手 · 不出水秘籍",
            summary = "鸡蛋金黄蓬松、韭菜鲜嫩翠绿不出汤，8 分钟端上桌的经典家常味。",
            ingredients = listOf(
                ChefIngredientSpec.main("韭菜", 1.0, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("鸡蛋", 4.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.25, "茶匙", emoji = "🧂", optional = true)
            ),
            steps = listOf(
                "韭菜洗净提前控干表面水分，切 3 厘米段（韭菜梗和韭菜叶分开）；鸡蛋加少许盐和 1 勺清水打散。",
                "热锅热油倒入蛋液，中大火快速滑炒 40 秒至蓬松金黄立刻盛出。",
                "锅中补少许底油，先下韭菜梗大火炒 20 秒，再下韭菜叶快速翻炒 25 秒至刚断生。",
                "倒回鸡蛋，加剩余盐和少许白胡椒粉，大火兜匀 15 秒立刻出锅。"
            ),
            chefTips = "韭菜洗净控干、分开炒且最后出锅前 15 秒再放盐，盘底干爽一滴绿汤都不出！"
        ),
        ChefDishRecommendation(
            id = "chef-yuxiang-eggplant",
            name = "鱼香茄子",
            aliases = listOf("家常少油鱼香茄子", "鱼香茄子煲"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 18,
            servings = 2,
            emoji = "🍆",
            theme = RecipeTheme.BERRY,
            difficulty = "家常",
            popularityTag = "拌饭神器 · 少油不发黑",
            summary = "盐渍挤水免油炸，茄条软糯挂满酸甜微辣鱼香汁，一勺汁能拌半碗饭。",
            ingredients = listOf(
                ChefIngredientSpec.main("茄子", 2.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🍆"),
                ChefIngredientSpec.main("青椒", 1.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("郫县豆瓣酱", 1.0, "勺", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 1.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "长茄子切手指粗长条，撒 1 茶匙盐抓匀腌制 8 分钟杀出水分，再用力挤干防吸油。",
                "调鱼香汁：2 勺生抽、1.5 勺香醋、1.5 勺白糖、1 勺淀粉加半碗水搅匀。",
                "平底锅放常规炒菜油，中火煎炒挤干的茄条 3 分钟至软糯微黄盛出。",
                "底油小火炒香 1 勺豆瓣酱和姜蒜末 25 秒出红油，下青椒丝略炒。",
                "倒回茄条与搅匀的鱼香汁，中大火烧煮收汁 1 分 30 秒至浓稠红亮，撒葱花出锅。"
            ),
            chefTips = "茄子用盐腌 8 分钟挤出水分后，下锅几乎不吸油；因为盐腌过，后面炒菜别再额外放盐。"
        ),
        ChefDishRecommendation(
            id = "chef-garlic-baby-cabbage",
            name = "蒜蓉粉丝娃娃菜",
            aliases = listOf("金银蒜粉丝娃娃菜", "蒸娃娃菜"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 15,
            servings = 2,
            emoji = "🥬",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "零油烟宴客菜 · 粉丝吸满鲜汁",
            summary = "粉丝垫底饱吸娃娃菜清甜汤汁，铺满金银蒜蓉，清蒸 10 分钟香气四溢。",
            ingredients = listOf(
                ChefIngredientSpec.main("娃娃菜", 2.0, "颗", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("粉条", 1.0, "袋", category = IngredientCategory.MUSHROOM, emoji = "🍜"),
                ChefIngredientSpec.main("大蒜", 1.0, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("小米辣", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🌶️", optional = true),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "龙口粉丝用温水提前泡软 10 分钟沥干；娃娃菜洗净竖着切成 6 瓣码盘。",
                "大蒜剁成细蒜末分成两半，热油小火炒香一半蒜末 40 秒至微金黄，关火拌入另一半生蒜末、小米辣、生抽、蚝油和白糖成金银蒜酱。",
                "泡软的粉丝铺在深盘底，整齐摆上娃娃菜，均匀铺满蒜蓉酱并淋 2 勺清水。",
                "蒸锅水开后放入盘子，大火蒸 10 分钟至娃娃菜透明软甜。",
                "出锅撒上葱花即可趁热拌匀开吃。"
            ),
            chefTips = "一半炸香蒜配一半生蒜就是酒店「金银蒜」秘方，既有熟蒜的甜香，又有生蒜的辛香。"
        ),
        ChefDishRecommendation(
            id = "chef-scallion-tofu",
            name = "葱烧豆腐",
            aliases = listOf("大葱烧豆腐", "红烧葱香豆腐"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 15,
            servings = 2,
            emoji = "🧈",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "平价下饭神菜 · 外焦里嫩",
            summary = "老豆腐煎至两面虎皮金黄，在大葱焦香浓汁里咕嘟入味，胜过红烧肉。",
            ingredients = listOf(
                ChefIngredientSpec.main("老豆腐", 1.0, "块", category = IngredientCategory.MUSHROOM, emoji = "🧈"),
                ChefIngredientSpec.main("大葱", 1.5, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅", optional = true),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("淀粉", 0.5, "勺", emoji = "🥣")
            ),
            steps = listOf(
                "老豆腐手掰成不规则大块（断口更挂汁），大葱斜切厚段。",
                "碗中调汁：2 勺生抽、1 勺蚝油、半勺老抽、半勺白糖、半勺淀粉加半碗清水搅匀。",
                "热锅放油撒一丁点盐，下豆腐块中小火煎 3 分钟，翻面再煎 2 分钟至两面金黄。",
                "把大葱段推入锅底油中煸香 1 分钟至葱边微焦出甜味。",
                "倒入料汁加盖中小火焖炖 3 分钟，大火收浓汤汁撒葱花出锅。"
            ),
            chefTips = "老豆腐用手掰比刀切更容易挂满酱汁；煎豆腐时锅底撒一丁点盐，一点都不会粘锅。"
        ),
        ChefDishRecommendation(
            id = "chef-stir-fried-lotus",
            name = "清炒藕片",
            aliases = listOf("炝炒莲藕", "酸辣藕片"),
            category = RecipeCategory.QUICK_VEG,
            cookMinutes = 10,
            servings = 2,
            emoji = "🥔",
            theme = RecipeTheme.TEAL,
            difficulty = "零失败",
            popularityTag = "10分钟脆甜不发黑",
            summary = "脆藕洁白如玉、咔嚓爽口，一点白醋既防氧化又提清脆，百搭清爽素菜。",
            ingredients = listOf(
                ChefIngredientSpec.main("莲藕", 1.0, "节", category = IngredientCategory.ROOT_VEG, emoji = "🥔"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕", optional = true),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("白醋", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "脆莲藕去皮切薄片，立刻泡入加了半勺白醋的清水中洗去表面淀粉防发黑。",
                "烧开一锅水，下藕片和胡萝卜片焯水 45 秒捞出迅速过凉沥干。",
                "热油爆香蒜片和葱白 15 秒，倒入藕片大火快速翻炒 1 分钟。",
                "沿锅边淋半勺白醋，加盐和少许白糖提鲜，大火翻炒 20 秒撒葱花出锅。"
            ),
            chefTips = "炒脆藕切忌用生抽或铁锅慢炖，用白醋泡洗加焯水 45 秒，出锅雪白透亮又嘎嘣脆。"
        )
    )

    private val soupDishes: List<ChefDishRecommendation> = listOf(
        ChefDishRecommendation(
            id = "chef-tomato-egg-soup",
            name = "番茄鸡蛋汤",
            aliases = listOf("西红柿鸡蛋汤", "西红柿蛋花汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 10,
            servings = 2,
            emoji = "🍅",
            theme = RecipeTheme.TOMATO,
            difficulty = "零失败",
            popularityTag = "10分钟国民暖胃汤 · 99%好评",
            summary = "浓红番茄汤底飘着云朵般细密蛋花，点几滴香油，饭前喝一碗浑身舒坦。",
            ingredients = listOf(
                ChefIngredientSpec.main("西红柿", 2.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🍅"),
                ChefIngredientSpec.main("鸡蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣"),
                ChefIngredientSpec.seasoning("盐", 0.8, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("香油", 0.5, "勺", emoji = "🫙")
            ),
            steps = listOf(
                "西红柿开水烫 1 分钟去皮切小丁；鸡蛋充分打散，1 勺淀粉加 3 勺清水调成水淀粉。",
                "热锅放少许油，下葱花和西红柿丁加一小撮盐中火炒 2 分钟炒出红油沙汁。",
                "倒入 3 碗开水，中大火煮沸 3 分钟让番茄鲜味彻底融进汤里。",
                "淋入水淀粉拌匀让汤体微稠，再关小火保持微沸，转圈细流淋入蛋液静置 10 秒再轻推成云朵蛋花。",
                "加盐与少许白胡椒调味，关火淋香油撒葱花上桌。"
            ),
            chefTips = "先勾薄芡再下蛋液，蛋花就能像餐馆一样均匀悬浮成大片云朵，不会沉底结坨。"
        ),
        ChefDishRecommendation(
            id = "chef-winter-melon-rib-soup",
            name = "冬瓜排骨汤",
            aliases = listOf("玉米冬瓜排骨汤", "清炖冬瓜排骨汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 50,
            servings = 3,
            emoji = "🍲",
            theme = RecipeTheme.TEAL,
            difficulty = "零失败",
            popularityTag = "清润不油腻 · 四季汤王",
            summary = "汤清味鲜不油腻，冬瓜炖得晶莹软糯吸满肉香，清爽解暑又滋补。",
            ingredients = listOf(
                ChefIngredientSpec.main("排骨", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍖"),
                ChefIngredientSpec.main("冬瓜", 1.0, "块", category = IngredientCategory.FRUIT_VEG, emoji = "🍈"),
                ChefIngredientSpec.main("玉米", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🌽", optional = true),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("盐", 1.0, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "排骨冷水下锅加姜片、葱结和 1 勺料酒，煮开撇去浮沫焯水 4 分钟，温水洗净沥干。",
                "排骨转入炖锅，加足量开水和 3 片生姜，大火煮沸后转小火加盖慢炖 35 分钟。",
                "冬瓜去瓤切厚块（可留薄皮防烂），玉米切段。",
                "把冬瓜和玉米放入汤锅，继续中小火炖煮 12 分钟至冬瓜呈半透明状。",
                "出锅前加盐与白胡椒粉调味，撒一把鲜葱花即可开喝。"
            ),
            chefTips = "炖排骨汤一定要最后放盐，盐放太早会让肉质发紧、鲜味不易析出。"
        ),
        ChefDishRecommendation(
            id = "chef-seaweed-egg-soup",
            name = "紫菜蛋花汤",
            aliases = listOf("虾皮紫菜蛋花汤", "快手紫菜汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 6,
            servings = 2,
            emoji = "🥣",
            theme = RecipeTheme.TEAL,
            difficulty = "零失败",
            popularityTag = "5分钟极速配汤",
            summary = "下班 5 分钟端上桌的经典鲜汤，紫菜脆嫩、蛋花轻盈，配啥主食都搭。",
            ingredients = listOf(
                ChefIngredientSpec.main("紫菜", 0.5, "袋", category = IngredientCategory.MUSHROOM, emoji = "🥬"),
                ChefIngredientSpec.main("鸡蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("虾皮", 1.0, "勺", emoji = "🦐", optional = true),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("香油", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.25, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "头水免洗紫菜撕成小块，与葱花、虾皮、盐、白胡椒粉和半勺香油先放进大汤碗里。",
                "锅中烧 3 碗清水至完全沸腾，放半勺水淀粉微勾薄芡（可选）。",
                "转微沸小火，细流转圈淋入打散的蛋液，静置 15 秒用勺背轻推起蛋花煮 30 秒。",
                "直接把滚烫的蛋花汤冲入放好紫菜的碗里，紫菜遇热瞬间舒展激出鲜香即可上桌。"
            ),
            chefTips = "紫菜不要下锅久煮，直接放碗底用滚烫蛋花汤冲泡，口感脆嫩且鲜味一点不流失。"
        ),
        ChefDishRecommendation(
            id = "chef-loofah-egg-soup",
            name = "丝瓜蛋汤",
            aliases = listOf("丝瓜鸡蛋汤", "清甜丝瓜汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 10,
            servings = 2,
            emoji = "🥒",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "10分钟清甜翠绿 · 奶白鲜汤",
            summary = "煎蛋滚水冲出奶白浓汤，丝瓜清甜翠绿不发黑，喝一口鲜得掉眉毛。",
            ingredients = listOf(
                ChefIngredientSpec.main("丝瓜", 2.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("鸡蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("盐", 0.8, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.25, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "丝瓜削去老皮切滚刀块，用淡盐水略泡 2 分钟防氧化变黑。",
                "热锅放油把 2 个鸡蛋煎成荷包蛋，用锅铲切大块，放入姜丝煸香 15 秒。",
                "直接倒入 3 碗滚烫开水，大火盖盖猛滚 3 分钟立刻熬出奶白鲜汤。",
                "放入沥干的丝瓜块中大火煮 2 分钟至丝瓜刚变软呈翠玉色。",
                "加盐和少许白胡椒粉，撒葱花立刻出锅。"
            ),
            chefTips = "煎蛋后必须加「滚烫开水」大火猛煮 3 分钟才能奶白；丝瓜晚下锅只煮 2 分钟，保持翠绿清甜。"
        ),
        ChefDishRecommendation(
            id = "chef-mushroom-tofu-soup",
            name = "菌菇豆腐汤",
            aliases = listOf("鲜菇嫩豆腐汤", "三鲜菌菇汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 15,
            servings = 2,
            emoji = "🍄",
            theme = RecipeTheme.TEAL,
            difficulty = "零失败",
            popularityTag = "低脂鲜美 · 清冰箱菌菇首选",
            summary = "香菇、金针菇煸香释放天然鲜味，嫩豆腐入口即化，低卡暖胃零负担。",
            ingredients = listOf(
                ChefIngredientSpec.main("香菇", 1.0, "盒", category = IngredientCategory.MUSHROOM, emoji = "🍄"),
                ChefIngredientSpec.main("金针菇", 1.0, "袋", category = IngredientCategory.MUSHROOM, emoji = "🍄"),
                ChefIngredientSpec.main("嫩豆腐", 1.0, "盒", category = IngredientCategory.MUSHROOM, emoji = "🧈"),
                ChefIngredientSpec.main("鸡蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("盐", 0.8, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.5, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("香油", 0.5, "勺", emoji = "🫙")
            ),
            steps = listOf(
                "香菇洗净切片，金针菇去根撕散，嫩豆腐切小块。",
                "热油先将鸡蛋炒散盛出，底油下香菇片中火煸炒 2 分钟至边缘微焦、菇香扑鼻。",
                "倒入 3 碗开水，放入金针菇、嫩豆腐和炒好的鸡蛋，中火加盖煮 5 分钟。",
                "加盐、白胡椒粉调味，淋几滴香油撒葱花即可关火。"
            ),
            chefTips = "菌菇下锅先干煸 2 分钟把水汽煸干，汤头鲜味立刻翻倍，完全不需要放鸡精。"
        ),
        ChefDishRecommendation(
            id = "chef-radish-beef-soup",
            name = "白萝卜牛腩汤",
            aliases = listOf("萝卜炖牛腩汤", "清炖萝卜牛肉汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 60,
            servings = 3,
            emoji = "🥣",
            theme = RecipeTheme.AMBER,
            difficulty = "家常",
            popularityTag = "秋冬暖身第一汤",
            summary = "清炖原汤不加酱油，白萝卜甜润化渣，牛腩香浓不膻，撒一把香菜绝美。",
            ingredients = listOf(
                ChefIngredientSpec.main("牛腩", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("白萝卜", 1.0, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("生姜", 1.0, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("大葱", 1.0, "根", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("香菜", 0.5, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🌿", optional = true),
                ChefIngredientSpec.seasoning("料酒", 1.5, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("盐", 1.0, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白胡椒粉", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "牛腩切块冷水浸泡 15 分钟出血水，再冷水下锅加葱姜料酒焯水 5 分钟，温水冲净。",
                "炖锅加足量开水、姜片、葱段与牛腩，大火煮沸后转小火加盖慢炖 45 分钟。",
                "白萝卜去皮切滚刀块，放入汤锅中火再炖 15 分钟至萝卜透亮软甜。",
                "加盐和白胡椒粉调味，碗底放香菜碎或葱花，盛入滚烫原汤即可。"
            ),
            chefTips = "清炖牛腩别放大料八角，只用葱姜与白胡椒就能喝到最纯粹清甜的牛肉鲜香。"
        ),
        ChefDishRecommendation(
            id = "chef-yam-corn-rib-soup",
            name = "山药玉米排骨汤",
            aliases = listOf("山药胡萝卜排骨汤", "广式玉米排骨汤"),
            category = RecipeCategory.SOUP,
            cookMinutes = 50,
            servings = 3,
            emoji = "🌽",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "广式老火甜汤 · 老少皆宜",
            summary = "甜玉米与胡萝卜吊出天然清甜，铁棍山药粉糯养胃，一滴调料不加都好喝。",
            ingredients = listOf(
                ChefIngredientSpec.main("排骨", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍖"),
                ChefIngredientSpec.main("山药", 1.0, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥔"),
                ChefIngredientSpec.main("玉米", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🌽"),
                ChefIngredientSpec.main("胡萝卜", 1.0, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.seasoning("料酒", 1.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("盐", 1.0, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "排骨冷水下锅加姜片与料酒焯水 4 分钟，温水洗净浮沫。",
                "玉米切段、胡萝卜切滚刀块，与排骨、姜片一起入锅加足量开水，小火加盖炖 35 分钟。",
                "山药戴手套削皮切段（防手痒），下锅再炖 12 分钟至山药绵糯。",
                "出锅前加 1 茶匙盐调出清甜本味即可盛碗。"
            ),
            chefTips = "处理山药黏液务必戴一次性手套；山药最后 12 分钟再放，不会把清汤煮浑。"
        )
    )

    private val stapleDishes: List<ChefDishRecommendation> = listOf(
        ChefDishRecommendation(
            id = "chef-yangzhou-fried-rice",
            name = "家常蛋炒饭",
            aliases = listOf("扬州炒饭", "黄金蛋炒饭", "火腿蛋炒饭"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 10,
            servings = 2,
            emoji = "🍛",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "10分钟粒粒分明 · 99%好评",
            summary = "每粒米饭都裹满金黄蛋液，配火腿丁、甜玉米和葱香，干爽松散不结坨。",
            ingredients = listOf(
                ChefIngredientSpec.main("鸡蛋", 3.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("午餐肉", 0.5, "盒", category = IngredientCategory.PROTEIN, emoji = "🥫"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("玉米", 0.5, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🌽", optional = true),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("隔夜米饭", 2.0, "碗", emoji = "🍚"),
                ChefIngredientSpec.seasoning("生抽", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "胡萝卜和午餐肉切小丁，胡萝卜与玉米粒沸水焯 1 分钟沥干；取 1 个蛋黄提前和隔夜冷饭抓匀成黄金米。",
                "剩余鸡蛋打散，热锅热油大火滑炒 30 秒成碎蛋花盛出。",
                "底油炒香葱白、午餐肉丁、胡萝卜与玉米粒 1 分钟。",
                "倒入裹好蛋黄的米饭，中大火用铲背压散翻炒 2 分钟至米粒在锅里跳舞松散。",
                "倒回炒蛋，沿锅边淋 1 勺生抽、加盐与葱花大火翻炒 30 秒出锅。"
            ),
            chefTips = "用冷藏隔夜饭并先拌入 1 个生蛋黄，下锅瞬间粒粒金黄分明，绝不粘锅结团。"
        ),
        ChefDishRecommendation(
            id = "chef-scallion-oil-noodles",
            name = "上海葱油拌面",
            aliases = listOf("葱油拌面", "葱油面"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 15,
            servings = 2,
            emoji = "🍜",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "深夜治愈王 · 99%好评",
            summary = "小葱慢熬成焦糖葱酥，拌入酱香葱油与劲道挂面，简单却香到舔盘。",
            ingredients = listOf(
                ChefIngredientSpec.main("小葱", 2.0, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("鸡蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚", optional = true),
                ChefIngredientSpec.seasoning("细挂面", 200.0, "克", emoji = "🍜"),
                ChefIngredientSpec.seasoning("生抽", 3.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("老抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 1.0, "勺", emoji = "🧂")
            ),
            steps = listOf(
                "小葱洗净彻底用厨房纸擦干水分，切 5 厘米长段（葱白和葱绿分开）。",
                "冷锅冷油（约半小碗油）先放葱白最小火慢炸 2 分钟，再放葱绿继续小火熬 5 分钟至葱段变深褐焦脆。",
                "挑出过焦葱渣或留酥葱，转极小火倒入 3 勺生抽、1.5 勺老抽与 1 勺白糖，熬煮 1 分钟冒泡关火即成灵魂葱油。",
                "另起锅水开下细面煮 3 分钟至无硬芯捞出控水（可顺手煎荷包蛋）。",
                "趁热浇上 2~3 勺葱油酱迅速拌匀，码上酥葱段与荷包蛋即可开嗦。"
            ),
            chefTips = "小葱一定要擦干再下锅防溅油，全程最小火慢熬 6~7 分钟，葱油才会发甜不发苦；多余葱油装瓶冷藏能吃一周。"
        ),
        ChefDishRecommendation(
            id = "chef-tomato-egg-noodles",
            name = "番茄鸡蛋打卤面",
            aliases = listOf("西红柿鸡蛋面", "西红柿打卤面"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 15,
            servings = 2,
            emoji = "🍜",
            theme = RecipeTheme.TOMATO,
            difficulty = "零失败",
            popularityTag = "15分钟国民暖心面",
            summary = "浓稠酸甜番茄鸡蛋卤汁裹满每根面条，呼噜一碗下肚超满足。",
            ingredients = listOf(
                ChefIngredientSpec.main("西红柿", 3.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🍅"),
                ChefIngredientSpec.main("鸡蛋", 3.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("鲜面条", 240.0, "克", emoji = "🍜"),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 1.0, "茶匙", emoji = "🧂"),
                ChefIngredientSpec.seasoning("盐", 0.8, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "西红柿开水烫 1 分钟去皮切小块，大蒜切片，鸡蛋打散。",
                "热锅热油把鸡蛋炒蓬松盛出。",
                "底油爆香蒜片和葱白，下西红柿加少许盐和白糖中火翻炒 2 分 30 秒炒出浓汁。",
                "加 1.5 勺生抽和 1 碗热水，倒回鸡蛋咕嘟炖 2 分钟成浓稠卤汁，撒葱花。",
                "同时另锅水开下面条煮 3 分钟捞出过温水码碗，满满浇上番茄鸡蛋卤拌匀开吃。"
            ),
            chefTips = "番茄卤里稍微加一点点白糖能中和果酸让鲜味飙升，配两瓣生蒜一起吃风味更地道。"
        ),
        ChefDishRecommendation(
            id = "chef-teriyaki-chicken-rice",
            name = "照烧鸡腿饭",
            aliases = listOf("蜜汁照烧鸡腿饭", "日式照烧鸡排饭"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 20,
            servings = 2,
            emoji = "🍱",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "打工人神仙便当 · 99%好评",
            summary = "鸡皮煎得焦脆油润，蜜汁照烧酱裹满嫩滑鸡排，配翠绿西兰花秒杀外卖。",
            ingredients = listOf(
                ChefIngredientSpec.main("鸡腿肉", 2.0, "份", category = IngredientCategory.PROTEIN, emoji = "🍗"),
                ChefIngredientSpec.main("西兰花", 0.5, "颗", category = IngredientCategory.FRUIT_VEG, emoji = "🥦"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕", optional = true),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("料酒", 2.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("蜂蜜", 1.5, "勺", emoji = "🍯"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("米饭", 2.0, "碗", emoji = "🍚")
            ),
            steps = listOf(
                "琵琶鸡腿去骨用刀背拍松，加姜片、1 勺料酒、半勺生抽和黑胡椒腌制 10 分钟；调照烧汁：2 勺生抽、1 勺蚝油、1.5 勺蜂蜜、1 勺料酒加 3 勺清水。",
                "西兰花和胡萝卜片加几滴油焯水 1 分 30 秒捞出摆盘。",
                "平底锅不放油或刷薄油，鸡皮朝下中小火煎 4 分钟逼出鸡油至表皮焦黄，翻面再煎 3 分钟。",
                "倒出多余浮油，淋入照烧汁加盖小火焖煮 4 分钟至鸡肉熟透。",
                "开盖大火收汁 1 分钟至酱汁亮泽浓稠，鸡排切条码在热米饭上淋汁撒白芝麻。"
            ),
            chefTips = "鸡皮朝下先煎出自身鸡油，外皮酥香还不腻；收汁别太干，多留两勺照烧汁浇在米饭上超下饭。"
        ),
        ChefDishRecommendation(
            id = "chef-gyudon-beef-rice",
            name = "肥牛洋葱盖饭",
            aliases = listOf("日式肥牛饭", "吉野家肥牛饭", "寿喜肥牛盖饭"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 12,
            servings = 2,
            emoji = "🥩",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "12分钟复刻吉野家 · 99%好评",
            summary = "甜软洋葱丝与柔嫩肥牛卷吸满日式甜鲜汤汁，12 分钟搞定一人食天花板。",
            ingredients = listOf(
                ChefIngredientSpec.main("牛肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("洋葱", 1.0, "个", category = IngredientCategory.ROOT_VEG, emoji = "🧅"),
                ChefIngredientSpec.main("鸡蛋", 1.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚", optional = true),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("生抽", 3.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("料酒", 2.0, "勺", emoji = "🍶"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("白糖", 1.0, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("米饭", 2.0, "碗", emoji = "🍚")
            ),
            steps = listOf(
                "洋葱顺纹切丝；肥牛卷烧开水加料酒快速焯烫 20 秒变色即捞出，彻底去血沫膻味。",
                "调盖饭酱汁：3 勺生抽、2 勺料酒、1 勺蚝油、1 勺白糖加半碗清水搅匀。",
                "平底锅少油中火炒香洋葱丝 2 分钟至透明变甜软。",
                "倒入肥牛卷和调好的酱汁，中火加盖咕嘟煮 3 分钟让肉片充分入味。",
                "连肉带汁铺在热米饭上，撒葱花（可选配一颗温泉蛋或煎蛋）即可享用。"
            ),
            chefTips = "肥牛卷提前快速焯水 20 秒能彻底去掉浮沫，煮出来的盖饭汤汁清亮香甜不腥膻。"
        ),
        ChefDishRecommendation(
            id = "chef-eggplant-mince-rice",
            name = "肉末茄子盖饭",
            aliases = listOf("肉沫茄子拌饭", "红烧肉末茄子"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 18,
            servings = 2,
            emoji = "🍆",
            theme = RecipeTheme.BERRY,
            difficulty = "家常",
            popularityTag = "一锅搞定有菜有饭 · 超下饭",
            summary = "浓郁蒜香肉末酱汁包裹软糯茄丁，盖在热腾腾白米饭上拌匀简直绝了。",
            ingredients = listOf(
                ChefIngredientSpec.main("茄子", 2.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🍆"),
                ChefIngredientSpec.main("肉末", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥩"),
                ChefIngredientSpec.main("青椒", 1.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("黄豆酱", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("淀粉", 1.0, "勺", emoji = "🥣"),
                ChefIngredientSpec.seasoning("米饭", 2.0, "碗", emoji = "🍚")
            ),
            steps = listOf(
                "茄子切小丁加半茶匙盐抓腌 6 分钟挤干水分，青椒切小丁，大蒜切末。",
                "热油下肉末中火煸炒 1 分 30 秒至变色出油，加 1 勺黄豆酱和一半蒜末炒香 20 秒。",
                "倒入挤干水的茄丁中火翻炒 3 分钟至茄丁彻底变软。",
                "加生抽、蚝油与半碗清水咕嘟炖 3 分钟，下青椒丁与剩余蒜末。",
                "淋水淀粉大火收汁 40 秒至浓郁挂勺，直接浇在热米饭上撒葱花开吃。"
            ),
            chefTips = "盖饭版比干炒多留半碗浓汁，拌进米饭里每一口都咸香软糯，不用再单独配菜。"
        ),
        ChefDishRecommendation(
            id = "chef-sausage-claypot-rice",
            name = "电饭煲腊肠煲仔饭",
            aliases = listOf("腊肠煲仔饭", "广式腊味煲仔饭", "电饭煲腊肠饭"),
            category = RecipeCategory.STAPLE,
            cookMinutes = 30,
            servings = 2,
            emoji = "🍲",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "电饭煲懒人神饭 · 一锅出餐",
            summary = "免看火电饭煲复刻广式煲仔饭！米饭吸满腊肠脂香，浇上秘制甜酱油香迷糊了。",
            ingredients = listOf(
                ChefIngredientSpec.main("腊肠", 2.0, "根", category = IngredientCategory.PROTEIN, emoji = "🌭"),
                ChefIngredientSpec.main("小油菜", 1.0, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("鸡蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("大米", 200.0, "克", emoji = "🍚"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("蚝油", 1.0, "勺", emoji = "🦪"),
                ChefIngredientSpec.seasoning("老抽", 0.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂")
            ),
            steps = listOf(
                "大米洗净提前浸泡 15 分钟沥干，按米水比 1:1.1 入电饭煲，滴半勺食用油启动煮饭。",
                "腊肠斜切薄片，生姜切细丝；调煲仔汁：2 勺生抽、1 勺蚝油、半勺老抽、半勺白糖加 2 勺温水搅匀。",
                "待米饭煮至水刚收干（约 15 分钟后）开盖铺上腊肠片和姜丝，打入鸡蛋，合盖继续焖煮 10 分钟至程序结束。",
                "小油菜开水加几滴油焯烫 1 分钟捞出码在饭面上。",
                "沿锅边淋入煲仔酱汁撒葱花，再盖盖焖 2 分钟拌匀锅巴与腊味即可开吃。"
            ),
            chefTips = "煮饭水量比平时少一成，米粒颗颗分明；腊肠等米饭收水后再放，口感弹嫩不会炖散。"
        )
    )

    private val coldDishes: List<ChefDishRecommendation> = listOf(
        ChefDishRecommendation(
            id = "chef-smashed-cucumber",
            name = "凉拌拍黄瓜",
            aliases = listOf("拍黄瓜", "蒜泥拍黄瓜"),
            category = RecipeCategory.COLD_DISH,
            cookMinutes = 6,
            servings = 2,
            emoji = "🥒",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "5分钟解腻常驻 · 99%好评",
            summary = "爽脆多汁、蒜香酸辣，配任何硬菜或宵夜都清爽解腻，5 分钟零开火。",
            ingredients = listOf(
                ChefIngredientSpec.main("黄瓜", 2.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("香菜", 0.5, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🌿", optional = true),
                ChefIngredientSpec.main("小米辣", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🌶️", optional = true),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("香油", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("盐", 0.5, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "黄瓜洗净用刀面用力拍扁切段，加少许盐和半勺白糖抓匀腌制 5 分钟，倒掉杀出的生水。",
                "大蒜剁成细蒜末，小米辣切圈，香菜切段。",
                "把蒜末、小米辣、生抽、香醋和香油浇在控干水的黄瓜上。",
                "加入香菜翻拌均匀，静置 2 分钟入味即可装盘上桌。"
            ),
            chefTips = "拍黄瓜先用糖和盐腌 5 分钟倒掉生水，不仅更嘎嘣脆，还不会越吃汤越淡。"
        ),
        ChefDishRecommendation(
            id = "chef-cold-wood-ear",
            name = "凉拌黑木耳",
            aliases = listOf("凉拌木耳", "酸辣凉拌木耳"),
            category = RecipeCategory.COLD_DISH,
            cookMinutes = 10,
            servings = 2,
            emoji = "🍄",
            theme = RecipeTheme.TEAL,
            difficulty = "零失败",
            popularityTag = "清爽低卡 · 酸辣开胃",
            summary = "木耳爽脆弹牙、黄瓜清新，淋一勺热油激香蒜末辣椒，越吃越停不下来。",
            ingredients = listOf(
                ChefIngredientSpec.main("木耳", 1.0, "盒", category = IngredientCategory.MUSHROOM, emoji = "🍄"),
                ChefIngredientSpec.main("黄瓜", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("香菜", 0.5, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🌿"),
                ChefIngredientSpec.main("小米辣", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🌶️", optional = true),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("陈醋", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("白芝麻", 1.0, "勺", emoji = "✨", optional = true)
            ),
            steps = listOf(
                "泡发洗净的黑木耳撕小朵，水开下锅焯煮 2 分钟彻底煮熟，捞出立刻过冰水或冷水沥干保持弹脆。",
                "黄瓜切菱形片，香菜切段，大蒜切末与小米辣、白芝麻放入耐热小碗。",
                "锅烧 1.5 勺热油浇进蒜末碗里激香，再调入 2 勺生抽、2 勺陈醋和半勺白糖搅匀。",
                "将木耳、黄瓜、香菜与料汁充分拌匀，静置 3 分钟入味即可开吃。"
            ),
            chefTips = "木耳焯水满 2 分钟并过冷水才会脆弹；泡发木耳请务必现泡现吃，切勿隔夜久泡。"
        ),
        ChefDishRecommendation(
            id = "chef-pounded-pepper-egg",
            name = "擂椒皮蛋",
            aliases = listOf("烧椒皮蛋", "青椒皮蛋"),
            category = RecipeCategory.COLD_DISH,
            cookMinutes = 10,
            servings = 2,
            emoji = "🫑",
            theme = RecipeTheme.OLIVE,
            difficulty = "零失败",
            popularityTag = "湘菜开胃神器 · 拌面一绝",
            summary = "焦香虎皮青椒与溏心皮蛋捣融一体，浓郁蒜香酸辣，夏天没胃口全靠它。",
            ingredients = listOf(
                ChefIngredientSpec.main("青椒", 4.0, "个", category = IngredientCategory.FRUIT_VEG, emoji = "🫑"),
                ChefIngredientSpec.main("皮蛋", 2.0, "个", category = IngredientCategory.PROTEIN, emoji = "🥚"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香油", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("盐", 0.3, "茶匙", emoji = "🧂")
            ),
            steps = listOf(
                "薄皮螺丝椒洗净擦干，不放油下干锅中小火煎烙 3 分钟，用铲子按压至两面焦黑起泡发软。",
                "青椒晾 1 分钟撕去表面过黑焦皮，撕成长条或切粗段。",
                "皮蛋剥壳切块，与青椒、蒜末一起放入大碗中用擀面杖或勺背捣碎 1 分钟至微微融胶。",
                "淋入生抽、香醋、香油和少许盐拌匀即可上桌。"
            ),
            chefTips = "一定要把青椒和皮蛋蛋黄稍微捣融在一起，蛋黄裹满椒香酱汁，拌白米饭或面条绝了！"
        ),
        ChefDishRecommendation(
            id = "chef-spinach-peanut",
            name = "老醋菠菜花生",
            aliases = listOf("凉拌菠菜花生", "果仁菠菜"),
            category = RecipeCategory.COLD_DISH,
            cookMinutes = 10,
            servings = 2,
            emoji = "🥜",
            theme = RecipeTheme.EMERALD,
            difficulty = "零失败",
            popularityTag = "清爽补铁经典凉菜",
            summary = "翠绿嫩菠菜拌上老醋甜酸汁与咔嚓酥脆花生米，清爽不涩口，下酒绝配。",
            ingredients = listOf(
                ChefIngredientSpec.main("菠菜", 2.0, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🥬"),
                ChefIngredientSpec.main("花生米", 0.5, "袋", category = IngredientCategory.AROMATICS, emoji = "🥜"),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.seasoning("陈醋", 2.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("生抽", 1.5, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("白糖", 1.0, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("香油", 0.5, "勺", emoji = "🫙")
            ),
            steps = listOf(
                "冷锅冷油小火慢炸花生米 3 分钟至噼啪微黄捞出彻底晾凉变脆。",
                "烧开水滴几滴油与一小撮盐，下菠菜焯烫 45 秒去除草酸，捞出迅速过冷水挤干切段。",
                "碗中调老醋汁：2.5 勺陈醋、1.5 勺生抽、1 勺白糖、蒜末与半勺香油搅匀至糖融化。",
                "上桌前将老醋汁浇在菠菜上拌匀，最后撒入酥脆花生米轻拌即成。"
            ),
            chefTips = "菠菜焯水 45 秒就能去掉大部分草酸不涩口；花生米一定要临吃前再放，才能保持酥脆。"
        ),
        ChefDishRecommendation(
            id = "chef-cold-yuba",
            name = "凉拌腐竹",
            aliases = listOf("黄瓜拌腐竹", "蒜香凉拌腐竹"),
            category = RecipeCategory.COLD_DISH,
            cookMinutes = 12,
            servings = 2,
            emoji = "🧈",
            theme = RecipeTheme.AMBER,
            difficulty = "零失败",
            popularityTag = "高蛋白低脂凉菜 · 韧弹吸汁",
            summary = "腐竹筋道豆香浓、饱吸酸辣蒜汁，搭上黄瓜与胡萝卜丝色泽诱人又爽口。",
            ingredients = listOf(
                ChefIngredientSpec.main("腐竹", 1.0, "袋", category = IngredientCategory.MUSHROOM, emoji = "🧈"),
                ChefIngredientSpec.main("黄瓜", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("胡萝卜", 0.5, "根", category = IngredientCategory.ROOT_VEG, emoji = "🥕"),
                ChefIngredientSpec.main("木耳", 0.5, "盒", category = IngredientCategory.MUSHROOM, emoji = "🍄", optional = true),
                ChefIngredientSpec.main("大蒜", 0.5, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("香菜", 0.5, "把", category = IngredientCategory.LEAFY_GREEN, emoji = "🌿"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("辣椒油", 1.0, "勺", emoji = "🌶️", optional = true),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂")
            ),
            steps = listOf(
                "腐竹切段（若是干腐竹提前温水加少许盐泡发至无硬芯），烧开水下腐竹和胡萝卜丝焯烫 1 分 30 秒捞出过凉沥干。",
                "黄瓜拍碎切段，香菜切段，大蒜剁末。",
                "碗里调匀蒜末、生抽、香醋、白糖与辣椒油（或香油）。",
                "将所有食材与料汁充分抓匀，静置 3 分钟让腐竹吸饱汤汁即可装盘。"
            ),
            chefTips = "腐竹焯水后挤干表面余水再拌汁，豆香味更浓且每一口都挂满酸辣鲜汁。"
        ),
        ChefDishRecommendation(
            id = "chef-garlic-pork-belly",
            name = "蒜泥白肉",
            aliases = listOf("川味蒜泥白肉", "黄瓜蒜泥白肉"),
            category = RecipeCategory.COLD_DISH,
            cookMinutes = 25,
            servings = 2,
            emoji = "🥓",
            theme = RecipeTheme.TOMATO,
            difficulty = "家常",
            popularityTag = "肥而不腻硬凉菜 · 98%好评",
            summary = "薄如蝉翼的五花肉配爽脆黄瓜片，蘸满红亮蒜泥料汁，入口滑嫩清爽完全不腻。",
            ingredients = listOf(
                ChefIngredientSpec.main("五花肉", 1.0, "份", category = IngredientCategory.PROTEIN, emoji = "🥓"),
                ChefIngredientSpec.main("黄瓜", 1.0, "根", category = IngredientCategory.FRUIT_VEG, emoji = "🥒"),
                ChefIngredientSpec.main("大蒜", 1.0, "头", category = IngredientCategory.AROMATICS, emoji = "🧄"),
                ChefIngredientSpec.main("生姜", 0.5, "块", category = IngredientCategory.AROMATICS, emoji = "🫚"),
                ChefIngredientSpec.main("小葱", 0.5, "把", category = IngredientCategory.AROMATICS, emoji = "🧅"),
                ChefIngredientSpec.seasoning("生抽", 2.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("香醋", 1.0, "勺", emoji = "🫙"),
                ChefIngredientSpec.seasoning("红油辣椒", 1.5, "勺", emoji = "🌶️"),
                ChefIngredientSpec.seasoning("白糖", 0.5, "勺", emoji = "🧂"),
                ChefIngredientSpec.seasoning("料酒", 1.5, "勺", emoji = "🍶")
            ),
            steps = listOf(
                "整块五花肉冷水下锅，放姜片、葱结、花椒与料酒，水开转中小火煮 18 分钟至筷子轻松扎透无血水，关火焖 5 分钟。",
                "捞出五花肉迅速过冰水晾凉，趁微凉切成尽量薄的大片。",
                "黄瓜用削皮刀刨成长薄片，卷好摆在盘边或垫底，整齐码上白肉片。",
                "大蒜捣成细蒜泥加 2 勺原肉汤或温水泡出蒜汁，再调入生抽、香醋、白糖与红油辣椒搅匀。",
                "把灵魂蒜泥红油均匀浇在肉片上，撒葱花立刻上桌。"
            ),
            chefTips = "蒜泥先加 2 勺温热肉汤激出辛甜蒜汁再加调料，香味比直接拌干蒜末柔和浓厚一倍！"
        )
    )

    /** 45 道国民高频口碑家常菜与快手菜（覆盖五大分类，步骤均含清晰时间词联动倒计时） */
    val all: List<ChefDishRecommendation> =
        meatAndVegDishes + quickVegDishes + soupDishes + stapleDishes + coldDishes

    /** 去除空格、常见中英文标点并转小写，用于精准判定菜谱是否已收录 */
    fun normalizeDishName(raw: String): String =
        stripCharsRegex.replace(raw.trim().lowercase(), "")

    /** 判断推荐菜品是否已存在于用户的「我的菜谱」中（含别名去重） */
    fun isAlreadyInUserRecipes(dish: ChefDishRecommendation, recipes: List<Recipe>): Boolean =
        findExistingUserRecipe(dish, recipes) != null

    /** 在用户已有菜谱中查找同名或别名一致的菜谱 */
    fun findExistingUserRecipe(dish: ChefDishRecommendation, recipes: List<Recipe>): Recipe? {
        val targetNames = (listOf(dish.name) + dish.aliases)
            .map { normalizeDishName(it) }
            .filter { it.isNotEmpty() }
            .toSet()
        if (targetNames.isEmpty()) return null
        return recipes.firstOrNull { recipe ->
            val normalized = normalizeDishName(recipe.name)
            normalized.isNotEmpty() && normalized in targetNames
        }
    }

    /** 在用户食材档案中精准或同义词匹配指定配料（如 番茄 == 西红柿、包菜 == 圆白菜） */
    fun matchIngredient(spec: ChefIngredientSpec, ingredients: List<Ingredient>): Ingredient? {
        val target = spec.name.trim()
        if (target.isEmpty()) return null

        // 1. 精确同名优先
        ingredients.firstOrNull { it.name.trim() == target }?.let { return it }
        // 2. 忽略大小写匹配
        ingredients.firstOrNull { it.name.trim().equals(target, ignoreCase = true) }?.let { return it }
        // 3. 权威蔬菜库真同义词匹配（严格不串台）
        return ingredients.firstOrNull { existing ->
            VegetableShelfLifeCatalog.isSameCanonicalIngredient(target, existing.name)
        }
    }

    /**
     * 单位折算保护：当 AI 查菜返回克/毫升等重量体积单位（如 250 克），
     * 而冰箱食材档案采用份/块/个/把等计数单位且数值 >= 25 时，
     * 按每份约 250 克（步进 0.5 份，保底 0.5 份）平滑折算，防止导入或买菜清单出现「需 250 份」的失真。
     */
    fun normalizedAmountForStore(spec: ChefIngredientSpec, targetUnit: String): Double {
        val specUnit = spec.unit.trim().lowercase()
        val storeUnit = targetUnit.trim().lowercase()
        if (specUnit in weightOrVolumeUnits && storeUnit !in weightOrVolumeUnits && spec.amount >= 25.0) {
            val converted = round((spec.amount / 250.0) * 2.0) / 2.0
            return max(0.5, converted)
        }
        return max(0.1, spec.amount)
    }

    private fun resolvedTargetUnit(spec: ChefIngredientSpec, matched: Ingredient?): String {
        val matchedUnit = matched?.unit?.trim().orEmpty()
        if (matchedUnit.isNotEmpty()) return matchedUnit
        val catalogUnit = VegetableShelfLifeCatalog.lookupDetailed(spec.name)?.entry?.defaultUnit.orEmpty()
        if (catalogUnit.isNotEmpty()) return catalogUnit
        return spec.unit.ifEmpty { spec.category.defaultUnit }
    }

    /**
     * 实时评估推荐菜与当前冰箱状态快照的匹配情况
     */
    fun evaluateMatch(dish: ChefDishRecommendation, state: KitchenUiState): ChefDishMatchResult {
        val now = state.todayDate
        val allIngredients = state.ingredients
        val collected = isAlreadyInUserRecipes(dish, state.recipes)
        val activeBatchesByIngredient = state.stockBatches
            .filter { it.quantity > 0.0001 }
            .groupBy { it.ingredientId }

        val statuses = dish.mainIngredients.map { spec ->
            val matched = matchIngredient(spec, allIngredients)
            val targetUnit = resolvedTargetUnit(spec, matched)
            val effectiveAmount = normalizedAmountForStore(spec, targetUnit)
            if (matched != null) {
                val validBatches = (activeBatchesByIngredient[matched.id] ?: emptyList())
                    .filter { it.daysRemaining(now) >= 0 }
                val avail = validBatches.sumOf { it.quantity }
                val earliest = validBatches.minOfOrNull { it.daysRemaining(now) }
                ChefDishMatchResult.IngredientStatus(
                    spec = spec,
                    matchedIngredient = matched,
                    effectiveAmount = effectiveAmount,
                    effectiveUnit = targetUnit,
                    availableQuantity = avail,
                    earliestDaysRemaining = earliest
                )
            } else {
                ChefDishMatchResult.IngredientStatus(
                    spec = spec,
                    matchedIngredient = null,
                    effectiveAmount = effectiveAmount,
                    effectiveUnit = targetUnit,
                    availableQuantity = 0.0,
                    earliestDaysRemaining = null
                )
            }
        }

        return ChefDishMatchResult(
            dish = dish,
            mainStatuses = statuses,
            isAlreadyCollected = collected
        )
    }

    /**
     * 一键将大厨推荐菜收入「我的菜谱」（已存在则直接返回；缺失主料自动建档并保留调料清单与秘诀）
     */
    fun importDishToMyRecipes(dish: ChefDishRecommendation, repo: KitchenRepository): Recipe {
        val currentRecipes = repo.state.value.recipes
        findExistingUserRecipe(dish, currentRecipes)?.let { return it }

        val recipeIngredients = mutableListOf<RecipeIngredient>()
        val indexByIngredientId = mutableMapOf<String, Int>()

        for (spec in dish.mainIngredients) {
            val resolved = resolveOrCreateStoreIngredient(spec, repo)
            val normalizedAmount = normalizedAmountForStore(spec, resolved.unit)
            val existingIdx = indexByIngredientId[resolved.id]
            if (existingIdx != null) {
                val prev = recipeIngredients[existingIdx]
                recipeIngredients[existingIdx] = prev.copy(
                    amount = prev.amount + normalizedAmount,
                    isOptional = prev.isOptional && spec.isOptional
                )
            } else {
                indexByIngredientId[resolved.id] = recipeIngredients.size
                recipeIngredients.add(
                    RecipeIngredient(
                        ingredientId = resolved.id,
                        amount = normalizedAmount,
                        isOptional = spec.isOptional
                    )
                )
            }
        }

        val newRecipe = Recipe(
            name = dish.name,
            category = dish.category,
            cookMinutes = max(1, dish.cookMinutes),
            servings = max(1, dish.servings),
            emoji = dish.emoji.ifBlank { "🍳" },
            theme = dish.theme,
            imageFilename = null,
            ingredients = recipeIngredients,
            steps = dish.steps,
            notes = buildRecipeNotes(dish),
            isFavorite = false,
            createdAt = IsoTime.nowIso()
        )
        repo.addRecipe(newRecipe)
        return newRecipe
    }

    /**
     * 将当前冰箱不足的非调料必选主食材一键加入买菜清单，返回成功加入的食材数量
     */
    fun addMissingToShoppingList(
        dish: ChefDishRecommendation,
        repo: KitchenRepository,
        scaleFactor: Double = 1.0
    ): Int {
        val factor = max(0.1, scaleFactor)
        val now = repo.state.value.todayDate
        var addedCount = 0

        for (spec in dish.requiredMainIngredients) {
            val matched = matchIngredient(spec, repo.state.value.ingredients)
            val targetUnit = resolvedTargetUnit(spec, matched)
            val baseAmount = normalizedAmountForStore(spec, targetUnit)
            val needed = max(0.5, baseAmount * factor)
            val available = matched?.let { repo.availableQuantity(it.id, includeExpired = false, now = now) } ?: 0.0

            if (available + 0.0001 >= needed) continue

            val targetIngredient = matched ?: resolveOrCreateStoreIngredient(spec, repo)
            val finalBaseAmount = normalizedAmountForStore(spec, targetIngredient.unit)
            val finalNeeded = max(0.5, finalBaseAmount * factor)
            val deficit = max(0.0, finalNeeded - available)
            if (deficit <= 0.0001) continue

            val buyQuantity = max(1.0, ceil(deficit))
            repo.addToShoppingList(ingredientId = targetIngredient.id, quantity = buyQuantity)
            addedCount += 1
        }

        return addedCount
    }

    private fun resolveOrCreateStoreIngredient(
        spec: ChefIngredientSpec,
        repo: KitchenRepository
    ): Ingredient {
        matchIngredient(spec, repo.state.value.ingredients)?.let { return it }

        val detailed = VegetableShelfLifeCatalog.lookupDetailed(spec.name)
        if (detailed != null) {
            val entry = detailed.entry
            val resolvedName = if (detailed.isCanonicalSynonym) entry.name else spec.name.trim()
            return repo.findOrCreateIngredient(
                name = resolvedName,
                emoji = entry.emoji,
                category = entry.category,
                unit = entry.defaultUnit,
                defaultShelfLifeDays = entry.defaultShelfLifeDays
            )
        }

        return repo.findOrCreateIngredient(
            name = spec.name.trim(),
            emoji = spec.emoji,
            category = spec.category,
            unit = spec.unit,
            defaultShelfLifeDays = spec.category.defaultShelfLifeDays
        )
    }

    private fun buildRecipeNotes(dish: ChefDishRecommendation): String {
        val sections = mutableListOf<String>()
        val summary = dish.summary.trim()
        if (summary.isNotEmpty()) sections.add(summary)
        if (dish.seasonings.isNotEmpty()) {
            val seasoningLine = dish.seasonings.joinToString("、") {
                "${it.name} ${it.formattedAmount()}${if (it.isOptional) "（可选）" else ""}"
            }
            sections.add("【调料参考】$seasoningLine")
        }
        val tips = dish.chefTips.trim()
        if (tips.isNotEmpty()) sections.add("【大厨秘诀】$tips")
        return sections.joinToString("\n")
    }
}
