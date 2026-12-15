package com.home.dabingkitchenfresh.model

/**
 * 常见家常菜百科模板（用于编辑菜谱时按蔬菜或关键词自动联想一键填充）
 */
data class DishSuggestion(
    val name: String,
    val category: RecipeCategory,
    val cookMinutes: Int,
    val servings: Int,
    val emoji: String,
    val theme: RecipeTheme,
    val ingredients: List<IngredientSpec>,
    val steps: List<String>,
    val notes: String
) {
    data class IngredientSpec(
        val name: String,
        val amount: Double,
        val isOptional: Boolean = false
    )

    val id: String get() = name
}

/**
 * 185 道中国家庭餐桌高频家常菜联想词典（全面兼容南北方食材别称双向联想）
 */
object DishSuggestionCatalog {

    private val partA: List<DishSuggestion> = listOf(
        DishSuggestion(
            name = "青椒肉丝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🫑", theme = RecipeTheme.OLIVE,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("猪里脊切丝加生抽、料酒、淀粉抓匀腌 10 分钟。", "青椒去籽切细丝，大蒜切片。", "滑炒肉丝变色盛出，底油大火爆炒青椒至虎皮微皱，倒回肉丝调味出锅。"),
            notes = "超级下饭的经典家常菜。"
        ),
        DishSuggestion(
            name = "虎皮青椒", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🫑", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 6.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("薄皮青椒洗净拍扁去籽。", "少油中小火煎青椒，用锅铲不断按压至两面起虎皮焦斑。", "下蒜末爆香，淋生抽、香醋、少许白糖翻炒收汁。"),
            notes = "用薄皮螺丝椒或杭椒口感最香嫩。"
        ),
        DishSuggestion(
            name = "青椒炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🍳", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("青椒切块或切丝，鸡蛋加少许盐打散。", "热油先将鸡蛋炒嫩盛出。", "炒香青椒至断生微焦，倒回鸡蛋加生抽和盐翻匀出锅。"),
            notes = "10 分钟快手下饭菜。"
        ),
        DishSuggestion(
            name = "青椒土豆丝", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🥔", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("土豆切细丝清水淘洗两遍去淀粉，青椒切丝。", "热油爆香蒜片，下土豆丝大火快炒 1 分钟。", "淋醋、盐、生抽，下青椒丝翻匀断生立刻出锅。"),
            notes = "爽脆开胃，百搭米饭。"
        ),
        DishSuggestion(
            name = "农家小炒肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🥩", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("青椒", 4.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("五花肉切薄片，螺丝椒斜切滚刀片，蒜拍扁。", "先干煸青椒加少许盐煸出虎皮盛出。", "热锅煸出五花肉油脂，加豆豉、生抽、老抽，倒回青椒蒜片大火猛炒出锅。"),
            notes = "湘菜招牌，香气扑鼻超费米饭。"
        ),
        DishSuggestion(
            name = "青椒炒杏鲍菇", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🍄", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("杏鲍菇", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("杏鲍菇手撕长条或切片，青椒切丝。", "干锅煸出杏鲍菇水分变软微黄，加底油爆香蒜片。", "下青椒大火翻炒，加生抽、蚝油、黑胡椒出锅。"),
            notes = "杏鲍菇口感像肉一样弹牙。"
        ),
        DishSuggestion(
            name = "青椒酿肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🫑", theme = RecipeTheme.OLIVE,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 5.0), DishSuggestion.IngredientSpec("肉末", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("肉末加葱姜末、生抽、蚝油、淀粉顺时针搅上劲，塞入去籽青椒段。", "中火煎至青椒两面起虎皮、肉馅定型。", "淋生抽、蚝油、糖和半碗水加盖焖 5 分钟收浓汁。"),
            notes = "外脆里嫩，肉汁饱吸椒香。"
        ),
        DishSuggestion(
            name = "青椒炒豆干", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("豆干", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("豆干切厚片或条，青椒切丝，蒜切片。", "爆香蒜片下豆干煎至微黄，加生抽蚝油上色。", "下青椒丝大火翻炒 1 分钟加少许盐出锅。"),
            notes = "咸香劲道，素菜里的下饭王者。"
        ),
        DishSuggestion(
            name = "尖椒干豆腐", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("千张", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("猪里脊", 0.5, isOptional = true)),
            steps = listOf("千张切菱形片，沸水加一小撮碱或盐焯 1 分钟去豆腥更嫩滑。", "爆香葱蒜和肉片，下干豆腐加半碗水、生抽、蚝油咕嘟 2 分钟。", "下尖椒片并淋水淀粉勾亮芡出锅。"),
            notes = "经典东北家常菜，汤汁浓滑拌饭绝配。"
        ),
        DishSuggestion(
            name = "青椒炒火腿/午餐肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 8, servings = 2, emoji = "🫑", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("午餐肉", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("午餐肉切片双面煎香微焦盛出。", "底油爆香蒜末与青椒块至断生。", "倒回午餐肉淋少许生抽、孜然或黑胡椒翻匀出锅。"),
            notes = "8 分钟救急快手下饭菜。"
        ),
        DishSuggestion(
            name = "青椒土豆片", category = RecipeCategory.QUICK_VEG, cookMinutes = 14, servings = 2, emoji = "🥔", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("五花肉", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("土豆切薄片洗去淀粉，煎或炒至边缘焦香透明。", "爆香蒜片和肉片，下土豆片加生抽、蚝油翻匀。", "下青椒片大火翻炒 40 秒出锅。"),
            notes = "外焦里糯，比土豆丝更香浓。"
        ),
        DishSuggestion(
            name = "青椒炒牛肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥩", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("生姜", 0.5, isOptional = true)),
            steps = listOf("牛肉逆纹切薄片，加生抽、蚝油、淀粉、食用油抓腌 10 分钟。", "热锅冷油滑炒牛肉 20 秒变色立刻盛出。", "爆香姜蒜炒软青椒，倒回牛肉大火兜匀出锅。"),
            notes = "牛肉滑嫩不柴，鲜辣过瘾。"
        ),
        DishSuggestion(
            name = "擂椒皮蛋", category = RecipeCategory.COLD_DISH, cookMinutes = 10, servings = 2, emoji = "🫑", theme = RecipeTheme.OLIVE,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 4.0), DishSuggestion.IngredientSpec("皮蛋", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("螺丝椒干锅烙出虎皮撕去焦皮，皮蛋剥壳切块。", "蒜末、青椒、皮蛋放入碗中捣碎拌匀。", "淋生抽、香醋、香油和少许盐即可。"),
            notes = "夏日开胃神器，拌面拌饭都绝了。"
        ),
        DishSuggestion(
            name = "青椒炒玉米粒", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🌽", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("玉米", 2.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("玉米剥粒焯熟，青椒与胡萝卜切小丁。", "热油炒香胡萝卜和青椒丁，下玉米粒大火翻炒。", "加盐和少许糖提鲜出锅。"),
            notes = "色泽明快，清甜爽脆。"
        ),
        DishSuggestion(
            name = "彩椒炒鸡丁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 14, servings = 2, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("彩椒", 2.0), DishSuggestion.IngredientSpec("鸡胸肉", 1.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("鸡胸肉切丁加生抽料酒淀粉抓腌，彩椒切菱形块。", "热油滑炒鸡丁至金黄盛出，爆香蒜末炒脆彩椒。", "倒回鸡丁淋蚝油黑胡椒翻匀出锅。"),
            notes = "高蛋白低脂，颜色好看食欲满分。"
        ),
        DishSuggestion(
            name = "青椒炒猪肝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥩", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("青椒", 3.0), DishSuggestion.IngredientSpec("猪肝", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("猪肝切片多次漂洗去血水，加姜丝料酒淀粉抓匀。", "猛火滑炒猪肝变色盛出，底油爆香姜蒜青椒。", "倒回猪肝淋生抽蚝油大火兜 15 秒立刻出锅。"),
            notes = "大火快炒不老不腥。"
        ),
        DishSuggestion(
            name = "西红柿炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🍅", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("西红柿切块，鸡蛋打散。", "先炒嫩鸡蛋盛出，底油炒西红柿出沙汁，加半勺白糖提鲜。", "倒回鸡蛋翻匀撒葱花出锅。"),
            notes = "国民第一家常菜，优先消耗熟透番茄。"
        ),
        DishSuggestion(
            name = "番茄炖牛腩", category = RecipeCategory.SOUP, cookMinutes = 60, servings = 3, emoji = "🥘", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("牛腩", 1.0), DishSuggestion.IngredientSpec("西红柿", 3.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("生姜", 0.5, isOptional = true)),
            steps = listOf("牛腩冷水下锅加姜片料酒焯水洗净。", "炒出番茄浓汁，下牛腩、生抽、热水小火慢炖 40 分钟。", "加入土豆块再炖 15 分钟至软烂收汁。"),
            notes = "汤汁拌饭一绝。"
        ),
        DishSuggestion(
            name = "番茄蛋花汤", category = RecipeCategory.SOUP, cookMinutes = 10, servings = 2, emoji = "🍲", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("西红柿切丁炒出红油，加适量清水煮沸。", "转小火沿锅边淋入蛋液形成嫩滑蛋花。", "加盐、白胡椒和香油，撒葱花出锅。"),
            notes = "5 分钟搞定的暖胃快手汤。"
        ),
        DishSuggestion(
            name = "番茄金针菇炖豆腐", category = RecipeCategory.SOUP, cookMinutes = 15, servings = 2, emoji = "🍲", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("金针菇", 1.0), DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("西红柿炒出沙汁加开水煮浓。", "放入金针菇和嫩豆腐块咕嘟 5 分钟。", "加生抽、盐调味撒葱花出锅。"),
            notes = "低脂鲜美，一次消掉三样易过期菜。"
        ),
        DishSuggestion(
            name = "番茄肥牛锅", category = RecipeCategory.SOUP, cookMinutes = 18, servings = 2, emoji = "🍲", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 3.0), DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("金针菇", 1.0), DishSuggestion.IngredientSpec("娃娃菜", 1.0, isOptional = true)),
            steps = listOf("肥牛卷焯水撇沫捞出；番茄去皮切丁炒出浓沙汤。", "加开水、一勺番茄酱、生抽煮滚，下金针菇和娃娃菜煮软。", "铺入肥牛煮 1 分钟撒葱花出锅。"),
            notes = "酸甜浓郁，一锅有菜有肉超省事。"
        ),
        DishSuggestion(
            name = "番茄巴沙鱼/龙利鱼", category = RecipeCategory.SOUP, cookMinutes = 15, servings = 2, emoji = "🐟", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 3.0), DishSuggestion.IngredientSpec("巴沙鱼", 1.0), DishSuggestion.IngredientSpec("金针菇", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("巴沙鱼切片加料酒白胡椒淀粉抓匀，焯水定型。", "炒香蒜末和番茄丁熬出浓汤，下金针菇和鱼片轻煮 3 分钟。", "加盐和少许糖调味撒葱花出锅。"),
            notes = "无刺酸甜鲜嫩，全家老小都爱。"
        ),
        DishSuggestion(
            name = "番茄滑蛋虾仁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🍤", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("鲜虾仁", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("虾仁腌 5 分钟煎红盛出，鸡蛋炒至半凝固盛出。", "番茄炒出沙汁加少许番茄酱和糖。", "倒回虾仁和滑蛋轻兜均匀撒葱花出锅。"),
            notes = "比普通番茄炒蛋更鲜美营养。"
        ),
        DishSuggestion(
            name = "番茄土豆炖排骨", category = RecipeCategory.SOUP, cookMinutes = 45, servings = 3, emoji = "🍖", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 3.0), DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("排骨冷水焯水洗净，姜片爆香略煎。", "下番茄块炒出浓汁加开水小火炖 25 分钟。", "下土豆块再焖 15 分钟至软烂收浓。"),
            notes = "酸甜解腻，排骨脱骨软烂。"
        ),
        DishSuggestion(
            name = "番茄豆腐肉末煲", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🍲", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("肉末", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("热油炒散肉末加蒜末生抽提香，下番茄炒出浓汁。", "加半碗水和嫩豆腐块咕嘟 5 分钟。", "淋少许水淀粉收汁撒葱花出锅。"),
            notes = "拌米饭能吃两大碗。"
        ),
        DishSuggestion(
            name = "番茄鸡蛋打卤面", category = RecipeCategory.STAPLE, cookMinutes = 15, servings = 2, emoji = "🍜", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("炒好蛋花盛出，番茄加蒜末炒出浓汤，加水淀粉勾成浓卤。", "倒回鸡蛋调味关火；另起锅煮好面条过水。", "浇上满满番茄鸡蛋卤拌匀开吃。"),
            notes = "懒人一人食首选，15 分钟搞定一餐。"
        ),
        DishSuggestion(
            name = "西红柿炒花菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 14, servings = 2, emoji = "🥦", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("花菜", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("花菜掰小朵焯水 1 分钟沥干。", "爆香蒜末把西红柿炒出沙汁，下花菜翻炒入味。", "加生抽、盐和少许糖焖 2 分钟收汁。"),
            notes = "清爽酸甜，花菜吸满番茄汁特别开胃。"
        ),
        DishSuggestion(
            name = "番茄炒西葫芦", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥒", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("西葫芦", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("西葫芦切半圆薄片，西红柿切块。", "爆香蒜片先炒软西红柿出汁，下西葫芦大火翻炒 2 分钟。", "加盐和少许蚝油出锅。"),
            notes = "清甜多汁，低脂零负担。"
        ),
        DishSuggestion(
            name = "糖拌西红柿", category = RecipeCategory.COLD_DISH, cookMinutes = 5, servings = 2, emoji = "🍅", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0)),
            steps = listOf("熟透沙瓤西红柿洗净切月牙瓣摆盘。", "均匀撒上白糖静置 3 分钟出汁即可。"),
            notes = "冰镇一下夏日解暑绝佳。"
        ),
        DishSuggestion(
            name = "西红柿炒土豆片", category = RecipeCategory.QUICK_VEG, cookMinutes = 14, servings = 2, emoji = "🥔", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("西红柿", 2.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("土豆切薄片煎至金黄微透。", "下蒜末和西红柿块炒出酸甜沙汁，加半碗水焖 3 分钟。", "加生抽和盐翻匀收汁出锅。"),
            notes = "绵软酸甜，很受小朋友欢迎。"
        ),
        DishSuggestion(
            name = "酸辣土豆丝", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🥔", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("土豆切细丝淘洗两遍沥干。", "爆香蒜片干辣椒，大火快炒土豆丝 1 分钟。", "淋米醋生抽盐，下青椒丝翻匀出锅。"),
            notes = "洗净淀粉是脆爽关键。"
        ),
        DishSuggestion(
            name = "地三鲜", category = RecipeCategory.QUICK_VEG, cookMinutes = 20, servings = 2, emoji = "🍆", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("茄子", 2.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("茄子土豆切滚刀块，青椒掰块；调好生抽、蚝油、糖、淀粉料汁。", "少油将土豆和茄子煎至表面金黄微软，下青椒翻炒。", "爆香蒜末倒入料汁大火收浓包裹食材即可。"),
            notes = "东北经典素菜之王，家庭少油煎制更健康。"
        ),
        DishSuggestion(
            name = "土豆炖鸡块", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 30, servings = 3, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡腿肉", 1.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("胡萝卜", 1.0, isOptional = true), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("鸡块焯水炒干水分，加姜片、生抽、老抽、冰糖上色。", "加开水没过鸡块焖 15 分钟，下土豆胡萝卜再炖 12 分钟收浓汤汁。"),
            notes = "土豆吸饱鸡汤软糯香浓。"
        ),
        DishSuggestion(
            name = "土豆炖排骨", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 45, servings = 3, emoji = "🍖", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("豆角", 1.0, isOptional = true), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("排骨焯水后炒糖色上色，加姜片、生抽、老抽和热水炖 25 分钟。", "下土豆块和豆角再炖 18 分钟至软糯收汁。"),
            notes = "东北一锅炖，香气满屋。"
        ),
        DishSuggestion(
            name = "土豆炖牛腩", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 60, servings = 3, emoji = "🥘", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("牛腩", 1.0), DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("胡萝卜", 1.0), DishSuggestion.IngredientSpec("洋葱", 0.5, isOptional = true)),
            steps = listOf("牛腩焯水后加姜葱、生抽、老抽、八角慢炖 40 分钟。", "加入土豆胡萝卜块再炖 18 分钟至汤汁浓稠。"),
            notes = "浓香软烂，拌饭神器。"
        ),
        DishSuggestion(
            name = "孜然煎小土豆", category = RecipeCategory.QUICK_VEG, cookMinutes = 18, servings = 2, emoji = "🥔", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("土豆", 3.0), DishSuggestion.IngredientSpec("小葱", 0.5), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("土豆切滚刀块或小土豆蒸熟压微扁。", "少油中小火煎至两面金黄起酥脆锅巴。", "撒孜然粉、辣椒面、白芝麻、盐和葱花翻匀出锅。"),
            notes = "焦香绵糯，路边摊同款美味。"
        ),
        DishSuggestion(
            name = "咖喱土豆鸡块", category = RecipeCategory.STAPLE, cookMinutes = 25, servings = 3, emoji = "🍛", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("土豆", 2.0), DishSuggestion.IngredientSpec("胡萝卜", 1.0), DishSuggestion.IngredientSpec("洋葱", 0.5), DishSuggestion.IngredientSpec("鸡腿肉", 1.0)),
            steps = listOf("鸡腿肉切块炒变色，洋葱炒香，下土豆和胡萝卜翻炒。", "加清水没过食材炖 12 分钟至软烂。", "关小火放咖喱块融化搅匀，咕嘟 3 分钟收浓浇米饭。"),
            notes = "零失败拌饭神菜。"
        ),
        DishSuggestion(
            name = "肉末茄子", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 16, servings = 2, emoji = "🍆", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("茄子", 2.0), DishSuggestion.IngredientSpec("肉末", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("茄子切条撒盐刹水 10 分钟挤干少油煎软。", "炒散肉末加豆瓣酱、蒜末爆香，倒回茄子加生抽蚝油和少许水焖 3 分钟。", "勾薄芡撒葱花出锅。"),
            notes = "软糯咸香，极费米饭。"
        ),
        DishSuggestion(
            name = "鱼香茄子", category = RecipeCategory.QUICK_VEG, cookMinutes = 18, servings = 2, emoji = "🍆", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("茄子", 2.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("茄子切条撒盐刹水 10 分钟挤干（省油秘诀）。", "调好鱼香汁（醋、糖、生抽、淀粉、水）。", "爆香蒜末豆瓣酱，炒软茄条，淋鱼香汁大火收浓撒葱花。"),
            notes = "少油版鱼香茄子，下饭神菜。"
        ),
        DishSuggestion(
            name = "红烧茄子", category = RecipeCategory.QUICK_VEG, cookMinutes = 15, servings = 2, emoji = "🍆", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("茄子", 2.0), DishSuggestion.IngredientSpec("西红柿", 1.0, isOptional = true), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("茄子切滚刀块裹一薄层玉米淀粉煎至表面金黄。", "下蒜末、番茄丁炒香，加生抽、蚝油、糖和半碗水焖 3 分钟。", "下青椒收浓汤汁出锅。"),
            notes = "裹淀粉煎既不吸油又软糯入味。"
        ),
        DishSuggestion(
            name = "蒜蓉蒸茄子", category = RecipeCategory.COLD_DISH, cookMinutes = 15, servings = 2, emoji = "🍆", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("茄子", 2.0), DishSuggestion.IngredientSpec("大蒜", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true), DishSuggestion.IngredientSpec("小米辣", 1.0, isOptional = true)),
            steps = listOf("茄子对半剖开划花刀，水开上锅大火蒸 12 分钟至软烂。", "蒜末小米辣热油激香加生抽香醋蚝油拌成料汁。", "均匀铺在蒸好的茄子上撒葱花即可。"),
            notes = "零油烟少油减脂必做。"
        ),
        DishSuggestion(
            name = "豆角烧茄子", category = RecipeCategory.QUICK_VEG, cookMinutes = 18, servings = 2, emoji = "🍆", theme = RecipeTheme.OLIVE,
            ingredients = listOf(DishSuggestion.IngredientSpec("茄子", 2.0), DishSuggestion.IngredientSpec("豆角", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("豆角掰段彻底煎熟起皱，茄子刹水后煎软。", "爆香蒜末豆瓣酱，下豆角茄子淋生抽蚝油少许水焖 3 分钟收汁。"),
            notes = "茄子绵软、豆角焦香，绝配。"
        ),
        DishSuggestion(
            name = "干煸四季豆", category = RecipeCategory.QUICK_VEG, cookMinutes = 15, servings = 2, emoji = "🫛", theme = RecipeTheme.OLIVE,
            ingredients = listOf(DishSuggestion.IngredientSpec("豆角", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("肉末", 0.5, isOptional = true)),
            steps = listOf("豆角摘去老筋掰段洗净控干。", "中火少油慢慢煸炒豆角至表皮起皱、完全熟透。", "下蒜末、芽菜/肉末、生抽、花椒炒香出锅。"),
            notes = "豆角一定要充分煸熟再出锅！"
        ),
        DishSuggestion(
            name = "豆角焖面", category = RecipeCategory.STAPLE, cookMinutes = 25, servings = 2, emoji = "🍜", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("豆角", 2.0), DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("土豆", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("五花肉煸香下豆角土豆炒匀，加生抽老抽和开水没过菜。", "盛出一小碗汤，把鲜面条松散铺在菜上中小火盖盖焖 10 分钟。", "淋回预留汤汁、撒蒜末拌匀再焖 2 分钟即可。"),
            notes = "北方经典主食，面条吸满肉菜香。"
        ),
        DishSuggestion(
            name = "五花肉炖油豆角", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 25, servings = 2, emoji = "🫛", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("豆角", 2.0), DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("土豆", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("五花肉煸出焦香下葱姜八角，放豆角大火煸炒至翠绿。", "加生抽、老抽、开水没过食材，加土豆焖 15 分钟至软糯收汁。"),
            notes = "东北油豆角炖透绵软鲜甜。"
        ),
        DishSuggestion(
            name = "清炒荷兰豆/炒腊肠", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 10, servings = 2, emoji = "🫛", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("荷兰豆", 1.0), DishSuggestion.IngredientSpec("腊肉", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("木耳", 0.5, isOptional = true)),
            steps = listOf("荷兰豆撕去两端老筋，焯水 30 秒捞出保持翠绿。", "小火煸出腊肠油脂，下蒜片、木耳和荷兰豆大火快炒 1 分钟加盐出锅。"),
            notes = "翠绿脆甜，配广式腊肠超香。"
        ),
        DishSuggestion(
            name = "毛豆炒肉丁/雪菜毛豆", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🫛", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("毛豆", 1.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("雪菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("毛豆剥米焯水 2 分钟至熟透，肉切丁腌制。", "先炒肉丁盛出，爆香蒜末炒毛豆和雪菜，倒回肉丁加生抽焖 2 分钟。"),
            notes = "江浙家常下饭小炒。"
        ),
        DishSuggestion(
            name = "干锅花菜", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🥦", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("花菜", 1.0), DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true)),
            steps = listOf("有机花菜掰小朵洗净彻底控干水分。", "煸炒五花肉片出油，下花菜中小火煸炒至表面微焦脆嫩。", "放蒜片、生抽、蚝油、少许豆瓣酱大火翻匀出锅。"),
            notes = "不要焯水，直接生煸才香脆！"
        ),
        DishSuggestion(
            name = "蒜蓉西兰花炒虾仁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🥦", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("西兰花", 1.0), DishSuggestion.IngredientSpec("鲜虾仁", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("西兰花掰小朵焯水 1 分钟捞出，虾仁腌 5 分钟。", "爆香蒜末先炒虾仁至变红卷曲。", "下西兰花和胡萝卜片翻炒调味出锅。"),
            notes = "减脂高蛋白硬菜。"
        ),
        DishSuggestion(
            name = "白灼蒜蓉西兰花", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥦", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("西兰花", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("西兰花焯水 90 秒捞出沥干装盘。", "热油爆香蒜末加生抽蚝油少许水煮滚。", "淋在西兰花上即可。"),
            notes = "简单又保留最大营养。"
        ),
        DishSuggestion(
            name = "西兰花炒口蘑", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🥦", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("西兰花", 1.0), DishSuggestion.IngredientSpec("口蘑", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("西兰花焯水 1 分钟，口蘑切片。", "小火煎出口蘑鲜香，下蒜末和西兰花大火翻炒。", "加盐、蚝油和黑胡椒出锅。"),
            notes = "减脂期绝配素菜。"
        ),
        DishSuggestion(
            name = "肉末蒸蛋/水蒸蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 15, servings = 2, emoji = "🥚", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("肉末", 0.5, isOptional = true), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("鸡蛋加 1.5 倍温水打散过筛撇沫，覆保鲜膜扎小孔水开中火蒸 10 分钟。", "另起锅炒香肉末淋生抽少许水勾薄芡，浇在蛋羹上撒葱花。"),
            notes = "嫩滑如布丁，老人小孩都爱。"
        ),
        DishSuggestion(
            name = "葱花摊鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 6, servings = 2, emoji = "🍳", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("小葱", 1.0)),
            steps = listOf("小葱切碎与鸡蛋加少许盐、几滴料酒搅匀。", "热锅宽油倒入蛋液中小火煎至两面金黄蓬松切块装盘。"),
            notes = "6 分钟快手下饭菜。"
        ),
        DishSuggestion(
            name = "蒸红薯/拔丝红薯", category = RecipeCategory.STAPLE, cookMinutes = 20, servings = 2, emoji = "🍠", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("红薯", 2.0)),
            steps = listOf("红薯洗净切块或整根冷水上锅大火蒸 20 分钟至筷子轻松穿透。"),
            notes = "天然粗粮主食，香甜软糯。"
        ),
        DishSuggestion(
            name = "蒜蓉炒小油菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("小油菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("小油菜洗净沥干，大蒜切末。", "大火热油爆香蒜末，先炒菜帮再下菜叶快炒断生。", "加盐和少许蚝油立刻出锅。"),
            notes = "绿叶菜保鲜短，优先制作。"
        ),
        DishSuggestion(
            name = "香菇油菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🍄", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("小油菜", 2.0), DishSuggestion.IngredientSpec("香菇", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("油菜焯水 30 秒过凉摆盘，香菇切片。", "爆香蒜末炒软香菇，加蚝油、生抽和少许水淀粉勾芡。", "倒入油菜快速兜匀出锅。"),
            notes = "鲜嫩清口，饭店同款。"
        ),
        DishSuggestion(
            name = "清炒小白菜/鸡毛菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 6, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("小白菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("小白菜洗净沥水，热油爆香蒜末。", "大火猛炒 40 秒至翠绿塌软，加盐和少许鸡精立刻出锅。"),
            notes = "快火少汤，保留嫩叶清甜。"
        ),
        DishSuggestion(
            name = "菠菜炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("菠菜", 2.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("菠菜沸水焯 30 秒去草酸，挤干切段。", "热油炒散鸡蛋盛出，爆香蒜末下菠菜翻炒。", "倒回鸡蛋加盐翻匀即可。"),
            notes = "补铁高蛋白快手菜。"
        ),
        DishSuggestion(
            name = "果仁菠菜/凉拌菠菜", category = RecipeCategory.COLD_DISH, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("菠菜", 2.0), DishSuggestion.IngredientSpec("花生米", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("菠菜沸水焯 30 秒过凉挤干切段。", "淋蒜末、生抽、陈醋、香油和少许糖拌匀，撒酥花生米即可。"),
            notes = "清爽解腻凉拌小菜。"
        ),
        DishSuggestion(
            name = "菠菜蛋花汤", category = RecipeCategory.SOUP, cookMinutes = 8, servings = 2, emoji = "🍲", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("菠菜", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("生姜", 0.5, isOptional = true)),
            steps = listOf("菠菜先焯水去草酸切段；锅中烧开水下姜丝和菠菜。", "淋入蛋液成花，加盐白胡椒香油出锅。"),
            notes = "清淡暖胃，几分钟就好。"
        ),
        DishSuggestion(
            name = "蒜蓉油麦菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("油麦菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("油麦菜洗净折成段，多切一点蒜末。", "大火热油爆香蒜末，下油麦菜快炒 40 秒。", "加蚝油和少许盐立刻出锅保持脆嫩。"),
            notes = "千万别炒过火，脆爽才好吃。"
        ),
        DishSuggestion(
            name = "豆豉鲮鱼油麦菜", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("油麦菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("油麦菜洗净控干切长段，热油爆香蒜末和豆豉鲮鱼。", "大火下油麦菜翻炒 30 秒断生即可出锅（无需额外放盐）。"),
            notes = "广式经典，咸鲜脆爽。"
        ),
        DishSuggestion(
            name = "蚝油生菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 6, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("生菜", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("水开加几滴油烫生菜 20 秒捞出沥干装盘。", "热油爆香蒜末，加蚝油、生抽、少许清水和薄芡煮开。", "均匀淋在生菜上即可。"),
            notes = "清爽不油腻。"
        ),
        DishSuggestion(
            name = "蒜蓉炒空心菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 6, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("空心菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("空心菜择好洗净沥干，大蒜拍碎。", "高油温大火爆香蒜末，下空心菜猛火翻炒 30 秒。", "加盐和少许鸡精立刻出锅防发黑。"),
            notes = "油温高、动作快才翠绿不发黑。"
        ),
        DishSuggestion(
            name = "腐乳空心菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 6, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("空心菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小米辣", 0.5, isOptional = true)),
            steps = listOf("白腐乳加少许温水压泥调匀。", "大火爆香蒜末，下空心菜翻炒几下倒入腐乳汁猛火兜匀出锅。"),
            notes = "广式大排档风味，鲜香惹味。"
        ),
        DishSuggestion(
            name = "手撕包菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.OLIVE,
            ingredients = listOf(DishSuggestion.IngredientSpec("圆白菜", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("五花肉", 0.5, isOptional = true)),
            steps = listOf("圆白菜手撕大块去硬梗，沥干水分。", "热油爆香五花肉/蒜片干辣椒，大火快炒包菜至边缘微焦。", "沿锅边烹入生抽、陈醋、少许白糖翻匀出锅。"),
            notes = "脆甜微辣超下饭。"
        ),
        DishSuggestion(
            name = "包菜炒粉丝", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🍜", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("圆白菜", 0.5), DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("粉丝泡软拌少许老抽和油防粘；包菜切丝。", "爆香蒜末炒软包菜丝，下粉丝和炒好的鸡蛋加生抽蚝油大火兜匀出锅。"),
            notes = "碳水配爽脆包菜，香到停不下筷。"
        ),
        DishSuggestion(
            name = "糖醋圆白菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("圆白菜", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("圆白菜切块，调糖醋生抽汁。", "大火爆炒包菜至断生，淋入糖醋汁快速颠匀收汁。"),
            notes = "酸甜爽脆开胃。"
        ),
        DishSuggestion(
            name = "醋溜大白菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("大白菜", 0.5), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("白菜帮斜刀片成薄片，菜叶撕块。", "先大火炒软白菜帮，再下菜叶。", "沿锅边淋入米醋、生抽、盐和少许糖快速翻炒出锅。"),
            notes = "秋冬开胃经典素菜。"
        ),
        DishSuggestion(
            name = "猪肉白菜炖粉条", category = RecipeCategory.SOUP, cookMinutes = 25, servings = 3, emoji = "🍲", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("大白菜", 0.5), DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("老豆腐", 1.0, isOptional = true)),
            steps = listOf("五花肉煸出油加葱姜八角、生抽老抽炒香，下白菜帮翻炒。", "加开水炖 10 分钟，放入泡软粉条、冻豆腐/老豆腐和白菜叶再焖 8 分钟。"),
            notes = "冬日暖身第一锅。"
        ),
        DishSuggestion(
            name = "白菜豆腐汤", category = RecipeCategory.SOUP, cookMinutes = 15, servings = 2, emoji = "🍲", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("大白菜", 0.5), DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("白菜切段略炒软，加开水下豆腐块炖 8 分钟。", "加盐、白胡椒粉、几滴香油撒葱花出锅。"),
            notes = "清甜解腻，晚餐零负担。"
        ),
        DishSuggestion(
            name = "上汤娃娃菜", category = RecipeCategory.SOUP, cookMinutes = 15, servings = 2, emoji = "🥬", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("娃娃菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("皮蛋", 1.0, isOptional = true)),
            steps = listOf("娃娃菜纵切四瓣，煎香蒜瓣与皮蛋丁至微黄。", "倒入开水煮成奶白高汤，下娃娃菜小火煮 5 分钟至软甜。", "加盐和白胡椒粉出锅。"),
            notes = "清甜暖胃，汤都可以喝光。"
        ),
        DishSuggestion(
            name = "蒜蓉粉丝蒸娃娃菜", category = RecipeCategory.QUICK_VEG, cookMinutes = 14, servings = 2, emoji = "🥬", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("娃娃菜", 2.0), DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("大蒜", 1.0), DishSuggestion.IngredientSpec("小米辣", 0.5, isOptional = true)),
            steps = listOf("泡软粉丝铺盘底，娃娃菜切瓣摆上。", "铺满炒香的蒜蓉生抽蚝油酱，水开上锅大火蒸 10 分钟撒葱花。"),
            notes = "清爽无油烟，粉丝吸满甜汁。"
        ),
        DishSuggestion(
            name = "芹菜炒肉丝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("芹菜", 1.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("芹菜撕老筋切寸段，肉丝加生抽淀粉抓腌。", "先滑炒肉丝盛出，大火快炒芹菜和胡萝卜 1 分钟。", "倒回肉丝调味出锅。"),
            notes = "清香脆嫩，百搭家常。"
        ),
        DishSuggestion(
            name = "芹菜炒香干", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("芹菜", 1.0), DishSuggestion.IngredientSpec("豆干", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("芹菜切段，豆干切条。", "爆香蒜末下豆干煸香，再下芹菜大火翻炒至脆绿，加生抽盐出锅。"),
            notes = "豆香配芹菜清香，低卡又下饭。"
        ),
        DishSuggestion(
            name = "西芹炒百合/腰果", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("西芹", 1.0), DishSuggestion.IngredientSpec("百合", 1.0, isOptional = true), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("西芹削去外皮老筋斜切片焯水 30 秒。", "热油下西芹、百合和胡萝卜片大火快炒，加盐和少许水淀粉勾薄芡出锅。"),
            notes = "清甜爽口，宴客同款。"
        ),
        DishSuggestion(
            name = "韭菜炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🍳", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("韭菜", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0)),
            steps = listOf("韭菜洗净沥干切寸段，鸡蛋打散。", "热油炒熟鸡蛋盛出，大火下韭菜快炒 20 秒。", "倒回鸡蛋加盐颠匀立刻出锅不出汤。"),
            notes = "韭菜别炒太久，保持鲜嫩。"
        ),
        DishSuggestion(
            name = "韭菜炒豆干/豆芽", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("韭菜", 1.0), DishSuggestion.IngredientSpec("豆芽", 1.0), DishSuggestion.IngredientSpec("豆干", 1.0, isOptional = true)),
            steps = listOf("大火快炒豆芽和豆干丝，烹半勺醋保持脆嫩。", "最后下韭菜段翻炒 15 秒加盐立刻出锅。"),
            notes = "春季快手爽口小炒。"
        ),
        DishSuggestion(
            name = "蒜苔炒肉丝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥩", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("蒜苔", 1.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("蒜苔切寸段，肉丝加生抽淀粉抓匀。", "先炒熟肉丝盛出，热油下蒜苔加少许盐炒至翠绿变软。", "倒回肉丝淋生抽翻匀出锅。"),
            notes = "清甜脆嫩特别下饭。"
        ),
        DishSuggestion(
            name = "蒜苔炒腊肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 14, servings = 2, emoji = "🥓", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("蒜苔", 1.0), DishSuggestion.IngredientSpec("腊肉", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("腊肉煮 10 分钟去咸切薄片，小火煸出透明油润感。", "下蒜苔大火翻炒 2 分钟，加少许生抽糖提鲜出锅。"),
            notes = "腊香渗进脆甜蒜苔，极其下饭。"
        ),
        DishSuggestion(
            name = "蒜蓉炒茼蒿", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("茼蒿", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("茼蒿洗净切段，大蒜拍末。", "热油爆香蒜末，先下茼蒿梗再下叶大火翻炒。", "加盐和少许鸡精即可出锅。"),
            notes = "清香独特，优先消耗临期茼蒿。"
        ),
        DishSuggestion(
            name = "白灼菜心/蒜蓉芥兰", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("菜心", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("水开加几滴油和少许盐烫熟菜心 40 秒摆盘。", "爆香蒜末加蒸鱼豉油和少许白糖淋上即可。"),
            notes = "原汁原味广式做法，鲜脆清甜。"
        ),
        DishSuggestion(
            name = "蒜蓉苋菜/木耳菜/红薯叶", category = RecipeCategory.QUICK_VEG, cookMinutes = 7, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("苋菜", 2.0), DishSuggestion.IngredientSpec("大蒜", 1.0)),
            steps = listOf("绿叶菜择净沥水，大蒜拍碎切大粒。", "大火爆香蒜粒，下菜快炒至断生出水，加盐立刻出锅。"),
            notes = "多放蒜更香，苋菜红汤拌饭也很美味。"
        ),
        DishSuggestion(
            name = "蒜苗炒回锅肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🥓", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("蒜苗", 2.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true)),
            steps = listOf("五花肉冷水煮 20 分钟晾凉切薄片，蒜苗拍斜刀切段。", "中火煸五花肉出油微卷，下郫县豆瓣酱、甜面酱炒出红油。", "先下蒜白再下蒜叶和青椒大火兜匀出锅。"),
            notes = "川菜灵魂家常菜，肥而不腻。"
        ),
        DishSuggestion(
            name = "韭黄炒蛋/炒肉丝", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🍳", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("韭黄", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0)),
            steps = listOf("韭黄洗净沥干切段，先滑炒嫩蛋盛出。", "猛火快炒韭黄 15 秒倒回鸡蛋加盐迅速出锅。"),
            notes = "嫩滑鲜香，切忌久炒出水。"
        ),
        DishSuggestion(
            name = "拍黄瓜", category = RecipeCategory.COLD_DISH, cookMinutes = 5, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("黄瓜", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true)),
            steps = listOf("黄瓜洗净用刀背拍裂切块，撒少许盐腌 3 分钟倒掉多余水分。", "加入蒜末、生抽、陈醋、香油、少许白糖拌匀。", "撒上香菜即可开吃。"),
            notes = "5 分钟零油烟凉拌爽口菜。"
        ),
        DishSuggestion(
            name = "黄瓜炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("黄瓜", 2.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("黄瓜切菱形片，鸡蛋打散。", "先炒鸡蛋盛出，底油大火快炒黄瓜片至脆绿。", "倒回鸡蛋加盐翻匀出锅。"),
            notes = "清爽低卡。"
        ),
        DishSuggestion(
            name = "木须肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 14, servings = 2, emoji = "🥩", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("黄瓜", 1.0), DishSuggestion.IngredientSpec("木耳", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("分别滑炒鸡蛋和腌好的肉片盛出。", "爆香葱蒜炒胡萝卜片、木耳和黄瓜片。", "倒回鸡蛋肉片淋生抽蚝油大火兜匀出锅。"),
            notes = "北方经典营养全能菜，一盘搞定菜肉蛋。"
        ),
        DishSuggestion(
            name = "黄瓜炒火腿/虾仁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 10, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("黄瓜", 2.0), DishSuggestion.IngredientSpec("鲜虾仁", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("黄瓜去瓤切丁或片，虾仁腌 5 分钟滑炒变红。", "下蒜末和黄瓜大火快炒 1 分钟，加盐白胡椒出锅。"),
            notes = "鲜嫩爽脆。"
        ),
        DishSuggestion(
            name = "清炒西葫芦", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("西葫芦", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("鸡蛋", 2.0, isOptional = true)),
            steps = listOf("西葫芦对半切再切片，大蒜切片。", "爆香蒜片大火快炒西葫芦至微微透明。", "加盐、蚝油翻匀即出锅。"),
            notes = "清甜多汁，几分钟搞定。"
        ),
        DishSuggestion(
            name = "西葫芦炒肉片", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("西葫芦", 1.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("西葫芦切片，肉片腌制滑炒盛出。", "爆香蒜片炒软西葫芦，倒回肉片加生抽蚝油大火兜匀。"),
            notes = "滑嫩多汁下饭。"
        ),
        DishSuggestion(
            name = "西葫芦鸡蛋饼", category = RecipeCategory.STAPLE, cookMinutes = 12, servings = 2, emoji = "🥞", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("西葫芦", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("西葫芦擦丝加盐杀出水分，打入鸡蛋加面粉搅成流动面糊。", "平底锅刷少油中小火煎至两面金黄熟透切块。"),
            notes = "快手营养早餐/晚餐饼。"
        )
    )

    private val partB: List<DishSuggestion> = listOf(
        DishSuggestion(
            name = "丝瓜蛋汤", category = RecipeCategory.SOUP, cookMinutes = 10, servings = 2, emoji = "🍲", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("丝瓜", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("生姜", 0.5, isOptional = true)),
            steps = listOf("丝瓜刮皮切滚刀块，先煎香荷包蛋或炒散鸡蛋。", "下丝瓜略炒，加滚烫开水大火煮 3 分钟至汤变奶白。", "加盐和白胡椒粉出锅。"),
            notes = "夏季解暑鲜甜靓汤。"
        ),
        DishSuggestion(
            name = "蒜蓉粉丝蒸丝瓜", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("丝瓜", 1.0), DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("大蒜", 1.0)),
            steps = listOf("丝瓜切厚段摆盘，铺上泡软粉丝与金银蒜蓉酱。", "水开上锅大火蒸 6 分钟，淋蒸鱼豉油撒葱花。"),
            notes = "丝瓜碧绿清甜，粉丝鲜香。"
        ),
        DishSuggestion(
            name = "丝瓜炒鸡蛋/虾仁", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("丝瓜", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("丝瓜去皮滚刀切块用淡盐水泡一下防发黑。", "先炒嫩蛋盛出，爆香蒜末炒软丝瓜，倒回鸡蛋加盐出锅。"),
            notes = "鲜甜柔滑。"
        ),
        DishSuggestion(
            name = "苦瓜炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("苦瓜", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("苦瓜剖开刮净白瓤切片，沸水加少许盐焯 20 秒去苦涩。", "炒香鸡蛋与苦瓜，加盐调味出锅。"),
            notes = "刮净白膜就不会太苦，清热爽口。"
        ),
        DishSuggestion(
            name = "苦瓜炒肉片", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥒", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("苦瓜", 1.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("苦瓜刮净白瓤切片焯水 20 秒过凉。", "滑炒肉片盛出，爆香蒜豆豉炒苦瓜，倒回肉片淋生抽翻匀。"),
            notes = "微苦回甘，夏日去火。"
        ),
        DishSuggestion(
            name = "虾仁冬瓜汤", category = RecipeCategory.SOUP, cookMinutes = 15, servings = 2, emoji = "🍲", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("冬瓜", 1.0), DishSuggestion.IngredientSpec("鲜虾仁", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("冬瓜去皮切片，热油略炒虾仁和冬瓜。", "加清水煮 8 分钟至冬瓜透明软糯。", "加盐、白胡椒粉撒葱花出锅。"),
            notes = "清淡利水，适合晚餐。"
        ),
        DishSuggestion(
            name = "红烧冬瓜", category = RecipeCategory.QUICK_VEG, cookMinutes = 16, servings = 2, emoji = "🍈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("冬瓜", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("冬瓜切厚方块表面划十字花刀，少油煎至微黄。", "加生抽、老抽、蚝油、糖和半碗水小火焖 10 分钟至软糯透亮撒葱花。"),
            notes = "吃出红烧肉口感的素菜。"
        ),
        DishSuggestion(
            name = "冬瓜排骨汤", category = RecipeCategory.SOUP, cookMinutes = 50, servings = 3, emoji = "🍲", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("冬瓜", 1.0), DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("玉米", 1.0, isOptional = true), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("排骨焯水后加姜片料酒炖 35 分钟。", "下冬瓜块和玉米段再煮 12 分钟至冬瓜透明，加盐撒葱花出锅。"),
            notes = "清甜鲜美不油腻。"
        ),
        DishSuggestion(
            name = "蒜蓉蒸南瓜 / 清炒南瓜", category = RecipeCategory.QUICK_VEG, cookMinutes = 15, servings = 2, emoji = "🎃", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("南瓜", 0.5), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("南瓜去瓤切块。", "爆香蒜末下南瓜略炒，加半碗清水加盖焖 8 分钟至软糯收汁，加少许盐即可。"),
            notes = "软糯香甜，老少皆宜。"
        ),
        DishSuggestion(
            name = "咸蛋黄焗南瓜", category = RecipeCategory.QUICK_VEG, cookMinutes = 18, servings = 2, emoji = "🎃", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("南瓜", 0.5), DishSuggestion.IngredientSpec("咸鸭蛋", 2.0)),
            steps = listOf("南瓜切条裹薄淀粉煎熟或空气炸锅烤熟。", "咸蛋黄压碎小火炒至起绵密沙泡，下南瓜条轻颠均匀裹满金沙。"),
            notes = "外沙咸香、内里软甜，大菜质感。"
        ),
        DishSuggestion(
            name = "胡萝卜炒玉米粒", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🌽", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("玉米", 2.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5), DishSuggestion.IngredientSpec("黄瓜", 0.5, isOptional = true)),
            steps = listOf("玉米剥粒，胡萝卜黄瓜切小丁。", "沸水焯熟玉米和胡萝卜丁 2 分钟捞出。", "少油快速翻炒加黄瓜丁、少许盐和白糖提甜出锅。"),
            notes = "色彩缤纷，清甜脆爽。"
        ),
        DishSuggestion(
            name = "白灼秋葵", category = RecipeCategory.COLD_DISH, cookMinutes = 8, servings = 2, emoji = "🫛", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("秋葵", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("秋葵整根洗净勿切蒂，沸水加盐和油焯 2 分钟捞出过冰水切半。", "浇上爆香蒜末与蒸鱼豉油即可。"),
            notes = "不切蒂焯水能锁住营养黏液。"
        ),
        DishSuggestion(
            name = "芦笋炒虾仁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🍤", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("芦笋", 1.0), DishSuggestion.IngredientSpec("鲜虾仁", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("芦笋削去下端老皮切斜段焯水 40 秒。", "先炒虾仁变红，下蒜末和芦笋大火翻炒，加盐黑胡椒出锅。"),
            notes = "高蛋白低脂清鲜快手菜。"
        ),
        DishSuggestion(
            name = "油焖春笋/竹笋炒肉", category = RecipeCategory.QUICK_VEG, cookMinutes = 16, servings = 2, emoji = "🎋", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("竹笋", 2.0), DishSuggestion.IngredientSpec("小葱", 0.5), DishSuggestion.IngredientSpec("五花肉", 0.5, isOptional = true)),
            steps = listOf("鲜笋切滚刀块冷水下锅焯 5 分钟去涩味沥干。", "热油煸炒笋块微焦，加生抽、老抽、白糖和半碗水焖 6 分钟收亮汁撒葱花。"),
            notes = "春鲜一绝，甜鲜脆嫩。"
        ),
        DishSuggestion(
            name = "茭白炒肉丝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🎋", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("茭白", 2.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true)),
            steps = listOf("茭白去皮切细丝焯水 30 秒，肉丝腌制滑炒盛出。", "热油炒香茭白和青椒丝，倒回肉丝加生抽蚝油少许糖翻匀出锅。"),
            notes = "江南家常鲜甜小炒。"
        ),
        DishSuggestion(
            name = "香菇青菜炒豆腐", category = RecipeCategory.QUICK_VEG, cookMinutes = 15, servings = 2, emoji = "🍄", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("香菇", 1.0), DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("小油菜", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("豆腐煎微黄，香菇切片，油菜洗净。", "炒香蒜末香菇加生抽蚝油和半碗水，下豆腐炖 3 分钟。", "最后下油菜勾薄芡出锅。"),
            notes = "一次清理三种短保鲜蔬菜。"
        ),
        DishSuggestion(
            name = "香菇滑鸡", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡腿肉", 1.0), DishSuggestion.IngredientSpec("香菇", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("鸡腿肉切块加生抽、蚝油、淀粉、姜丝腌 15 分钟，香菇切片。", "炒香香菇和鸡肉，加少许清水焖 8 分钟收汁。", "撒葱段翻匀出锅。"),
            notes = "鸡肉滑嫩，香菇吸满肉汁。"
        ),
        DishSuggestion(
            name = "蒜蓉粉丝金针菇", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🍄", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("金针菇", 1.0), DishSuggestion.IngredientSpec("大蒜", 1.0), DishSuggestion.IngredientSpec("粉条", 1.0, isOptional = true), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("金针菇切根撕散铺盘底，大量蒜末炒香加生抽蚝油调成蒜蓉酱。", "蒜蓉酱铺在金针菇上，水开上锅大火蒸 8 分钟。", "撒葱花淋热油激香。"),
            notes = "零难度高颜值快手菜。"
        ),
        DishSuggestion(
            name = "金针菇肥牛卷", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 14, servings = 2, emoji = "🥩", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("金针菇", 1.0), DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("肥牛片卷入一小撮金针菇，接口朝下小火煎定型。", "倒入生抽、蚝油、黑胡椒、少许糖和水调成的料汁焖 3 分钟收浓。"),
            notes = "汁浓肉嫩，颜值爆表。"
        ),
        DishSuggestion(
            name = "黑椒口蘑炒牛肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🍄", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("口蘑", 1.0), DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("口蘑切片，牛肉切粒加黑胡椒生抽腌 10 分钟。", "大火快炒牛肉粒变色盛出，小火煎出口蘑鲜汁。", "倒回牛肉加现磨黑胡椒和盐拌匀出锅。"),
            notes = "口蘑自带天然鲜味。"
        ),
        DishSuggestion(
            name = "黄油煎口蘑", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🍄", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("口蘑", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("口蘑洗净去蒂，菌盖朝下小火煎至冒出清亮蘑菇鲜汤。", "撒海盐与现磨黑胡椒即可一口吃。"),
            notes = "零难度爆汁鲜甜。"
        ),
        DishSuggestion(
            name = "平菇炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🍄", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("平菇", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true)),
            steps = listOf("平菇撕小朵焯水 1 分钟挤干水分。", "先炒鸡蛋盛出，热油炒香平菇和青椒。", "倒回鸡蛋加生抽盐翻匀出锅。"),
            notes = "鲜嫩滑口。"
        ),
        DishSuggestion(
            name = "平菇炒肉片", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🍄", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("平菇", 1.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("平菇焯水挤干，肉片滑炒盛出。", "爆香蒜末炒平菇加生抽蚝油，倒回肉片翻匀出锅。"),
            notes = "比肉还鲜的家常小炒。"
        ),
        DishSuggestion(
            name = "手撕杏鲍菇/蚝油杏鲍菇", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🍄", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("杏鲍菇", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("杏鲍菇手撕细条干锅焙干水分至微黄。", "下少许油爆香蒜末，加蚝油生抽孜然或黑胡椒大火兜香。"),
            notes = "嚼劲十足，像手撕肉丝。"
        ),
        DishSuggestion(
            name = "蟹味菇炒蛋/海鲜菇炒肉", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🍄", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("海鲜菇", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("海鲜菇/蟹味菇去根焯水 1 分钟沥干。", "先炒蛋盛出，爆香蒜末炒菌菇加蚝油，倒回鸡蛋翻匀出锅。"),
            notes = "鲜脆爽滑，低卡高纤维。"
        ),
        DishSuggestion(
            name = "凉拌黑木耳", category = RecipeCategory.COLD_DISH, cookMinutes = 8, servings = 2, emoji = "🍄", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("木耳", 1.0), DishSuggestion.IngredientSpec("黄瓜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("木耳沸水焯 2 分钟过凉沥干，黄瓜拍碎。", "加蒜末、生抽、陈醋、香油、少许糖和香菜拌匀即可。"),
            notes = "爽脆开胃，清肠解腻。"
        ),
        DishSuggestion(
            name = "麻婆豆腐", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🧈", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("肉末", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("嫩豆腐切麻将块，沸水加少许盐轻焯 1 分钟防碎。", "炒香肉末蒜末豆瓣酱，加清水生抽下豆腐中小火咕嘟 4 分钟。", "分两次淋水淀粉勾亮芡，撒葱花花椒粉出锅。"),
            notes = "拌饭神器，麻辣滑嫩。"
        ),
        DishSuggestion(
            name = "家常红烧豆腐", category = RecipeCategory.QUICK_VEG, cookMinutes = 14, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("老豆腐", 1.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("老豆腐切三角块小火煎至两面金黄。", "爆香蒜末，加生抽、蚝油、老抽、糖和半碗水焖 5 分钟。", "下青椒收汁勾薄芡撒葱花出锅。"),
            notes = "外皮焦香，里面吸满浓汁。"
        ),
        DishSuggestion(
            name = "葱烧老豆腐", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("老豆腐", 1.0), DishSuggestion.IngredientSpec("大葱", 1.0)),
            steps = listOf("老豆腐掰块小火煎至两面金黄，大葱切马耳段。", "爆香葱段，下豆腐淋生抽、老抽、糖、半碗水焖 4 分钟收汁。"),
            notes = "外焦里嫩，葱香浓郁。"
        ),
        DishSuggestion(
            name = "小葱拌豆腐", category = RecipeCategory.COLD_DISH, cookMinutes = 5, servings = 2, emoji = "🧈", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("小葱", 1.0)),
            steps = listOf("内酯豆腐划块装盘，撒满翠绿小葱花。", "淋少许盐、香油和生抽即可。"),
            notes = "清爽百搭凉菜。"
        ),
        DishSuggestion(
            name = "肉末日本豆腐/脆皮玉子豆腐", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 14, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("日本豆腐", 2.0), DishSuggestion.IngredientSpec("肉末", 0.5, isOptional = true), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("日本豆腐切厚圆段裹一层玉米淀粉煎至表面金黄酥脆。", "炒香肉末调生抽蚝油浓汁淋在豆腐上撒葱花。"),
            notes = "外酥内嫩像布丁。"
        ),
        DishSuggestion(
            name = "凉拌千张丝/干豆腐丝", category = RecipeCategory.COLD_DISH, cookMinutes = 8, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("千张", 1.0), DishSuggestion.IngredientSpec("黄瓜", 1.0, isOptional = true), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("千张切细丝沸水焯 1 分钟过凉挤干，黄瓜切丝。", "加蒜末、生抽、陈醋、辣椒油、香油拌匀即可。"),
            notes = "清爽下酒快手凉菜。"
        ),
        DishSuggestion(
            name = "凉拌腐竹/腐竹炒木耳", category = RecipeCategory.QUICK_VEG, cookMinutes = 12, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("腐竹", 1.0), DishSuggestion.IngredientSpec("木耳", 1.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("腐竹泡软切斜段，木耳焯熟。", "爆香蒜末下腐竹木耳大火翻炒，加生抽蚝油少许水焖 2 分钟出锅。"),
            notes = "筋道吸味，素菜硬菜。"
        ),
        DishSuggestion(
            name = "油豆腐烧肉/酿肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("油豆腐", 1.0), DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("五花肉煸出油加生抽老抽冰糖上色，加开水炖 12 分钟。", "放入扎小孔的油豆腐再焖 8 分钟吸满肉汁收浓。"),
            notes = "咬下去满口爆汁。"
        ),
        DishSuggestion(
            name = "清炒绿豆芽", category = RecipeCategory.QUICK_VEG, cookMinutes = 6, servings = 2, emoji = "🌱", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("豆芽", 1.0), DishSuggestion.IngredientSpec("韭菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("豆芽洗净彻底沥干。", "大火爆香蒜末，下豆芽烹一勺米醋快炒 40 秒。", "撒韭菜段和盐立刻出锅。"),
            notes = "烹醋能让豆芽脆嫩不出水。"
        ),
        DishSuggestion(
            name = "豆芽炒粉条", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🌱", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("豆芽", 1.0), DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("粉条泡软拌油老抽，大火爆香葱蒜下豆芽和粉条。", "加生抽、陈醋、盐大火翻炒 1 分钟出锅。"),
            notes = "脆爽与软滑的绝妙组合。"
        ),
        DishSuggestion(
            name = "酸辣海带丝/海带排骨汤", category = RecipeCategory.SOUP, cookMinutes = 45, servings = 3, emoji = "🍲", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("海带", 1.0), DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("排骨焯水加姜片炖 30 分钟，下洗净海带结再煮 15 分钟。", "加盐和白胡椒粉出锅。"),
            notes = "鲜美补碘，老少皆宜。"
        ),
        DishSuggestion(
            name = "白萝卜炖牛腩", category = RecipeCategory.SOUP, cookMinutes = 55, servings = 3, emoji = "🍲", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("白萝卜", 1.0), DishSuggestion.IngredientSpec("牛腩", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("牛腩焯水后加姜片葱段和清水小火慢炖 40 分钟。", "加入滚刀块白萝卜再炖 15 分钟至萝卜透明入味。", "加盐白胡椒撒葱花出锅。"),
            notes = "秋冬滋补暖身第一汤。"
        ),
        DishSuggestion(
            name = "萝卜丝鲫鱼/蛋汤", category = RecipeCategory.SOUP, cookMinutes = 20, servings = 2, emoji = "🍲", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("白萝卜", 1.0), DishSuggestion.IngredientSpec("鲫鱼", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("鱼两面煎金黄加姜片冲入滚烫开水大火煮 10 分钟变奶白。", "下白萝卜丝煮 5 分钟，加盐白胡椒撒葱花出锅。"),
            notes = "汤鲜奶白，萝卜清甜。"
        ),
        DishSuggestion(
            name = "清炒白萝卜丝/红烧白萝卜", category = RecipeCategory.QUICK_VEG, cookMinutes = 14, servings = 2, emoji = "🥕", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("白萝卜", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("白萝卜切滚刀块略炒，加生抽老抽少许糖和开水焖 10 分钟至透亮软甜。", "大火收汁撒葱花。"),
            notes = "比肉还香的冬日素菜。"
        ),
        DishSuggestion(
            name = "凉拌青萝卜丝", category = RecipeCategory.COLD_DISH, cookMinutes = 8, servings = 2, emoji = "🥕", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("青萝卜", 1.0), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("青萝卜切细丝加少许白糖和盐腌 5 分钟。", "加香醋、香油、香菜拌匀即可。"),
            notes = "清脆解腻，配肉菜绝佳。"
        ),
        DishSuggestion(
            name = "清炒莲藕片", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥔", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("莲藕", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("莲藕切薄片清水泡洗防发黑。", "热油爆香蒜片，大火快炒藕片 2 分钟，点少许白醋和清水保持脆白。", "加盐撒葱花出锅。"),
            notes = "脆甜爽口。"
        ),
        DishSuggestion(
            name = "酸辣藕丁", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥔", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("莲藕", 1.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("脆藕切小丁焯水 30 秒，热油爆香蒜末和干辣椒。", "大火快炒藕丁，淋生抽、陈醋、少许糖和青椒丁兜匀出锅。"),
            notes = "酸辣脆甜，极其下饭。"
        ),
        DishSuggestion(
            name = "莲藕排骨汤", category = RecipeCategory.SOUP, cookMinutes = 60, servings = 3, emoji = "🍲", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("莲藕", 2.0), DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("粉藕切滚刀块撒少许盐拌匀，排骨焯水洗净。", "排骨、粉藕和姜片加足量清水小火煲 50 分钟至粉糯拉丝加盐即可。"),
            notes = "湖北招牌靓汤，粉藕最佳。"
        ),
        DishSuggestion(
            name = "清炒山药木耳", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥔", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("山药", 1.0), DishSuggestion.IngredientSpec("木耳", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("山药去皮切片焯水 30 秒，木耳洗净。", "大火快炒山药、木耳和胡萝卜片，加盐和少许水淀粉勾薄芡出锅。"),
            notes = "健脾养胃高颜值小炒。"
        ),
        DishSuggestion(
            name = "山药排骨汤", category = RecipeCategory.SOUP, cookMinutes = 50, servings = 3, emoji = "🍲", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("山药", 1.0), DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("玉米", 1.0, isOptional = true), DishSuggestion.IngredientSpec("胡萝卜", 1.0, isOptional = true)),
            steps = listOf("排骨焯水后加姜片炖 35 分钟。", "下铁棍山药段、玉米、胡萝卜再煮 15 分钟加盐调味即可。"),
            notes = "清甜健脾，全家滋补汤。"
        ),
        DishSuggestion(
            name = "胡萝卜炒肉片", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥕", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("胡萝卜", 2.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("胡萝卜切薄菱形片，猪肉切片腌制。", "滑炒肉片盛出，用多一点油炒软胡萝卜片（利于胡萝卜素吸收）。", "倒回肉片调味出锅。"),
            notes = "微甜脆嫩，小朋友也爱吃。"
        ),
        DishSuggestion(
            name = "胡萝卜炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥕", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("胡萝卜", 2.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("胡萝卜擦粗丝或切薄片，先炒嫩蛋盛出。", "中小火炒软胡萝卜丝至油变金黄，倒回鸡蛋加盐和葱花翻匀。"),
            notes = "清甜软嫩，快手又护眼。"
        ),
        DishSuggestion(
            name = "清炒莴笋丝/莴笋炒肉片", category = RecipeCategory.QUICK_VEG, cookMinutes = 10, servings = 2, emoji = "🥬", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("莴笋", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("莴笋去皮切丝或切片。", "爆香蒜末大火快炒 1 分钟至翠绿断生，加盐即成。"),
            notes = "清香脆嫩。"
        ),
        DishSuggestion(
            name = "洋葱炒牛肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🧅", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("洋葱", 1.0), DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true)),
            steps = listOf("洋葱切丝，牛肉切片加生抽黑胡椒淀粉腌制。", "大火快炒牛肉盛出，炒软洋葱至微甜透明，倒回牛肉翻匀出锅。"),
            notes = "洋葱越炒越香甜。"
        ),
        DishSuggestion(
            name = "洋葱炒鸡蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 8, servings = 2, emoji = "🧅", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("洋葱", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0)),
            steps = listOf("洋葱切丝，鸡蛋炒嫩盛出。", "炒软洋葱至微焦甜，倒回鸡蛋加生抽蚝油盐翻匀出锅。"),
            notes = "意想不到的焦香下饭！"
        ),
        DishSuggestion(
            name = "凉拌洋葱木耳", category = RecipeCategory.COLD_DISH, cookMinutes = 8, servings = 2, emoji = "🧅", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("洋葱", 1.0), DishSuggestion.IngredientSpec("木耳", 1.0), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true)),
            steps = listOf("紫洋葱切细丝冰水泡 5 分钟去辛辣，木耳焯熟过凉。", "加生抽、陈醋、香油、少许糖和香菜拌匀即可。"),
            notes = "爽脆开胃又降脂。"
        ),
        DishSuggestion(
            name = "葱油芋头/芋头蒸排骨", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 25, servings = 2, emoji = "🥔", theme = RecipeTheme.BERRY,
            ingredients = listOf(DishSuggestion.IngredientSpec("芋头", 2.0), DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("排骨洗净加豆豉、蒜末、生抽、蚝油、淀粉抓匀腌 15 分钟。", "荔浦芋头切块垫盘底，上面铺排骨，水开大火蒸 22 分钟撒葱花。"),
            notes = "芋头吸满排骨肉汁，粉糯飘香。"
        ),
        DishSuggestion(
            name = "红烧肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 55, servings = 3, emoji = "🥓", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大葱", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0, isOptional = true)),
            steps = listOf("五花肉切块焯水擦干，小火煸出多余油脂盛出。", "炒冰糖至枣红色，下五花肉翻匀上色，加姜葱八角生抽老抽与热水炖 45 分钟（可加煮鸡蛋），大火收亮汁。"),
            notes = "肥而不腻，入口即化。"
        ),
        DishSuggestion(
            name = "把子肉/梅菜扣肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 55, servings = 3, emoji = "🥓", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("梅干菜", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("五花肉煮定型煎黄切片，铺碗底再盖炒香的梅干菜。", "淋生抽老抽糖料汁上锅蒸 45 分钟倒扣装盘。"),
            notes = "梅菜吸油喷香，五花肉软糯。"
        ),
        DishSuggestion(
            name = "鱼香肉丝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🥩", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 1.0), DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("木耳", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("里脊、胡萝卜、青椒、木耳全切细丝；调鱼香汁（醋、糖、生抽、淀粉、水）。", "滑炒肉丝盛出，爆香蒜末豆瓣酱炒配菜，倒回肉丝淋鱼香汁收亮出锅。"),
            notes = "酸甜微辣，川菜下饭经典。"
        ),
        DishSuggestion(
            name = "京酱肉丝", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🥩", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("大葱", 1.0), DishSuggestion.IngredientSpec("千张", 1.0, isOptional = true), DishSuggestion.IngredientSpec("黄瓜", 1.0, isOptional = true)),
            steps = listOf("里脊切丝腌制滑炒盛出；大葱切细丝铺盘底。", "小火炒香甜面酱加糖与少许水至浓亮，倒回肉丝裹满酱汁盖在葱丝上，可用千张卷着吃。"),
            notes = "酱香微甜，老少通吃。"
        ),
        DishSuggestion(
            name = "糖醋里脊", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🥩", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("西红柿", 1.0, isOptional = true)),
            steps = listOf("里脊切条腌底味裹脆浆煎炸至金黄酥脆。", "锅中炒香番茄酱、白糖、白醋和少许水勾亮芡，下里脊快速兜匀撒芝麻。"),
            notes = "外酥里嫩酸甜可口。"
        ),
        DishSuggestion(
            name = "红烧排骨", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 45, servings = 3, emoji = "🍖", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大葱", 1.0)),
            steps = listOf("排骨焯水洗净擦干，煸至表面微焦，炒冰糖上色。", "加葱姜八角生抽老抽与热水小火焖 35 分钟，大火收浓挂汁。"),
            notes = "家常硬菜担当。"
        ),
        DishSuggestion(
            name = "糖醋排骨", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 40, servings = 2, emoji = "🍖", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("小排焯水煎至两面金黄。", "按 1料酒:2生抽:3白糖:4香醋:5清水比例下锅小火焖 30 分钟，大火收至油亮挂汁撒白芝麻。"),
            notes = "12345 黄金配方零失败。"
        ),
        DishSuggestion(
            name = "蒜香排骨", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 25, servings = 2, emoji = "🍖", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("排骨", 1.0), DishSuggestion.IngredientSpec("大蒜", 1.5), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("排骨洗净加大量蒜末、生抽、蚝油、淀粉腌 30 分钟。", "平底锅小火慢煎或空气炸锅 180℃ 烤 20 分钟至焦香脱骨。"),
            notes = "满屋蒜香，外焦里嫩。"
        ),
        DishSuggestion(
            name = "蚂蚁上树（肉末炒粉条）", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 14, servings = 2, emoji = "🍜", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("肉末", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("龙口粉丝温水泡软剪短；炒香肉末、姜蒜和豆瓣酱。", "加半碗水生抽老抽煮开，下粉丝中小火收干汤汁至根根分明撒葱花。"),
            notes = "咸香微辣，超好拌饭。"
        ),
        DishSuggestion(
            name = "腊肉炒冬笋/荷兰豆", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🥓", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("腊肉", 1.0), DishSuggestion.IngredientSpec("竹笋", 1.0), DishSuggestion.IngredientSpec("蒜苗", 1.0, isOptional = true)),
            steps = listOf("腊肉煮透切薄片煸出香味，鲜笋焯水切片同炒。", "加少许生抽和蒜苗大火翻匀出锅。"),
            notes = "咸鲜脆嫩，年味十足。"
        ),
        DishSuggestion(
            name = "小炒黄牛肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥩", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("小米辣", 1.0), DishSuggestion.IngredientSpec("香菜", 1.0, isOptional = true), DishSuggestion.IngredientSpec("芹菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("牛肉逆纹切薄片腌 10 分钟。", "高油温猛火滑炒牛肉 15 秒盛出；爆香姜蒜小米辣芹菜。", "倒回牛肉淋生抽蚝油撒香菜大火兜 10 秒立刻出锅。"),
            notes = "湘菜爆款，嫩辣过瘾。"
        ),
        DishSuggestion(
            name = "酸汤肥牛", category = RecipeCategory.SOUP, cookMinutes = 15, servings = 2, emoji = "🍲", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("金针菇", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小米辣", 0.5, isOptional = true)),
            steps = listOf("金针菇和肥牛分别焯水捞出垫碗底。", "爆香蒜末黄灯笼椒酱加水煮沸，淋白醋盐调味浇在肥牛上，泼热油激香。"),
            notes = "酸辣开胃，连汤带肉吃光。"
        ),
        DishSuggestion(
            name = "葱爆羊肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 10, servings = 2, emoji = "🍖", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("羊肉", 1.0), DishSuggestion.IngredientSpec("大葱", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5, isOptional = true)),
            steps = listOf("羊肉片加生抽、孜然、淀粉略抓；大葱斜切大段。", "旺火热油滑炒羊肉变色，下大葱段猛火翻炒 30 秒，烹生抽香醋出锅。"),
            notes = "北方秋冬暖身神菜，葱香完全去膻。"
        ),
        DishSuggestion(
            name = "孜然牛肉/羊肉", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🥩", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("牛肉", 1.0), DishSuggestion.IngredientSpec("洋葱", 0.5, isOptional = true), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true)),
            steps = listOf("牛肉切条腌制后高油温快速滑炒至微焦。", "下洋葱丝、孜然粒、辣椒面、白芝麻翻匀撒香菜出锅。"),
            notes = "烧烤风味，在家秒还原。"
        ),
        DishSuggestion(
            name = "酸菜白肉锅", category = RecipeCategory.SOUP, cookMinutes = 30, servings = 3, emoji = "🍲", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("酸菜", 1.0), DishSuggestion.IngredientSpec("五花肉", 1.0), DishSuggestion.IngredientSpec("粉条", 1.0, isOptional = true), DishSuggestion.IngredientSpec("冻豆腐", 1.0, isOptional = true)),
            steps = listOf("东北酸菜洗两遍挤干切细丝；五花肉煮熟切薄片。", "爆香葱姜炒酸菜，加骨汤或热水炖 20 分钟，下白肉片、冻豆腐、粉条再煮 8 分钟。"),
            notes = "酸香解腻，东北冬日灵魂锅。"
        ),
        DishSuggestion(
            name = "肉末蒸豆腐", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🧈", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("嫩豆腐", 1.0), DishSuggestion.IngredientSpec("肉末", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 1.0, isOptional = true), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("嫩豆腐切片摆盘，中间铺炒香的肉末（可窝一个鸡蛋）。", "水开上锅蒸 10 分钟，淋蒸鱼豉油和葱花热油。"),
            notes = "清淡嫩滑，极适合老人孩子。"
        ),
        DishSuggestion(
            name = "板栗烧鸡", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 35, servings = 3, emoji = "🌰", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡腿肉", 1.0), DishSuggestion.IngredientSpec("板栗", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("青椒", 1.0, isOptional = true)),
            steps = listOf("鸡块炒干水分加姜蒜生抽老抽冰糖上色，加开水炖 15 分钟。", "下板栗仁再焖 15 分钟至板栗粉糯收浓汁。"),
            notes = "秋冬时令招牌菜，板栗香甜粉糯。"
        ),
        DishSuggestion(
            name = "酱爆鸡丁/宫保鸡丁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🍗", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡胸肉", 1.0), DishSuggestion.IngredientSpec("黄瓜", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5), DishSuggestion.IngredientSpec("花生米", 0.5), DishSuggestion.IngredientSpec("大葱", 0.5)),
            steps = listOf("鸡丁腌 10 分钟滑炒盛出；调荔枝口料汁（醋、糖、生抽、淀粉）。", "爆香花椒干辣椒葱段，下黄瓜胡萝卜和鸡丁，淋料汁收亮撒脆花生米出锅。"),
            notes = "酸甜微辣咸鲜，国民饭店必点。"
        ),
        DishSuggestion(
            name = "可乐鸡翅", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 25, servings = 2, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡翅", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("鸡中翅两面划刀焯水擦干，小火煎至两面金黄。", "加姜片、生抽、少许老抽、倒入可乐没过鸡翅中火焖 15 分钟大火收亮汁。"),
            notes = "甜香焦亮，小朋友最爱。"
        ),
        DishSuggestion(
            name = "蒜香煎鸡翅", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡翅", 1.0), DishSuggestion.IngredientSpec("大蒜", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5, isOptional = true)),
            steps = listOf("鸡翅划刀加蒜末、生抽、蚝油、黑胡椒腌 20 分钟。", "中小火慢煎至两面金黄焦脆熟透撒白芝麻。"),
            notes = "外皮酥香，里肉爆汁。"
        ),
        DishSuggestion(
            name = "黄焖鸡", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 30, servings = 3, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡腿肉", 1.0), DishSuggestion.IngredientSpec("香菇", 1.0), DishSuggestion.IngredientSpec("土豆", 1.0), DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("鸡腿斩块炒干水分，加姜片、黄豆酱、生抽、老抽、冰糖炒香。", "加香菇和开水炖 15 分钟，下土豆块焖 10 分钟，最后放青椒块收浓汤汁。"),
            notes = "复刻门店风味，汤汁拌米饭一绝。"
        ),
        DishSuggestion(
            name = "照烧鸡腿饭", category = RecipeCategory.STAPLE, cookMinutes = 20, servings = 2, emoji = "🍗", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡腿肉", 1.0), DishSuggestion.IngredientSpec("西兰花", 0.5, isOptional = true), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true)),
            steps = listOf("去骨鸡腿皮朝下中小火煎出脆皮油香，翻面煎熟。", "倒入照烧汁（生抽、料酒、蜂蜜、蚝油、水）收至浓亮切块，配焯熟西兰花盖米饭。"),
            notes = "一人食/两人食超治愈盖饭。"
        ),
        DishSuggestion(
            name = "清蒸鲈鱼", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 16, servings = 2, emoji = "🐟", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("鲈鱼", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大葱", 1.0)),
            steps = listOf("鱼身划花刀铺姜片葱段，水开上锅大火蒸 8~10 分钟。", "倒掉腥汤，铺新鲜葱丝淋蒸鱼豉油，浇一勺热油激香。"),
            notes = "鲜鱼趁新鲜 2 天内清蒸最鲜美。"
        ),
        DishSuggestion(
            name = "酸菜鱼", category = RecipeCategory.SOUP, cookMinutes = 25, servings = 3, emoji = "🐟", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("巴沙鱼", 1.0), DishSuggestion.IngredientSpec("酸菜", 1.0), DishSuggestion.IngredientSpec("金针菇", 1.0, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("生姜", 0.5)),
            steps = listOf("鱼片加盐白胡椒蛋清淀粉上浆；炒香酸菜姜蒜冲入热水煮 8 分钟。", "下金针菇垫碗底，转微沸逐片下鱼片烫 40 秒盛出，撒蒜末花椒辣椒泼热油。"),
            notes = "酸爽鲜滑无刺过瘾。"
        ),
        DishSuggestion(
            name = "红烧带鱼/干煎带鱼", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 20, servings = 2, emoji = "🐟", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("带鱼", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大葱", 1.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("带鱼洗净控干拍薄淀粉煎至两面金黄定型。", "爆香葱姜蒜八角，烹料酒陈醋生抽老抽糖和半碗水小火焖 8 分钟收汁。"),
            notes = "外酥里嫩，咸甜入骨。"
        ),
        DishSuggestion(
            name = "香煎三文鱼/鳕鱼", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🐟", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("三文鱼", 1.0), DishSuggestion.IngredientSpec("芦笋", 1.0, isOptional = true), DishSuggestion.IngredientSpec("柠檬", 0.5, isOptional = true)),
            steps = listOf("鱼排擦干撒海盐黑胡椒，中小火每面煎 2 分钟至金黄锁汁。", "配煎芦笋挤新鲜柠檬汁即成。"),
            notes = "高质蛋白，10 分钟西式简餐。"
        ),
        DishSuggestion(
            name = "白灼大虾", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 8, servings = 2, emoji = "🦐", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("大虾", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("锅中放姜片葱结料酒烧开，下大虾煮 90 秒变红卷曲立刻捞出。", "配姜末生抽芥末蘸料即可。"),
            notes = "鲜甜弹牙，保留原鲜。"
        ),
        DishSuggestion(
            name = "油焖大虾", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🦐", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("大虾", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("大虾剪须开背去虾线擦干，热油煎红按压虾头逼出红油。", "下姜蒜末、番茄酱、生抽、白糖和少许水焖 3 分钟收浓挂汁撒葱花。"),
            notes = "虾壳都香到吮指。"
        ),
        DishSuggestion(
            name = "蒜蓉粉丝蒸大虾", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 15, servings = 2, emoji = "🦐", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("大虾", 1.0), DishSuggestion.IngredientSpec("粉条", 1.0), DishSuggestion.IngredientSpec("大蒜", 1.0), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("大虾开背去虾线铺在泡软粉丝上，满满盖上金银蒜蓉酱。", "水开大火蒸 6 分钟，淋蒸鱼豉油撒葱花泼热油。"),
            notes = "宴客级高颜值零失败硬菜。"
        ),
        DishSuggestion(
            name = "滑蛋虾仁", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 8, servings = 2, emoji = "🍤", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鲜虾仁", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 4.0), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("虾仁腌底味滑炒变红；鸡蛋加少许水淀粉、盐、葱花搅匀。", "倒入蛋液与虾仁中小火慢推至刚凝固滑嫩立刻出锅。"),
            notes = "港式茶餐厅招牌，嫩滑到化口。"
        ),
        DishSuggestion(
            name = "辣炒花甲/葱姜炒蛤蜊", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 10, servings = 2, emoji = "🦪", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("蛤蜊", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("大蒜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5), DishSuggestion.IngredientSpec("小米辣", 0.5, isOptional = true)),
            steps = listOf("蛤蜊提前盐水吐沙洗净焯水至刚开口立刻捞出。", "爆香姜蒜小米辣和豆瓣酱/蚝油，下蛤蜊大火兜匀撒葱段香菜出锅。"),
            notes = "鲜辣爆汁，10 分钟夜宵大排档。"
        ),
        DishSuggestion(
            name = "蛤蜊蒸蛋", category = RecipeCategory.QUICK_VEG, cookMinutes = 15, servings = 2, emoji = "🦪", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("蛤蜊", 1.0), DishSuggestion.IngredientSpec("鸡蛋", 3.0), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("蛤蜊焯开摆盘，留清澈原汤放凉按 1.5:1 兑入蛋液过筛倒入盘中。", "覆膜中火蒸 10 分钟，淋蒸鱼豉油香油撒葱花。"),
            notes = "鲜掉眉毛的海鲜炖蛋。"
        ),
        DishSuggestion(
            name = "酱爆鱿鱼/洋葱炒鱿鱼", category = RecipeCategory.MEAT_AND_VEG, cookMinutes = 12, servings = 2, emoji = "🦑", theme = RecipeTheme.TOMATO,
            ingredients = listOf(DishSuggestion.IngredientSpec("鱿鱼", 1.0), DishSuggestion.IngredientSpec("洋葱", 1.0), DishSuggestion.IngredientSpec("青椒", 2.0), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("鱿鱼改花刀沸水焯 15 秒立刻捞出控干防老。", "爆香姜蒜洋葱青椒，加甜面酱/烧烤酱和孜然，下鱿鱼猛火兜 20 秒出锅。"),
            notes = "脆嫩弹牙，酱香浓郁。"
        ),
        DishSuggestion(
            name = "扬州蛋炒饭/黄金蛋炒饭", category = RecipeCategory.STAPLE, cookMinutes = 10, servings = 2, emoji = "🍚", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("小葱", 0.5), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("午餐肉", 0.5, isOptional = true), DishSuggestion.IngredientSpec("豌豆", 0.5, isOptional = true)),
            steps = listOf("隔夜米饭打散，先炒嫩蛋和胡萝卜火腿丁。", "下米饭大火翻炒至粒粒跳动松散，加盐少许生抽撒大把葱花出锅。"),
            notes = "清理冰箱零碎配菜神招。"
        ),
        DishSuggestion(
            name = "白菜炒年糕/肉丝炒年糕", category = RecipeCategory.STAPLE, cookMinutes = 12, servings = 2, emoji = "🍡", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("年糕", 1.0), DishSuggestion.IngredientSpec("大白菜", 0.5), DishSuggestion.IngredientSpec("猪里脊", 0.5, isOptional = true), DishSuggestion.IngredientSpec("香菇", 0.5, isOptional = true)),
            steps = listOf("年糕片沸水煮 1 分钟捞出防硬。", "炒香肉丝、香菇和白菜丝，下年糕加生抽老抽和少许水焖 2 分钟收汁。"),
            notes = "糯叽叽鲜香管饱。"
        ),
        DishSuggestion(
            name = "腊肠焖饭/香菇土豆焖饭", category = RecipeCategory.STAPLE, cookMinutes = 30, servings = 3, emoji = "🍚", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("腊肠", 1.0), DishSuggestion.IngredientSpec("土豆", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 1.0), DishSuggestion.IngredientSpec("香菇", 1.0), DishSuggestion.IngredientSpec("玉米", 1.0, isOptional = true)),
            steps = listOf("腊肠、土豆、胡萝卜、香菇切丁略炒加生抽蚝油老抽调味。", "全部铺在淘好的大米上按正常煮饭键，熟后撒葱花拌匀。"),
            notes = "电饭煲一锅出，懒人封神！"
        ),
        DishSuggestion(
            name = "葱油拌面", category = RecipeCategory.STAPLE, cookMinutes = 15, servings = 2, emoji = "🍜", theme = RecipeTheme.AMBER,
            ingredients = listOf(DishSuggestion.IngredientSpec("小葱", 2.0)),
            steps = listOf("小葱切长段擦干，冷油小火慢熬至葱段焦黄酥香，加生抽老抽白糖煮开成葱油。", "煮好面条沥干淋两大勺葱油拌匀开吃。"),
            notes = "香气扑鼻，消耗多余小葱神菜。"
        ),
        DishSuggestion(
            name = "皮蛋瘦肉粥", category = RecipeCategory.STAPLE, cookMinutes = 35, servings = 2, emoji = "🥣", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("皮蛋", 2.0), DishSuggestion.IngredientSpec("猪里脊", 1.0), DishSuggestion.IngredientSpec("生姜", 0.5), DishSuggestion.IngredientSpec("小葱", 0.5)),
            steps = listOf("大米提前泡 20 分钟煮至米花绽开浓稠。", "下姜丝、腌好的瘦肉丝和切块皮蛋再熬 8 分钟，加盐白胡椒撒葱花。"),
            notes = "绵密暖胃，早餐晚餐都治愈。"
        ),
        DishSuggestion(
            name = "凉拌黄瓜腐竹/东北大拉皮", category = RecipeCategory.COLD_DISH, cookMinutes = 10, servings = 2, emoji = "🥗", theme = RecipeTheme.EMERALD,
            ingredients = listOf(DishSuggestion.IngredientSpec("黄瓜", 1.0), DishSuggestion.IngredientSpec("腐竹", 1.0), DishSuggestion.IngredientSpec("胡萝卜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("香菜", 0.5, isOptional = true), DishSuggestion.IngredientSpec("大蒜", 0.5)),
            steps = listOf("腐竹泡软焯熟过凉，黄瓜胡萝卜切丝。", "加蒜末、生抽、陈醋、香油、芝麻酱或辣椒油拌匀撒香菜。"),
            notes = "爽口开胃，一盘扫光。"
        ),
        DishSuggestion(
            name = "紫菜蛋花汤", category = RecipeCategory.SOUP, cookMinutes = 6, servings = 2, emoji = "🍲", theme = RecipeTheme.TEAL,
            ingredients = listOf(DishSuggestion.IngredientSpec("紫菜", 0.5), DishSuggestion.IngredientSpec("鸡蛋", 2.0), DishSuggestion.IngredientSpec("小葱", 0.5, isOptional = true)),
            steps = listOf("水烧开放免洗紫菜煮开，沿锅边淋入蛋液成滑嫩蛋花。", "加盐、白胡椒、香油撒葱花出锅。"),
            notes = "5 分钟最快佐餐汤。"
        )
    )

    val all: List<DishSuggestion> = partA + partB

    /**
     * 根据菜名或食材关键词联想匹配的家常菜谱模板（兼容南北方食材同义词）
     */
    fun suggest(query: String, limit: Int = 12): List<DishSuggestion> =
        suggest(query = query, selectedIngredientNames = emptyList(), limit = limit)

    /**
     * 综合输入关键词与已选冰箱食材进行双向模糊联想
     */
    fun suggest(
        query: String,
        selectedIngredientNames: List<String>,
        limit: Int = 24
    ): List<DishSuggestion> {
        val trimmed = query.trim()
        val queryGroups = mutableListOf<List<String>>()
        if (trimmed.isNotEmpty()) {
            val primaryTokens = VegetableShelfLifeCatalog.expandedCanonicalTokens(trimmed)
            if (primaryTokens.isNotEmpty()) {
                queryGroups.add(primaryTokens)
            }
            val subTokens = trimmed.split(' ', '　', ',', '，', '、', '+', '/', '和', '与', '炒', '炖', '拌', '蒸', '焖', '烧', '煎', '煮', '烤')
                .map { it.trim() }
                .filter { it.length >= 2 && it != trimmed }
            for (token in subTokens) {
                val expanded = VegetableShelfLifeCatalog.expandedCanonicalTokens(token)
                if (expanded.isNotEmpty()) {
                    queryGroups.add(expanded)
                }
            }
        }

        // 每个已选食材各自成一个别称组，避免 5 个同义词重复累加
        val ingredientGroups = mutableListOf<Pair<List<String>, Boolean>>()
        for (ing in selectedIngredientNames) {
            val detailed = VegetableShelfLifeCatalog.lookupDetailed(ing)
            val isAromatic = detailed?.entry?.category == IngredientCategory.AROMATICS
            val tokens = VegetableShelfLifeCatalog.expandedCanonicalTokens(ing)
            if (tokens.isNotEmpty()) {
                ingredientGroups.add(tokens to isAromatic)
            }
        }

        if (queryGroups.isEmpty() && ingredientGroups.isEmpty()) {
            return all.take(limit)
        }

        val scored = mutableListOf<Pair<DishSuggestion, Int>>()
        for (dish in all) {
            var score = 0
            var matchedQuery = false

            for ((groupIdx, group) in queryGroups.withIndex()) {
                var groupBest = 0
                val isPrimaryGroup = groupIdx == 0
                for (token in group) {
                    var tokenScore = 0
                    if (dish.name.contains(token, ignoreCase = true)) {
                        tokenScore += when {
                            token == trimmed -> 52
                            isPrimaryGroup -> 38
                            else -> 26
                        }
                    }
                    if (dish.ingredients.any { spec ->
                            spec.name.contains(token, ignoreCase = true) ||
                                (token.length >= 2 && token.contains(spec.name, ignoreCase = true)) ||
                                VegetableShelfLifeCatalog.matches(spec.name, token)
                        }
                    ) {
                        tokenScore += when {
                            token == trimmed -> 30
                            isPrimaryGroup -> 24
                            else -> 20
                        }
                    }
                    if (tokenScore > groupBest) groupBest = tokenScore
                }
                if (groupBest > 0) {
                    score += groupBest
                    matchedQuery = true
                }
            }

            for ((tokens, isAromatic) in ingredientGroups) {
                val weight = if (isAromatic) 3 else 22
                var groupBest = 0
                for (token in tokens) {
                    val tokenScore = when {
                        dish.name.contains(token, ignoreCase = true) -> weight + 10
                        dish.ingredients.any { spec ->
                            spec.name.contains(token, ignoreCase = true) ||
                                (token.length >= 2 && token.contains(spec.name, ignoreCase = true))
                        } -> weight
                        else -> 0
                    }
                    if (tokenScore > groupBest) groupBest = tokenScore
                }
                score += groupBest
            }

            if (score >= 10 || matchedQuery) {
                scored.add(dish to score)
            }
        }

        return scored
            .sortedWith(compareByDescending<Pair<DishSuggestion, Int>> { it.second }.thenBy { it.first.name })
            .take(limit)
            .map { it.first }
    }
}
