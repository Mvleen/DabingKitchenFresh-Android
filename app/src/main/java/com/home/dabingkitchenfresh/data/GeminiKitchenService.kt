package com.home.dabingkitchenfresh.data

import android.graphics.Bitmap
import android.util.Base64
import com.home.dabingkitchenfresh.model.ChefDishRecommendation
import com.home.dabingkitchenfresh.model.ChefIngredientSpec
import com.home.dabingkitchenfresh.model.IngredientCategory
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.RecipeCategory
import com.home.dabingkitchenfresh.model.RecipeTheme
import com.home.dabingkitchenfresh.model.VegetableShelfLifeCatalog
import com.home.dabingkitchenfresh.model.VisionSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlin.coroutines.coroutineContext
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 拍照识菜返回结果（含主菜名、估算数量、相近候选与识别引擎来源）
 */
data class VegetableRecognitionResult(
    val primaryName: String,
    val estimatedQuantity: Double,
    val confidence: Double,
    val candidates: List<String>,
    val engineLabel: String,
    val fallbackNotice: String? = null
)

/**
 * 设置页「一键测试 Gemini 连通性」诊断结果
 */
data class GeminiConnectionTestResult(
    val success: Boolean,
    val latencyMs: Int,
    val usedModel: String,
    val summary: String,
    val detail: String? = null
)

/**
 * AI 大厨现查菜谱异常（携带面向用户的清晰中文提示）
 */
class ChefDishAIException(override val message: String) : Exception(message)

/**
 * Gemini Flash 厨房 AI 服务：
 * 1. 拍照识菜（`recognizeVegetables`）与连通性诊断（`testConnection`）；
 * 2. AI 大厨现查家常菜谱（`generateChefDish`）；
 *
 * 严格兼容 Google AI Studio 新版 `AQ.` Auth Key 与传统 `AIza` Key（通过 `x-goog-api-key` 请求头鉴权），
 * 采用 `v1beta` `generateContent`、多模型自动兜底链、最低思考延迟（3.8 用 low，其余用 minimal）与 20 秒超时保护。
 */
class GeminiKitchenService(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

        val supportedModels: List<Pair<String, String>> = listOf(
            "gemini-3.5-flash-lite" to "Gemini 3.5 Flash-Lite（推荐 · 免费极速）",
            "gemini-3.8-flash" to "Gemini 3.8 Flash（最新 · 免费高精度）",
            "gemini-3.6-flash" to "Gemini 3.6 Flash（高精度多模态）"
        )

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val FIRST_NUMBER_REGEX = Regex("""\d+(?:\.\d+)?""")

        /** 彻底清理粘贴 API Key 时混入的空格、换行与制表符 */
        fun sanitizeApiKey(raw: String): String =
            raw.filterNot { it.isWhitespace() }

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(22, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private class InternalGeminiError(
        val userFriendlyMessage: String,
        val rawDetail: String? = null,
        val isRetryableWithFallbackModel: Boolean
    ) : Exception(userFriendlyMessage)

    // MARK: - 1. 拍照识菜

    /**
     * 使用 Gemini Flash 视觉接口识别蔬菜/食材照片；
     * 未配置 Key 或所有模型均异常时平滑返回带中文诊断提示的兜底结果，避免打断入库流程。
     */
    suspend fun recognizeVegetables(
        bitmap: Bitmap,
        settings: VisionSettings
    ): VegetableRecognitionResult = withContext(Dispatchers.IO) {
        val cleanedKey = sanitizeApiKey(settings.geminiApiKey)
        if (cleanedKey.isEmpty()) {
            return@withContext VegetableRecognitionResult(
                primaryName = "小油菜",
                estimatedQuantity = 1.0,
                confidence = 0.0,
                candidates = listOf("小油菜", "西红柿", "青椒", "土豆", "黄瓜"),
                engineLabel = "离线词库模式",
                fallbackNotice = "尚未配置 Gemini API Key，可前往设置页粘贴 Key 开启拍照识菜，或直接在下方搜索选择蔬菜"
            )
        }

        val jpegBase64 = encodeDownscaledJpegBase64(bitmap, maxDimension = 640, quality = 72)
            ?: return@withContext VegetableRecognitionResult(
                primaryName = "小油菜",
                estimatedQuantity = 1.0,
                confidence = 0.0,
                candidates = listOf("小油菜", "西红柿", "青椒", "土豆"),
                engineLabel = "离线词库模式",
                fallbackNotice = "照片编码失败，请重拍或手动选择食材"
            )

        val preferred = settings.geminiModel.trim().ifEmpty { DEFAULT_MODEL }
        val modelChain = buildModelFallbackChain(preferred)

        var lastErrorMsg = "未知错误"
        for ((index, model) in modelChain.withIndex()) {
            coroutineContext.ensureActive()
            try {
                return@withContext recognizeWithGemini(
                    jpegBase64 = jpegBase64,
                    apiKey = cleanedKey,
                    model = model
                )
            } catch (e: CancellationException) {
                throw e
            } catch (apiErr: InternalGeminiError) {
                lastErrorMsg = apiErr.userFriendlyMessage
                if (!apiErr.isRetryableWithFallbackModel || index == modelChain.lastIndex) {
                    break
                }
            } catch (e: Exception) {
                lastErrorMsg = friendlyNetworkError(e, isChefQuery = false)
                if (index == modelChain.lastIndex) break
            }
        }

        VegetableRecognitionResult(
            primaryName = "小油菜",
            estimatedQuantity = 1.0,
            confidence = 0.1,
            candidates = listOf("小油菜", "西红柿", "青椒", "黄瓜", "土豆"),
            engineLabel = "离线词库兜底",
            fallbackNotice = "Gemini 识图失败（$lastErrorMsg），请在下方直接搜索或点选确认"
        )
    }

    // MARK: - 2. 连通性一键测试

    /**
     * 测试当前 VisionSettings 配置的 Gemini API Key 与模型连通性
     */
    suspend fun testConnection(settings: VisionSettings): GeminiConnectionTestResult =
        testConnection(apiKey = settings.geminiApiKey, model = settings.geminiModel)

    /**
     * 发送极轻文本请求验证 API Key（兼容 AQ. 与 AIza）、软路由代理出口地区与模型可用性
     */
    suspend fun testConnection(
        apiKey: String,
        model: String = DEFAULT_MODEL
    ): GeminiConnectionTestResult = withContext(Dispatchers.IO) {
        val cleanedKey = sanitizeApiKey(apiKey)
        val activeModel = model.trim().ifEmpty { DEFAULT_MODEL }
        if (cleanedKey.isEmpty()) {
            return@withContext GeminiConnectionTestResult(
                success = false,
                latencyMs = 0,
                usedModel = activeModel,
                summary = "请先粘贴 Gemini API Key",
                detail = null
            )
        }

        val modelChain = buildModelFallbackChain(activeModel)
        var lastSummary = "连接失败"
        var lastDetail: String? = null

        for ((index, candidateModel) in modelChain.withIndex()) {
            coroutineContext.ensureActive()
            val startMs = System.currentTimeMillis()
            try {
                probeGeminiModel(apiKey = cleanedKey, model = candidateModel)
                val elapsed = max(1L, System.currentTimeMillis() - startMs).toInt()
                val note = if (candidateModel == activeModel) {
                    "接口畅通，可直接拍照识菜与 AI 现查菜谱"
                } else {
                    "所选 $activeModel 暂受限，已自动验证可用备用模型 $candidateModel"
                }
                return@withContext GeminiConnectionTestResult(
                    success = true,
                    latencyMs = elapsed,
                    usedModel = candidateModel,
                    summary = "连接成功（$candidateModel · ${elapsed} ms）",
                    detail = note
                )
            } catch (e: CancellationException) {
                throw e
            } catch (apiErr: InternalGeminiError) {
                lastSummary = apiErr.userFriendlyMessage
                lastDetail = apiErr.rawDetail
                if (!apiErr.isRetryableWithFallbackModel || index == modelChain.lastIndex) {
                    break
                }
            } catch (e: Exception) {
                lastSummary = friendlyNetworkError(e, isChefQuery = false)
                lastDetail = e.message
                if (index == modelChain.lastIndex) break
            }
        }

        GeminiConnectionTestResult(
            success = false,
            latencyMs = 0,
            usedModel = activeModel,
            summary = lastSummary,
            detail = lastDetail
        )
    }

    // MARK: - 3. AI 大厨现查家常菜谱

    /**
     * 为内置 45 道口碑库暂未收录的菜品现查结构化家常菜谱，直接返回可展示/跟做/入库的 ChefDishRecommendation
     */
    suspend fun generateChefDish(
        query: String,
        fridgeIngredientNames: List<String> = emptyList(),
        settings: VisionSettings
    ): ChefDishRecommendation = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            throw ChefDishAIException("请先输入想查的菜名")
        }
        val cleanedKey = sanitizeApiKey(settings.geminiApiKey)
        if (cleanedKey.isEmpty()) {
            throw ChefDishAIException("尚未配置 Gemini API Key，可前往设置页粘贴 Key 开启 AI 现查，或直接浏览内置 45 道口碑家常菜")
        }

        val preferred = settings.geminiModel.trim().ifEmpty { DEFAULT_MODEL }
        val modelChain = buildModelFallbackChain(preferred)
        var lastError = ChefDishAIException("未能获取菜谱，请稍后重试")

        for ((index, model) in modelChain.withIndex()) {
            coroutineContext.ensureActive()
            try {
                return@withContext requestChefDish(
                    query = trimmedQuery,
                    apiKey = cleanedKey,
                    model = model,
                    fridgeIngredientNames = fridgeIngredientNames
                )
            } catch (e: CancellationException) {
                throw e
            } catch (apiErr: InternalGeminiError) {
                lastError = ChefDishAIException(apiErr.userFriendlyMessage)
                if (!apiErr.isRetryableWithFallbackModel || index == modelChain.lastIndex) {
                    throw lastError
                }
            } catch (aiErr: ChefDishAIException) {
                lastError = aiErr
                if (index == modelChain.lastIndex) throw aiErr
            } catch (e: Exception) {
                lastError = ChefDishAIException(friendlyNetworkError(e, isChefQuery = true))
                if (index == modelChain.lastIndex) throw lastError
            }
        }

        throw lastError
    }

    // MARK: - 内部 REST 调用与解析实现

    private fun buildModelFallbackChain(preferred: String): List<String> {
        val defaults = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-3.6-flash")
        val chain = LinkedHashSet<String>()
        if (preferred.isNotEmpty()) chain.add(preferred)
        chain.addAll(defaults)
        return chain.toList()
    }

    /** 遵循官方规范：gemini-3.8-flash 最低为 low，3.5-flash-lite / 3.6-flash 支持 minimal */
    private fun thinkingLevelFor(model: String): String =
        if (model.contains("3.8")) "low" else "minimal"

    private fun buildEndpointUrl(model: String): String {
        val encoded = URLEncoder.encode(model, "UTF-8").replace("+", "%20")
        return "https://generativelanguage.googleapis.com/v1beta/models/$encoded:generateContent"
    }

    private fun executeGeminiPost(model: String, apiKey: String, requestJson: JSONObject): JSONObject {
        val request = Request.Builder()
            .url(buildEndpointUrl(model))
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", apiKey)
            .post(requestJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw parseHttpError(response.code, bodyStr, model)
            }
            return try {
                JSONObject(bodyStr)
            } catch (_: Exception) {
                throw InternalGeminiError(
                    userFriendlyMessage = "模型返回 JSON 结构异常",
                    rawDetail = bodyStr.take(160),
                    isRetryableWithFallbackModel = true
                )
            }
        }
    }

    private fun extractAnswerText(responseJson: JSONObject): String {
        val candidates = responseJson.optJSONArray("candidates")
        val first = candidates?.optJSONObject(0)
        val parts = first?.optJSONObject("content")?.optJSONArray("parts")
        val answerParts = mutableListOf<String>()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text", "").trim()
                if (text.isNotEmpty()) answerParts.add(text)
            }
        }
        return answerParts.lastOrNull() ?: run {
            val reason = first?.optString("finishReason", "EMPTY").orEmpty().ifEmpty { "EMPTY" }
            throw InternalGeminiError(
                userFriendlyMessage = "AI 返回为空（$reason）",
                rawDetail = responseJson.toString().take(180),
                isRetryableWithFallbackModel = true
            )
        }
    }

    private fun probeGeminiModel(apiKey: String, model: String) {
        val body = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", "只回复OK")))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("maxOutputTokens", 16)
                    put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevelFor(model)))
                }
            )
        }
        executeGeminiPost(model = model, apiKey = apiKey, requestJson = body)
    }

    private fun recognizeWithGemini(
        jpegBase64: String,
        apiKey: String,
        model: String
    ): VegetableRecognitionResult {
        val catalogNames = VegetableShelfLifeCatalog.all.joinToString("、") { it.name }
        val prompt = """
            你是中国家庭厨房食材识别助手。请识别照片中最主要的新鲜蔬菜或食材，并用简洁的简体中文标准名称回答。
            优先使用以下常见标准名称（若不在列表中则直接给出准确中文食材名）：$catalogNames。
            要求：
            1. name 为最可能的主食材中文名。
            2. quantity 为照片中肉眼可见的份数/个数/把数（纯数字如 1、2、3，不确定填 1）。
            3. candidates 给出 2~4 个最可能的相近中文食材名（第一项与 name 一致），方便人工纠错确认。
        """.trimIndent()

        val responseSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("name", JSONObject().put("type", "STRING"))
                    put("quantity", JSONObject().put("type", "NUMBER"))
                    put(
                        "candidates",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                        }
                    )
                }
            )
            put("required", JSONArray().put("name").put("quantity").put("candidates"))
        }

        val requestBody = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "parts",
                            JSONArray()
                                .put(JSONObject().put("text", prompt))
                                .put(
                                    JSONObject().put(
                                        "inlineData",
                                        JSONObject()
                                            .put("mimeType", "image/jpeg")
                                            .put("data", jpegBase64)
                                    )
                                )
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                    put("maxOutputTokens", 512)
                    put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevelFor(model)))
                }
            )
        }

        val respJson = executeGeminiPost(model = model, apiKey = apiKey, requestJson = requestBody)
        val rawText = extractAnswerText(respJson)
        val obj = parseJsonObjectLoose(rawText)
            ?: throw InternalGeminiError(
                userFriendlyMessage = "返回格式解析失败",
                rawDetail = rawText.take(160),
                isRetryableWithFallbackModel = true
            )

        val primary = obj.optString("name", "").trim()
        if (primary.isEmpty()) {
            throw InternalGeminiError(
                userFriendlyMessage = "未识别出具体菜名",
                rawDetail = rawText.take(160),
                isRetryableWithFallbackModel = false
            )
        }

        val qty = extractFlexibleDouble(obj, "quantity", default = 1.0).coerceIn(0.5, 30.0)
        val cands = mutableListOf(primary)
        val candArr = obj.optJSONArray("candidates")
        if (candArr != null) {
            for (i in 0 until candArr.length()) {
                val c = candArr.optString(i, "").trim()
                if (c.isNotEmpty() && c !in cands) cands.add(c)
            }
        }

        return VegetableRecognitionResult(
            primaryName = primary,
            estimatedQuantity = qty,
            confidence = 0.93,
            candidates = cands.take(5),
            engineLabel = "Gemini AI（${shortModelTag(model)}）",
            fallbackNotice = null
        )
    }

    private fun requestChefDish(
        query: String,
        apiKey: String,
        model: String,
        fridgeIngredientNames: List<String>
    ): ChefDishRecommendation {
        val fridgeHint = if (fridgeIngredientNames.isEmpty()) {
            ""
        } else {
            val sample = fridgeIngredientNames.take(24).joinToString("、")
            "\n参考：用户冰箱里现有食材包括（仅在本菜确实需要时使用相同中文名方便匹配）：$sample。"
        }

        val prompt = """
            你是一位资深中餐家常菜大厨。请为用户想做的菜「$query」生成一份家庭零失误、真实靠谱的简体中文标准菜谱。$fridgeHint
            要求：
            1. category 必须从以下五项中严格选一项：快手素菜、荤素搭配、暖胃汤羹、主食拌饭、凉拌小菜。
            2. difficulty 从「零失败」「快手」「家常」「进阶」中选一项；servings 建议填 2 或 3。
            3. ingredients 列出全部主辅料与油盐酱醋调料：
               - 主辅料（蔬菜/肉蛋/豆品/葱姜蒜等）isSeasoning 为 false，category 从「绿叶菜」「瓜果蔬菜」「根茎薯芋」「菌菇豆品」「肉蛋禽鱼」「葱姜蒜配菜」选一项；
               - 油盐酱醋糖淀粉料酒豆瓣酱等常备调料 isSeasoning 为 true；
               - amount 必须是正数（如 1、2、0.5），unit 用家庭常见单位（个/根/把/份/盒/块/勺/茶匙/克）。
            4. steps 给出 4~6 步清晰可照做的步骤，关键加热/腌制/焯水/焖煮步骤必须带有明确中文时长（例如「腌制 10 分钟」「焯水 2 分钟」「大火翻炒 1 分钟」「小火焖煮 15 分钟」），方便 App 自动提取一键倒计时。
            5. chefTips 给出 1~2 句最实用的大厨避坑秘诀。
        """.trimIndent()

        val ingredientItemSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("name", JSONObject().put("type", "STRING"))
                    put("amount", JSONObject().put("type", "NUMBER"))
                    put("unit", JSONObject().put("type", "STRING"))
                    put("category", JSONObject().put("type", "STRING"))
                    put("emoji", JSONObject().put("type", "STRING"))
                    put("isOptional", JSONObject().put("type", "BOOLEAN"))
                    put("isSeasoning", JSONObject().put("type", "BOOLEAN"))
                }
            )
            put("required", JSONArray().put("name").put("amount").put("unit").put("isOptional").put("isSeasoning"))
        }

        val responseSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("name", JSONObject().put("type", "STRING"))
                    put(
                        "aliases",
                        JSONObject().put("type", "ARRAY").put("items", JSONObject().put("type", "STRING"))
                    )
                    put("category", JSONObject().put("type", "STRING"))
                    put("cookMinutes", JSONObject().put("type", "INTEGER"))
                    put("servings", JSONObject().put("type", "INTEGER"))
                    put("emoji", JSONObject().put("type", "STRING"))
                    put("difficulty", JSONObject().put("type", "STRING"))
                    put("summary", JSONObject().put("type", "STRING"))
                    put("ingredients", JSONObject().put("type", "ARRAY").put("items", ingredientItemSchema))
                    put(
                        "steps",
                        JSONObject().put("type", "ARRAY").put("items", JSONObject().put("type", "STRING"))
                    )
                    put("chefTips", JSONObject().put("type", "STRING"))
                }
            )
            put(
                "required",
                JSONArray()
                    .put("name")
                    .put("category")
                    .put("cookMinutes")
                    .put("servings")
                    .put("summary")
                    .put("ingredients")
                    .put("steps")
                    .put("chefTips")
            )
        }

        val requestBody = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                    put("maxOutputTokens", 2048)
                    put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevelFor(model)))
                }
            )
        }

        val respJson = executeGeminiPost(model = model, apiKey = apiKey, requestJson = requestBody)
        val rawText = extractAnswerText(respJson)
        val obj = parseJsonObjectLoose(rawText)
            ?: throw ChefDishAIException("AI 返回的菜谱格式暂无法解析（JSON 结构不完整），请重试")

        return buildChefDishRecommendation(obj, fallbackQuery = query)
    }

    internal fun buildChefDishRecommendation(
        raw: JSONObject,
        fallbackQuery: String
    ): ChefDishRecommendation {
        val dishName = raw.optString("name", "").trim().ifEmpty { fallbackQuery }
        val category = resolveRecipeCategory(raw.optString("category", ""))
        val cookMinutes = extractFlexibleDouble(raw, "cookMinutes", 20.0).roundToInt().coerceIn(3, 240)
        val servings = extractFlexibleDouble(raw, "servings", 2.0).roundToInt().coerceIn(1, 12)
        val difficulty = resolveDifficulty(raw.optString("difficulty", ""))
        val emoji = raw.optString("emoji", "").trim().ifEmpty { defaultEmojiFor(category) }
        val theme = defaultThemeFor(category)

        val specs = mutableListOf<ChefIngredientSpec>()
        val seenSpecIds = HashSet<String>()
        val ingArr = raw.optJSONArray("ingredients")
        if (ingArr != null) {
            for (idx in 0 until ingArr.length()) {
                val item = ingArr.optJSONObject(idx) ?: continue
                val ingName = item.optString("name", "").trim()
                if (ingName.isEmpty()) continue
                val isSeasoning = item.optBoolean("isSeasoning", false)
                val isOptional = item.optBoolean("isOptional", false)
                val amount = extractFlexibleDouble(item, "amount", 1.0).coerceIn(0.1, 999.0)

                val catalogEntry = VegetableShelfLifeCatalog.lookupDetailed(ingName)?.entry
                val resolvedCategory = resolveIngredientCategory(
                    item.optString("category", ""),
                    fallback = catalogEntry?.category ?: IngredientCategory.FRUIT_VEG
                )
                val resolvedEmoji = item.optString("emoji", "").trim().ifEmpty {
                    if (isSeasoning) "🧂" else (catalogEntry?.emoji ?: "🥬")
                }
                val resolvedUnit = item.optString("unit", "").trim().ifEmpty {
                    if (isSeasoning) "勺" else (catalogEntry?.defaultUnit ?: resolvedCategory.defaultUnit)
                }

                val baseId = "${if (isSeasoning) "s" else "m"}-$ingName-$resolvedUnit"
                val uniqueId = if (baseId in seenSpecIds) "$baseId-$idx" else baseId
                seenSpecIds.add(uniqueId)

                specs.add(
                    ChefIngredientSpec(
                        id = uniqueId,
                        name = ingName,
                        amount = amount,
                        unit = resolvedUnit,
                        category = resolvedCategory,
                        emoji = resolvedEmoji,
                        isOptional = isOptional,
                        isSeasoning = isSeasoning
                    )
                )
            }
        }

        val steps = mutableListOf<String>()
        val stepsArr = raw.optJSONArray("steps")
        if (stepsArr != null) {
            for (i in 0 until stepsArr.length()) {
                val st = stepsArr.optString(i, "").trim()
                if (st.isNotEmpty()) steps.add(st)
            }
        }
        val finalSteps = if (steps.isEmpty()) {
            listOf("准备好全部主料与调料。", "按家常火候翻炒或焖煮至熟透入味，盛盘享用。")
        } else {
            steps
        }

        val summary = raw.optString("summary", "").trim().ifEmpty {
            "AI 大厨为你现查的家常版「$dishName」做法，配料与火候清晰好上手。"
        }
        val tips = raw.optString("chefTips", "").trim().ifEmpty {
            "可根据家人咸淡微调生抽和盐，热锅快炒更能炒出锅气。"
        }

        val aliases = mutableListOf<String>()
        val aliasArr = raw.optJSONArray("aliases")
        if (aliasArr != null) {
            for (i in 0 until aliasArr.length()) {
                val a = aliasArr.optString(i, "").trim()
                if (a.isNotEmpty() && a != dishName && a !in aliases) aliases.add(a)
            }
        }
        if (fallbackQuery != dishName && fallbackQuery !in aliases) {
            aliases.add(0, fallbackQuery)
        }

        return ChefDishRecommendation(
            id = "ai-${IsoTime.newUuid()}",
            name = dishName,
            aliases = aliases,
            category = category,
            cookMinutes = cookMinutes,
            servings = servings,
            emoji = emoji,
            theme = theme,
            difficulty = difficulty,
            popularityTag = "✨ AI 大厨现查 · 家常精选",
            summary = summary,
            ingredients = specs,
            steps = finalSteps,
            chefTips = tips,
            isAIGenerated = true
        )
    }

    // MARK: - 容错 JSON / 图片缩放 / 错误翻译辅助

    internal fun encodeDownscaledJpegBase64(bitmap: Bitmap, maxDimension: Int, quality: Int): String? {
        return try {
            val w = bitmap.width
            val h = bitmap.height
            val longest = max(w, h)
            val targetBitmap = if (longest > maxDimension && longest > 0) {
                val scale = maxDimension.toFloat() / longest.toFloat()
                val newW = max(1, floor(w * scale).toInt())
                val newH = max(1, floor(h * scale).toInt())
                Bitmap.createScaledBitmap(bitmap, newW, newH, true)
            } else {
                bitmap
            }
            val out = ByteArrayOutputStream()
            val ok = targetBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (targetBitmap !== bitmap) {
                targetBitmap.recycle()
            }
            if (!ok) return null
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun stripMarkdownFence(text: String): String {
        var s = text.trim()
        if (s.startsWith("```")) {
            val nl = s.indexOf('\n')
            if (nl >= 0) s = s.substring(nl + 1)
            if (s.endsWith("```")) s = s.dropLast(3)
        }
        return s.trim()
    }

    internal fun parseJsonObjectLoose(rawText: String): JSONObject? {
        val stripped = stripMarkdownFence(rawText)
        runCatching { return JSONObject(stripped) }
        runCatching {
            val arr = JSONArray(stripped)
            if (arr.length() > 0) return arr.optJSONObject(0)
        }
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        if (start >= 0 && end > start) {
            runCatching { return JSONObject(stripped.substring(start, end + 1)) }
        }
        return null
    }

    internal fun extractFlexibleDouble(obj: JSONObject, key: String, default: Double): Double {
        if (!obj.has(key) || obj.isNull(key)) return default
        val raw = obj.opt(key)
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> FIRST_NUMBER_REGEX.find(raw)?.value?.toDoubleOrNull() ?: default
            else -> default
        }
    }

    private fun shortModelTag(model: String): String = when {
        model.contains("3.8") -> "3.8 Flash"
        model.contains("3.6") -> "3.6 Flash"
        model.contains("3.5") -> "3.5 Lite"
        else -> model
    }

    private fun resolveRecipeCategory(raw: String): RecipeCategory {
        val text = raw.trim()
        if (text.isEmpty()) return RecipeCategory.MEAT_AND_VEG
        RecipeCategory.entries.firstOrNull { it.rawValue == text }?.let { return it }
        return when {
            text.contains("汤") || text.contains("羹") -> RecipeCategory.SOUP
            text.contains("面") || text.contains("饭") || text.contains("主食") -> RecipeCategory.STAPLE
            text.contains("凉") || text.contains("拌") -> RecipeCategory.COLD_DISH
            text.contains("素") -> RecipeCategory.QUICK_VEG
            else -> RecipeCategory.MEAT_AND_VEG
        }
    }

    private fun resolveIngredientCategory(raw: String, fallback: IngredientCategory): IngredientCategory {
        val text = raw.trim()
        if (text.isEmpty()) return fallback
        IngredientCategory.entries.firstOrNull { it.rawValue == text }?.let { return it }
        return when {
            text.contains("绿叶") -> IngredientCategory.LEAFY_GREEN
            text.contains("瓜") || text.contains("果") -> IngredientCategory.FRUIT_VEG
            text.contains("根") || text.contains("薯") -> IngredientCategory.ROOT_VEG
            text.contains("菌") || text.contains("菇") || text.contains("豆") -> IngredientCategory.MUSHROOM
            text.contains("肉") || text.contains("蛋") || text.contains("鱼") || text.contains("虾") -> IngredientCategory.PROTEIN
            text.contains("葱") || text.contains("姜") || text.contains("蒜") -> IngredientCategory.AROMATICS
            else -> fallback
        }
    }

    private fun resolveDifficulty(raw: String): String {
        val text = raw.trim()
        return when {
            text.contains("零失败") || text.contains("简单") -> "零失败"
            text.contains("快手") -> "快手"
            text.contains("进阶") || text.contains("复杂") -> "进阶"
            else -> "家常"
        }
    }

    private fun defaultEmojiFor(category: RecipeCategory): String = when (category) {
        RecipeCategory.QUICK_VEG -> "🥬"
        RecipeCategory.MEAT_AND_VEG -> "🥘"
        RecipeCategory.SOUP -> "🍲"
        RecipeCategory.STAPLE -> "🍜"
        RecipeCategory.COLD_DISH -> "🥗"
    }

    private fun defaultThemeFor(category: RecipeCategory): RecipeTheme = when (category) {
        RecipeCategory.QUICK_VEG -> RecipeTheme.EMERALD
        RecipeCategory.MEAT_AND_VEG -> RecipeTheme.TOMATO
        RecipeCategory.SOUP -> RecipeTheme.TEAL
        RecipeCategory.STAPLE -> RecipeTheme.AMBER
        RecipeCategory.COLD_DISH -> RecipeTheme.OLIVE
    }

    private fun parseHttpError(statusCode: Int, bodyStr: String, model: String): InternalGeminiError {
        val msg = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message", "").orEmpty().trim()
        }.getOrDefault("")
        val lower = msg.lowercase()

        if (lower.contains("api key not valid") || lower.contains("api_key_invalid") || statusCode == 401) {
            return InternalGeminiError(
                userFriendlyMessage = "Gemini API Key 无效（请到设置页核对是否粘贴完整）",
                rawDetail = msg.ifEmpty { null },
                isRetryableWithFallbackModel = false
            )
        }
        if (lower.contains("location is not supported") || lower.contains("user location")) {
            return InternalGeminiError(
                userFriendlyMessage = "当前网络出口地区暂不支持 Gemini（请确认代理走台湾/美国/日本节点）",
                rawDetail = msg.ifEmpty { null },
                isRetryableWithFallbackModel = false
            )
        }
        if (statusCode == 429 || lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("rate limit")) {
            return InternalGeminiError(
                userFriendlyMessage = "免费额度限流或模型配额不足（HTTP 429）",
                rawDetail = msg.ifEmpty { null },
                isRetryableWithFallbackModel = true
            )
        }
        if (statusCode == 404 || lower.contains("not found")) {
            return InternalGeminiError(
                userFriendlyMessage = "模型 $model 暂不可用（HTTP 404）",
                rawDetail = msg.ifEmpty { null },
                isRetryableWithFallbackModel = true
            )
        }
        if (statusCode == 403) {
            return InternalGeminiError(
                userFriendlyMessage = "API Key 无访问权限（HTTP 403，请确认已启用 Generative Language API）",
                rawDetail = msg.ifEmpty { null },
                isRetryableWithFallbackModel = false
            )
        }
        if (statusCode in 500..599) {
            return InternalGeminiError(
                userFriendlyMessage = "Google AI 服务暂时繁忙（HTTP $statusCode）",
                rawDetail = msg.ifEmpty { null },
                isRetryableWithFallbackModel = true
            )
        }

        val isModelParamMismatch = statusCode == 400 &&
            (lower.contains("model") || lower.contains("thinking") || lower.contains("not supported") || lower.contains("unsupported"))
        val brief = if (msg.isEmpty()) "HTTP $statusCode" else "HTTP $statusCode：${msg.take(75)}"
        return InternalGeminiError(
            userFriendlyMessage = brief,
            rawDetail = msg.ifEmpty { null },
            isRetryableWithFallbackModel = statusCode >= 500 || isModelParamMismatch
        )
    }

    private fun friendlyNetworkError(e: Exception, isChefQuery: Boolean): String = when (e) {
        is SocketTimeoutException -> if (isChefQuery) {
            "AI 查菜超时（超过 20 秒），请检查网络后重试"
        } else {
            "请求超时（请检查网络或软路由代理节点）"
        }
        is UnknownHostException, is ConnectException -> "无法连接 Gemini 接口（请检查网络或代理设置）"
        is SSLException -> "TLS 安全连接失败（请检查网络代理证书）"
        is IOException -> "网络请求中断：${e.message.orEmpty().take(60)}"
        else -> e.message?.take(80) ?: "未知网络错误"
    }
}
