package com.home.dabingkitchenfresh.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 从菜谱做法步骤文本中自动识别出的倒计时时长项
 */
data class ParsedStepDuration(
    val id: String,
    val label: String,       // 例如 "15分钟"、"2分30秒"、"30秒"、"1.5小时"、"5分钟(3-5分)"
    val seconds: Int,
    val matchedText: String
)

/**
 * 中文厨房步骤时长解析器
 * 支持阿拉伯数字与常见中文数字（一~九十九、两、半、一刻钟）、复合时分/分秒、时间区间，
 * 内置中式菜谱常见误匹配防护（如“七分熟”“八分满”“六分热”“十分入味”“三分之一”等）。
 */
object StepDurationParser {
    /** 合法时长上限：12 小时（43200 秒） */
    private const val MAX_ALLOWED_SECONDS = 12 * 3600

    /** 阿拉伯数字（兼容全角数字与小数点） */
    private const val ARABIC_NUMBER_PATTERN = """[0-9０-９]+(?:[\.．][0-9０-９]+)?"""

    /** 常见中文数字（覆盖 一~九十九、两、以及“一点五”类小数表达） */
    private const val CHINESE_NUMBER_PATTERN =
        """(?:[一二三四五六七八九两]?十[一二三四五六七八九]?|[一二三四五六七八九两](?:点[一二三四五六七八九])?)"""

    /** 通用数字捕获模式 */
    private const val NUMBER_PATTERN = "(?:$ARABIC_NUMBER_PATTERN|$CHINESE_NUMBER_PATTERN)"

    /** 区间分隔符 */
    private const val RANGE_SEPARATOR_PATTERN = """(?:~|～|-|—|–|－|至|到)"""

    /** 裸“分”字（不带“钟”）后紧跟这些字时，属于程度/比例/份量描述而非时间 */
    private val bareMinuteForbiddenFollowers: Set<Char> =
        "熟之满成为裂开离别段块份片层类散步布配量析明外数值级寸毫厘米钱利法肥瘦热温干湿烂透碎细粗饱钟不享清辨软硬发浓稠甜咸淡香"
            .toSet()

    // 预编译正则表达式（仅编译一次，避免列表渲染时重复构造 Regex）
    private val hourAndHalfPrefix = Regex("""($NUMBER_PATTERN)\s*个半\s*小时""")
    private val hourAndHalfSuffix = Regex("""($NUMBER_PATTERN)\s*个?小时半""")
    private val hourAndMinute = Regex("""($NUMBER_PATTERN)\s*个?小时\s*(?:零|过|又)?\s*($NUMBER_PATTERN)\s*分钟?""")
    private val minuteAndHalf = Regex("""($NUMBER_PATTERN)\s*分钟?半钟?""")
    private val minuteAndSecond = Regex("""($NUMBER_PATTERN)\s*分钟?\s*(?:零)?\s*($NUMBER_PATTERN)\s*秒钟?""")
    private val quarterHour = Regex("""(半|[一二三两123])\s*刻钟""")
    private val hourRange = Regex("""($NUMBER_PATTERN)\s*(?:个?小时)?\s*$RANGE_SEPARATOR_PATTERN\s*($NUMBER_PATTERN)\s*个?小时""")
    private val minuteWithZhongRange = Regex("""($NUMBER_PATTERN)\s*(?:分钟?)?\s*$RANGE_SEPARATOR_PATTERN\s*($NUMBER_PATTERN)\s*分钟""")
    private val bareMinuteRange = Regex("""($NUMBER_PATTERN)\s*分?\s*$RANGE_SEPARATOR_PATTERN\s*($NUMBER_PATTERN)\s*分""")
    private val secondRange = Regex("""($NUMBER_PATTERN)\s*(?:秒钟?)?\s*$RANGE_SEPARATOR_PATTERN\s*($NUMBER_PATTERN)\s*秒钟?""")
    private val colloquialRange = Regex("""([一二两三四五六七八])([二三四五六七八九])\s*(个?小时|分钟|秒钟?)""")
    private val halfHour = Regex("""半\s*个?小时""")
    private val halfMinute = Regex("""半\s*分钟""")
    private val singleHour = Regex("""($NUMBER_PATTERN)\s*个?小时""")
    private val singleMinuteWithZhong = Regex("""($NUMBER_PATTERN)\s*分钟""")
    private val singleBareMinute = Regex("""($NUMBER_PATTERN)\s*分""")
    private val singleSecond = Regex("""($NUMBER_PATTERN)\s*秒钟?""")

    private data class CandidateMatch(
        val range: IntRange,
        val label: String,
        val seconds: Int,
        val matchedText: String
    )

    /**
     * 从做法步骤文本中解析出所有合法、去重、按出现顺序排列的时长项
     */
    fun parse(text: String): List<ParsedStepDuration> {
        if (text.isEmpty()) return emptyList()

        val occupiedRanges = mutableListOf<IntRange>()
        val candidates = mutableListOf<CandidateMatch>()

        fun isOverlapping(range: IntRange): Boolean =
            occupiedRanges.any { it.first <= range.last && range.first <= it.last }

        fun record(range: IntRange, seconds: Int, label: String, matchedText: String) {
            if (seconds <= 0 || seconds > MAX_ALLOWED_SECONDS) return
            occupiedRanges.add(range)
            candidates.add(CandidateMatch(range, label, seconds, matchedText))
        }

        fun nextCharAfter(range: IntRange): Char? {
            val nextIdx = range.last + 1
            return if (nextIdx in text.indices) text[nextIdx] else null
        }

        // 1. 复合小时：X个半小时 / X小时半 / X小时Y分
        for (match in hourAndHalfPrefix.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val hours = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = ((hours + 0.5) * 3600.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        for (match in hourAndHalfSuffix.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val hours = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = ((hours + 0.5) * 3600.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        for (match in hourAndMinute.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val hours = parseNumber(match.groupValues[1]) ?: continue
            val minutes = parseNumber(match.groupValues[2]) ?: continue
            val totalSeconds = (hours * 3600.0 + minutes * 60.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        // 2. 复合分钟：X分半 / X分Y秒
        for (match in minuteAndHalf.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val minutes = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = ((minutes + 0.5) * 60.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        for (match in minuteAndSecond.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val minutes = parseNumber(match.groupValues[1]) ?: continue
            val seconds = parseNumber(match.groupValues[2]) ?: continue
            val totalSeconds = (minutes * 60.0 + seconds).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        // 3. 刻钟：一刻钟 / 半刻钟 / 两刻钟 / 三刻钟
        for (match in quarterHour.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val quarters = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = (quarters * 15.0 * 60.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        // 4. 区间时长：统一取上限作为倒计时时长，并在 label 中清晰标注原区间
        fun handleRangeMatches(
            regex: Regex,
            unitSeconds: Double,
            shortUnit: String,
            checkBareMinuteGuard: Boolean = false
        ) {
            for (match in regex.findAll(text)) {
                if (isOverlapping(match.range)) continue
                if (checkBareMinuteGuard) {
                    val follower = nextCharAfter(match.range)
                    if (follower != null && follower in bareMinuteForbiddenFollowers) continue
                }
                val low = parseNumber(match.groupValues[1]) ?: continue
                val high = parseNumber(match.groupValues[2]) ?: continue
                if (high <= 0.0) continue
                val picked = max(low, high)
                val totalSeconds = (picked * unitSeconds).roundToInt()
                val lowStr = formatCompactNumber(min(low, high))
                val highStr = formatCompactNumber(picked)
                val baseLabel = formatDurationLabel(totalSeconds)
                val rangeLabel = if (lowStr == highStr) baseLabel else "$baseLabel($lowStr-$highStr$shortUnit)"
                record(match.range, totalSeconds, rangeLabel, match.value)
            }
        }

        handleRangeMatches(hourRange, 3600.0, "小时")
        handleRangeMatches(minuteWithZhongRange, 60.0, "分")
        handleRangeMatches(bareMinuteRange, 60.0, "分", checkBareMinuteGuard = true)
        handleRangeMatches(secondRange, 1.0, "秒")

        // 口语相邻中文数字区间：两三分钟 / 三五分钟 / 一两小时 / 三五秒
        for (match in colloquialRange.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val low = parseNumber(match.groupValues[1]) ?: continue
            val high = parseNumber(match.groupValues[2]) ?: continue
            if (low >= high) continue
            val unitToken = match.groupValues[3]
            val (unitSeconds, shortUnit) = when {
                unitToken.contains("小时") -> 3600.0 to "小时"
                unitToken.contains("分") -> 60.0 to "分"
                else -> 1.0 to "秒"
            }
            val totalSeconds = (high * unitSeconds).roundToInt()
            val baseLabel = formatDurationLabel(totalSeconds)
            val rangeLabel = "$baseLabel(${formatCompactNumber(low)}-${formatCompactNumber(high)}$shortUnit)"
            record(match.range, totalSeconds, rangeLabel, match.value)
        }

        // 5. 半小时 / 半分钟
        for (match in halfHour.findAll(text)) {
            if (isOverlapping(match.range)) continue
            record(match.range, 1800, "半小时", match.value)
        }

        for (match in halfMinute.findAll(text)) {
            if (isOverlapping(match.range)) continue
            record(match.range, 30, "30秒", match.value)
        }

        // 6. 单一单位时长：小时 -> 分钟 -> 裸分 -> 秒
        for (match in singleHour.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val hours = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = (hours * 3600.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        for (match in singleMinuteWithZhong.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val minutes = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = (minutes * 60.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        for (match in singleBareMinute.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val numToken = match.groupValues[1]
            // 汉字“十分”在中文菜谱中几乎总是程度副词（如“十分入味”），不带“钟”时直接忽略
            if (numToken == "十") continue
            val follower = nextCharAfter(match.range)
            if (follower != null && follower in bareMinuteForbiddenFollowers) continue
            val minutes = parseNumber(numToken) ?: continue
            val totalSeconds = (minutes * 60.0).roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        for (match in singleSecond.findAll(text)) {
            if (isOverlapping(match.range)) continue
            val seconds = parseNumber(match.groupValues[1]) ?: continue
            val totalSeconds = seconds.roundToInt()
            record(match.range, totalSeconds, formatDurationLabel(totalSeconds), match.value)
        }

        // 按原文出现位置排序，并按秒数去重（避免同一步骤重复出现两个相同的快捷计时胶囊）
        candidates.sortBy { it.range.first }

        val seenSeconds = HashSet<Int>()
        val results = mutableListOf<ParsedStepDuration>()
        for (item in candidates) {
            if (!seenSeconds.add(item.seconds)) continue
            results.add(
                ParsedStepDuration(
                    id = "${item.seconds}-${item.label}",
                    label = item.label,
                    seconds = item.seconds,
                    matchedText = item.matchedText
                )
            )
        }
        return results
    }

    /**
     * 解析阿拉伯数字或常见中文数字（支持“半”、一~九十九、“两”、以及“一点五”）
     */
    fun parseNumber(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed == "半") return 0.5

        val normalized = normalizeFullwidthDigits(trimmed)
        normalized.toDoubleOrNull()?.let { return it }

        // 处理中文小数（如“一点五”）
        val dotIndex = normalized.indexOf('点')
        if (dotIndex >= 0) {
            val intPartStr = normalized.substring(0, dotIndex)
            val fracPartStr = normalized.substring(dotIndex + 1)
            val intVal = parseChineseInteger(intPartStr) ?: return null
            val fracDigit = chineseDigitValue(fracPartStr) ?: return null
            return intVal.toDouble() + fracDigit.toDouble() / 10.0
        }

        return parseChineseInteger(normalized)?.toDouble()
    }

    private fun parseChineseInteger(str: String): Int? {
        if (str.isEmpty()) return null
        chineseDigitValue(str)?.let { return it }
        if (str == "十") return 10

        val tenIndex = str.indexOf('十')
        if (tenIndex >= 0) {
            val leftStr = str.substring(0, tenIndex)
            val rightStr = str.substring(tenIndex + 1)

            val tens = when {
                leftStr.isEmpty() -> 1
                else -> {
                    val leftVal = chineseDigitValue(leftStr) ?: return null
                    if (leftVal <= 0) return null
                    leftVal
                }
            }
            val ones = when {
                rightStr.isEmpty() -> 0
                else -> chineseDigitValue(rightStr) ?: return null
            }
            return tens * 10 + ones
        }
        return null
    }

    private fun chineseDigitValue(str: String): Int? = when (str) {
        "零", "〇" -> 0
        "一" -> 1
        "二", "两", "俩" -> 2
        "三" -> 3
        "四" -> 4
        "五" -> 5
        "六" -> 6
        "七" -> 7
        "八" -> 8
        "九" -> 9
        else -> null
    }

    private fun normalizeFullwidthDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when {
                ch in '\uFF10'..'\uFF19' -> sb.append((ch.code - 0xFF10 + '0'.code).toChar())
                ch == '\uFF0E' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun formatCompactNumber(value: Double): String {
        val rounded = value.roundToInt().toDouble()
        return if (abs(rounded - value) < 0.001) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    /**
     * 将秒数格式化为适合厨房快捷按钮展示的中文时长文案
     */
    fun formatDurationLabel(seconds: Int): String {
        val clamped = max(1, seconds)
        if (clamped < 60) {
            return "${clamped}秒"
        }
        if (clamped < 3600) {
            val mins = clamped / 60
            val secs = clamped % 60
            return if (secs == 0) "${mins}分钟" else "${mins}分${secs}秒"
        }
        val hours = clamped / 3600
        val remainder = clamped % 3600
        if (remainder == 0) {
            return "${hours}小时"
        }
        if (remainder == 1800) {
            return "${hours}.5小时"
        }
        val mins = remainder / 60
        val secs = remainder % 60
        return if (secs == 0) "${hours}小时${mins}分" else "${hours}小时${mins}分${secs}秒"
    }
}
