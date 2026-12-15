package com.home.dabingkitchenfresh.data

import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IngredientMatch
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.RecipeRecommendation
import com.home.dabingkitchenfresh.model.StockBatch
import java.time.LocalDate
import kotlin.math.abs

/**
 * 每日智能推荐引擎（1:1 复刻 iOS RecommendationEngine.swift）：
 * 优先消化快过期蔬菜，兼顾食材齐备度、收藏偏好与避免近两天重复做菜。
 */
object RecommendationEngine {

    /**
     * 对全部菜谱进行当日综合打分并降序排序：
     * - 临期消耗分（每样未过期食材按剩余 0/1/2/3/4+ 天分别加 65/45/24/12/4 分）；
     * - 食材齐备分（全齐 +100、缺 1 样 +32、缺 ≥2 样按 -18×缺口扣分、未关联食材 -40）；
     * - 偏好与防重复修正（收藏 +8；近 2 天未撤销的已做菜谱 -35 冷却防腻）。
     */
    fun evaluateAll(
        recipes: List<Recipe>,
        ingredientsById: Map<String, Ingredient>,
        batchesByIngredientId: Map<String, List<StockBatch>>,
        recentLogs: List<CookingLog>,
        now: LocalDate = LocalDate.now()
    ): List<RecipeRecommendation> {
        // 统计近两天实际做过（且未被撤销）的菜谱集合用于重复降权
        val twoDaysAgo = now.minusDays(2)
        val recentlyCookedRecipeIds = recentLogs
            .asSequence()
            .filter { !it.isReverted && !IsoTime.parseLocalDate(it.cookedAt).isBefore(twoDaysAgo) }
            .map { it.recipeId }
            .toSet()

        val recommendations = recipes.map { recipe ->
            val matches = mutableListOf<IngredientMatch>()
            val urgentUsed = mutableListOf<IngredientMatch>()
            var urgencyScore = 0.0

            for (req in recipe.ingredients) {
                val ingredient = ingredientsById[req.ingredientId] ?: continue
                // 仅把未过期批次计入有效可用库存
                val validBatches = (batchesByIngredientId[req.ingredientId] ?: emptyList())
                    .filter { it.quantity > 0.0001 && it.daysRemaining(now) >= 0 }
                    .sortedBy { IsoTime.parseLocalDate(it.expirationDate) }

                val available = validBatches.sumOf { it.quantity }
                val earliestDays = validBatches.firstOrNull()?.daysRemaining(now)

                val match = IngredientMatch(
                    id = req.id,
                    recipeIngredient = req,
                    ingredient = ingredient,
                    availableQuantity = available,
                    earliestDaysRemaining = earliestDays
                )
                matches.add(match)

                if (available > 0.0 && earliestDays != null && earliestDays >= 0) {
                    when {
                        earliestDays == 0 -> {
                            urgencyScore += 65.0
                            urgentUsed.add(match)
                        }
                        earliestDays == 1 -> {
                            urgencyScore += 45.0
                            urgentUsed.add(match)
                        }
                        earliestDays <= 2 -> {
                            urgencyScore += 24.0
                            urgentUsed.add(match)
                        }
                        earliestDays == 3 -> {
                            urgencyScore += 12.0
                        }
                        else -> {
                            urgencyScore += 4.0
                        }
                    }
                }
            }

            val missingRequired = matches.count { !it.recipeIngredient.isOptional && !it.isSatisfied }
            var totalScore = urgencyScore

            when {
                matches.isEmpty() -> totalScore -= 40.0
                missingRequired == 0 -> totalScore += 100.0
                missingRequired == 1 -> totalScore += 32.0
                else -> totalScore -= (missingRequired * 18).toDouble()
            }

            if (recipe.isFavorite) {
                totalScore += 8.0
            }
            if (recipe.id in recentlyCookedRecipeIds) {
                totalScore -= 35.0
            }

            urgentUsed.sortBy { it.earliestDaysRemaining ?: 99 }

            val reasonTag = when {
                matches.isEmpty() -> "尚未关联所需蔬菜"
                urgentUsed.isNotEmpty() -> {
                    val topUrgent = urgentUsed.first()
                    val d = topUrgent.earliestDaysRemaining ?: 0
                    when (d) {
                        0 -> "优先抢救今天到期的${topUrgent.ingredient.name}"
                        1 -> "优先消耗明天到期的${topUrgent.ingredient.name}"
                        else -> "消耗剩 $d 天的${topUrgent.ingredient.name}"
                    }
                }
                missingRequired == 0 -> "冰箱食材齐全 · 随时开炒"
                missingRequired == 1 -> {
                    val miss = matches.firstOrNull { !it.recipeIngredient.isOptional && !it.isSatisfied }
                    if (miss != null) "只差 ${miss.ingredient.name} 即可做" else "缺 1 样食材"
                }
                else -> "缺 $missingRequired 样食材"
            }

            RecipeRecommendation(
                recipe = recipe,
                matches = matches,
                urgentIngredientsUsed = urgentUsed,
                score = totalScore,
                reasonTag = reasonTag
            )
        }

        // 分差 <= 0.01 时按菜名字典序稳定打破平局，保证首页列表无抖动
        return recommendations.sortedWith { lhs, rhs ->
            if (abs(lhs.score - rhs.score) > 0.01) {
                rhs.score.compareTo(lhs.score)
            } else {
                lhs.recipe.name.compareTo(rhs.recipe.name)
            }
        }
    }
}
