package com.home.dabingkitchenfresh.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StoreEditionLogicTest {

    @Test
    fun localMapper_mapsBroccoliLabelToChineseCatalog() {
        val res = LocalVegetableMapper.mapToChineseIngredients(
            labelScores = listOf("broccoli" to 0.85f, "head cabbage" to 0.08f),
            colorProfile = CenterColorProfile(0f, 0f, 0f, 0.5f, 0.35f, 0f, 0f, 0f),
            engineLabel = "本机免费离线识图"
        )
        assertEquals("西兰花", res.primaryName)
        assertTrue(res.candidates.contains("西兰花"))
        assertEquals("本机免费离线识图", res.engineLabel)
    }

    @Test
    fun localMapper_fusesRedColorWithFruitLabelsToTomato() {
        val res = LocalVegetableMapper.mapToChineseIngredients(
            labelScores = listOf("pomegranate" to 0.55f, "bell pepper" to 0.25f),
            colorProfile = CenterColorProfile(
                redRatio = 0.62f,
                orangeRatio = 0.04f,
                yellowRatio = 0.02f,
                greenRatio = 0.05f,
                darkGreenRatio = 0.01f,
                purpleRatio = 0f,
                whiteRatio = 0.1f,
                brownRatio = 0f
            ),
            engineLabel = "本机免费离线识图"
        )
        assertEquals("西红柿", res.primaryName)
        assertTrue(res.candidates.contains("彩椒") || res.candidates.contains("圣女果"))
    }

    @Test
    fun localMapper_fusesPurpleColorToEggplant() {
        val res = LocalVegetableMapper.mapToChineseIngredients(
            labelScores = listOf("fig" to 0.45f),
            colorProfile = CenterColorProfile(0f, 0f, 0f, 0.04f, 0f, 0.58f, 0.1f, 0f),
            engineLabel = "本机免费离线识图"
        )
        assertEquals("茄子", res.primaryName)
    }

    @Test
    fun openAiUrlAndContentParsing_handlesStandardAndNestedFormats() {
        assertEquals(
            "https://open.bigmodel.cn/api/paas/v4/chat/completions",
            OpenAiCompatibleKitchenService.resolveChatCompletionsUrl("https://open.bigmodel.cn/api/paas/v4/")
        )
        assertEquals(
            "https://api.deepseek.com/v1/chat/completions",
            OpenAiCompatibleKitchenService.resolveChatCompletionsUrl("https://api.deepseek.com/v1/chat/completions")
        )

        val simpleJson = """{"choices":[{"message":{"content":"{\"primaryName\":\"西红柿\"}"}}]}"""
        assertEquals(
            """{"primaryName":"西红柿"}""",
            OpenAiCompatibleKitchenService.extractAssistantContent(simpleJson)
        )

        val arrayJson = """{"choices":[{"message":{"content":[{"type":"text","text":"OK"}]}}]}"""
        assertEquals("OK", OpenAiCompatibleKitchenService.extractAssistantContent(arrayJson))
    }

    @Test
    fun openAiConfig_sanitizesWhitespaceAndCapabilities() {
        val deepseek = OpenAiConfig(
            presetId = "deepseek",
            baseUrl = " https://api.deepseek.com/v1/ ",
            apiKey = " sk-test \n 123 ",
            visionModel = "",
            chatModel = " deepseek-chat "
        ).sanitized()
        assertEquals("https://api.deepseek.com/v1", deepseek.baseUrl)
        assertEquals("sk-test123", deepseek.apiKey)
        assertFalse(deepseek.hasVisionCapability)
        assertTrue(deepseek.hasChatCapability)
    }

    @Test
    fun starterSampleData_avoidsZeroDayExpiredAlarmOnFreshInstall() {
        val today = LocalDate.of(2026, 12, 15)
        val snap = SampleData.makeStarterSnapshot(today)
        val minDays = snap.stockBatches.minOf { it.daysRemaining(today) }
        assertTrue("初始示例不应开箱即触发今天到期或已过期红警，实际 minDays=$minDays", minDays >= 1)
    }
}
