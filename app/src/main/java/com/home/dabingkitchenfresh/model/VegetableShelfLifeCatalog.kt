package com.home.dabingkitchenfresh.model

/**
 * 常见新鲜蔬菜与食材冰箱冷藏保质期权威条目（综合中国蔬菜冷藏指南 & USDA FoodKeeper 4℃ 标准）
 * - `aliases`：严格真同义词/南北方不同叫法（如 番茄 == 西红柿、包菜 == 圆白菜、上海青 == 小油菜，可直接复用同一档案）
 * - `relatedNames`：同类细分变体或保鲜参考词（仅参考保鲜期，保留用户输入原名建档，绝不静默改名吞并，也不用于已有食材筛选串台）
 */
data class VegetableCatalogEntry(
    val name: String,
    val aliases: List<String>,
    val category: IngredientCategory,
    val defaultUnit: String,
    val defaultShelfLifeDays: Int,
    val emoji: String,
    val storageTip: String,
    val relatedNames: List<String> = emptyList()
) {
    val id: String get() = name
    val synonyms: List<String> get() = aliases
    val fridgeShelfLifeDays: Int get() = defaultShelfLifeDays
    val canonicalAndSynonyms: List<String> get() = listOf(name) + aliases
    val allSearchNames: List<String> get() = listOf(name) + aliases + relatedNames
}

/**
 * 匹配结果：区分「完全同种食材（可复用档案）」与「仅参考保鲜期（应保留用户原菜名）」
 */
data class ShelfLifeLookupResult(
    val entry: VegetableCatalogEntry,
    val isCanonicalSynonym: Boolean
)

/**
 * 153 种中国家庭常见新鲜蔬菜、菌菇豆品、葱姜蒜与肉蛋海鲜冰箱冷藏保质期权威词库
 * （严格分离独立食材与同义词，支持 O(1) 哈希索引快速检索）
 */
object VegetableShelfLifeCatalog {

    val all: List<VegetableCatalogEntry> = listOf(
        VegetableCatalogEntry(name = "小油菜", aliases = listOf("油菜", "上海青", "青江菜", "苏州青", "瓢儿白", "瓢儿菜", "矮脚青", "小青菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "勿带水冷藏，厨房纸包根直立放蔬果抽屉，冷藏约 3 天", relatedNames = listOf("青菜", "小白菜", "鸡毛菜", "奶白菜", "杭白菜", "快菜")),
        VegetableCatalogEntry(name = "小白菜", aliases = listOf("青菜", "鸡毛菜", "奶白菜", "杭白菜", "快菜", "塔菜", "乌塌菜", "瓢白"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "极嫩易蔫，擦干表面水珠包纸竖放冷藏约 3 天", relatedNames = listOf("油菜", "上海青")),
        VegetableCatalogEntry(name = "菠菜", aliases = listOf("红根菠菜", "波斯菜", "鹦鹉菜", "赤根菜", "圆叶菠菜", "菠菜苗"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "擦干表面水分，厨房纸裹根竖放冷藏约 3 天"),
        VegetableCatalogEntry(name = "空心菜", aliases = listOf("通菜", "蕹菜", "竹叶菜", "藤藤菜", "瓮菜", "无心菜", "水蕹菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "极易发黄，不洗直接用纸包好放蔬果格，冷藏约 3 天"),
        VegetableCatalogEntry(name = "茼蒿", aliases = listOf("蓬蒿", "皇帝菜", "蒿子杆", "蒿子秆", "打某菜", "春菊", "大叶茼蒿", "小叶茼蒿"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "易蔫，保鲜袋留透气孔直立冷藏约 3 天"),
        VegetableCatalogEntry(name = "韭菜", aliases = listOf("宽叶韭菜", "细叶韭菜", "头刀韭", "青韭", "韭菜薹"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "怕捂，捆好包报纸或厨房纸冷藏，约 3 天内吃最鲜", relatedNames = listOf("韭菜花")),
        VegetableCatalogEntry(name = "韭黄", aliases = listOf("黄韭", "韭芽", "黄韭菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "极娇嫩易烂，干燥包厨房纸冷藏不超过 3 天"),
        VegetableCatalogEntry(name = "蒜黄", aliases = listOf("大蒜黄"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "避光干爽包纸冷藏约 3 天"),
        VegetableCatalogEntry(name = "蒜苗", aliases = listOf("青蒜", "青蒜苗", "蒜叶"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 5, emoji = "🥬", storageTip = "不洗带根包纸装袋冷藏约 5 天", relatedNames = listOf("蒜苔")),
        VegetableCatalogEntry(name = "生菜", aliases = listOf("球生菜", "罗马生菜", "奶油生菜", "意大利生菜", "玻璃生菜", "散叶生菜", "结球生菜", "西生菜", "紫叶生菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 4, emoji = "🥬", storageTip = "不水洗、纸巾吸湿装透气袋冷藏约 4 天"),
        VegetableCatalogEntry(name = "油麦菜", aliases = listOf("莜麦菜", "凤尾", "苦麦菜", "麦菜", "油麻菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🥬", storageTip = "擦干水分用保鲜袋宽松包裹直立冷藏约 4 天"),
        VegetableCatalogEntry(name = "香菜", aliases = listOf("芫荽", "盐须", "胡荽", "香荽"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🌿", storageTip = "根部沾湿包纸直立放冷藏，约 4 天保持翠绿"),
        VegetableCatalogEntry(name = "苋菜", aliases = listOf("红苋菜", "青苋菜", "米苋", "雁来红", "汉菜", "寒菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "娇嫩绿叶菜，尽快食用，冷藏约 3 天"),
        VegetableCatalogEntry(name = "菜心", aliases = listOf("广东菜心", "菜薹", "菜苔", "油菜心", "迟菜心", "宁夏菜心", "红菜薹", "紫菜苔"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "不洗装透气保鲜袋冷藏约 3 天"),
        VegetableCatalogEntry(name = "芥兰", aliases = listOf("芥蓝", "白花芥兰", "绿叶甘蓝", "芥兰苗", "菜兰"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🥬", storageTip = "茎杆较耐放，厨房纸包好装袋冷藏约 4 天"),
        VegetableCatalogEntry(name = "芹菜", aliases = listOf("香芹", "水芹", "药芹", "旱芹", "小芹菜", "本芹", "唐芹"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 7, emoji = "🥬", storageTip = "去叶后用铝箔或厨房纸包裹冷藏可保鲜约 7 天", relatedNames = listOf("西芹")),
        VegetableCatalogEntry(name = "西芹", aliases = listOf("西洋芹", "大芹菜", "美芹", "洋芹"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 8, emoji = "🥬", storageTip = "铝箔纸裹紧放蔬果抽屉，冷藏可保持脆嫩约 8 天", relatedNames = listOf("芹菜")),
        VegetableCatalogEntry(name = "娃娃菜", aliases = listOf("小娃娃菜", "高山娃娃菜", "黄心娃娃菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 7, emoji = "🥬", storageTip = "保留外层叶片装保鲜袋冷藏，约 7 天"),
        VegetableCatalogEntry(name = "圆白菜", aliases = listOf("包菜", "卷心菜", "高丽菜", "甘蓝", "莲花白", "洋白菜", "大头菜", "牛心菜", "结球甘蓝", "包包白", "椰菜", "手撕包菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 10, emoji = "🥬", storageTip = "整颗冷藏耐放约 10 天，切开后保鲜膜封切口 3 天内吃完", relatedNames = listOf("紫甘蓝")),
        VegetableCatalogEntry(name = "紫甘蓝", aliases = listOf("紫包菜", "紫卷心菜", "红甘蓝", "紫圆白菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 12, emoji = "🥬", storageTip = "整颗保鲜膜包紧冷藏约 12 天，切开后尽快吃完", relatedNames = listOf("圆白菜")),
        VegetableCatalogEntry(name = "大白菜", aliases = listOf("白菜", "黄芽白", "绍菜", "胶州白菜", "黄心白菜", "津白", "长白菜", "大青口"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 12, emoji = "🥬", storageTip = "整颗直立放冰箱蔬果层可存约 12 天"),
        VegetableCatalogEntry(name = "木耳菜", aliases = listOf("落葵", "藤菜", "潺菜", "豆腐菜", "滑腹菜", "皇宫菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "叶片厚但怕闷，透气袋冷藏约 3 天"),
        VegetableCatalogEntry(name = "红薯叶", aliases = listOf("地瓜叶", "番薯叶", "苕尖", "薯尖", "红薯尖"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "易发黑发蔫，擦干装纸袋冷藏不超过 3 天"),
        VegetableCatalogEntry(name = "豌豆苗", aliases = listOf("豆苗", "豌豆尖", "龙须菜", "荷兰豆苗", "豆尖"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🌱", storageTip = "极娇嫩，盒装或厨房纸垫底冷藏 2~3 天"),
        VegetableCatalogEntry(name = "苦菊", aliases = listOf("苦苣", "菊苣", "花叶生菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 4, emoji = "🥬", storageTip = "勿洗，纸巾吸湿装袋冷藏约 4 天", relatedNames = listOf("生菜")),
        VegetableCatalogEntry(name = "冰草", aliases = listOf("冰菜", "水晶冰菜", "非洲冰草"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "怕压怕水，原盒冷藏约 3 天"),
        VegetableCatalogEntry(name = "西洋菜", aliases = listOf("豆瓣菜", "水田芥", "水菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 3, emoji = "🥬", storageTip = "喜湿润，根部包湿纸冷藏约 3 天"),
        VegetableCatalogEntry(name = "芥菜", aliases = listOf("大芥菜", "盖菜", "春菜", "苦菜", "青菜头"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "颗", defaultShelfLifeDays = 5, emoji = "🥬", storageTip = "不洗装保鲜袋冷藏约 5 天", relatedNames = listOf("雪菜")),
        VegetableCatalogEntry(name = "茴香", aliases = listOf("小茴香", "茴香苗", "香丝菜"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🌿", storageTip = "包厨房纸装袋冷藏约 4 天，包饺子趁鲜最佳"),
        VegetableCatalogEntry(name = "儿菜", aliases = listOf("抱子芥", "超生菜", "母子菜", "娃娃菜头"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "个", defaultShelfLifeDays = 7, emoji = "🥬", storageTip = "整颗干爽冷藏约 7 天"),
        VegetableCatalogEntry(name = "香椿", aliases = listOf("香椿芽", "椿芽", "红香椿"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "把", defaultShelfLifeDays = 2, emoji = "🌿", storageTip = "时令嫩芽极易老变质，冷藏不超过 2 天，久存请焯水冷冻"),
        VegetableCatalogEntry(name = "羽衣甘蓝", aliases = listOf("叶牡丹", "甘蓝叶"), category = IngredientCategory.LEAFY_GREEN, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🥬", storageTip = "擦干密封冷藏约 4 天", relatedNames = listOf("芝麻菜", "穿心莲", "马齿苋", "苜蓿头", "草头")),
        VegetableCatalogEntry(name = "西红柿", aliases = listOf("番茄", "大番茄", "普罗旺斯番茄", "沙瓤西红柿", "铁皮西红柿", "毛粉番茄", "洋柿子"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "个", defaultShelfLifeDays = 4, emoji = "🍅", storageTip = "未熟可常温催熟，成熟后蒂朝下放冰箱冷藏约 4 天", relatedNames = listOf("圣女果", "小番茄")),
        VegetableCatalogEntry(name = "圣女果", aliases = listOf("小番茄", "樱桃番茄", "千禧果", "小西红柿", "串收番茄"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "盒", defaultShelfLifeDays = 5, emoji = "🍅", storageTip = "吃前再洗，带蒂干燥放冷藏约 5 天", relatedNames = listOf("西红柿")),
        VegetableCatalogEntry(name = "黄瓜", aliases = listOf("青瓜", "胡瓜", "旱黄瓜", "刺黄瓜", "顶花黄瓜", "白黄瓜", "地黄瓜", "水果黄瓜", "小黄瓜", "荷兰黄瓜", "乳黄瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🥒", storageTip = "怕冷别贴冰箱内壁，擦干表面水分放蔬果格约 5 天"),
        VegetableCatalogEntry(name = "青椒", aliases = listOf("柿子椒", "灯笼椒", "菜椒", "圆椒", "甜椒", "大青椒", "薄皮青椒", "薄皮椒", "螺丝椒", "尖椒", "青尖椒", "线椒", "杭椒", "二荆条", "牛角椒", "羊角椒", "虎皮椒", "青辣椒", "海椒"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "个", defaultShelfLifeDays = 7, emoji = "🫑", storageTip = "表面绝对不能带水，擦干装透气袋冷藏约 7 天", relatedNames = listOf("彩椒", "红椒", "黄椒", "红尖椒", "辣椒")),
        VegetableCatalogEntry(name = "彩椒", aliases = listOf("红椒", "红菜椒", "红甜椒", "黄椒", "黄彩椒", "甜彩椒", "五彩椒", "红灯笼椒"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "个", defaultShelfLifeDays = 7, emoji = "🫑", storageTip = "擦干不水洗，装透气袋放蔬果层冷藏约 7 天", relatedNames = listOf("青椒", "红尖椒")),
        VegetableCatalogEntry(name = "茄子", aliases = listOf("长茄子", "圆茄子", "紫茄子", "线茄", "杭茄", "紫长茄", "紫圆茄", "绿茄子", "青茄", "白茄子", "水茄"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🍆", storageTip = "忌水洗与过冷，装保鲜袋放冷藏下层约 5 天"),
        VegetableCatalogEntry(name = "西兰花", aliases = listOf("西蓝花", "绿花菜", "青花菜", "绿菜花", "意大利芥兰"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "颗", defaultShelfLifeDays = 5, emoji = "🥦", storageTip = "整颗勿洗，保鲜膜包裹冷藏约 5 天", relatedNames = listOf("花菜")),
        VegetableCatalogEntry(name = "花菜", aliases = listOf("菜花", "花椰菜", "有机花菜", "松花菜", "散花菜", "白花菜", "白菜花", "紧花菜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "颗", defaultShelfLifeDays = 5, emoji = "🥦", storageTip = "整颗透气装袋冷藏约 5 天", relatedNames = listOf("西兰花")),
        VegetableCatalogEntry(name = "豆角", aliases = listOf("四季豆", "长豆角", "豇豆", "架豆", "芸豆", "油豆角", "东北油豆角", "白不老", "菜豆", "梅豆", "扁豆", "刀豆", "蛇豆"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "把", defaultShelfLifeDays = 5, emoji = "🫛", storageTip = "保持干爽装保鲜袋冷藏约 5 天，烹调务必炒熟焖透", relatedNames = listOf("荷兰豆", "毛豆")),
        VegetableCatalogEntry(name = "荷兰豆", aliases = listOf("甜豆", "甜脆豆", "食荚豌豆", "软荚豌豆"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "盒", defaultShelfLifeDays = 5, emoji = "🫛", storageTip = "不水洗擦干装透气袋冷藏约 5 天", relatedNames = listOf("豆角", "豌豆")),
        VegetableCatalogEntry(name = "豌豆", aliases = listOf("青豆", "甜豌豆", "豌豆粒", "青豌豆", "带壳豌豆"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🫛", storageTip = "带壳或去壳密封冷藏约 4 天，久存可焯水冷冻", relatedNames = listOf("毛豆", "荷兰豆")),
        VegetableCatalogEntry(name = "毛豆", aliases = listOf("枝豆", "毛豆米", "青毛豆", "毛豆荚", "鲜黄豆"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🫛", storageTip = "带壳冷藏约 4 天，久放可焯水冷冻", relatedNames = listOf("青豆", "豌豆")),
        VegetableCatalogEntry(name = "蚕豆", aliases = listOf("胡豆", "罗汉豆", "兰花豆", "鲜蚕豆", "蚕豆米"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🫛", storageTip = "带壳放蔬果格约 4 天，剥出豆米 2 天内食用", relatedNames = listOf("毛豆")),
        VegetableCatalogEntry(name = "西葫芦", aliases = listOf("角瓜", "茭瓜", "美洲南瓜", "小瓜", "嫩南瓜", "白瓜", "搅瓜", "北瓜", "云南小瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🥒", storageTip = "不水洗装保鲜袋冷藏约 5 天"),
        VegetableCatalogEntry(name = "丝瓜", aliases = listOf("胜瓜", "水瓜", "棱丝瓜", "八棱丝瓜", "肉丝瓜", "青丝瓜", "有棱丝瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 4, emoji = "🥒", storageTip = "易变老发黑，保鲜膜包裹冷藏约 4 天内吃完"),
        VegetableCatalogEntry(name = "苦瓜", aliases = listOf("凉瓜", "癞瓜", "锦荔枝", "白玉苦瓜", "青苦瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🥒", storageTip = "厨房纸包裹后装袋冷藏约 5 天"),
        VegetableCatalogEntry(name = "葫芦", aliases = listOf("瓠子", "瓠瓜", "夜开花", "长葫芦", "扁蒲", "蒲瓜", "菜瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🥒", storageTip = "表皮完整勿碰伤，保鲜膜包裹冷藏约 5 天", relatedNames = listOf("西葫芦")),
        VegetableCatalogEntry(name = "佛手瓜", aliases = listOf("合手瓜", "洋丝瓜", "寿瓜", "隼人瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "个", defaultShelfLifeDays = 10, emoji = "🍐", storageTip = "表皮紧实较耐放，装透气袋冷藏约 10 天"),
        VegetableCatalogEntry(name = "秋葵", aliases = listOf("黄秋葵", "羊角豆", "咖啡黄葵", "补肾菜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "盒", defaultShelfLifeDays = 4, emoji = "🫛", storageTip = "怕冷易起黑斑，纸袋包裹放蔬果抽屉约 4 天"),
        VegetableCatalogEntry(name = "蒜苔", aliases = listOf("蒜薹", "蒜毫", "蒜梗", "青蒜苔"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "把", defaultShelfLifeDays = 6, emoji = "🥬", storageTip = "捆紧装保鲜袋冷藏约 6 天保持脆嫩", relatedNames = listOf("蒜苗")),
        VegetableCatalogEntry(name = "芦笋", aliases = listOf("绿芦笋", "白芦笋", "石刁柏"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🎋", storageTip = "切掉根部 1 厘米，用湿纸巾包根直立冷藏约 4 天"),
        VegetableCatalogEntry(name = "玉米", aliases = listOf("甜玉米", "糯玉米", "水果玉米", "玉米棒", "苞米", "包谷", "苞谷", "玉米粒", "甜玉米粒"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 4, emoji = "🌽", storageTip = "保留内层玉米叶放冰箱冷藏约 4 天"),
        VegetableCatalogEntry(name = "冬瓜", aliases = listOf("切块冬瓜", "黑皮冬瓜", "白皮冬瓜", "小冬瓜", "毛冬瓜", "节瓜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "块", defaultShelfLifeDays = 4, emoji = "🍈", storageTip = "切块冬瓜保鲜膜紧贴切面冷藏约 4 天，整颗可放 1 个月"),
        VegetableCatalogEntry(name = "竹笋", aliases = listOf("春笋", "冬笋", "雷笋", "鲜笋", "毛笋", "笋尖", "鞭笋", "鲜竹笋", "笋"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🎋", storageTip = "带壳用湿报纸包裹冷藏约 5 天，去壳后焯水浸泡可多存几天"),
        VegetableCatalogEntry(name = "茭白", aliases = listOf("高笋", "菰笋", "茭笋"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "根", defaultShelfLifeDays = 5, emoji = "🎋", storageTip = "带壳装保鲜袋冷藏约 5 天，去皮后尽快炒食"),
        VegetableCatalogEntry(name = "黄花菜", aliases = listOf("鲜黄花菜", "金针菜"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "盒", defaultShelfLifeDays = 2, emoji = "🌼", storageTip = "鲜黄花菜易腐，需充分焯水浸泡后再烹调，冷藏不超过 2 天"),
        VegetableCatalogEntry(name = "折耳根", aliases = listOf("鱼腥草", "侧耳根", "猪鼻拱"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🌿", storageTip = "湿纸包裹装保鲜袋冷藏约 4 天"),
        VegetableCatalogEntry(name = "洋姜", aliases = listOf("鬼子姜", "菊芋"), category = IngredientCategory.FRUIT_VEG, defaultUnit = "个", defaultShelfLifeDays = 10, emoji = "🥔", storageTip = "干爽密封冷藏约 10 天", relatedNames = listOf("苤蓝", "球茎甘蓝", "芥菜头")),
        VegetableCatalogEntry(name = "香菇", aliases = listOf("鲜香菇", "花菇", "冬菇", "香蕈", "干香菇"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 4, emoji = "🍄", storageTip = "怕闷湿，擦干水汽用纸袋或敞口保鲜袋冷藏约 4 天"),
        VegetableCatalogEntry(name = "金针菇", aliases = listOf("鲜金针菇", "金菇", "冬菇丝"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🍄", storageTip = "未拆封冷藏约 4 天，拆封后尽快吃完"),
        VegetableCatalogEntry(name = "平菇", aliases = listOf("凤尾菇", "侧耳", "冻菌", "秀珍菇", "姬菇", "灰平菇", "白平菇"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🍄", storageTip = "含水量高易发粘，纸袋透气冷藏约 3 天"),
        VegetableCatalogEntry(name = "口蘑", aliases = listOf("白蘑菇", "双孢菇", "洋蘑菇", "褐蘑菇", "蘑菇", "鲜蘑"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 4, emoji = "🍄", storageTip = "勿密封闷水，纸巾垫底冷藏约 4 天"),
        VegetableCatalogEntry(name = "杏鲍菇", aliases = listOf("刺芹侧耳", "雪茸菇"), category = IngredientCategory.MUSHROOM, defaultUnit = "根", defaultShelfLifeDays = 6, emoji = "🍄", storageTip = "菌菇里较耐放，保持干燥纸袋冷藏约 6 天", relatedNames = listOf("鸡腿菇")),
        VegetableCatalogEntry(name = "鸡腿菇", aliases = listOf("毛头鬼伞"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 4, emoji = "🍄", storageTip = "擦干纸袋透气冷藏约 4 天", relatedNames = listOf("杏鲍菇")),
        VegetableCatalogEntry(name = "海鲜菇", aliases = listOf("蟹味菇", "白玉菇", "真姬菇", "斑玉蕈", "鸿喜菇", "玉蕈"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 5, emoji = "🍄", storageTip = "原盒未拆封冷藏约 5 天，拆后 2 天内吃完"),
        VegetableCatalogEntry(name = "茶树菇", aliases = listOf("鲜茶树菇", "茶薪菇", "杨树菇"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 4, emoji = "🍄", storageTip = "保持干爽透气冷藏约 4 天"),
        VegetableCatalogEntry(name = "滑子菇", aliases = listOf("珍珠菇", "滑菇", "光帽鳞伞"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🍄", storageTip = "鲜菌含水量高，冷藏约 3 天内烹调", relatedNames = listOf("草菇", "鹿茸菇", "鲜鹿茸菇", "猴头菇", "竹荪")),
        VegetableCatalogEntry(name = "木耳", aliases = listOf("黑木耳", "鲜木耳", "云耳", "秋木耳", "毛木耳", "泡发木耳"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🍄", storageTip = "鲜木耳冷藏不超过 3 天，泡发木耳请当天吃完勿隔夜"),
        VegetableCatalogEntry(name = "银耳", aliases = listOf("鲜银耳", "白木耳", "雪耳"), category = IngredientCategory.MUSHROOM, defaultUnit = "朵", defaultShelfLifeDays = 4, emoji = "🍄", storageTip = "鲜银耳冷藏约 4 天，干银耳可长期常温防潮存放"),
        VegetableCatalogEntry(name = "嫩豆腐", aliases = listOf("内酯豆腐", "南豆腐", "绢豆腐", "水豆腐", "软豆腐", "石膏豆腐"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🧈", storageTip = "盒装冷藏约 3 天，开封后浸清水每日换水", relatedNames = listOf("老豆腐")),
        VegetableCatalogEntry(name = "老豆腐", aliases = listOf("北豆腐", "卤水豆腐", "韧豆腐", "板豆腐", "豆腐", "白豆腐", "家常豆腐", "水豆腐块"), category = IngredientCategory.MUSHROOM, defaultUnit = "块", defaultShelfLifeDays = 4, emoji = "🧈", storageTip = "浸泡在清水中加盖冷藏约 4 天", relatedNames = listOf("嫩豆腐")),
        VegetableCatalogEntry(name = "日本豆腐", aliases = listOf("玉子豆腐", "鸡蛋豆腐"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 5, emoji = "🧈", storageTip = "未拆封按包装日期冷藏约 5~7 天", relatedNames = listOf("嫩豆腐")),
        VegetableCatalogEntry(name = "冻豆腐", aliases = listOf("冰豆腐"), category = IngredientCategory.MUSHROOM, defaultUnit = "块", defaultShelfLifeDays = 5, emoji = "🧈", storageTip = "冷藏约 5 天，冷冻可长期保存", relatedNames = listOf("老豆腐")),
        VegetableCatalogEntry(name = "豆干", aliases = listOf("香干", "五香豆干", "白豆干", "熏干", "茶干", "攸县香干", "豆腐干"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🧈", storageTip = "密封冷藏约 4 天，表面发粘请勿食用", relatedNames = listOf("千张", "素鸡")),
        VegetableCatalogEntry(name = "千张", aliases = listOf("百叶", "干豆腐", "豆腐皮", "豆腐衣", "云丝", "素百叶", "千张丝", "百叶结"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🧈", storageTip = "沥干水分密封冷藏约 4 天", relatedNames = listOf("豆干")),
        VegetableCatalogEntry(name = "腐竹", aliases = listOf("鲜腐竹", "豆腐竹", "枝竹", "腐皮", "油豆皮"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🧈", storageTip = "鲜腐竹冷藏约 3~4 天，干腐竹常温密封久存"),
        VegetableCatalogEntry(name = "油豆腐", aliases = listOf("豆腐泡", "豆泡", "油泡", "豆腐果", "兰花干"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 4, emoji = "🧈", storageTip = "密封冷藏约 4 天"),
        VegetableCatalogEntry(name = "素鸡", aliases = listOf("素肠", "豆卷"), category = IngredientCategory.MUSHROOM, defaultUnit = "根", defaultShelfLifeDays = 4, emoji = "🧈", storageTip = "密封冷藏约 4 天", relatedNames = listOf("豆干")),
        VegetableCatalogEntry(name = "魔芋", aliases = listOf("魔芋丝", "魔芋结", "魔芋豆腐", "蒟蒻"), category = IngredientCategory.MUSHROOM, defaultUnit = "盒", defaultShelfLifeDays = 7, emoji = "🧊", storageTip = "带原液密封冷藏约 7 天"),
        VegetableCatalogEntry(name = "面筋", aliases = listOf("油面筋", "烤麸", "水面筋", "生面筋"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 5, emoji = "🥖", storageTip = "干燥密封冷藏约 5 天"),
        VegetableCatalogEntry(name = "豆芽", aliases = listOf("绿豆芽", "黄豆芽", "银芽", "黑豆芽", "豆芽菜"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 3, emoji = "🌱", storageTip = "极易变质发酸，建议 2~3 天内吃完"),
        VegetableCatalogEntry(name = "年糕", aliases = listOf("水磨年糕", "宁波年糕", "韩式年糕", "年糕片", "年糕条"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 7, emoji = "🍡", storageTip = "未拆封冷藏约 7 天，开封后泡冷水冷藏勤换水"),
        VegetableCatalogEntry(name = "粉条", aliases = listOf("红薯粉", "粉丝", "宽粉", "土豆粉", "龙口粉丝", "水晶粉", "魔芋粉", "米线", "河粉", "湿米粉"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 7, emoji = "🍜", storageTip = "湿粉条冷藏约 5~7 天，干粉条常温防潮可长期存"),
        VegetableCatalogEntry(name = "海带", aliases = listOf("鲜海带", "海带结", "海带丝", "昆布"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 5, emoji = "🥬", storageTip = "鲜海带/泡发海带密封冷藏约 4~5 天"),
        VegetableCatalogEntry(name = "紫菜", aliases = listOf("头水紫菜", "免洗紫菜", "坛紫菜"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 30, emoji = "🥬", storageTip = "防潮密封避光冷藏或阴凉常温存放", relatedNames = listOf("海苔")),
        VegetableCatalogEntry(name = "裙带菜", aliases = listOf("鲜裙带菜", "盐渍裙带菜"), category = IngredientCategory.MUSHROOM, defaultUnit = "袋", defaultShelfLifeDays = 7, emoji = "🥬", storageTip = "密封冷藏约 7 天", relatedNames = listOf("海带")),
        VegetableCatalogEntry(name = "土豆", aliases = listOf("马铃薯", "洋芋", "地蛋", "山药蛋", "荷兰土豆", "小土豆", "黄心土豆", "红皮土豆"), category = IngredientCategory.ROOT_VEG, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🥔", storageTip = "冰箱冷藏约 14 天；更推荐阴凉通风避光常温防发芽"),
        VegetableCatalogEntry(name = "胡萝卜", aliases = listOf("红萝卜", "甘荀", "番萝卜", "水果胡萝卜", "小胡萝卜"), category = IngredientCategory.ROOT_VEG, defaultUnit = "根", defaultShelfLifeDays = 14, emoji = "🥕", storageTip = "切掉顶部绿叶装保鲜袋冷藏，可保鲜 2~3 周"),
        VegetableCatalogEntry(name = "白萝卜", aliases = listOf("萝卜", "大白萝卜", "象牙白萝卜", "水萝卜"), category = IngredientCategory.ROOT_VEG, defaultUnit = "根", defaultShelfLifeDays = 14, emoji = "🥕", storageTip = "去叶后保鲜膜裹紧放冷藏，约 14 天不糠心", relatedNames = listOf("青萝卜", "心里美")),
        VegetableCatalogEntry(name = "青萝卜", aliases = listOf("水果萝卜", "心里美", "潍县萝卜", "绿萝卜", "红心萝卜", "樱桃萝卜", "沙窝萝卜"), category = IngredientCategory.ROOT_VEG, defaultUnit = "根", defaultShelfLifeDays = 12, emoji = "🥕", storageTip = "保鲜膜紧裹放蔬果格冷藏约 12 天", relatedNames = listOf("白萝卜")),
        VegetableCatalogEntry(name = "莲藕", aliases = listOf("藕", "鲜藕", "粉藕", "脆藕", "九孔藕", "七孔藕", "洪湖莲藕", "藕带", "藕尖"), category = IngredientCategory.ROOT_VEG, defaultUnit = "节", defaultShelfLifeDays = 7, emoji = "🥔", storageTip = "带泥或保鲜膜包紧冷藏约 7 天，切开可泡清水换水"),
        VegetableCatalogEntry(name = "山药", aliases = listOf("铁棍山药", "淮山", "怀山药", "麻山药", "菜山药", "水山药", "山药豆"), category = IngredientCategory.ROOT_VEG, defaultUnit = "根", defaultShelfLifeDays = 10, emoji = "🥔", storageTip = "擦干包报纸放阴凉处或冰箱蔬果格约 10 天"),
        VegetableCatalogEntry(name = "莴笋", aliases = listOf("莴苣", "青笋", "香笋", "莴苣笋", "春菜笋"), category = IngredientCategory.ROOT_VEG, defaultUnit = "根", defaultShelfLifeDays = 7, emoji = "🥬", storageTip = "叶茎分开（叶子 2 天内吃），茎部保鲜膜包裹冷藏约 7 天"),
        VegetableCatalogEntry(name = "洋葱", aliases = listOf("紫洋葱", "黄洋葱", "白洋葱", "圆葱", "葱头", "紫皮洋葱", "甜洋葱"), category = IngredientCategory.ROOT_VEG, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🧅", storageTip = "完整洋葱宜通风干燥常温存放；切开后密封冷藏 4 天"),
        VegetableCatalogEntry(name = "红薯", aliases = listOf("地瓜", "番薯", "白薯", "山芋", "蜜薯", "烟薯", "烟薯25", "红心红薯", "黄心红薯", "板栗红薯", "苕"), category = IngredientCategory.ROOT_VEG, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🍠", storageTip = "更适合阴凉干燥常温存放（勿低温受冻硬心），约 14 天", relatedNames = listOf("紫薯")),
        VegetableCatalogEntry(name = "紫薯", aliases = listOf("紫心红薯", "黑薯", "紫地瓜"), category = IngredientCategory.ROOT_VEG, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🍠", storageTip = "阴凉通风常温约 14 天，切开后冷藏 3 天", relatedNames = listOf("红薯")),
        VegetableCatalogEntry(name = "南瓜", aliases = listOf("贝贝南瓜", "老南瓜", "板栗南瓜", "蜜本南瓜", "金瓜", "倭瓜", "甜南瓜", "贵族南瓜"), category = IngredientCategory.ROOT_VEG, defaultUnit = "个", defaultShelfLifeDays = 21, emoji = "🎃", storageTip = "整颗阴凉常温可放 3 周以上；切开去瓤冷藏 2~3 天吃完"),
        VegetableCatalogEntry(name = "芋头", aliases = listOf("芋艿", "荔浦芋头", "毛芋头", "小芋头", "槟榔芋", "香芋", "红芽芋"), category = IngredientCategory.ROOT_VEG, defaultUnit = "个", defaultShelfLifeDays = 10, emoji = "🥔", storageTip = "干燥通风或纸袋冷藏约 10 天"),
        VegetableCatalogEntry(name = "荸荠", aliases = listOf("马蹄", "地栗", "乌芋", "鲜马蹄"), category = IngredientCategory.ROOT_VEG, defaultUnit = "袋", defaultShelfLifeDays = 10, emoji = "🌰", storageTip = "带泥不洗放阴凉或冰箱蔬果格约 10 天，去皮后泡水冷藏 2 天"),
        VegetableCatalogEntry(name = "百合", aliases = listOf("鲜百合", "兰州百合", "食用百合"), category = IngredientCategory.ROOT_VEG, defaultUnit = "头", defaultShelfLifeDays = 7, emoji = "🌸", storageTip = "密封保鲜袋冷藏约 7 天，避免沾水发黑"),
        VegetableCatalogEntry(name = "茨菇", aliases = listOf("慈姑"), category = IngredientCategory.ROOT_VEG, defaultUnit = "袋", defaultShelfLifeDays = 7, emoji = "🌰", storageTip = "原袋透气冷藏约 7 天", relatedNames = listOf("莲子", "菱角")),
        VegetableCatalogEntry(name = "板栗", aliases = listOf("栗子", "板栗仁", "鲜板栗", "迁西板栗"), category = IngredientCategory.ROOT_VEG, defaultUnit = "袋", defaultShelfLifeDays = 10, emoji = "🌰", storageTip = "生板栗透气冷藏约 10 天，去壳板栗仁冷藏 3 天或冷冻"),
        VegetableCatalogEntry(name = "小葱", aliases = listOf("香葱", "青葱", "葱花", "细葱", "火葱", "四季葱"), category = IngredientCategory.AROMATICS, defaultUnit = "把", defaultShelfLifeDays = 4, emoji = "🧅", storageTip = "擦干切段放保鲜盒垫纸冷藏约 4 天，可冷冻长期存", relatedNames = listOf("大葱")),
        VegetableCatalogEntry(name = "大葱", aliases = listOf("章丘大葱", "京葱", "山东大葱", "葱白", "长葱"), category = IngredientCategory.AROMATICS, defaultUnit = "根", defaultShelfLifeDays = 7, emoji = "🧅", storageTip = "报纸包裹放冷藏或阴凉处约 7 天", relatedNames = listOf("小葱")),
        VegetableCatalogEntry(name = "红葱头", aliases = listOf("干葱", "小红葱", "分葱"), category = IngredientCategory.AROMATICS, defaultUnit = "袋", defaultShelfLifeDays = 14, emoji = "🧅", storageTip = "通风干燥常温或冷藏约 14 天", relatedNames = listOf("洋葱")),
        VegetableCatalogEntry(name = "生姜", aliases = listOf("老姜", "嫩姜", "子姜", "仔姜", "小黄姜", "姜", "姜块", "黄姜"), category = IngredientCategory.AROMATICS, defaultUnit = "块", defaultShelfLifeDays = 14, emoji = "🫚", storageTip = "擦干用厨房纸包裹放冷藏约 14 天"),
        VegetableCatalogEntry(name = "大蒜", aliases = listOf("紫皮大蒜", "独头蒜", "蒜", "蒜头", "蒜瓣", "新蒜", "白皮蒜"), category = IngredientCategory.AROMATICS, defaultUnit = "头", defaultShelfLifeDays = 21, emoji = "🧄", storageTip = "干燥通风常温最耐放，约 21 天"),
        VegetableCatalogEntry(name = "小米辣", aliases = listOf("朝天椒", "指天椒", "红辣椒", "鲜辣椒", "美人椒", "红尖椒", "泡椒", "野山椒"), category = IngredientCategory.AROMATICS, defaultUnit = "袋", defaultShelfLifeDays = 7, emoji = "🌶️", storageTip = "擦干装保鲜盒冷藏约 7 天，冷冻可存数月", relatedNames = listOf("青椒")),
        VegetableCatalogEntry(name = "酸菜", aliases = listOf("东北酸菜", "老坛酸菜", "酸菜鱼酸菜", "泡菜"), category = IngredientCategory.AROMATICS, defaultUnit = "袋", defaultShelfLifeDays = 14, emoji = "🫙", storageTip = "密封冷藏约 14 天，开封后 5 天内吃完", relatedNames = listOf("榨菜", "榨菜丝", "酸豆角", "萝卜干")),
        VegetableCatalogEntry(name = "雪菜", aliases = listOf("雪里蕻", "咸雪菜"), category = IngredientCategory.AROMATICS, defaultUnit = "袋", defaultShelfLifeDays = 14, emoji = "🫙", storageTip = "密封冷藏约 14 天，开封后 5 天内食用", relatedNames = listOf("酸菜")),
        VegetableCatalogEntry(name = "梅干菜", aliases = listOf("梅菜", "霉干菜", "绍兴梅干菜"), category = IngredientCategory.AROMATICS, defaultUnit = "袋", defaultShelfLifeDays = 30, emoji = "🫙", storageTip = "干燥密封阴凉或冷藏可长期存放"),
        VegetableCatalogEntry(name = "柠檬", aliases = listOf("黄柠檬", "青柠", "香水柠檬", "小青柠"), category = IngredientCategory.AROMATICS, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🍋", storageTip = "保鲜膜单个包紧放冷藏可存 2~3 周"),
        VegetableCatalogEntry(name = "花生米", aliases = listOf("生花生", "鲜花生"), category = IngredientCategory.AROMATICS, defaultUnit = "袋", defaultShelfLifeDays = 14, emoji = "🥜", storageTip = "鲜花生冷藏约 5 天，干花生密封防潮冷藏", relatedNames = listOf("核桃仁", "松仁", "腰果", "白芝麻")),
        VegetableCatalogEntry(name = "鸡蛋", aliases = listOf("土鸡蛋", "柴鸡蛋", "草鸡蛋", "红皮鸡蛋", "白皮鸡蛋", "洋鸡蛋", "无菌蛋", "鲜鸡蛋"), category = IngredientCategory.PROTEIN, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🥚", storageTip = "大头朝上放冰箱冷藏蛋架，保鲜约 14~21 天"),
        VegetableCatalogEntry(name = "皮蛋", aliases = listOf("松花蛋", "变蛋", "灰包蛋"), category = IngredientCategory.PROTEIN, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🥚", storageTip = "阴凉通风或冰箱冷藏 14 天以上", relatedNames = listOf("咸鸭蛋")),
        VegetableCatalogEntry(name = "咸鸭蛋", aliases = listOf("鸭蛋", "鲜鸭蛋", "流油咸鸭蛋", "海鸭蛋"), category = IngredientCategory.PROTEIN, defaultUnit = "个", defaultShelfLifeDays = 14, emoji = "🥚", storageTip = "熟咸鸭蛋冷藏约 14 天以上", relatedNames = listOf("鸡蛋", "鹅蛋")),
        VegetableCatalogEntry(name = "鹌鹑蛋", aliases = listOf("鲜鹌鹑蛋", "卤鹌鹑蛋"), category = IngredientCategory.PROTEIN, defaultUnit = "盒", defaultShelfLifeDays = 14, emoji = "🥚", storageTip = "带壳冷藏约 14 天", relatedNames = listOf("鸡蛋")),
        VegetableCatalogEntry(name = "猪里脊", aliases = listOf("里脊肉", "瘦肉", "猪肉丝", "肉丝", "梅花肉", "前腿肉", "后腿肉", "猪瘦肉", "猪肉", "鲜猪肉", "猪肉片", "猪颈肉", "松板肉"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🥩", storageTip = "鲜猪肉冷藏保鲜约 2~3 天，久放请分装冷冻", relatedNames = listOf("五花肉", "排骨", "肉末")),
        VegetableCatalogEntry(name = "五花肉", aliases = listOf("三层肉", "带皮五花肉", "猪五花", "红烧肉块", "五花肉片"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🥓", storageTip = "鲜五花肉密封冷藏 2~3 天，久放请切条冷冻", relatedNames = listOf("猪里脊", "排骨")),
        VegetableCatalogEntry(name = "排骨", aliases = listOf("猪排骨", "小排", "肋排", "精排", "猪肋排", "脊骨", "筒骨", "大骨头", "仔排"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🍖", storageTip = "鲜排骨擦干血水密封冷藏 2~3 天，久放请冷冻", relatedNames = listOf("五花肉", "猪里脊")),
        VegetableCatalogEntry(name = "肉末", aliases = listOf("猪肉末", "肉馅", "猪肉馅", "肉糜", "牛肉末"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🥩", storageTip = "绞肉表面积大更易变质，冷藏不超过 2 天", relatedNames = listOf("肉丸", "丸子")),
        VegetableCatalogEntry(name = "猪蹄", aliases = listOf("猪脚", "猪手", "肘子", "蹄髈"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🍖", storageTip = "鲜猪蹄密封冷藏不超过 2 天，久存请焯水冷冻", relatedNames = listOf("排骨")),
        VegetableCatalogEntry(name = "猪肝", aliases = listOf("鲜猪肝", "粉肝"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🥩", storageTip = "动物肝脏极易变质，冷藏 1~2 天内务必烹调", relatedNames = listOf("猪肚", "猪腰", "猪心")),
        VegetableCatalogEntry(name = "肥肠", aliases = listOf("猪大肠", "大肠", "卤肥肠", "溜肥肠"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🥩", storageTip = "鲜肥肠处理干净冷藏不超过 2 天，熟卤肥肠 3 天内吃完", relatedNames = listOf("猪肚")),
        VegetableCatalogEntry(name = "腊肉", aliases = listOf("咸肉", "烟熏腊肉", "川味腊肉", "湘西腊肉", "火腿", "金华火腿"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 14, emoji = "🥓", storageTip = "腌腊肉类密封冷藏约 14 天，久放可冷冻", relatedNames = listOf("腊肠", "培根")),
        VegetableCatalogEntry(name = "腊肠", aliases = listOf("广式腊肠", "川味香肠", "香肠", "风干肠", "中式香肠"), category = IngredientCategory.PROTEIN, defaultUnit = "根", defaultShelfLifeDays = 14, emoji = "🌭", storageTip = "密封冷藏约 14 天，久放建议冷冻", relatedNames = listOf("腊肉", "烤肠")),
        VegetableCatalogEntry(name = "培根", aliases = listOf("烟熏培根", "五花培根"), category = IngredientCategory.PROTEIN, defaultUnit = "袋", defaultShelfLifeDays = 7, emoji = "🥓", storageTip = "未拆封按保质期冷藏，拆封后 3~4 天内吃完", relatedNames = listOf("火腿", "腊肉")),
        VegetableCatalogEntry(name = "午餐肉", aliases = listOf("火腿肠", "烤肠", "肉肠", "方腿", "脆皮肠", "台湾烤肠"), category = IngredientCategory.PROTEIN, defaultUnit = "盒", defaultShelfLifeDays = 7, emoji = "🥫", storageTip = "开封后保鲜膜封紧冷藏 3~4 天吃完", relatedNames = listOf("培根")),
        VegetableCatalogEntry(name = "牛肉", aliases = listOf("鲜牛肉", "牛里脊", "吊龙", "牛肉片", "牛肉丝", "牛柳", "雪花牛肉", "牛排", "肥牛", "肥牛卷"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🥩", storageTip = "鲜切牛肉密封冷藏约 3 天，肥牛卷建议冷冻", relatedNames = listOf("牛腩")),
        VegetableCatalogEntry(name = "牛腩", aliases = listOf("牛腱", "牛腱子", "牛肋条", "牛尾", "牛骨", "筋头巴脑"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 4, emoji = "🥩", storageTip = "整块鲜牛肉密封冷藏约 3~4 天", relatedNames = listOf("牛肉")),
        VegetableCatalogEntry(name = "羊肉", aliases = listOf("羊肉片", "羊肉卷", "羊排", "羊腿肉", "羊蝎子", "羔羊肉"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🍖", storageTip = "鲜羊肉冷藏 2~3 天，羊肉卷请冷冻保存"),
        VegetableCatalogEntry(name = "鸡腿肉", aliases = listOf("鸡腿", "琵琶腿", "鸡全腿", "鸡边腿", "手枪腿", "鸡块", "整鸡", "三黄鸡", "土鸡", "乌鸡", "鸡肉"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🍗", storageTip = "禽肉冷藏约 2~3 天内烹调", relatedNames = listOf("鸡胸肉", "鸡翅")),
        VegetableCatalogEntry(name = "鸡胸肉", aliases = listOf("鸡脯肉", "鸡大胸", "鸡小胸", "鸡柳", "鸡肉丝"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🍗", storageTip = "密封冷藏约 2~3 天，可提前腌好分装冷冻", relatedNames = listOf("鸡腿肉")),
        VegetableCatalogEntry(name = "鸡翅", aliases = listOf("鸡中翅", "鸡翅中", "鸡翅根", "翅尖"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🍗", storageTip = "鲜鸡翅冷藏 2~3 天，久存请冷冻", relatedNames = listOf("鸡腿肉", "鸡爪")),
        VegetableCatalogEntry(name = "鸡爪", aliases = listOf("凤爪", "鸡脚"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🍗", storageTip = "鲜鸡爪冷藏 1~2 天，久存请冷冻", relatedNames = listOf("鸡胗", "鸡心")),
        VegetableCatalogEntry(name = "鸭肉", aliases = listOf("鸭腿", "鸭胸", "鸭翅", "鸭掌", "老鸭"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 3, emoji = "🦆", storageTip = "鲜鸭肉冷藏约 2~3 天", relatedNames = listOf("鹅肉")),
        VegetableCatalogEntry(name = "鸭血", aliases = listOf("鲜鸭血", "盒装鸭血"), category = IngredientCategory.PROTEIN, defaultUnit = "盒", defaultShelfLifeDays = 3, emoji = "🩸", storageTip = "盒装鸭血冷藏约 3 天，开封后当天吃完", relatedNames = listOf("猪血", "毛血旺")),
        VegetableCatalogEntry(name = "鲜虾仁", aliases = listOf("虾仁", "青虾仁", "黑虎虾仁", "滑虾仁", "虾滑"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🍤", storageTip = "海鲜极易变质，冷藏不超过 2 天，建议尽早烹调", relatedNames = listOf("大虾")),
        VegetableCatalogEntry(name = "大虾", aliases = listOf("基围虾", "明虾", "海虾", "白虾", "南美白对虾", "对虾", "罗氏虾", "黑虎虾", "河虾", "虾", "鲜虾"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🦐", storageTip = "鲜虾冷藏 1~2 天最佳，久存请带水加盖冷冻", relatedNames = listOf("鲜虾仁", "皮皮虾")),
        VegetableCatalogEntry(name = "小龙虾", aliases = listOf("麻辣小龙虾", "虾尾", "小龙虾尾"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🦞", storageTip = "活小龙虾冷藏 1~2 天尽快烹调，熟虾尾冷藏 2 天内吃完", relatedNames = listOf("大虾")),
        VegetableCatalogEntry(name = "鲈鱼", aliases = listOf("海鲈鱼", "淡水鲈鱼", "鳜鱼", "桂鱼", "多宝鱼", "石斑鱼", "鲳鱼", "草鱼", "鲤鱼", "黑鱼", "黑鱼片", "鱼头", "鱼肉", "鱼"), category = IngredientCategory.PROTEIN, defaultUnit = "条", defaultShelfLifeDays = 2, emoji = "🐟", storageTip = "鲜鱼处理干净擦干水分冷藏 1~2 天内清蒸或炖汤最佳", relatedNames = listOf("鲫鱼", "带鱼", "巴沙鱼")),
        VegetableCatalogEntry(name = "鲫鱼", aliases = listOf("野生鲫鱼", "小鲫鱼"), category = IngredientCategory.PROTEIN, defaultUnit = "条", defaultShelfLifeDays = 2, emoji = "🐟", storageTip = "鲜鲫鱼冷藏 1~2 天内炖汤最鲜美", relatedNames = listOf("鲈鱼", "草鱼")),
        VegetableCatalogEntry(name = "带鱼", aliases = listOf("刀鱼", "带鱼段"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🐟", storageTip = "海鱼冷藏不超过 2 天，久存请分装冷冻", relatedNames = listOf("黄花鱼", "小黄鱼", "大黄鱼", "秋刀鱼", "鲅鱼", "鳗鱼")),
        VegetableCatalogEntry(name = "巴沙鱼", aliases = listOf("巴沙鱼柳", "龙利鱼", "龙利鱼柳", "鱼柳", "鱼片"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🐟", storageTip = "冷藏解冻后 1~2 天内吃完", relatedNames = listOf("鲈鱼", "鳕鱼")),
        VegetableCatalogEntry(name = "三文鱼", aliases = listOf("三文鱼腩", "三文鱼排", "大西洋鲑"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🍣", storageTip = "生食级需 24 小时内食用，煎烤用冷藏不超过 2 天", relatedNames = listOf("金枪鱼", "鳕鱼")),
        VegetableCatalogEntry(name = "鳕鱼", aliases = listOf("银鳕鱼", "真鳕鱼", "鳕鱼排"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🐟", storageTip = "解冻后擦干水分冷藏 1~2 天内煎蒸", relatedNames = listOf("巴沙鱼", "三文鱼")),
        VegetableCatalogEntry(name = "蛤蜊", aliases = listOf("花甲", "花蛤", "白蛤", "文蛤", "蛏子"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🦪", storageTip = "贝类吐沙后冷藏不超过 1~2 天，壳张开不闭请丢弃", relatedNames = listOf("海虹", "青口", "贻贝")),
        VegetableCatalogEntry(name = "生蚝", aliases = listOf("牡蛎", "海蛎子", "乳山生蚝", "生蚝肉"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🦪", storageTip = "鲜活生蚝带壳冷藏 1~2 天，去壳蚝肉当天吃完", relatedNames = listOf("扇贝", "鲍鱼", "海参")),
        VegetableCatalogEntry(name = "扇贝", aliases = listOf("扇贝肉", "扇贝丁", "蒜蓉扇贝"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🦪", storageTip = "贝类极易变质，冷藏不超过 1~2 天", relatedNames = listOf("生蚝", "蛤蜊")),
        VegetableCatalogEntry(name = "鱿鱼", aliases = listOf("鲜鱿鱼", "鱿鱼须", "鱿鱼圈", "小管"), category = IngredientCategory.PROTEIN, defaultUnit = "份", defaultShelfLifeDays = 2, emoji = "🦑", storageTip = "鲜鱿鱼冷藏不超过 2 天，久存请分装冷冻", relatedNames = listOf("墨鱼", "墨鱼仔", "章鱼", "八爪鱼")),
        VegetableCatalogEntry(name = "螃蟹", aliases = listOf("大闸蟹", "梭子蟹", "青蟹", "母蟹", "公蟹", "河蟹", "海蟹"), category = IngredientCategory.PROTEIN, defaultUnit = "只", defaultShelfLifeDays = 2, emoji = "🦀", storageTip = "活蟹湿毛巾盖好放冷藏 1~2 天，死蟹切勿食用")
    )

    /** 常见超市/口语修饰前缀（剥离后仍可精准命中，如「新鲜有机上海青」->「上海青」） */
    private val noisePrefixes: List<String> = listOf(
        "无公害", "高品质", "纯天然", "新鲜", "有机", "生态", "农家", "本地", "精选", "特级",
        "精品", "散装", "盒装", "袋装", "带皮", "去皮", "洗净", "净菜", "高山", "水培", "现摘", "鲜活", "鲜嫩", "鲜"
    )

    // 预建 O(1) 静态索引表，杜绝按键输入期 O(N) 扫描
    private val entryByExactName: Map<String, VegetableCatalogEntry> = buildMap {
        for (entry in all) {
            put(entry.name, entry)
        }
    }

    private val entryBySynonym: Map<String, VegetableCatalogEntry> = buildMap {
        for (entry in all) {
            for (syn in entry.aliases) {
                if (!containsKey(syn)) put(syn, entry)
            }
        }
    }

    private val entryByRelated: Map<String, VegetableCatalogEntry> = buildMap {
        for (entry in all) {
            for (rel in entry.relatedNames) {
                if (!containsKey(rel)) put(rel, entry)
            }
        }
    }

    private val exactSearchSet: Set<String> = buildSet {
        for (entry in all) {
            addAll(entry.allSearchNames)
        }
    }

    private val parenRegex = Regex("""[（(][^）)]*[）)]""")

    /**
     * 规范化输入词（去空白、去括号说明、支持剥离多重修饰前缀，且保证剥离后不少于 2 字以防变单字误命中）
     */
    fun normalizeName(raw: String): String {
        var s = raw.trim()
        if (s.isEmpty()) return ""

        if (s.contains('(') || s.contains('（')) {
            s = parenRegex.replace(s, "")
        }
        if (s.any { it.isWhitespace() }) {
            s = s.filterNot { it.isWhitespace() }
        }

        var changed = true
        while (changed && s !in exactSearchSet) {
            changed = false
            for (prefix in noisePrefixes) {
                if (s.startsWith(prefix)) {
                    val candidate = s.removePrefix(prefix)
                    // 严禁剥离成单字（如「本地菜」->「菜」），至少保留 2 字
                    if (candidate.length >= 2) {
                        s = candidate
                        changed = true
                        break
                    }
                }
            }
        }
        return s
    }

    /**
     * 精确区分「同义词（可合并档案）」与「同类参考（仅套用保质期，保留用户原名）」
     */
    fun lookupDetailed(name: String): ShelfLifeLookupResult? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val normalized = normalizeName(trimmed)
        val queries = if (normalized.isEmpty() || normalized == trimmed) {
            listOf(trimmed)
        } else {
            listOf(trimmed, normalized)
        }

        // 1. O(1) 精确主名匹配
        for (q in queries) {
            entryByExactName[q]?.let { return ShelfLifeLookupResult(it, isCanonicalSynonym = true) }
        }
        // 2. O(1) 精确真同义词匹配
        for (q in queries) {
            entryBySynonym[q]?.let { return ShelfLifeLookupResult(it, isCanonicalSynonym = true) }
        }
        // 3. O(1) 精确同类参考词匹配（保留用户原名，仅参考保质期）
        for (q in queries) {
            entryByRelated[q]?.let { return ShelfLifeLookupResult(it, isCanonicalSynonym = false) }
        }

        // 4. 包含关系模糊匹配（禁止单字误命中）
        val effective = if (normalized.length >= 2) normalized else trimmed
        if (effective.length < 2) return null

        var bestEntry: VegetableCatalogEntry? = null
        var bestScore = Int.MIN_VALUE
        for (entry in all) {
            for (cand in entry.canonicalAndSynonyms) {
                if (cand.length < 2) continue
                val score = when {
                    effective.contains(cand) -> 60 + cand.length * 12 - (effective.length - cand.length)
                    cand.contains(effective) -> 25 + effective.length * 8 - (cand.length - effective.length)
                    else -> continue
                }
                if (score > bestScore) {
                    bestScore = score
                    bestEntry = entry
                }
            }
            for (cand in entry.relatedNames) {
                if (cand.length < 2) continue
                val score = when {
                    effective.contains(cand) -> 45 + cand.length * 10 - (effective.length - cand.length)
                    cand.contains(effective) -> 18 + effective.length * 6 - (cand.length - effective.length)
                    else -> continue
                }
                if (score > bestScore) {
                    bestScore = score
                    bestEntry = entry
                }
            }
        }
        return bestEntry?.let { ShelfLifeLookupResult(it, isCanonicalSynonym = false) }
    }

    /**
     * 快速查找蔬菜保质期条目
     */
    fun lookup(name: String): VegetableCatalogEntry? = lookupDetailed(name)?.entry

    /**
     * 判断两个食材名是否属于同一种标准食材（用于重复食材检测与同义词对齐，严格不含 relatedNames）
     */
    fun isSameCanonicalIngredient(lhs: String, rhs: String): Boolean {
        val a = normalizeName(lhs)
        val b = normalizeName(rhs)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a.equals(b, ignoreCase = true)) return true
        val resA = lookupDetailed(a)
        val resB = lookupDetailed(b)
        if (resA != null && resA.isCanonicalSynonym && resB != null && resB.isCanonicalSynonym) {
            return resA.entry.name == resB.entry.name
        }
        return false
    }

    /**
     * 跨全词库 + 全别称搜索（供买菜入库 / 菜谱选食材搜索框实时联想，严格防单字反向误命中）
     */
    fun search(query: String, limit: Int = 32): List<VegetableCatalogEntry> {
        val q = query.trim()
        if (q.isEmpty()) return all.take(limit)
        val norm = normalizeName(q)

        val scored = mutableListOf<Pair<VegetableCatalogEntry, Int>>()
        for (entry in all) {
            var best = 0
            when {
                entry.name == q || entry.name == norm -> best = 120
                q in entry.aliases || norm in entry.aliases -> best = 110
                q in entry.relatedNames || norm in entry.relatedNames -> best = 95
                entry.name.contains(q, ignoreCase = true) ||
                    (norm.isNotEmpty() && entry.name.contains(norm, ignoreCase = true)) -> best = 80
                entry.aliases.any { alias ->
                    alias.contains(q, ignoreCase = true) ||
                        (norm.isNotEmpty() && alias.contains(norm, ignoreCase = true)) ||
                        (norm.length >= 2 && alias.length >= 2 && norm.contains(alias))
                } -> best = 70
                entry.relatedNames.any { rel ->
                    rel.contains(q, ignoreCase = true) ||
                        (norm.isNotEmpty() && rel.contains(norm, ignoreCase = true))
                } -> best = 55
            }
            if (best > 0) {
                scored.add(entry to best)
            }
        }
        return scored
            .sortedWith(compareByDescending<Pair<VegetableCatalogEntry, Int>> { it.second }.thenBy { it.first.name })
            .take(limit)
            .map { it.first }
    }

    /**
     * 判断已有食材（如「西红柿」「小油菜」）是否命中用户输入的别称搜索词（如「番茄」「上海青」）
     * 严格只匹配主名 + 真同义词（绝不混入 relatedNames）
     */
    fun matches(ingredientName: String, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        if (ingredientName.contains(q, ignoreCase = true)) return true
        val norm = normalizeName(q)
        if (norm.isNotEmpty() && ingredientName.contains(norm, ignoreCase = true)) return true

        val entry = entryByExactName[ingredientName] ?: entryBySynonym[ingredientName]
        if (entry != null) {
            return entry.canonicalAndSynonyms.any { alias ->
                alias.contains(q, ignoreCase = true) ||
                    (norm.isNotEmpty() && alias.contains(norm, ignoreCase = true)) ||
                    (norm.length >= 2 && alias.length >= 2 && norm.contains(alias))
            }
        }
        return false
    }

    /**
     * 展开查询词为标准词与核心真同义词集合（供菜谱联想与搜索使用）
     */
    fun expandSearchTerms(query: String): Set<String> = expandedCanonicalTokens(query).toCollection(LinkedHashSet())

    /**
     * 展开单个查询词的等价别称列表（供菜谱联想库按权重检索，严格区分真同义词）
     */
    fun expandedCanonicalTokens(query: String): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val norm = normalizeName(q)
        val tokens = mutableListOf<String>()
        fun appendUnique(t: String) {
            if (t.isNotEmpty() && t !in tokens) tokens.add(t)
        }
        appendUnique(q)
        appendUnique(norm)

        val detailed = lookupDetailed(q)
        if (detailed != null && detailed.isCanonicalSynonym) {
            appendUnique(detailed.entry.name)
            for (syn in detailed.entry.aliases.take(4)) {
                if (syn.length >= 2) appendUnique(syn)
            }
        }
        return tokens
    }
}
