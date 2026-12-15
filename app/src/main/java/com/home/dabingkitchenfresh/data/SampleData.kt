package com.home.dabingkitchenfresh.data

import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.KitchenDatabaseSnapshot
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeCategory
import com.home.dabingkitchenfresh.model.RecipeIngredient
import com.home.dabingkitchenfresh.model.RecipeTheme
import com.home.dabingkitchenfresh.model.ReminderSettings
import com.home.dabingkitchenfresh.model.ShoppingItem
import com.home.dabingkitchenfresh.model.StockBatch
import java.time.LocalDate

/**
 * 常见中式家庭蔬菜模板与初次打开的精美示例数据（1:1 对齐 iOS SampleData.swift）。
 */
object SampleData {
    fun makeStarterSnapshot(referenceDate: LocalDate = LocalDate.now()): KitchenDatabaseSnapshot {
        fun daysOffsetIso(offsetDays: Long): String =
            IsoTime.localDateToIso(referenceDate.plusDays(offsetDays))

        // 1. 常见家庭食材档案（默认保鲜天数对齐权威冰箱冷藏标准）
        val tomato = Ingredient(
            name = "西红柿",
            category = IngredientCategory.FRUIT_VEG,
            unit = "个",
            defaultShelfLifeDays = 4,
            emoji = "🍅",
            notes = "未熟可常温催熟，成熟后蒂朝下放冰箱冷藏约 4 天"
        )
        val egg = Ingredient(
            name = "鸡蛋",
            category = IngredientCategory.PROTEIN,
            unit = "个",
            defaultShelfLifeDays = 14,
            emoji = "🥚",
            notes = "大头朝上放冰箱冷藏蛋架，保鲜约 14~21 天"
        )
        val bokChoy = Ingredient(
            name = "小油菜",
            category = IngredientCategory.LEAFY_GREEN,
            unit = "把",
            defaultShelfLifeDays = 3,
            emoji = "🥬",
            notes = "勿带水冷藏，厨房纸包根直立放蔬果抽屉，冷藏约 3 天"
        )
        val spinach = Ingredient(
            name = "菠菜",
            category = IngredientCategory.LEAFY_GREEN,
            unit = "把",
            defaultShelfLifeDays = 3,
            emoji = "🥬",
            notes = "擦干表面水分，厨房纸裹根竖放冷藏约 3 天"
        )
        val broccoli = Ingredient(
            name = "西兰花",
            category = IngredientCategory.FRUIT_VEG,
            unit = "颗",
            defaultShelfLifeDays = 5,
            emoji = "🥦",
            notes = "整颗勿洗，保鲜膜包裹冷藏约 5 天"
        )
        val potato = Ingredient(
            name = "土豆",
            category = IngredientCategory.ROOT_VEG,
            unit = "个",
            defaultShelfLifeDays = 14,
            emoji = "🥔",
            notes = "冰箱冷藏约 14 天；更推荐阴凉通风干燥处常温避光防发芽"
        )
        val greenPepper = Ingredient(
            name = "青椒",
            category = IngredientCategory.FRUIT_VEG,
            unit = "个",
            defaultShelfLifeDays = 7,
            emoji = "🫑",
            notes = "表面绝对不能带水，擦干装透气袋冷藏约 7 天"
        )
        val cucumber = Ingredient(
            name = "黄瓜",
            category = IngredientCategory.FRUIT_VEG,
            unit = "根",
            defaultShelfLifeDays = 5,
            emoji = "🥒",
            notes = "怕冷别贴冰箱内壁，擦干表面水分放蔬果格约 5 天"
        )
        val eggplant = Ingredient(
            name = "茄子",
            category = IngredientCategory.FRUIT_VEG,
            unit = "根",
            defaultShelfLifeDays = 5,
            emoji = "🍆",
            notes = "忌水洗与过冷，装保鲜袋放冷藏下层约 5 天"
        )
        val carrot = Ingredient(
            name = "胡萝卜",
            category = IngredientCategory.ROOT_VEG,
            unit = "根",
            defaultShelfLifeDays = 14,
            emoji = "🥕",
            notes = "切掉顶部绿叶装保鲜袋冷藏，可保鲜 2~3 周"
        )
        val shiitake = Ingredient(
            name = "香菇",
            category = IngredientCategory.MUSHROOM,
            unit = "盒",
            defaultShelfLifeDays = 4,
            emoji = "🍄",
            notes = "怕闷湿，擦干水汽用纸袋或敞口保鲜袋冷藏约 4 天"
        )
        val tofu = Ingredient(
            name = "嫩豆腐",
            category = IngredientCategory.MUSHROOM,
            unit = "盒",
            defaultShelfLifeDays = 3,
            emoji = "🧈",
            notes = "盒装冷藏约 3 天，开封后浸清水每日换水"
        )
        val pork = Ingredient(
            name = "猪里脊",
            category = IngredientCategory.PROTEIN,
            unit = "份",
            defaultShelfLifeDays = 3,
            emoji = "🥩",
            notes = "鲜猪肉冷藏保鲜约 2~3 天，久放请分装冷冻"
        )
        val chicken = Ingredient(
            name = "鸡腿肉",
            category = IngredientCategory.PROTEIN,
            unit = "份",
            defaultShelfLifeDays = 3,
            emoji = "🍗",
            notes = "禽肉冷藏约 2~3 天内烹调"
        )
        val beef = Ingredient(
            name = "牛腩",
            category = IngredientCategory.PROTEIN,
            unit = "份",
            defaultShelfLifeDays = 4,
            emoji = "🥩",
            notes = "鲜牛肉密封冷藏约 3~4 天"
        )
        val garlic = Ingredient(
            name = "大蒜",
            category = IngredientCategory.AROMATICS,
            unit = "头",
            defaultShelfLifeDays = 21,
            emoji = "🧄",
            notes = "干燥通风常温最耐放，约 21 天"
        )
        val scallion = Ingredient(
            name = "小葱",
            category = IngredientCategory.AROMATICS,
            unit = "把",
            defaultShelfLifeDays = 4,
            emoji = "🧅",
            notes = "擦干切段放保鲜盒垫纸冷藏约 4 天，可冷冻长期存"
        )
        val cabbage = Ingredient(
            name = "圆白菜",
            category = IngredientCategory.LEAFY_GREEN,
            unit = "颗",
            defaultShelfLifeDays = 10,
            emoji = "🥬",
            notes = "整颗冷藏耐放约 10 天，切开后保鲜膜封切口 3 天内吃完"
        )
        val lotusRoot = Ingredient(
            name = "莲藕",
            category = IngredientCategory.ROOT_VEG,
            unit = "节",
            defaultShelfLifeDays = 7,
            emoji = "🥔",
            notes = "带泥或保鲜膜包紧冷藏约 7 天，切开可泡清水换水"
        )
        val shrimp = Ingredient(
            name = "鲜虾仁",
            category = IngredientCategory.PROTEIN,
            unit = "份",
            defaultShelfLifeDays = 2,
            emoji = "🍤",
            notes = "海鲜极易变质，冷藏不超过 2 天，建议尽早烹调"
        )

        val allIngredients = listOf(
            tomato, egg, bokChoy, spinach, broccoli, potato, greenPepper,
            cucumber, eggplant, carrot, shiitake, tofu, pork, chicken,
            beef, garlic, scallion, cabbage, lotusRoot, shrimp
        )

        // 2. 示例冰箱库存（柔和临期梯度，首次体验清爽直观，避免一进门满屏红色今日过期告警）
        val batches = listOf(
            StockBatch(ingredientId = bokChoy.id, quantity = 2.0, purchaseDate = daysOffsetIso(-2), expirationDate = daysOffsetIso(1), note = "早市买的鲜嫩小油菜"),
            StockBatch(ingredientId = tomato.id, quantity = 3.0, purchaseDate = daysOffsetIso(-3), expirationDate = daysOffsetIso(2), note = "沙瓤大番茄"),
            StockBatch(ingredientId = tomato.id, quantity = 4.0, purchaseDate = daysOffsetIso(-1), expirationDate = daysOffsetIso(4), note = "新补的一盒"),
            StockBatch(ingredientId = tofu.id, quantity = 1.0, purchaseDate = daysOffsetIso(-1), expirationDate = daysOffsetIso(2), note = "内酯嫩豆腐"),
            StockBatch(ingredientId = shiitake.id, quantity = 2.0, purchaseDate = daysOffsetIso(-2), expirationDate = daysOffsetIso(2), note = "鲜香菇"),
            StockBatch(ingredientId = cucumber.id, quantity = 3.0, purchaseDate = daysOffsetIso(-2), expirationDate = daysOffsetIso(3), note = "带刺旱黄瓜"),
            StockBatch(ingredientId = pork.id, quantity = 2.0, purchaseDate = daysOffsetIso(-1), expirationDate = daysOffsetIso(2), note = "已切丝分装"),
            StockBatch(ingredientId = greenPepper.id, quantity = 4.0, purchaseDate = daysOffsetIso(-3), expirationDate = daysOffsetIso(3), note = "薄皮螺丝椒"),
            StockBatch(ingredientId = broccoli.id, quantity = 2.0, purchaseDate = daysOffsetIso(-1), expirationDate = daysOffsetIso(5), note = "绿花菜"),
            StockBatch(ingredientId = egg.id, quantity = 10.0, purchaseDate = daysOffsetIso(-2), expirationDate = daysOffsetIso(12), note = "土鸡蛋"),
            StockBatch(ingredientId = potato.id, quantity = 5.0, purchaseDate = daysOffsetIso(-2), expirationDate = daysOffsetIso(12), note = "黄心土豆"),
            StockBatch(ingredientId = carrot.id, quantity = 3.0, purchaseDate = daysOffsetIso(-2), expirationDate = daysOffsetIso(12), note = "脆甜胡萝卜"),
            StockBatch(ingredientId = garlic.id, quantity = 3.0, purchaseDate = daysOffsetIso(-4), expirationDate = daysOffsetIso(17), note = "紫皮大蒜"),
            StockBatch(ingredientId = scallion.id, quantity = 1.0, purchaseDate = daysOffsetIso(-1), expirationDate = daysOffsetIso(3), note = "香葱")
        )

        // 3. 示例拿手菜
        val recipes = listOf(
            Recipe(
                name = "西红柿炒鸡蛋",
                category = RecipeCategory.QUICK_VEG,
                cookMinutes = 10,
                servings = 2,
                emoji = "🍅",
                theme = RecipeTheme.TOMATO,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = tomato.id, amount = 2.0),
                    RecipeIngredient(ingredientId = egg.id, amount = 3.0),
                    RecipeIngredient(ingredientId = scallion.id, amount = 0.5, isOptional = true)
                ),
                steps = listOf(
                    "西红柿切滚刀块，鸡蛋加少许盐打散。",
                    "热锅凉油先将鸡蛋炒至蓬松盛出。",
                    "锅中留底油下西红柿中火炒出沙汁，可加半勺白糖提鲜。",
                    "倒回鸡蛋翻炒均匀，撒葱花出锅。"
                ),
                notes = "百吃不厌的家常快手菜，消耗快熟透的西红柿最合适。",
                isFavorite = true
            ),
            Recipe(
                name = "蒜蓉炒小油菜",
                category = RecipeCategory.QUICK_VEG,
                cookMinutes = 8,
                servings = 2,
                emoji = "🥬",
                theme = RecipeTheme.EMERALD,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = bokChoy.id, amount = 2.0),
                    RecipeIngredient(ingredientId = garlic.id, amount = 0.5)
                ),
                steps = listOf(
                    "小油菜洗净沥干，大颗的对半剖开，大蒜切末。",
                    "大火热油爆香蒜末，先下菜帮翻炒 30 秒。",
                    "下菜叶大火快炒至翠绿断生，加盐与少许蚝油即成。"
                ),
                notes = "绿叶菜今天到期就优先做这道，清脆爽口。",
                isFavorite = true
            ),
            Recipe(
                name = "香菇青菜炒豆腐",
                category = RecipeCategory.QUICK_VEG,
                cookMinutes = 15,
                servings = 2,
                emoji = "🍄",
                theme = RecipeTheme.TEAL,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = shiitake.id, amount = 1.0),
                    RecipeIngredient(ingredientId = tofu.id, amount = 1.0),
                    RecipeIngredient(ingredientId = bokChoy.id, amount = 1.0),
                    RecipeIngredient(ingredientId = garlic.id, amount = 0.5, isOptional = true)
                ),
                steps = listOf(
                    "豆腐切厚片小火两面煎微黄，香菇切片，油菜洗净。",
                    "炒香蒜末与香菇片，加生抽、蚝油与半碗热水。",
                    "放入豆腐咕嘟 3 分钟入味，最后下青菜勾薄芡出锅。"
                ),
                notes = "一次清掉豆腐、香菇和小油菜三样临期食材！"
            ),
            Recipe(
                name = "青椒肉丝",
                category = RecipeCategory.MEAT_AND_VEG,
                cookMinutes = 15,
                servings = 2,
                emoji = "🫑",
                theme = RecipeTheme.OLIVE,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = pork.id, amount = 1.0),
                    RecipeIngredient(ingredientId = greenPepper.id, amount = 3.0),
                    RecipeIngredient(ingredientId = garlic.id, amount = 0.5)
                ),
                steps = listOf(
                    "猪里脊切丝，加生抽、料酒、淀粉抓匀腌制 10 分钟。",
                    "青椒去籽切细丝，大蒜切片。",
                    "热油滑炒肉丝变色盛出，底油大火爆炒青椒至虎皮微皱。",
                    "倒回肉丝大火翻炒 30 秒调味出锅。"
                ),
                notes = "超级下饭，米饭杀手。"
            ),
            Recipe(
                name = "酸辣土豆丝",
                category = RecipeCategory.QUICK_VEG,
                cookMinutes = 12,
                servings = 2,
                emoji = "🥔",
                theme = RecipeTheme.AMBER,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = potato.id, amount = 2.0),
                    RecipeIngredient(ingredientId = greenPepper.id, amount = 1.0, isOptional = true),
                    RecipeIngredient(ingredientId = garlic.id, amount = 0.5)
                ),
                steps = listOf(
                    "土豆切细丝，清水淘洗两遍去淀粉后沥干。",
                    "热油爆香蒜片和干辣椒，下土豆丝大火快炒 1 分钟。",
                    "沿锅边淋入米醋、生抽和盐，下青椒丝翻匀立刻出锅。"
                ),
                notes = "保持脆爽的关键是洗净淀粉和大火快炒。"
            ),
            Recipe(
                name = "蒜蓉西兰花炒虾仁",
                category = RecipeCategory.MEAT_AND_VEG,
                cookMinutes = 15,
                servings = 2,
                emoji = "🥦",
                theme = RecipeTheme.EMERALD,
                ingredients = listOf(
                    RecipeIngredient(ingredientId = broccoli.id, amount = 1.0),
                    RecipeIngredient(ingredientId = shrimp.id, amount = 1.0),
                    RecipeIngredient(ingredientId = carrot.id, amount = 0.5, isOptional = true),
                    RecipeIngredient(ingredientId = garlic.id, amount = 0.5)
                ),
                steps = listOf(
                    "西兰花掰小朵焯水 1 分钟捞出过凉，虾仁加胡椒粉腌 5 分钟。",
                    "蒜末爆香先炒虾仁至变红卷曲。",
                    "加入西兰花和胡萝卜片翻炒，加盐和少许水淀粉收汁。"
                ),
                notes = "高蛋白低脂，缺虾仁时可以一键加入买菜清单。"
            )
        )

        // 4. 示例买菜清单
        val shopping = listOf(
            ShoppingItem(ingredientId = shrimp.id, quantity = 1.0),
            ShoppingItem(ingredientId = spinach.id, quantity = 2.0)
        )

        return KitchenDatabaseSnapshot(
            schemaVersion = 2,
            ingredients = allIngredients,
            stockBatches = batches,
            recipes = recipes,
            cookingLogs = emptyList(),
            shoppingItems = shopping,
            reminderSettings = ReminderSettings()
        )
    }
}
