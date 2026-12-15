package com.home.dabingkitchenfresh.data

import android.graphics.Bitmap
import android.graphics.Color
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import kotlin.math.max
import kotlin.math.min

/**
 * 端侧离线蔬菜/食材识别器统一抽象：
 * - store 商店版注入 TensorFlow Lite MobileNetV2 量化模型 + HSV 色彩融合；
 * - personal 自用版保留轻量 HSV 兜底（主链路继续走 Gemini AI）。
 */
interface OnDeviceVegetableRecognizer {
    val engineDisplayName: String
    fun recognize(bitmap: Bitmap): VegetableRecognitionResult
}

/**
 * 图像中心主体区域 HSV 色彩分布摘要（用于区分绿叶菜/西红柿/茄子/胡萝卜/土豆/菌菇等中式常见食材）
 */
data class CenterColorProfile(
    val redRatio: Float,
    val orangeRatio: Float,
    val yellowRatio: Float,
    val greenRatio: Float,
    val darkGreenRatio: Float,
    val purpleRatio: Float,
    val whiteRatio: Float,
    val brownRatio: Float
)

/**
 * 端侧模型标签 + 中心区域 HSV 特征融合映射器（纯 Kotlin，支持 JVM 单元测试）
 */
object LocalVegetableMapper {

    /**
     * 结合端侧神经网络 Top-K 英文标签概率与图像中心色彩特征，
     * 映射至「大饼鲜厨记」153 种权威中国家庭食材词库。
     */
    fun mapToChineseIngredients(
        labelScores: List<Pair<String, Float>>,
        colorProfile: CenterColorProfile?,
        engineLabel: String
    ): VegetableRecognitionResult {
        val scoreMap = linkedMapOf<String, Float>()

        fun addScore(name: String, delta: Float) {
            if (delta <= 0f) return
            val canonical = VegetableShelfLifeCatalog.lookup(name)?.name ?: name
            scoreMap[canonical] = (scoreMap[canonical] ?: 0f) + delta
        }

        // 1. 端侧 ImageNet 分类标签语义映射（覆盖常见瓜果、叶菜、菌菇、根茎、肉蛋海鲜）
        for ((rawLabel, prob) in labelScores) {
            if (prob < 0.03f) continue
            val label = rawLabel.lowercase()
            when {
                label.contains("broccoli") -> {
                    addScore("西兰花", prob * 2.4f)
                    addScore("花菜", prob * 0.7f)
                    addScore("小油菜", prob * 0.3f)
                }
                label.contains("cauliflower") -> {
                    addScore("花菜", prob * 2.4f)
                    addScore("西兰花", prob * 0.6f)
                    addScore("大白菜", prob * 0.35f)
                }
                label.contains("head cabbage") || label.contains("cabbage") -> {
                    if (colorProfile != null && colorProfile.purpleRatio > 0.18f) {
                        addScore("紫甘蓝", prob * 2.3f)
                        addScore("圆白菜", prob * 0.8f)
                    } else {
                        addScore("圆白菜", prob * 2.0f)
                        addScore("大白菜", prob * 1.3f)
                        addScore("生菜", prob * 1.0f)
                        addScore("娃娃菜", prob * 0.9f)
                        addScore("小油菜", prob * 0.7f)
                    }
                }
                label.contains("cucumber") -> {
                    addScore("黄瓜", prob * 2.3f)
                    addScore("西葫芦", prob * 1.1f)
                    addScore("丝瓜", prob * 0.9f)
                    addScore("苦瓜", prob * 0.8f)
                }
                label.contains("zucchini") || label.contains("courgette") -> {
                    addScore("西葫芦", prob * 2.2f)
                    addScore("黄瓜", prob * 1.2f)
                    addScore("丝瓜", prob * 0.8f)
                    addScore("茄子", prob * 0.6f)
                }
                label.contains("bell pepper") -> {
                    if (colorProfile != null && colorProfile.redRatio > colorProfile.greenRatio * 1.15f && colorProfile.redRatio > 0.14f) {
                        addScore("西红柿", prob * 1.9f)
                        addScore("彩椒", prob * 1.8f)
                        addScore("青椒", prob * 0.9f)
                    } else if (colorProfile != null && colorProfile.yellowRatio > 0.18f) {
                        addScore("彩椒", prob * 2.1f)
                        addScore("青椒", prob * 1.0f)
                    } else {
                        addScore("青椒", prob * 2.3f)
                        addScore("彩椒", prob * 1.2f)
                        addScore("黄瓜", prob * 0.5f)
                    }
                }
                label.contains("mushroom") || label.contains("agaric") || label.contains("bolete") ||
                    label.contains("coral fungus") || label.contains("gyromitra") || label.contains("hen-of-the-woods") -> {
                    addScore("香菇", prob * 2.1f)
                    addScore("口蘑", prob * 1.5f)
                    addScore("平菇", prob * 1.3f)
                    addScore("杏鲍菇", prob * 1.2f)
                    addScore("金针菇", prob * 1.0f)
                }
                label.contains("butternut squash") || label.contains("acorn squash") || label.contains("spaghetti squash") -> {
                    addScore("南瓜", prob * 2.2f)
                    addScore("冬瓜", prob * 1.0f)
                    addScore("红薯", prob * 0.9f)
                    addScore("西葫芦", prob * 0.7f)
                }
                label.contains("corn") || label == "ear" -> {
                    addScore("玉米", prob * 2.5f)
                    addScore("胡萝卜", prob * 0.4f)
                }
                label.contains("mashed potato") || label.contains("potato") -> {
                    addScore("土豆", prob * 2.2f)
                    addScore("山药", prob * 0.8f)
                    addScore("芋头", prob * 0.7f)
                }
                label.contains("artichoke") || label.contains("cardoon") -> {
                    addScore("芹菜", prob * 1.6f)
                    addScore("蒜苔", prob * 1.2f)
                    addScore("芦笋", prob * 1.1f)
                    addScore("小油菜", prob * 1.0f)
                    addScore("菠菜", prob * 0.9f)
                }
                label.contains("pomegranate") || label.contains("strawberry") || label.contains("rose hip") -> {
                    addScore("西红柿", prob * 2.0f)
                    addScore("圣女果", prob * 1.5f)
                    addScore("彩椒", prob * 0.9f)
                }
                label.contains("granny smith") || label.contains("custard apple") -> {
                    if (colorProfile != null && colorProfile.redRatio > 0.16f) {
                        addScore("西红柿", prob * 1.7f)
                    } else {
                        addScore("青椒", prob * 1.3f)
                        addScore("佛手瓜", prob * 1.1f)
                        addScore("圆白菜", prob * 0.9f)
                    }
                }
                label.contains("orange") || label.contains("lemon") -> {
                    if (colorProfile != null && colorProfile.redRatio > 0.15f) {
                        addScore("西红柿", prob * 1.5f)
                    }
                    addScore("胡萝卜", prob * 1.3f)
                    addScore("南瓜", prob * 1.1f)
                    addScore("土豆", prob * 0.9f)
                    addScore("鸡蛋", prob * 0.8f)
                }
                label.contains("fig") -> {
                    if (colorProfile != null && colorProfile.purpleRatio > 0.10f) {
                        addScore("茄子", prob * 2.1f)
                        addScore("洋葱", prob * 1.2f)
                        addScore("紫甘蓝", prob * 1.0f)
                    } else {
                        addScore("洋葱", prob * 1.4f)
                        addScore("大蒜", prob * 1.1f)
                        addScore("土豆", prob * 0.9f)
                    }
                }
                label.contains("banana") -> {
                    addScore("玉米", prob * 1.2f)
                    addScore("生姜", prob * 1.1f)
                    addScore("红薯", prob * 0.8f)
                }
                label.contains("guacamole") || label.contains("rapeseed") -> {
                    addScore("小油菜", prob * 1.5f)
                    addScore("菠菜", prob * 1.4f)
                    addScore("生菜", prob * 1.2f)
                    addScore("油麦菜", prob * 1.0f)
                }
                label.contains("meat loaf") || label.contains("butcher shop") || label.contains("hotdog") -> {
                    addScore("猪里脊", prob * 1.7f)
                    addScore("五花肉", prob * 1.5f)
                    addScore("牛腩", prob * 1.3f)
                    addScore("鸡腿肉", prob * 1.1f)
                }
                label.contains("hen") || label.contains("cock") || label.contains("eggnog") -> {
                    addScore("鸡蛋", prob * 1.8f)
                    addScore("鸡腿肉", prob * 1.4f)
                    addScore("鸡胸肉", prob * 1.0f)
                }
                label.contains("lobster") || label.contains("crayfish") || label.contains("crab") || label.contains("oyster") -> {
                    addScore("鲜虾仁", prob * 1.9f)
                    addScore("基围虾", prob * 1.4f)
                    addScore("蛤蜊", prob * 1.0f)
                }
                label.contains("tench") || label.contains("salmon") || label.contains("barracouta") || label.contains("gar") -> {
                    addScore("鲈鱼", prob * 1.8f)
                    addScore("带鱼", prob * 1.2f)
                    addScore("鲜虾仁", prob * 0.8f)
                }
                label.contains("dough") || label.contains("bagel") || label.contains("french loaf") -> {
                    addScore("嫩豆腐", prob * 1.4f)
                    addScore("老豆腐", prob * 1.2f)
                    addScore("大蒜", prob * 1.1f)
                    addScore("鸡蛋", prob * 1.0f)
                    addScore("土豆", prob * 0.9f)
                }
            }
        }

        // 2. 融合中心区域 HSV 色彩特征（补足 ImageNet 缺失的西红柿、茄子、胡萝卜、土豆、绿叶菜、葱蒜）
        // 动态权重策略：神经网络已有高置信命中 (>= 0.65) 时降权至 0.42 仅作色相细分，未命中时满权 1.0 兜底
        if (colorProfile != null) {
            val hasStrongModelHit = (scoreMap.values.maxOrNull() ?: 0f) >= 0.65f
            val colorWeight = if (hasStrongModelHit) 0.42f else 1.0f

            if (colorProfile.greenRatio >= 0.22f) {
                addScore("小油菜", colorProfile.greenRatio * 1.15f * colorWeight)
                addScore("青椒", colorProfile.greenRatio * 1.05f * colorWeight)
                addScore("黄瓜", colorProfile.greenRatio * 0.95f * colorWeight)
                addScore("菠菜", colorProfile.darkGreenRatio * 1.25f * colorWeight)
                addScore("生菜", colorProfile.greenRatio * 0.85f * colorWeight)
                addScore("西兰花", colorProfile.darkGreenRatio * 1.0f * colorWeight)
            }
            if (colorProfile.redRatio >= 0.16f) {
                addScore("西红柿", colorProfile.redRatio * 1.75f * colorWeight)
                addScore("圣女果", colorProfile.redRatio * 1.25f * colorWeight)
                addScore("彩椒", colorProfile.redRatio * 1.10f * colorWeight)
                addScore("红薯", colorProfile.redRatio * 0.65f * colorWeight)
            }
            if (colorProfile.purpleRatio >= 0.12f) {
                addScore("茄子", colorProfile.purpleRatio * 1.95f * colorWeight)
                addScore("紫甘蓝", colorProfile.purpleRatio * 1.35f * colorWeight)
                addScore("洋葱", colorProfile.purpleRatio * 1.20f * colorWeight)
            }
            if (colorProfile.orangeRatio >= 0.16f) {
                addScore("胡萝卜", colorProfile.orangeRatio * 1.85f * colorWeight)
                addScore("南瓜", colorProfile.orangeRatio * 1.35f * colorWeight)
                addScore("红薯", colorProfile.orangeRatio * 1.10f * colorWeight)
            }
            if (colorProfile.yellowRatio >= 0.20f) {
                addScore("土豆", colorProfile.yellowRatio * 1.40f * colorWeight)
                addScore("玉米", colorProfile.yellowRatio * 1.20f * colorWeight)
                addScore("生姜", colorProfile.yellowRatio * 0.95f * colorWeight)
                addScore("鸡蛋", colorProfile.yellowRatio * 0.90f * colorWeight)
            }
            if (colorProfile.brownRatio >= 0.22f) {
                addScore("土豆", colorProfile.brownRatio * 1.45f * colorWeight)
                addScore("香菇", colorProfile.brownRatio * 1.15f * colorWeight)
                addScore("莲藕", colorProfile.brownRatio * 0.95f * colorWeight)
                addScore("山药", colorProfile.brownRatio * 0.90f * colorWeight)
            }
            if (colorProfile.whiteRatio >= 0.34f) {
                addScore("大蒜", colorProfile.whiteRatio * 1.10f * colorWeight)
                addScore("嫩豆腐", colorProfile.whiteRatio * 1.05f * colorWeight)
                addScore("花菜", colorProfile.whiteRatio * 1.00f * colorWeight)
                addScore("白萝卜", colorProfile.whiteRatio * 0.95f * colorWeight)
                addScore("鸡蛋", colorProfile.whiteRatio * 0.85f * colorWeight)
            }
        }

        val ranked = scoreMap.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .distinct()
            .take(6)

        val fallbackList = listOf("西红柿", "小油菜", "土豆", "青椒", "黄瓜", "鸡蛋")
        val finalCandidates = if (ranked.isEmpty()) fallbackList else ranked
        val primary = finalCandidates.first()
        // 融合得分按经验上界 1.8 归一化到 [0.25, 0.95]，避免离线启发式结果呈现虚假 100% 置信度
        val topScore = scoreMap[primary] ?: 0f
        val confidence = (topScore / 1.8f).coerceIn(0.25f, 0.95f).toDouble()

        val notice = if (ranked.isEmpty()) {
            "本机离线识图未检测到明显特征，可点选下方候选或直接搜词库（也可在设置中配置 OpenAI 兼容 Key 提升识别精度）"
        } else {
            null
        }

        return VegetableRecognitionResult(
            primaryName = primary,
            estimatedQuantity = 1.0,
            confidence = confidence,
            candidates = finalCandidates,
            engineLabel = engineLabel,
            fallbackNotice = notice
        )
    }

    /**
     * 快速采样中心 60% 区域（约 36×36 像素），计算主体 HSV 色彩占比（耗时 < 3ms）
     */
    fun analyzeCenterColorProfile(bitmap: Bitmap): CenterColorProfile {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) {
            return CenterColorProfile(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        }
        val startX = (w * 0.2f).toInt()
        val endX = max(startX + 1, (w * 0.8f).toInt())
        val startY = (h * 0.2f).toInt()
        val endY = max(startY + 1, (h * 0.8f).toInt())
        val stepX = max(1, (endX - startX) / 36)
        val stepY = max(1, (endY - startY) / 36)

        var total = 0
        var red = 0
        var orange = 0
        var yellow = 0
        var green = 0
        var darkGreen = 0
        var purple = 0
        var white = 0
        var brown = 0
        val hsv = FloatArray(3)

        // 仅采样中央 60% 区域（20%~80%），有效抑制厨房台面与桌布背景色干扰；优先判定低饱和高亮白色再细分色相
        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                val pixel = bitmap.getPixel(x, y)
                Color.colorToHSV(pixel, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val value = hsv[2]
                total += 1
                when {
                    sat < 0.16f && value > 0.72f -> white += 1
                    sat >= 0.24f && value >= 0.18f && (hue < 14f || hue >= 342f) -> red += 1
                    sat >= 0.28f && value >= 0.30f && hue in 14f..34f -> orange += 1
                    sat >= 0.22f && value >= 0.48f && hue in 34f..64f -> yellow += 1
                    sat >= 0.18f && value in 0.18f..0.64f && hue in 16f..48f -> brown += 1
                    sat >= 0.20f && value >= 0.16f && hue in 64f..165f -> {
                        green += 1
                        if (value < 0.48f) darkGreen += 1
                    }
                    sat >= 0.18f && value >= 0.12f && hue in 255f..342f -> purple += 1
                }
                x += stepX
            }
            y += stepY
        }

        val denom = max(1, total).toFloat()
        return CenterColorProfile(
            redRatio = red / denom,
            orangeRatio = orange / denom,
            yellowRatio = yellow / denom,
            greenRatio = green / denom,
            darkGreenRatio = darkGreen / denom,
            purpleRatio = purple / denom,
            whiteRatio = white / denom,
            brownRatio = brown / denom
        )
    }

    /** 中心正方形裁剪并缩放至指定尺寸，防止手拍长图被压扁影响神经网络精度 */
    fun centerCropScaledBitmap(source: Bitmap, targetSize: Int): Bitmap {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val xOff = (source.width - side) / 2
        val yOff = (source.height - side) / 2
        val cropped = if (source.width == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, xOff, yOff, side, side)
        }
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && cropped !== scaled) {
            cropped.recycle()
        }
        return scaled
    }
}
