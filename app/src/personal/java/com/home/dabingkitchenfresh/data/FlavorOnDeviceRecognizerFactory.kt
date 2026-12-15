package com.home.dabingkitchenfresh.data

import android.content.Context
import android.graphics.Bitmap

/**
 * 家庭自用版端侧兜底识图（主链路沿用 Gemini AI，未配置 Key 时仍可按中心色彩推荐候选食材）
 */
object FlavorOnDeviceRecognizerFactory {
    fun create(context: Context): OnDeviceVegetableRecognizer = object : OnDeviceVegetableRecognizer {
        override val engineDisplayName: String = "离线词库模式"
        override fun recognize(bitmap: Bitmap): VegetableRecognitionResult {
            val colorProfile = LocalVegetableMapper.analyzeCenterColorProfile(bitmap)
            return LocalVegetableMapper.mapToChineseIngredients(
                labelScores = emptyList(),
                colorProfile = colorProfile,
                engineLabel = engineDisplayName
            )
        }
    }
}
