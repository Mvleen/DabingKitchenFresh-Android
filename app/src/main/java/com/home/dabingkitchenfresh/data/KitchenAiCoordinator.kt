package com.home.dabingkitchenfresh.data

import android.graphics.Bitmap
import com.home.dabingkitchenfresh.BuildConfig
import com.home.dabingkitchenfresh.model.ChefDishRecommendation
import com.home.dabingkitchenfresh.model.VisionSettings

/**
 * 统一 AI 能力路由门面：
 * - personal 自用版：100% 沿用现有 Gemini AI（Google AI Studio AQ. / AIza Key）；
 * - store 商店版：拍照识菜默认走免费本机离线视觉模型（TFLite），配置 OpenAI 兼容 Key 后自动解锁高精度云端识菜与 AI 大厨现查。
 */
class KitchenAiCoordinator(
    private val prefs: AppPrefs,
    private val geminiService: GeminiKitchenService,
    private val openAiService: OpenAiCompatibleKitchenService,
    private val onDeviceRecognizer: OnDeviceVegetableRecognizer
) {
    val isStoreEdition: Boolean
        get() = BuildConfig.IS_STORE_EDITION

    /** 返回当前生效的拍照识菜引擎徽章文案（供识别入口实时展示运行模式） */
    fun activeVisionBadge(visionSettings: VisionSettings, openAiConfig: OpenAiConfig = prefs.openAiConfig): String {
        return if (isStoreEdition) {
            if (openAiConfig.hasVisionCapability) "✨ AI 识图" else "📱 本机免费识图"
        } else {
            if (visionSettings.hasGeminiKey) "✨ Gemini AI" else "离线词库"
        }
    }

    /** 判断当前风味是否已配置可用的云端 AI 大厨查菜能力 */
    fun isChefAiReady(visionSettings: VisionSettings, openAiConfig: OpenAiConfig = prefs.openAiConfig): Boolean {
        return if (isStoreEdition) openAiConfig.hasChatCapability else visionSettings.hasGeminiKey
    }

    /**
     * 执行食材拍照识别：
     * - store 版：优先调用已配置的 OpenAI 兼容视觉模型（异常时内部自动回退端侧 TFLite），未配置 Key 时纯离线运行；
     * - personal 版：走 Gemini 视觉识别链路。
     */
    suspend fun recognizeVegetables(
        bitmap: Bitmap,
        visionSettings: VisionSettings
    ): VegetableRecognitionResult {
        return if (isStoreEdition) {
            val cfg = prefs.openAiConfig
            if (cfg.hasVisionCapability) {
                openAiService.recognizeVegetables(bitmap, cfg, onDeviceRecognizer)
            } else {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    onDeviceRecognizer.recognize(bitmap)
                }
            }
        } else {
            geminiService.recognizeVegetables(bitmap, visionSettings)
        }
    }

    /** 根据用户输入与冰箱现有食材生成 AI 菜谱方案（按风味路由至 OpenAI 兼容服务或 Gemini） */
    suspend fun generateChefDish(
        query: String,
        fridgeIngredientNames: List<String>,
        visionSettings: VisionSettings
    ): ChefDishRecommendation {
        return if (isStoreEdition) {
            openAiService.generateChefDish(query, fridgeIngredientNames, prefs.openAiConfig)
        } else {
            geminiService.generateChefDish(query, fridgeIngredientNames, visionSettings)
        }
    }

    /** 校验商店版 OpenAI 兼容接口连通性与 Key 有效性 */
    suspend fun testOpenAiConnection(config: OpenAiConfig): GeminiConnectionTestResult =
        openAiService.testConnection(config)

    /** 校验自用版 Gemini API Key 与模型可用性 */
    suspend fun testGeminiConnection(settings: VisionSettings): GeminiConnectionTestResult =
        geminiService.testConnection(settings)
}
