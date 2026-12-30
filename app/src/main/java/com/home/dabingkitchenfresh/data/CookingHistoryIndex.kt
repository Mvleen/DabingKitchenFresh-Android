package com.home.dabingkitchenfresh.data

import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.IsoTime
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * 某自然日的烹饪记录分组（按时间倒序）
 */
data class CookingDayGroup(
    val date: LocalDate,
    val logs: List<CookingLog>
)

/**
 * 月历单格数据（date == null 表示首尾占位空位）
 */
data class CalendarDayCell(
    val date: LocalDate?,
    val activeCount: Int = 0,
    val revertedCount: Int = 0,
    val isInThreeYearWindow: Boolean = false,
    val isFuture: Boolean = false,
    val isToday: Boolean = false
)

/**
 * 烹饪历史聚合统计（仅计入未撤销的有效记录）
 */
data class HistorySummaryStats(
    val cookedDays: Int,
    val totalDishes: Int,
    val uniqueDishes: Int
)

/**
 * 做饭历史跨三年索引与查询引擎（纯 Kotlin，支持 JVM 单测与 Compose 记忆化）
 */
class CookingHistoryIndex(
    logs: List<CookingLog>,
    val today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault()
) {
    /** 过去三年窗口起算日（自动安全处理闰年 2 月 29 日） */
    val windowStart: LocalDate = today.minusYears(HISTORY_YEARS)

    private val sortedAllLogs: List<CookingLog>
    private val logsByDate: Map<LocalDate, List<CookingLog>>
    private val activeCountByDate: Map<LocalDate, Int>
    private val revertedCountByDate: Map<LocalDate, Int>
    private val activeDaysByMonth: Map<YearMonth, Int>
    private val activeDishesByMonth: Map<YearMonth, Int>

    val earliestMonth: YearMonth
    val latestMonth: YearMonth = YearMonth.from(today)
    val selectableYears: List<Int>
    val hasAnyRevertedLogs: Boolean

    init {
        val entries = logs.map { log ->
            val instant = IsoTime.parseInstant(log.cookedAt)
            val date = IsoTime.parseLocalDate(log.cookedAt, zoneId)
            IndexedLog(log = log, instant = instant, date = date)
        }.sortedWith(INDEXED_LOG_COMPARATOR)

        sortedAllLogs = entries.map { it.log }
        hasAnyRevertedLogs = entries.any { it.log.isReverted }

        val byDate = LinkedHashMap<LocalDate, MutableList<CookingLog>>()
        val activeByDate = HashMap<LocalDate, Int>()
        val revertedByDate = HashMap<LocalDate, Int>()
        val monthDays = HashMap<YearMonth, MutableSet<LocalDate>>()
        val monthDishes = HashMap<YearMonth, Int>()

        var earliestLogDate: LocalDate? = null

        for (entry in entries) {
            val d = entry.date
            if (earliestLogDate == null || d.isBefore(earliestLogDate)) {
                earliestLogDate = d
            }
            byDate.getOrPut(d) { mutableListOf() }.add(entry.log)
            if (entry.log.isReverted) {
                revertedByDate[d] = (revertedByDate[d] ?: 0) + 1
            } else {
                activeByDate[d] = (activeByDate[d] ?: 0) + 1
                val ym = YearMonth.from(d)
                monthDays.getOrPut(ym) { HashSet() }.add(d)
                monthDishes[ym] = (monthDishes[ym] ?: 0) + 1
            }
        }

        logsByDate = byDate
        activeCountByDate = activeByDate
        revertedCountByDate = revertedByDate
        activeDaysByMonth = monthDays.mapValues { it.value.size }
        activeDishesByMonth = monthDishes

        val windowStartMonth = YearMonth.from(windowStart)
        earliestMonth = if (earliestLogDate != null) {
            val logMonth = YearMonth.from(earliestLogDate)
            if (logMonth.isBefore(windowStartMonth)) logMonth else windowStartMonth
        } else {
            windowStartMonth
        }

        // 默认展示近 3 个自然年，并自动纳入更早存在记录的年份（不丢历史）
        val yearSet = linkedSetOf(today.year, today.year - 1, today.year - 2)
        for (date in byDate.keys) {
            if (!date.isAfter(today)) {
                yearSet.add(date.year)
            }
        }
        selectableYears = yearSet.sortedDescending()
    }

    fun isInThreeYearWindow(date: LocalDate): Boolean =
        !date.isBefore(windowStart) && !date.isAfter(today)

    fun logsForDay(date: LocalDate, includeReverted: Boolean = false): List<CookingLog> {
        val list = logsByDate[date] ?: return emptyList()
        return if (includeReverted) list else list.filter { !it.isReverted }
    }

    fun activeDishCountForMonth(month: YearMonth): Int = activeDishesByMonth[month] ?: 0

    fun activeDayCountForMonth(month: YearMonth): Int = activeDaysByMonth[month] ?: 0

    fun threeYearStats(): HistorySummaryStats = computeStats { date ->
        isInThreeYearWindow(date)
    }

    fun monthStats(month: YearMonth): HistorySummaryStats = computeStats { date ->
        date.year == month.year && date.month == month.month
    }

    fun activeCountForYear(year: Int): Int {
        var total = 0
        for ((date, count) in activeCountByDate) {
            if (date.year == year) total += count
        }
        return total
    }

    fun threeYearActiveCount(): Int {
        var total = 0
        for ((date, count) in activeCountByDate) {
            if (isInThreeYearWindow(date)) total += count
        }
        return total
    }

    fun latestCookedDate(includeReverted: Boolean = false): LocalDate? {
        for ((date, list) in logsByDate) {
            if (date.isAfter(today)) continue
            if (includeReverted || list.any { !it.isReverted }) {
                return date
            }
        }
        return null
    }

    /** 构造周一至周日 7 列月历网格 */
    fun buildMonthGrid(month: YearMonth): List<CalendarDayCell> {
        val firstDay = month.atDay(1)
        val leadingEmpty = firstDay.dayOfWeek.value - 1 // Monday=1 -> 0
        val totalDays = month.lengthOfMonth()
        val cells = ArrayList<CalendarDayCell>(42)

        repeat(leadingEmpty) {
            cells.add(CalendarDayCell(date = null))
        }
        for (day in 1..totalDays) {
            val d = month.atDay(day)
            cells.add(
                CalendarDayCell(
                    date = d,
                    activeCount = activeCountByDate[d] ?: 0,
                    revertedCount = revertedCountByDate[d] ?: 0,
                    isInThreeYearWindow = isInThreeYearWindow(d),
                    isFuture = d.isAfter(today),
                    isToday = d == today
                )
            )
        }
        val rem = cells.size % 7
        if (rem != 0) {
            repeat(7 - rem) {
                cells.add(CalendarDayCell(date = null))
            }
        }
        return cells
    }

    /**
     * 按年份与关键词筛选按天倒序分组的历史列表：
     * - yearFilter == null 表示聚焦近三年窗口 [windowStart, today]；
     * - yearFilter != null 表示筛选指定整年；
     * - query 匹配菜名或消耗食材名（不区分大小写）。
     */
    fun filteredDayGroups(
        yearFilter: Int? = null,
        query: String = "",
        includeReverted: Boolean = false
    ): List<CookingDayGroup> {
        val normalizedQuery = query.trim().lowercase()
        val result = ArrayList<CookingDayGroup>()

        for ((date, list) in logsByDate) {
            val matchesTime = if (yearFilter == null) {
                isInThreeYearWindow(date)
            } else {
                date.year == yearFilter
            }
            if (!matchesTime) continue

            val matchedLogs = list.filter { log ->
                if (!includeReverted && log.isReverted) return@filter false
                if (normalizedQuery.isEmpty()) return@filter true
                log.recipeName.lowercase().contains(normalizedQuery) ||
                    log.deductions.any { it.ingredientName.lowercase().contains(normalizedQuery) }
            }
            if (matchedLogs.isNotEmpty()) {
                result.add(CookingDayGroup(date = date, logs = matchedLogs))
            }
        }
        return result
    }

    private inline fun computeStats(datePredicate: (LocalDate) -> Boolean): HistorySummaryStats {
        var days = 0
        var dishes = 0
        val uniqueNames = HashSet<String>()
        for ((date, list) in logsByDate) {
            if (!datePredicate(date)) continue
            var dayActive = 0
            for (log in list) {
                if (log.isReverted) continue
                dayActive++
                dishes++
                uniqueNames.add(log.recipeName.trim())
            }
            if (dayActive > 0) days++
        }
        return HistorySummaryStats(
            cookedDays = days,
            totalDishes = dishes,
            uniqueDishes = uniqueNames.size
        )
    }

    private data class IndexedLog(
        val log: CookingLog,
        val instant: Instant?,
        val date: LocalDate
    )

    companion object {
        const val HISTORY_YEARS: Long = 3L

        private val INDEXED_LOG_COMPARATOR = Comparator<IndexedLog> { lhs, rhs ->
            val lTime = lhs.instant
            val rTime = rhs.instant
            when {
                lTime != null && rTime != null && lTime != rTime -> rTime.compareTo(lTime)
                lTime != null && rTime == null -> -1
                lTime == null && rTime != null -> 1
                else -> lhs.log.id.compareTo(rhs.log.id)
            }
        }

        /** 按烹饪时间倒序稳定排列（与 NasSyncEngine.mergeCookingLogs 保持一致） */
        fun sortLogsDescending(logs: List<CookingLog>): List<CookingLog> {
            return logs.sortedWith { lhs, rhs ->
                val lTime = IsoTime.parseInstant(lhs.cookedAt)
                val rTime = IsoTime.parseInstant(rhs.cookedAt)
                when {
                    lTime != null && rTime != null && lTime != rTime -> rTime.compareTo(lTime)
                    lTime != null && rTime == null -> -1
                    lTime == null && rTime != null -> 1
                    else -> lhs.id.compareTo(rhs.id)
                }
            }
        }
    }
}
