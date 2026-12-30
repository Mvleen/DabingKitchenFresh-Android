package com.home.dabingkitchenfresh.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.home.dabingkitchenfresh.data.CalendarDayCell
import com.home.dabingkitchenfresh.data.CookingDayGroup
import com.home.dabingkitchenfresh.data.CookingHistoryIndex
import com.home.dabingkitchenfresh.data.ImageStorage
import com.home.dabingkitchenfresh.data.KitchenRepository
import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.ui.components.EmptyKitchenCard
import com.home.dabingkitchenfresh.ui.components.KitchenCard
import com.home.dabingkitchenfresh.ui.components.PreviewPhotoItem
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class HistoryViewMode(val label: String) {
    CALENDAR("做饭日历"),
    TIMELINE("三年明细")
}

private enum class ManualMealSlot(val label: String, val defaultHour: Int, val defaultMinute: Int) {
    BREAKFAST("早餐", 8, 30),
    LUNCH("午餐", 12, 30),
    DINNER("晚餐", 18, 30)
}

private val MANUAL_DISH_EMOJIS = listOf(
    "🍳", "🥘", "🍲", "🥗", "🍜", "🥟", "🥩", "🥬", "🐟", "🍚", "🍗", "🌶️"
)

private val WEEKDAY_HEADERS = listOf("一", "二", "三", "四", "五", "六", "日")

private val TIME_ONLY_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)

private fun formatFullChineseDate(date: LocalDate): String {
    val week = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }
    return "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · $week"
}

private fun formatClockTime(isoRaw: String): String {
    val instant = IsoTime.parseInstant(isoRaw) ?: return ""
    return TIME_ONLY_FORMATTER.format(instant.atZone(ZoneId.systemDefault()))
}

/**
 * 「做饭历史」主页面：
 * - 支持「做饭日历」与「三年明细」双视图切换
 * - 覆盖过去三年（自动兼容闰年及更早已有记录），支持快捷年月跳转与菜名/食材搜索
 * - 支持手动补记过去某天做的菜（不扣减当前冰箱库存，自动同步三端）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingHistoryScreen(
    repository: KitchenRepository,
    imageStorage: ImageStorage,
    onNavigateBack: () -> Unit,
    onOpenRecipeDetail: (String) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KitchenTheme.colors
    val uiState by repository.state.collectAsState()
    val today = uiState.todayDate

    BackHandler(onBack = onNavigateBack)

    val historyIndex = remember(uiState.cookingLogs, today) {
        CookingHistoryIndex(logs = uiState.cookingLogs, today = today)
    }
    val recipesById = remember(uiState.recipes) {
        uiState.recipes.associateBy { it.id }
    }
    val threeYearStats = remember(historyIndex) { historyIndex.threeYearStats() }

    // 浏览状态使用 rememberSaveable 持久化，旋转屏幕或跳菜谱详情返回不丢进度
    var viewModeName by rememberSaveable { mutableStateOf(HistoryViewMode.CALENDAR.name) }
    var displayedMonthStr by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    var selectedDateEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var lastSeenTodayEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var showReverted by rememberSaveable { mutableStateOf(false) }

    // 明细模式状态
    var selectedYearFilter by rememberSaveable { mutableStateOf<Int?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val viewMode = remember(viewModeName) {
        runCatching { HistoryViewMode.valueOf(viewModeName) }.getOrDefault(HistoryViewMode.CALENDAR)
    }
    val displayedMonth = remember(displayedMonthStr, today) {
        runCatching { YearMonth.parse(displayedMonthStr) }.getOrDefault(YearMonth.from(today))
    }
    val selectedDate = remember(selectedDateEpochDay) {
        LocalDate.ofEpochDay(selectedDateEpochDay)
    }

    // 跨午夜或时钟变化时自动推进「今天」或夹紧越界日期/月份
    LaunchedEffect(today, historyIndex.earliestMonth, historyIndex.latestMonth) {
        val oldToday = LocalDate.ofEpochDay(lastSeenTodayEpochDay)
        val curSelected = LocalDate.ofEpochDay(selectedDateEpochDay)
        if (today != oldToday) {
            lastSeenTodayEpochDay = today.toEpochDay()
            if (curSelected == oldToday) {
                selectedDateEpochDay = today.toEpochDay()
                displayedMonthStr = YearMonth.from(today).toString()
                return@LaunchedEffect
            }
        }
        if (curSelected.isAfter(today)) {
            selectedDateEpochDay = today.toEpochDay()
        }
        val curYm = runCatching { YearMonth.parse(displayedMonthStr) }.getOrDefault(YearMonth.from(today))
        val clampedYm = when {
            curYm.isBefore(historyIndex.earliestMonth) -> historyIndex.earliestMonth
            curYm.isAfter(historyIndex.latestMonth) -> historyIndex.latestMonth
            else -> curYm
        }
        if (clampedYm != curYm) {
            displayedMonthStr = clampedYm.toString()
        }
    }

    // 弹窗状态
    var showMonthPicker by remember { mutableStateOf(false) }
    var manualEntryInitialDate by remember { mutableStateOf<LocalDate?>(null) }
    var confirmingRevertLog by remember { mutableStateOf<CookingLog?>(null) }

    val monthGrid = remember(historyIndex, displayedMonth) {
        historyIndex.buildMonthGrid(displayedMonth)
    }
    val monthStats = remember(historyIndex, displayedMonth) {
        historyIndex.monthStats(displayedMonth)
    }
    val selectedDayLogs = remember(historyIndex, selectedDate, showReverted) {
        historyIndex.logsForDay(selectedDate, includeReverted = showReverted)
    }
    val timelineGroups = remember(historyIndex, selectedYearFilter, searchQuery, showReverted) {
        historyIndex.filteredDayGroups(
            yearFilter = selectedYearFilter,
            query = searchQuery,
            includeReverted = showReverted
        )
    }
    val latestCookedDate = remember(historyIndex, showReverted) {
        historyIndex.latestCookedDate(includeReverted = showReverted)
    }

    fun jumpToDateInCalendar(date: LocalDate) {
        val clamped = if (date.isAfter(today)) today else date
        selectedDateEpochDay = clamped.toEpochDay()
        displayedMonthStr = YearMonth.from(clamped).toString()
        viewModeName = HistoryViewMode.CALENDAR.name
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = semantic.groupedBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "做饭历史",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                actions = {
                    if (historyIndex.hasAnyRevertedLogs) {
                        IconButton(onClick = { showReverted = !showReverted }) {
                            Icon(
                                imageVector = if (showReverted) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (showReverted) "隐藏已撤销记录" else "显示已撤销记录",
                                tint = if (showReverted) semantic.warmOrange else semantic.secondaryText
                            )
                        }
                    }
                    Button(
                        onClick = {
                            manualEntryInitialDate = if (viewMode == HistoryViewMode.CALENDAR) selectedDate else today
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semantic.warmOrange,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "补记",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = semantic.groupedBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 顶部近三年概览 + 视图切换器
            item(key = "header_summary") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThreeYearSummaryBanner(
                        cookedDays = threeYearStats.cookedDays,
                        totalDishes = threeYearStats.totalDishes,
                        uniqueDishes = threeYearStats.uniqueDishes,
                        windowStart = historyIndex.windowStart,
                        today = today
                    )
                    HistoryModeSwitcher(
                        mode = viewMode,
                        onSelectMode = { viewModeName = it.name }
                    )
                }
            }

            if (viewMode == HistoryViewMode.CALENDAR) {
                // 2A. 日历卡片
                item(key = "calendar_card") {
                    CookingCalendarCard(
                        displayedMonth = displayedMonth,
                        earliestMonth = historyIndex.earliestMonth,
                        latestMonth = historyIndex.latestMonth,
                        selectedDate = selectedDate,
                        today = today,
                        showReverted = showReverted,
                        cells = monthGrid,
                        monthCookedDays = monthStats.cookedDays,
                        monthTotalDishes = monthStats.totalDishes,
                        onPrevMonth = {
                            if (displayedMonth.isAfter(historyIndex.earliestMonth)) {
                                displayedMonthStr = displayedMonth.minusMonths(1).toString()
                            }
                        },
                        onNextMonth = {
                            if (displayedMonth.isBefore(historyIndex.latestMonth)) {
                                displayedMonthStr = displayedMonth.plusMonths(1).toString()
                            }
                        },
                        onOpenMonthPicker = { showMonthPicker = true },
                        onJumpToday = { jumpToDateInCalendar(today) },
                        onSelectDate = { date ->
                            selectedDateEpochDay = date.toEpochDay()
                            displayedMonthStr = YearMonth.from(date).toString()
                        }
                    )
                }

                // 2B. 选中日期详情头
                item(key = "selected_day_header") {
                    SelectedDaySectionHeader(
                        date = selectedDate,
                        activeCount = selectedDayLogs.count { !it.isReverted },
                        onAddForDay = { manualEntryInitialDate = selectedDate }
                    )
                }

                // 2C. 选中日期菜品列表或空态
                if (selectedDayLogs.isEmpty()) {
                    item(key = "selected_day_empty") {
                        EmptyKitchenCard(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "这一天还没有做菜记录",
                            description = "可以点下方按钮补记这天做过的菜（不会扣减当前冰箱库存）。"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilledTonalButton(
                                    onClick = { manualEntryInitialDate = selectedDate },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditCalendar,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("补记这天")
                                }
                                if (latestCookedDate != null && latestCookedDate != selectedDate) {
                                    OutlinedButton(
                                        onClick = { jumpToDateInCalendar(latestCookedDate) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("看最近一次")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(items = selectedDayLogs, key = { "cal_${it.id}" }) { log ->
                        CookingHistoryLogCard(
                            log = log,
                            linkedRecipe = recipesById[log.recipeId],
                            imageStorage = imageStorage,
                            onOpenRecipe = onOpenRecipeDetail,
                            onInspectPhoto = onInspectPhoto,
                            onRequestRevert = { confirmingRevertLog = log }
                        )
                    }
                }
            } else {
                // 3A. 三年明细搜索与年份胶囊筛选
                item(key = "timeline_filters") {
                    TimelineFilterBar(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedYear = selectedYearFilter,
                        selectableYears = historyIndex.selectableYears,
                        threeYearCount = historyIndex.threeYearActiveCount(),
                        yearCountProvider = { historyIndex.activeCountForYear(it) },
                        onSelectYear = { selectedYearFilter = it }
                    )
                }

                // 3B. 按自然日倒序分组列表
                if (timelineGroups.isEmpty()) {
                    item(key = "timeline_empty") {
                        EmptyKitchenCard(
                            icon = Icons.Rounded.History,
                            title = if (searchQuery.isNotBlank()) "没有找到「$searchQuery」相关记录" else "该时间范围内暂无做菜记录",
                            description = if (searchQuery.isNotBlank()) {
                                "换个菜名或食材关键词试试，或切换到「近三年全部」。"
                            } else {
                                "每次做菜确认后会自动记录，也可以点右上角「补记」补录过去做过的菜。"
                            }
                        ) {
                            if (searchQuery.isNotBlank() || selectedYearFilter != null) {
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedYearFilter = null
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("重置筛选")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { manualEntryInitialDate = today },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("补记一道菜")
                                }
                            }
                        }
                    }
                } else {
                    items(items = timelineGroups, key = { "grp_${it.date}" }) { group ->
                        TimelineDayGroupCard(
                            group = group,
                            recipesById = recipesById,
                            imageStorage = imageStorage,
                            onJumpToCalendar = { jumpToDateInCalendar(group.date) },
                            onOpenRecipe = onOpenRecipeDetail,
                            onInspectPhoto = onInspectPhoto,
                            onRequestRevert = { confirmingRevertLog = it }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }

    // 快捷年月跳转弹窗
    if (showMonthPicker) {
        YearMonthQuickPickerDialog(
            currentMonth = displayedMonth,
            earliestMonth = historyIndex.earliestMonth,
            latestMonth = historyIndex.latestMonth,
            monthDishCount = { historyIndex.activeDishCountForMonth(it) },
            onSelectMonth = { ym ->
                displayedMonthStr = ym.toString()
                if (selectedDate.year != ym.year || selectedDate.month != ym.month) {
                    val firstOfMonth = ym.atDay(1)
                    val floorDate = maxOf(firstOfMonth, historyIndex.windowStart)
                    val candidate = when {
                        ym == YearMonth.from(today) -> today
                        YearMonth.from(floorDate) == ym -> floorDate
                        else -> firstOfMonth
                    }
                    selectedDateEpochDay = minOf(candidate, today).toEpochDay()
                }
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false }
        )
    }

    // 补记历史做菜弹窗
    val manualDate = manualEntryInitialDate
    if (manualDate != null) {
        ManualCookLogDialog(
            initialDate = manualDate,
            windowStart = historyIndex.windowStart,
            today = today,
            recipes = uiState.recipes,
            imageStorage = imageStorage,
            onConfirm = { recipeId, name, emoji, date, hour, minute ->
                val created = repository.addManualCookingLog(
                    recipeId = recipeId,
                    recipeName = name,
                    recipeEmoji = emoji,
                    cookedDate = date,
                    hour = hour,
                    minute = minute
                )
                manualEntryInitialDate = null
                if (created != null) {
                    selectedDateEpochDay = date.toEpochDay()
                    displayedMonthStr = YearMonth.from(date).toString()
                }
            },
            onDismiss = { manualEntryInitialDate = null }
        )
    }

    // 撤销/删除记录二次确认弹窗
    val targetRevert = confirmingRevertLog
    if (targetRevert != null) {
        val hasDeductions = targetRevert.deductions.isNotEmpty()
        AlertDialog(
            onDismissRequest = { confirmingRevertLog = null },
            title = {
                Text(
                    text = if (hasDeductions) "撤销本次做菜扣减？" else "删除这条做菜记录？",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (hasDeductions) {
                        "将把「${targetRevert.recipeName}」标记为已撤销，并按原始保质期批次还原当时扣减的食材库存。"
                    } else {
                        "将从做饭历史日历中移除「${targetRevert.recipeName}」（跨端同步生效，不会改动当前冰箱库存）。"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingRevertLog = null
                        repository.revertCookingLog(targetRevert.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasDeductions) semantic.warmOrange else semantic.coralRed
                    )
                ) {
                    Text(if (hasDeductions) "确认撤销" else "确认删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingRevertLog = null }) {
                    Text("取消")
                }
            }
        )
    }
}

// MARK: - 顶部概览与模式切换

@Composable
private fun ThreeYearSummaryBanner(
    cookedDays: Int,
    totalDishes: Int,
    uniqueDishes: Int,
    windowStart: LocalDate,
    today: LocalDate
) {
    val semantic = KitchenTheme.colors
    KitchenCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "近三年下厨足迹",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${windowStart.year}.${windowStart.monthValue}.${windowStart.dayOfMonth} – ${today.year}.${today.monthValue}.${today.dayOfMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactStatMetric(value = "$cookedDays", label = "天开火", accent = semantic.warmOrange)
                CompactStatMetric(value = "$totalDishes", label = "道菜", accent = semantic.freshGreen)
                CompactStatMetric(value = "$uniqueDishes", label = "种菜品", accent = semantic.tealAccent)
            }
        }
    }
}

@Composable
private fun CompactStatMetric(value: String, label: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KitchenTheme.colors.secondaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryModeSwitcher(
    mode: HistoryViewMode,
    onSelectMode: (HistoryViewMode) -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = semantic.subtleFill,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HistoryViewMode.entries.forEach { tab ->
                val selected = tab == mode
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) semantic.cardSurface else Color.Transparent,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectMode(tab) }
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) semantic.warmOrange else semantic.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

// MARK: - 日历卡片与网格

@Composable
private fun CookingCalendarCard(
    displayedMonth: YearMonth,
    earliestMonth: YearMonth,
    latestMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    showReverted: Boolean,
    cells: List<CalendarDayCell>,
    monthCookedDays: Int,
    monthTotalDishes: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val semantic = KitchenTheme.colors
    val canPrev = displayedMonth.isAfter(earliestMonth)
    val canNext = displayedMonth.isBefore(latestMonth)
    val isCurrentMonth = displayedMonth == YearMonth.from(today)

    KitchenCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
        // 顶栏年月切换
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevMonth, enabled = canPrev, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "上个月",
                    tint = if (canPrev) MaterialTheme.colorScheme.onSurface else semantic.secondaryText.copy(alpha = 0.35f)
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = semantic.subtleFill,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenMonthPicker)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${displayedMonth.year}年${displayedMonth.monthValue}月",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "选择年月",
                        modifier = Modifier.size(18.dp),
                        tint = semantic.warmOrange
                    )
                }
            }

            IconButton(onClick = onNextMonth, enabled = canNext, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "下个月",
                    tint = if (canNext) MaterialTheme.colorScheme.onSurface else semantic.secondaryText.copy(alpha = 0.35f)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (!isCurrentMonth || selectedDate != today) {
                TextButton(
                    onClick = onJumpToday,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = semantic.warmOrange
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "今天",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = semantic.warmOrange
                    )
                }
            }
        }

        // 本月小结
        Text(
            text = if (monthTotalDishes > 0) {
                "本月开火 $monthCookedDays 天 · 共做 $monthTotalDishes 道菜"
            } else {
                "本月暂无有效做菜记录（点击任意日期可查看或补记）"
            },
            style = MaterialTheme.typography.labelSmall,
            color = semantic.secondaryText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // 星期头
        Row(modifier = Modifier.fillMaxWidth()) {
            WEEKDAY_HEADERS.forEachIndexed { index, label ->
                val isWeekend = index >= 5
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isWeekend) semantic.warmOrange.copy(alpha = 0.8f) else semantic.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 7 列日期网格
        val weeks = remember(cells) { cells.chunked(7) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            weeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    week.forEach { cell ->
                        CalendarDayCellView(
                            cell = cell,
                            isSelected = cell.date == selectedDate,
                            showReverted = showReverted,
                            onSelect = { cell.date?.let(onSelectDate) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCellView(
    cell: CalendarDayCell,
    isSelected: Boolean,
    showReverted: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = KitchenTheme.colors
    val date = cell.date
    if (date == null) {
        Box(modifier = modifier.aspectRatio(1f))
        return
    }

    val clickable = !cell.isFuture
    val hasCooked = cell.activeCount > 0
    val hasRevertedOnly = showReverted && !hasCooked && cell.revertedCount > 0

    val bgColor = when {
        isSelected -> semantic.warmOrange
        hasCooked -> semantic.warmOrange.copy(alpha = if (cell.activeCount >= 2) 0.18f else 0.10f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> Color.White
        cell.isFuture -> semantic.secondaryText.copy(alpha = 0.35f)
        cell.isToday -> semantic.warmOrange
        !cell.isInThreeYearWindow && !hasCooked -> semantic.secondaryText.copy(alpha = 0.65f)
        hasCooked -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (cell.isToday && !isSelected) {
                    Modifier.border(1.4.dp, semantic.warmOrange.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .then(if (clickable) Modifier.clickable(onClick = onSelect) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || cell.isToday || hasCooked) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            if (hasCooked) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val dotCount = minOf(cell.activeCount, 3)
                    val dotColor = if (isSelected) Color.White else semantic.warmOrange
                    repeat(dotCount) {
                        Box(
                            modifier = Modifier
                                .size(if (dotCount == 1) 5.dp else 4.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            } else if (hasRevertedOnly) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White.copy(alpha = 0.75f) else semantic.secondaryText.copy(alpha = 0.45f))
                )
            } else {
                Spacer(modifier = Modifier.height(5.dp))
            }
        }
    }
}

// MARK: - 当日详情区与复用菜品卡片

@Composable
private fun SelectedDaySectionHeader(
    date: LocalDate,
    activeCount: Int,
    onAddForDay: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = formatFullChineseDate(date),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (activeCount > 0) "共做了 $activeCount 道菜" else "暂无有效做菜记录",
                style = MaterialTheme.typography.labelSmall,
                color = if (activeCount > 0) semantic.warmOrange else semantic.secondaryText
            )
        }
        TextButton(
            onClick = onAddForDay,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = semantic.warmOrange
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "补记这天",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = semantic.warmOrange
            )
        }
    }
}

@Composable
private fun CookingHistoryLogCard(
    log: CookingLog,
    linkedRecipe: Recipe?,
    imageStorage: ImageStorage,
    onOpenRecipe: (String) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onRequestRevert: () -> Unit
) {
    KitchenCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
        CookingHistoryLogRowContent(
            log = log,
            linkedRecipe = linkedRecipe,
            imageStorage = imageStorage,
            onOpenRecipe = onOpenRecipe,
            onInspectPhoto = onInspectPhoto,
            onRequestRevert = onRequestRevert
        )
    }
}

@Composable
private fun CookingHistoryLogRowContent(
    log: CookingLog,
    linkedRecipe: Recipe?,
    imageStorage: ImageStorage,
    onOpenRecipe: (String) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onRequestRevert: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val context = LocalContext.current
    val filename = linkedRecipe?.imageFilename?.takeIf { it.isNotBlank() }
    val validPhotoFile = remember(filename) {
        filename?.let { imageStorage.getImageFile(it) }?.takeIf { it.exists() }
    }
    val hasDeductions = log.deductions.isNotEmpty()
    val clockText = remember(log.cookedAt) { formatClockTime(log.cookedAt) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (linkedRecipe != null) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenRecipe(linkedRecipe.id) }
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 菜品实拍图或 Emoji 徽章
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (validPhotoFile != null && filename != null) {
                        Modifier.clickable {
                            onInspectPhoto(PreviewPhotoItem(imageFilename = filename, title = log.recipeName))
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (validPhotoFile != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(validPhotoFile)
                        .crossfade(true)
                        .build(),
                    contentDescription = log.recipeName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val startColor = linkedRecipe?.let { Color(it.theme.gradientStartHex) } ?: semantic.warmOrange
                val endColor = linkedRecipe?.let { Color(it.theme.gradientEndHex) } ?: semantic.flameEnd
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(startColor.copy(alpha = 0.22f), endColor.copy(alpha = 0.14f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = log.recipeEmoji.ifBlank { "🍳" }, fontSize = 26.sp)
                }
            }
        }

        // 菜名、时间与扣减摘要
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = log.recipeName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (log.isReverted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (log.isReverted) semantic.secondaryText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (log.isReverted) {
                    Surface(shape = CircleShape, color = semantic.subtleFill) {
                        Text(
                            text = if (hasDeductions) "已撤销" else "已删除",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.secondaryText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                } else if (!hasDeductions) {
                    Surface(shape = CircleShape, color = semantic.tealAccent.copy(alpha = 0.12f)) {
                        Text(
                            text = "未扣库存",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.tealAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                if (linkedRecipe != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "查看菜谱",
                        tint = semantic.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (clockText.isNotEmpty()) {
                Text(
                    text = "做菜时间 $clockText",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText
                )
            }

            if (hasDeductions) {
                val summary = remember(log.deductions) {
                    log.deductions.joinToString(" · ") {
                        "${it.ingredientName} -${QuantityFormatter.format(it.deductedAmount)}${it.unit}"
                    }
                }
                Text(
                    text = "消耗：$summary",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 操作按钮
        if (!log.isReverted) {
            IconButton(onClick = onRequestRevert, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (hasDeductions) Icons.Rounded.Restore else Icons.Rounded.DeleteOutline,
                    contentDescription = if (hasDeductions) "撤销扣减" else "删除记录",
                    tint = if (hasDeductions) semantic.warmOrange else semantic.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// MARK: - 三年明细筛选与按天分组卡片

@Composable
private fun TimelineFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedYear: Int?,
    selectableYears: List<Int>,
    threeYearCount: Int,
    yearCountProvider: (Int) -> Int,
    onSelectYear: (Int?) -> Unit
) {
    val semantic = KitchenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("搜过去三年做过的菜名或食材…", style = MaterialTheme.typography.bodyMedium) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = semantic.secondaryText)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清空搜索")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            YearFilterChip(
                label = "近三年 ($threeYearCount)",
                selected = selectedYear == null,
                onClick = { onSelectYear(null) }
            )
            selectableYears.forEach { year ->
                YearFilterChip(
                    label = "${year}年 (${yearCountProvider(year)})",
                    selected = selectedYear == year,
                    onClick = { onSelectYear(year) }
                )
            }
        }
    }
}

@Composable
private fun YearFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        shape = CircleShape,
        color = if (selected) semantic.warmOrange else semantic.cardSurface,
        border = BorderStroke(1.dp, if (selected) semantic.warmOrange else semantic.cardBorder),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun TimelineDayGroupCard(
    group: CookingDayGroup,
    recipesById: Map<String, Recipe>,
    imageStorage: ImageStorage,
    onJumpToCalendar: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onInspectPhoto: (PreviewPhotoItem) -> Unit,
    onRequestRevert: (CookingLog) -> Unit
) {
    val semantic = KitchenTheme.colors
    val activeCount = group.logs.count { !it.isReverted }

    KitchenCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatFullChineseDate(group.date),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            if (activeCount > 0) {
                Surface(shape = CircleShape, color = semantic.warmOrange.copy(alpha = 0.13f)) {
                    Text(
                        text = "$activeCount 道",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = semantic.warmOrange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            TextButton(
                onClick = onJumpToCalendar,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Text(
                    text = "日历定位",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.tealAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        HorizontalDivider(
            color = semantic.cardBorder,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            group.logs.forEachIndexed { idx, log ->
                CookingHistoryLogRowContent(
                    log = log,
                    linkedRecipe = recipesById[log.recipeId],
                    imageStorage = imageStorage,
                    onOpenRecipe = onOpenRecipe,
                    onInspectPhoto = onInspectPhoto,
                    onRequestRevert = { onRequestRevert(log) }
                )
                if (idx < group.logs.lastIndex) {
                    HorizontalDivider(color = semantic.cardBorder)
                }
            }
        }
    }
}

// MARK: - 快捷年月跳转弹窗

@Composable
private fun YearMonthQuickPickerDialog(
    currentMonth: YearMonth,
    earliestMonth: YearMonth,
    latestMonth: YearMonth,
    monthDishCount: (YearMonth) -> Int,
    onSelectMonth: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val years = remember(earliestMonth, latestMonth) {
        (latestMonth.year downTo earliestMonth.year).toList()
    }
    var pickedYear by remember { mutableIntStateOf(currentMonth.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "快捷跳转年月", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 年份胶囊栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    years.forEach { year ->
                        val selected = year == pickedYear
                        Surface(
                            shape = CircleShape,
                            color = if (selected) semantic.warmOrange else semantic.subtleFill,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { pickedYear = year }
                        ) {
                            Text(
                                text = "${year}年",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 4x3 月份网格
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..12).chunked(4).forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMonths.forEach { month ->
                                val ym = YearMonth.of(pickedYear, month)
                                val enabled = !ym.isBefore(earliestMonth) && !ym.isAfter(latestMonth)
                                val isSelected = ym == currentMonth
                                val count = monthDishCount(ym)

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> semantic.warmOrange
                                        count > 0 && enabled -> semantic.warmOrange.copy(alpha = 0.12f)
                                        else -> semantic.subtleFill.copy(alpha = if (enabled) 1f else 0.45f)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .then(if (enabled) Modifier.clickable { onSelectMonth(ym) } else Modifier)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "${month}月",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isSelected -> Color.White
                                                !enabled -> semantic.secondaryText.copy(alpha = 0.4f)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = if (count > 0) "${count}道" else " ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else semantic.warmOrange
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

// MARK: - 补记历史做菜弹窗（不扣当前冰箱库存，三端同步）

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualCookLogDialog(
    initialDate: LocalDate,
    windowStart: LocalDate,
    today: LocalDate,
    recipes: List<Recipe>,
    imageStorage: ImageStorage,
    onConfirm: (recipeId: String?, recipeName: String, recipeEmoji: String, date: LocalDate, hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val context = LocalContext.current

    val clampedInitial = remember(initialDate, today) {
        if (initialDate.isAfter(today)) today else initialDate
    }
    val effectiveMinDate = remember(windowStart, clampedInitial) {
        minOf(windowStart, clampedInitial)
    }

    var pickedDate by remember { mutableStateOf(clampedInitial) }
    var selectedMealSlot by remember { mutableStateOf(ManualMealSlot.DINNER) }
    var useCustomDish by remember { mutableStateOf(recipes.isEmpty()) }
    var recipeFilter by remember { mutableStateOf("") }
    var selectedRecipeId by remember { mutableStateOf(recipes.firstOrNull()?.id) }
    var customDishName by remember { mutableStateOf("") }
    var customDishEmoji by remember { mutableStateOf("🍳") }
    var showDatePicker by remember { mutableStateOf(false) }

    val filteredRecipes = remember(recipes, recipeFilter) {
        val q = recipeFilter.trim().lowercase()
        if (q.isEmpty()) recipes else recipes.filter { it.name.lowercase().contains(q) }
    }

    LaunchedEffect(recipes.isEmpty()) {
        if (recipes.isEmpty()) {
            useCustomDish = true
        }
    }

    LaunchedEffect(filteredRecipes) {
        if (selectedRecipeId == null || filteredRecipes.none { it.id == selectedRecipeId }) {
            selectedRecipeId = filteredRecipes.firstOrNull()?.id
        }
    }

    val selectedRecipe = remember(filteredRecipes, selectedRecipeId) {
        filteredRecipes.firstOrNull { it.id == selectedRecipeId }
    }
    val canSubmit = if (useCustomDish || recipes.isEmpty()) {
        customDishName.trim().isNotEmpty()
    } else {
        selectedRecipe != null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditCalendar,
                    contentDescription = null,
                    tint = semantic.warmOrange
                )
                Text(text = "补记做过的菜", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. 做菜日期
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "日期：${formatFullChineseDate(pickedDate)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { showDatePicker = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("改日期", color = semantic.warmOrange, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("今天" to today, "昨天" to today.minusDays(1), "前天" to today.minusDays(2))
                            .forEach { (label, d) ->
                                val selected = pickedDate == d
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) semantic.warmOrange else semantic.subtleFill,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { pickedDate = d }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                    }
                }

                // 2. 餐次时间
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("餐次", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                    ManualMealSlot.entries.forEach { slot ->
                        val selected = slot == selectedMealSlot
                        Surface(
                            shape = CircleShape,
                            color = if (selected) semantic.tealAccent else semantic.subtleFill,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedMealSlot = slot }
                        ) {
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // 3. 选菜方式切换
                if (recipes.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!useCustomDish) semantic.warmOrange.copy(alpha = 0.14f) else semantic.subtleFill,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { useCustomDish = false }
                        ) {
                            Text(
                                text = "从菜谱选择",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (!useCustomDish) semantic.warmOrange else semantic.secondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (useCustomDish) semantic.warmOrange.copy(alpha = 0.14f) else semantic.subtleFill,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { useCustomDish = true }
                        ) {
                            Text(
                                text = "自定义菜名",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (useCustomDish) semantic.warmOrange else semantic.secondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }

                if (!useCustomDish && recipes.isNotEmpty()) {
                    val trimmedFilter = recipeFilter.trim()
                    OutlinedTextField(
                        value = recipeFilter,
                        onValueChange = { recipeFilter = it },
                        placeholder = { Text("筛选已有菜谱…", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (filteredRecipes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "未在「我的菜谱」中找到「$trimmedFilter」",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.secondaryText
                            )
                            if (trimmedFilter.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = {
                                        customDishName = trimmedFilter
                                        useCustomDish = true
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("用「$trimmedFilter」作为自定义菜名补记")
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filteredRecipes.forEach { recipe ->
                                val isChosen = recipe.id == selectedRecipeId
                                val imgFile = remember(recipe.imageFilename) {
                                    recipe.imageFilename?.takeIf { it.isNotBlank() }
                                        ?.let { imageStorage.getImageFile(it) }
                                        ?.takeIf { it.exists() }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isChosen) semantic.warmOrange.copy(alpha = 0.14f) else semantic.subtleFill.copy(alpha = 0.6f),
                                    border = if (isChosen) BorderStroke(1.2.dp, semantic.warmOrange) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedRecipeId = recipe.id }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        if (imgFile != null) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context).data(imgFile).crossfade(true).build(),
                                                contentDescription = recipe.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                        } else {
                                            Text(text = recipe.emoji, fontSize = 20.sp)
                                        }
                                        Text(
                                            text = recipe.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customDishName,
                        onValueChange = { customDishName = it },
                        label = { Text("菜名") },
                        placeholder = { Text("例如：青椒土豆丝、红烧排骨") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MANUAL_DISH_EMOJIS.forEach { emoji ->
                            val selected = emoji == customDishEmoji
                            Surface(
                                shape = CircleShape,
                                color = if (selected) semantic.warmOrange.copy(alpha = 0.2f) else semantic.subtleFill,
                                border = if (selected) BorderStroke(1.2.dp, semantic.warmOrange) else null,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { customDishEmoji = emoji }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "提示：补记仅写入做饭历史并三端同步，不扣减当前冰箱库存。",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.secondaryText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val now = LocalTime.now()
                    val (hour, minute) = if (pickedDate == today && selectedMealSlot == ManualMealSlot.DINNER && now.hour < 18) {
                        now.hour to now.minute
                    } else {
                        selectedMealSlot.defaultHour to selectedMealSlot.defaultMinute
                    }
                    if (useCustomDish || recipes.isEmpty()) {
                        onConfirm(null, customDishName.trim(), customDishEmoji, pickedDate, hour, minute)
                    } else if (selectedRecipe != null) {
                        onConfirm(selectedRecipe.id, selectedRecipe.name, selectedRecipe.emoji, pickedDate, hour, minute)
                    }
                },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(containerColor = semantic.warmOrange)
            ) {
                Text("保存补记")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )

    if (showDatePicker) {
        val initialMillis = remember(pickedDate) {
            pickedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val selectableDates = remember(effectiveMinDate, today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isBefore(effectiveMinDate) && !d.isAfter(today)
                }

                override fun isSelectableYear(year: Int): Boolean = year in effectiveMinDate.year..today.year
            }
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            yearRange = effectiveMinDate.year..today.year,
            selectableDates = selectableDates
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = datePickerState.selectedDateMillis != null,
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val raw = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            pickedDate = raw.coerceIn(effectiveMinDate, today)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
