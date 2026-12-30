package com.home.dabingkitchenfresh.data

import com.home.dabingkitchenfresh.model.BatchDeductionRecord
import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.IsoTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CookingHistoryIndexTest {

    private val shanghaiZone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun makeLog(
        id: String,
        name: String,
        date: LocalDate,
        hour: Int = 18,
        minute: Int = 30,
        reverted: Boolean = false,
        ingredientNames: List<String> = emptyList()
    ): CookingLog {
        val instant = date.atTime(hour, minute).atZone(shanghaiZone).toInstant()
        val deductions = ingredientNames.mapIndexed { index, ingName ->
            BatchDeductionRecord(
                id = "DED-$id-$index",
                ingredientId = "ING-$index",
                ingredientName = ingName,
                unit = "个",
                batchId = "BATCH-$index",
                deductedAmount = 2.0,
                originalPurchaseDate = IsoTime.toIso(instant),
                originalExpirationDate = IsoTime.toIso(instant)
            )
        }
        return CookingLog(
            id = id,
            recipeId = "REC-$id",
            recipeName = name,
            recipeEmoji = "🍳",
            cookedAt = IsoTime.toIso(instant),
            deductions = deductions,
            isReverted = reverted
        )
    }

    @Test
    fun threeYearWindow_handlesLeapYearAndBoundaryDates() {
        val today = LocalDate.of(2024, 2, 29)
        val insideBoundary = makeLog("1", "番茄炒蛋", LocalDate.of(2021, 2, 28))
        val outsideBoundary = makeLog("2", "酸辣土豆丝", LocalDate.of(2021, 2, 27))
        val onToday = makeLog("3", "茄辣西", today)

        val index = CookingHistoryIndex(
            logs = listOf(outsideBoundary, insideBoundary, onToday),
            today = today,
            zoneId = shanghaiZone
        )

        assertEquals(LocalDate.of(2021, 2, 28), index.windowStart)
        assertTrue(index.isInThreeYearWindow(LocalDate.of(2021, 2, 28)))
        assertFalse(index.isInThreeYearWindow(LocalDate.of(2021, 2, 27)))

        val stats = index.threeYearStats()
        assertEquals(2, stats.cookedDays)
        assertEquals(2, stats.totalDishes)
        assertEquals(2, stats.uniqueDishes)

        // 更早的历史记录仍可通过年份筛选与最早月份触达，不被截断丢失
        assertEquals(YearMonth.of(2021, 2), index.earliestMonth)
        assertEquals(2, index.filteredDayGroups(yearFilter = 2021).size)
        assertEquals(2, index.filteredDayGroups(yearFilter = null).size)
    }

    @Test
    fun calendarGridAndSameDayMultipleDishes_sortAndFilterRevertedCorrectly() {
        val today = LocalDate.of(2026, 12, 31)
        val dec25 = LocalDate.of(2026, 12, 25)
        val lunch = makeLog("A", "蒜蓉小油菜", dec25, hour = 12, minute = 15, ingredientNames = listOf("小油菜"))
        val dinner = makeLog("B", "茄辣西", dec25, hour = 18, minute = 45, ingredientNames = listOf("茄子", "青椒"))
        val reverted = makeLog("C", "误点菜谱", dec25, hour = 19, minute = 0, reverted = true)

        val index = CookingHistoryIndex(
            logs = listOf(lunch, reverted, dinner),
            today = today,
            zoneId = shanghaiZone
        )

        // 有效记录倒序：晚餐在前，午餐在后，不包含已撤销
        val activeLogs = index.logsForDay(dec25, includeReverted = false)
        assertEquals(listOf("B", "A"), activeLogs.map { it.id })

        // 开启显示已撤销时 3 条都在
        val allLogs = index.logsForDay(dec25, includeReverted = true)
        assertEquals(listOf("C", "B", "A"), allLogs.map { it.id })
        assertTrue(index.hasAnyRevertedLogs)

        // 2026年12月网格：长度必为 7 的倍数，12月25日标记 2 道有效菜、1 道已撤销
        val grid = index.buildMonthGrid(YearMonth.of(2026, 12))
        assertEquals(0, grid.size % 7)
        val cell25 = grid.first { it.date == dec25 }
        assertEquals(2, cell25.activeCount)
        assertEquals(1, cell25.revertedCount)
        assertFalse(cell25.isFuture)

        val monthStats = index.monthStats(YearMonth.of(2026, 12))
        assertEquals(1, monthStats.cookedDays)
        assertEquals(2, monthStats.totalDishes)

        // 关键词搜索同时支持菜名与消耗食材名
        assertEquals(1, index.filteredDayGroups(query = "茄子").size)
        assertEquals(listOf("B"), index.filteredDayGroups(query = "茄子").first().logs.map { it.id })
        assertEquals(1, index.filteredDayGroups(query = "油菜").size)
        assertTrue(index.filteredDayGroups(query = "不存在的菜").isEmpty())
    }

    @Test
    fun emptyLogs_andLatestCookedDate() {
        val today = LocalDate.of(2026, 12, 31)
        val emptyIndex = CookingHistoryIndex(logs = emptyList(), today = today, zoneId = shanghaiZone)
        assertNull(emptyIndex.latestCookedDate())
        assertEquals(listOf(2026, 2025, 2024), emptyIndex.selectableYears)
        assertEquals(0, emptyIndex.threeYearActiveCount())

        val old = makeLog("1", "西红柿炒鸡蛋", LocalDate.of(2025, 5, 1))
        val recent = makeLog("2", "青椒肉丝", LocalDate.of(2026, 11, 20))
        val index = CookingHistoryIndex(logs = listOf(old, recent), today = today, zoneId = shanghaiZone)
        assertEquals(LocalDate.of(2026, 11, 20), index.latestCookedDate())
    }

    @Test
    fun crossYearBoundary_includesExactThreeYearDayAndSeparatesPriorYear() {
        val today = LocalDate.of(2026, 12, 30)
        val exactStart = makeLog("1", "红烧排骨", LocalDate.of(2023, 12, 30))
        val oneDayBefore = makeLog("2", "清蒸鲈鱼", LocalDate.of(2023, 12, 29))
        val dec31Of2023 = makeLog("3", "糖醋里脊", LocalDate.of(2023, 12, 31))

        val index = CookingHistoryIndex(
            logs = listOf(oneDayBefore, exactStart, dec31Of2023),
            today = today,
            zoneId = shanghaiZone
        )

        assertEquals(LocalDate.of(2023, 12, 30), index.windowStart)
        assertTrue(index.isInThreeYearWindow(LocalDate.of(2023, 12, 30)))
        assertFalse(index.isInThreeYearWindow(LocalDate.of(2023, 12, 29)))
        assertEquals(2, index.filteredDayGroups(yearFilter = null).size)
        assertEquals(3, index.filteredDayGroups(yearFilter = 2023).size)
        assertTrue(2023 in index.selectableYears)
    }
}
