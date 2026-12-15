package com.home.dabingkitchenfresh.data

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import com.home.dabingkitchenfresh.model.ChefDishRecommendation
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

/**
 * 国内主流 OpenAI 兼容大模型一键预设（供商店版用户选填自备 Key）
 */
enum class OpenAiProviderPreset(
    val id: String,
    val displayName: String,
    val badge: String,
    val defaultBaseUrl: String,
    val defaultVisionModel: String,
    val defaultChatModel: String
) {
    ZHIPU(
        id = "zhipu",
        displayName = "智谱 BigModel",
        badge = "支持免费视觉",
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultVisionModel = "glm-4v-flash",
        defaultChatModel = "glm-4-flash"
    ),
    SILICONFLOW(
        id = "siliconflow",
        displayName = "硅基流动 SiliconFlow",
        badge = "开源视觉齐全",
        defaultBaseUrl = "https://api.siliconflow.cn/v1",
        defaultVisionModel = "Qwen/Qwen2.5-VL-7B-Instruct",
        defaultChatModel = "Qwen/Qwen2.5-7B-Instruct"
    ),
    DASHSCOPE(
        id = "dashscope",
        displayName = "通义千问 DashScope",
        badge = "阿里云直连",
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultVisionModel = "qwen-vl-plus",
        defaultChatModel = "qwen-plus"
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek（大厨现查）",
        badge = "查菜谱极快",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultVisionModel = "",
        defaultChatModel = "deepseek-chat"
    ),
    CUSTOM(
        id = "custom",
        displayName = "自定义 OpenAI 接口",
        badge = "任意兼容服务",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultVisionModel = "gpt-4o-mini",
        defaultChatModel = "gpt-4o-mini"
    );

    companion object {
        fun fromId(raw: String?): OpenAiProviderPreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ZHIPU
    }
}

/**
 * 商店版可选 OpenAI 兼容接口配置（严格仅存本机 SharedPreferences）
 */
@Immutable
data class OpenAiConfig(
    val presetId: String = OpenAiProviderPreset.ZHIPU.id,
    val baseUrl: String = OpenAiProviderPreset.ZHIPU.defaultBaseUrl,
    val apiKey: String = "",
    val visionModel: String = OpenAiProviderPreset.ZHIPU.defaultVisionModel,
    val chatModel: String = OpenAiProviderPreset.ZHIPU.defaultChatModel
) {
    val hasApiKey: Boolean
        get() = apiKey.filterNot { it.isWhitespace() }.isNotEmpty()

    val hasVisionCapability: Boolean
        get() = hasApiKey && visionModel.trim().isNotEmpty()

    val hasChatCapability: Boolean
        get() = hasApiKey && chatModel.trim().isNotEmpty()

    fun sanitized(): OpenAiConfig {
        val cleanedKey = GeminiKitchenService.sanitizeApiKey(apiKey)
        val cleanedUrl = baseUrl.trim().trimEnd('/')
        return copy(
            presetId = OpenAiProviderPreset.fromId(presetId).id,
            baseUrl = cleanedUrl,
            apiKey = cleanedKey,
            visionModel = visionModel.trim(),
            chatModel = chatModel.trim()
        )
    }
}

/**
 * OpenAI 兼容多模态识菜 & 大厨现查菜谱服务（专供商店版国内直连扩展）：
 * - 严格走 HTTPS `/chat/completions`，失败自动平滑回退本机免费离线识图；
 * - 复用 GeminiKitchenService 的菜谱 JSON 容错解析与压缩编码辅助方法，保持双版本行为一致。
 */
class OpenAiCompatibleKitchenService(
    private val geminiHelper: GeminiKitchenService,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(26, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        internal fun resolveChatCompletionsUrl(baseUrl: String): String {
            val trimmed = baseUrl.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            return if (trimmed.endsWith("/chat/completions", ignoreCase = true)) {
                trimmed
            } else {
                "$trimmed/chat/completions"
            }
        }

        internal fun extractAssistantContent(responseBody: String): String {
            val root = JSONObject(responseBody)
            val choices = root.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return ""
            val content = message.opt("content")
            return when (content) {
                is String -> content.trim()
                is JSONArray -> buildString {
                    for (i in 0 until content.length()) {
                        val part = content.optJSONObject(i) ?: continue
                        val text = part.optString("text", "")
                        if (text.isNotBlank()) append(text)
                    }
                }.trim()
                else -> ""
            }
        }
    }

    suspend fun recognizeVegetables(
        bitmap: Bitmap,
        config: OpenAiConfig,
        offlineFallback: OnDeviceVegetableRecognizer
    ): VegetableRecognitionResult = withContext(Dispatchers.IO) {
        val clean = config.sanitized()
        if (!clean.hasVisionCapability) {
            return@withContext offlineFallback.recognize(bitmap)
        }

        val url = resolveChatCompletionsUrl(clean.baseUrl)
        if (!url.startsWith("https://", ignoreCase = true)) {
            val local = offlineFallback.recognize(bitmap)
            return@withContext local.copy(
                fallbackNotice = "接口地址需使用 HTTPS，已自动使用本机离线识图"
            )
        }

        val jpegBase64 = geminiHelper.encodeDownscaledJpegBase64(bitmap, maxDimension = 640, quality = 74)
            ?: return@withContext offlineFallback.recognize(bitmap)

        val prompt = """
            你是中国家庭冰箱食材识别助手。请识别照片中最主要的新鲜蔬菜或食材，仅返回严格 JSON（不要加 markdown 围栏或多余解释）：
            {"primaryName":"最准确的简体中文菜名","estimatedQuantity":1,"confidence":0.9,"candidates":["主菜名","相近候选1","相近候选2","相近候选3"]}
        """.trimIndent()

        val userContent = JSONArray()
            .put(JSONObject().put("type", "text").put("text", prompt))
            .put(
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$jpegBase64"))
            )

        val payload = JSONObject().apply {
            put("model", clean.visionModel)
            put("temperature", 0.2)
            put("max_tokens", 256)
            put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", userContent)
                )
            )
        }

        return@withContext try {
            val rawText = executeChatCompletion(url, clean.apiKey, payload)
            val parsed = geminiHelper.parseJsonObjectLoose(rawText)
                ?: throw IOException("返回 JSON 格式暂无法解析")
            val primaryRaw = parsed.optString("primaryName", "").trim()
            if (primaryRaw.isEmpty()) throw IOException("未识别出食材名称")
            val canonicalPrimary = VegetableShelfLifeCatalog.lookup(primaryRaw)?.name ?: primaryRaw
            val qty = geminiHelper.extractFlexibleDouble(parsed, "estimatedQuantity", 1.0).coerceIn(0.5, 99.0)
            val conf = geminiHelper.extractFlexibleDouble(parsed, "confidence", 0.85).coerceIn(0.1, 1.0)
            val candidates = linkedSetOf(canonicalPrimary)
            val arr = parsed.optJSONArray("candidates")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val c = arr.optString(i, "").trim()
                    if (c.isNotEmpty()) {
                        candidates.add(VegetableShelfLifeCatalog.lookup(c)?.name ?: c)
                    }
                }
            }
            VegetableRecognitionResult(
                primaryName = canonicalPrimary,
                estimatedQuantity = qty,
                confidence = conf,
                candidates = candidates.take(6),
                engineLabel = "AI 识图 · ${clean.visionModel.substringAfterLast('/')}",
                fallbackNotice = null
            )
        } catch (e: Exception) {
            val local = offlineFallback.recognize(bitmap)
            local.copy(
                fallbackNotice = "云端识图失败（${friendlyError(e)}），已自动切回本机免费离线识图"
            )
        }
    }

    suspend fun generateChefDish(
        query: String,
        fridgeIngredientNames: List<String>,
        config: OpenAiConfig
    ): ChefDishRecommendation = withContext(Dispatchers.IO) {
        val clean = config.sanitized()
        if (!clean.hasChatCapability) {
            throw ChefDishAIException("尚未配置 OpenAI 兼容 API Key，可前往「设置 → 识菜与 AI 助手」填写后开启大厨现查")
        }
        val url = resolveChatCompletionsUrl(clean.baseUrl)
        if (!url.startsWith("https://", ignoreCase = true)) {
            throw ChefDishAIException("接口地址请使用安全的 HTTPS 协议（例如 https://open.bigmodel.cn/api/paas/v4）")
        }

        val fridgeHint = if (fridgeIngredientNames.isEmpty()) {
            ""
        } else {
            "\n参考：用户冰箱里现有食材（仅在本菜需要时优先用相同中文名）：${fridgeIngredientNames.take(24).joinToString("、")}。"
        }

        val prompt = """
            你是一位资深中餐家常菜大厨。请为「$query」生成一份家庭零失误、真实靠谱的简体中文菜谱，严格只返回一个 JSON 对象，不要包含任何 Markdown 代码块或额外解释：$fridgeHint
            JSON 字段要求：
            {
              "name": "标准菜名",
              "aliases": ["别名1"],
              "category": "从 快手素菜/荤素搭配/暖胃汤羹/主食拌饭/凉拌小菜 中严格选一项",
              "cookMinutes": 15,
              "servings": 2,
              "emoji": "🥘",
              "difficulty": "从 零失败/快手/家常/进阶 中选一项",
              "summary": "一句话亮点简介",
              "ingredients": [
                {"name": "主料名", "amount": 2, "unit": "个", "category": "绿叶菜/瓜果蔬菜/根茎薯芋/菌菇豆品/肉蛋禽鱼/葱姜蒜配菜", "emoji": "🍅", "isOptional": false, "isSeasoning": false},
                {"name": "生抽", "amount": 1, "unit": "勺", "category": "葱姜蒜配菜", "emoji": "🧂", "isOptional": false, "isSeasoning": true}
              ],
              "steps": ["步骤1（关键步骤含具体时长如 焯水 2 分钟 / 焖煮 10 分钟）", "步骤2"],
              "chefTips": "1~2 句最实用避坑秘诀"
            }
        """.trimIndent()

        val payload = JSONObject().apply {
            put("model", clean.chatModel)
            put("temperature", 0.4)
            put("max_tokens", 1600)
            put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", prompt)
                )
            )
        }

        try {
            val rawText = executeChatCompletion(url, clean.apiKey, payload)
            val obj = geminiHelper.parseJsonObjectLoose(rawText)
                ?: throw ChefDishAIException("AI 返回的菜谱格式暂无法解析，请重试或换个模型")
            geminiHelper.buildChefDishRecommendation(obj, fallbackQuery = query)
        } catch (e: ChefDishAIException) {
            throw e
        } catch (e: Exception) {
            throw ChefDishAIException(friendlyError(e))
        }
    }

    suspend fun testConnection(config: OpenAiConfig): GeminiConnectionTestResult = withContext(Dispatchers.IO) {
        val clean = config.sanitized()
        val testModel = clean.chatModel.ifBlank { clean.visionModel }
        if (!clean.hasApiKey) {
            return@withContext GeminiConnectionTestResult(
                success = false,
                latencyMs = 0,
                usedModel = testModel,
                summary = "请先填入 API Key"
            )
        }
        val url = resolveChatCompletionsUrl(clean.baseUrl)
        if (!url.startsWith("https://", ignoreCase = true)) {
            return@withContext GeminiConnectionTestResult(
                success = false,
                latencyMs = 0,
                usedModel = testModel,
                summary = "接口地址必须以 https:// 开头"
            )
        }
        if (testModel.isBlank()) {
            return@withContext GeminiConnectionTestResult(
                success = false,
                latencyMs = 0,
                usedModel = "",
                summary = "请至少填写一个模型名称（如 glm-4-flash）"
            )
        }

        val startMs = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("model", testModel)
            put("max_tokens", 16)
            put(
                "messages",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", "回复 OK")
                )
            )
        }

        try {
            executeChatCompletion(url, clean.apiKey, payload)
            val cost = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(1)
            GeminiConnectionTestResult(
                success = true,
                latencyMs = cost,
                usedModel = testModel,
                summary = "连接成功 · ${cost}ms",
                detail = "模型 $testModel 响应正常，已开启 AI 扩展能力"
            )
        } catch (e: Exception) {
            val cost = (System.currentTimeMillis() - startMs).toInt().coerceAtLeast(1)
            GeminiConnectionTestResult(
                success = false,
                latencyMs = cost,
                usedModel = testModel,
                summary = "连接失败：${friendlyError(e)}"
            )
        }
    }

    private fun executeChatCompletion(url: String, apiKey: String, payload: JSONObject): String {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(bodyStr).optJSONObject("error")?.optString("message", "").orEmpty().trim()
                }.getOrDefault("")
                val friendly = when (resp.code) {
                    401 -> "API Key 无效或已过期（HTTP 401）"
                    403 -> "无权限访问该模型（HTTP 403）"
                    404 -> "接口地址或模型名称不存在（HTTP 404）"
                    429 -> "请求过于频繁或额度不足（HTTP 429）"
                    else -> if (errMsg.isNotEmpty()) "HTTP ${resp.code}：${errMsg.take(64)}" else "服务返回异常（HTTP ${resp.code}）"
                }
                throw IOException(friendly)
            }
            val content = extractAssistantContent(bodyStr)
            if (content.isBlank()) throw IOException("模型返回内容为空")
            return content
        }
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is SocketTimeoutException -> "请求超时，请检查网络连接"
        is UnknownHostException, is ConnectException -> "无法连接接口地址，请核对 Base URL"
        is SSLException -> "HTTPS 证书校验失败"
        else -> e.message?.take(72) ?: "未知网络错误"
    }
}
