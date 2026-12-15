package com.home.dabingkitchenfresh.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * 单路厨房倒计时模型
 */
data class KitchenTimer(
    val id: String,
    val title: String,
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val endTimeMs: Long?,
    val isPaused: Boolean,
    val isFinished: Boolean
) {
    /** 格式化剩余时间（例如 "04:59" 或 "1:05:00"） */
    val formattedRemaining: String
        get() {
            val clamped = max(0, remainingSeconds)
            val hours = clamped / 3600
            val minutes = (clamped % 3600) / 60
            val seconds = clamped % 60
            return if (hours > 0) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }

    /** 剩余时间占比（1.0f -> 0.0f），供进度微环与进度条渲染 */
    val progress: Float
        get() {
            if (totalSeconds <= 0) return 0f
            val ratio = max(0, remainingSeconds).toFloat() / totalSeconds.toFloat()
            return ratio.coerceIn(0f, 1f)
        }
}

/**
 * 多路厨房计时器引擎：
 * - 基于真实 `System.currentTimeMillis()` 锚定 `endTimeMs` 彻底消除锁屏/休眠漂移；
 * - 仅在有运行中计时器时维持协程节拍器以省电，每秒同步小米 18 Pro 超级岛胶囊；
 * - 到点触发清脆提示音 + 澎湃触觉震动 + 高优提醒横幅，点「关闭 / +1分 / 重置」立即停响。
 */
class KitchenTimerEngine(
    private val context: Context,
    private val notifier: SuperIslandTimerNotifier
) {
    companion object {
        private const val MAX_TIMER_SECONDS = 12 * 3600
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _timers = MutableStateFlow<List<KitchenTimer>>(emptyList())
    val timers: StateFlow<List<KitchenTimer>> = _timers.asStateFlow()

    val showingSheet: MutableStateFlow<Boolean> = MutableStateFlow(false)

    /** 是否存在任何活跃或已到点待确认的计时器 */
    val hasActiveOrFinished: Boolean
        get() = _timers.value.isNotEmpty()

    /** 所有已到点待确认的计时器 */
    val finishedTimers: List<KitchenTimer>
        get() = _timers.value.filter { it.isFinished }

    /** 正在运行中的计时器数量（不含暂停与已到点） */
    val runningTimerCount: Int
        get() = _timers.value.count { !it.isPaused && !it.isFinished }

    private var tickJob: Job? = null
    private var alarmJob: Job? = null
    private var activeRingtone: Ringtone? = null
    private var activeToneGenerator: ToneGenerator? = null
    private var lastIslandSyncKey: String = ""

    /**
     * 启动一路新的厨房倒计时并返回唯一 ID
     */
    fun startTimer(title: String, seconds: Int): String {
        val clampedSeconds = seconds.coerceIn(1, MAX_TIMER_SECONDS)
        val resolvedTitle = title.trim().ifEmpty { "厨房计时" }
        val id = UUID.randomUUID().toString().uppercase(Locale.US)
        val endTimeMs = System.currentTimeMillis() + clampedSeconds * 1000L

        val timer = KitchenTimer(
            id = id,
            title = resolvedTitle,
            totalSeconds = clampedSeconds,
            remainingSeconds = clampedSeconds,
            endTimeMs = endTimeMs,
            isPaused = false,
            isFinished = false
        )
        _timers.value = _timers.value + timer

        syncSuperIsland(force = true)
        ensureTickLoopState()
        vibrateLightTap()
        return id
    }

    /**
     * 切换指定计时器的暂停 / 继续状态
     */
    fun togglePause(id: String) {
        val currentList = _timers.value
        val index = currentList.indexOfFirst { it.id == id }
        if (index < 0) return
        val target = currentList[index]
        if (target.isFinished) return

        val now = System.currentTimeMillis()
        val updatedList = currentList.toMutableList()
        var newlyFinished: KitchenTimer? = null

        if (target.isPaused) {
            val resumeSeconds = max(1, target.remainingSeconds)
            updatedList[index] = target.copy(
                isPaused = false,
                remainingSeconds = resumeSeconds,
                endTimeMs = now + resumeSeconds * 1000L
            )
        } else {
            val endMs = target.endTimeMs
            if (endMs != null) {
                val leftSec = ceil((endMs - now) / 1000.0).toInt()
                if (leftSec <= 0) {
                    val finished = target.copy(
                        remainingSeconds = 0,
                        endTimeMs = null,
                        isPaused = false,
                        isFinished = true
                    )
                    updatedList[index] = finished
                    newlyFinished = finished
                } else {
                    updatedList[index] = target.copy(
                        remainingSeconds = leftSec,
                        endTimeMs = null,
                        isPaused = true
                    )
                }
            } else {
                updatedList[index] = target.copy(isPaused = true, endTimeMs = null)
            }
        }

        _timers.value = updatedList
        if (newlyFinished != null) {
            notifier.notifyTimerFinished(newlyFinished)
            startAlarmLoop()
        }
        syncSuperIsland(force = true)
        ensureTickLoopState()
        vibrateLightTap()
    }

    /**
     * 为指定计时器加时 1 分钟（若已到点则立刻停响并重新开始 1 分钟倒计时）
     */
    fun addOneMinute(id: String) {
        val currentList = _timers.value
        val index = currentList.indexOfFirst { it.id == id }
        if (index < 0) return
        val target = currentList[index]
        val now = System.currentTimeMillis()
        val updatedList = currentList.toMutableList()

        if (target.isFinished) {
            stopAllAlarms()
            updatedList[index] = target.copy(
                isFinished = false,
                isPaused = false,
                remainingSeconds = 60,
                totalSeconds = 60,
                endTimeMs = now + 60_000L
            )
        } else if (target.isPaused) {
            val updated = min(MAX_TIMER_SECONDS, target.remainingSeconds + 60)
            updatedList[index] = target.copy(
                remainingSeconds = updated,
                totalSeconds = max(target.totalSeconds, updated)
            )
        } else {
            val baseEnd = max(now, target.endTimeMs ?: now)
            val newEnd = baseEnd + 60_000L
            val cappedSec = ceil((newEnd - now) / 1000.0).toInt().coerceIn(1, MAX_TIMER_SECONDS)
            updatedList[index] = target.copy(
                remainingSeconds = cappedSec,
                totalSeconds = max(target.totalSeconds, cappedSec),
                endTimeMs = now + cappedSec * 1000L
            )
        }

        _timers.value = updatedList
        syncSuperIsland(force = true)
        ensureTickLoopState()
        vibrateMediumTap()
    }

    /**
     * 重置指定计时器回到初始总时长并处于暂停待命状态
     */
    fun resetTimer(id: String) {
        val currentList = _timers.value
        val index = currentList.indexOfFirst { it.id == id }
        if (index < 0) return
        val target = currentList[index]
        val wasFinished = target.isFinished

        val updatedList = currentList.toMutableList()
        updatedList[index] = target.copy(
            remainingSeconds = target.totalSeconds,
            endTimeMs = null,
            isPaused = true,
            isFinished = false
        )
        _timers.value = updatedList

        if (wasFinished || finishedTimers.isEmpty()) {
            stopAllAlarms()
        }
        syncSuperIsland(force = true)
        ensureTickLoopState()
    }

    /**
     * 关闭并移除指定计时器（若为到点计时器则立即停响）
     */
    fun dismissTimer(id: String) {
        val currentList = _timers.value
        val wasFinished = currentList.firstOrNull { it.id == id }?.isFinished == true
        val updatedList = currentList.filterNot { it.id == id }
        _timers.value = updatedList

        if (wasFinished || updatedList.none { it.isFinished }) {
            stopAllAlarms()
        }
        syncSuperIsland(force = true)
        ensureTickLoopState()
    }

    /**
     * 立即停止所有正在播放的到点提示音、震动与高优横幅
     */
    fun stopAllAlarms() {
        alarmJob?.cancel()
        alarmJob = null
        stopActiveSoundNow()
        notifier.cancelTimerAlarm()
    }

    /**
     * 立即依据当前系统时钟重算全部运行中计时器的剩余秒数（App 回到前台/解锁时必调）
     */
    fun refreshNow() {
        val currentList = _timers.value
        if (currentList.isEmpty()) {
            syncSuperIsland(force = false)
            ensureTickLoopState()
            return
        }

        val now = System.currentTimeMillis()
        var changed = false
        val newlyFinishedList = mutableListOf<KitchenTimer>()
        val updatedList = currentList.map { timer ->
            if (timer.isPaused || timer.isFinished) {
                timer
            } else {
                val endMs = timer.endTimeMs
                if (endMs == null) {
                    timer
                } else {
                    val diffMs = endMs - now
                    if (diffMs <= 0L) {
                        changed = true
                        val finished = timer.copy(
                            remainingSeconds = 0,
                            endTimeMs = null,
                            isPaused = false,
                            isFinished = true
                        )
                        newlyFinishedList.add(finished)
                        finished
                    } else {
                        val leftSec = ceil(diffMs / 1000.0).toInt()
                        if (leftSec != timer.remainingSeconds) {
                            changed = true
                            timer.copy(remainingSeconds = leftSec)
                        } else {
                            timer
                        }
                    }
                }
            }
        }

        if (changed) {
            _timers.value = updatedList
        }
        if (newlyFinishedList.isNotEmpty()) {
            notifier.notifyTimerFinished(newlyFinishedList.last())
            startAlarmLoop()
        }
        syncSuperIsland(force = newlyFinishedList.isNotEmpty())
        ensureTickLoopState()
    }

    // MARK: - 内部协程节拍器、超级岛同步与清脆闹钟提醒

    /** 按需启停 500ms 节拍器：半秒轮询防止跨秒跳帧，无运行中计时器时立即取消协程以省电 */
    private fun ensureTickLoopState() {
        val hasRunning = _timers.value.any { !it.isPaused && !it.isFinished }
        if (hasRunning) {
            if (tickJob?.isActive == true) return
            tickJob = scope.launch {
                while (isActive) {
                    delay(500L)
                    refreshNow()
                }
            }
        } else {
            tickJob?.cancel()
            tickJob = null
        }
    }

    /** 基于状态签名去重同步超级岛通知，避免 500ms 轮询周期内秒数未变时产生多余通知 IPC */
    private fun syncSuperIsland(force: Boolean) {
        val current = _timers.value
        if (current.isEmpty()) {
            if (lastIslandSyncKey.isNotEmpty() || force) {
                lastIslandSyncKey = ""
                notifier.cancelLiveIsland()
            }
            return
        }
        val key = current.joinToString("|") {
            "${it.id}:${it.remainingSeconds}:${it.isPaused}:${it.isFinished}"
        }
        if (!force && key == lastIslandSyncKey) return
        lastIslandSyncKey = key
        notifier.updateTimerLiveIsland(current)
    }

    /**
     * 到点提醒循环：每 2.5 秒播放清脆系统闹钟提示音 + 澎湃触觉震动，最多 6 轮；
     * 一旦用户关闭、+1 分或重置即刻停止全部发声。
     */
    private fun startAlarmLoop() {
        alarmJob?.cancel()
        stopActiveSoundNow()
        alarmJob = scope.launch {
            val maxRounds = 6
            for (round in 0 until maxRounds) {
                if (!isActive || _timers.value.none { it.isFinished }) break
                playAlarmChimeOnce()
                vibrateAlarmPulse()
                if (round < maxRounds - 1) {
                    delay(2_500L)
                }
            }
            stopActiveSoundNow()
            alarmJob = null
        }
    }

    /** 以 USAGE_ALARM 音频通道播报提示音（确保厨房静音通知模式下仍可响铃），异常时回退双蜂鸣 */
    private fun playAlarmChimeOnce() {
        stopActiveSoundNow()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val ringtone = uri?.let { RingtoneManager.getRingtone(context, it) }
            if (ringtone != null) {
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                activeRingtone = ringtone
                ringtone.play()
                return
            }
        } catch (_: Exception) {
        }

        // 兜底清脆双蜂鸣提示音
        try {
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 85)
            activeToneGenerator = tone
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 420)
        } catch (_: Exception) {
        }
    }

    /** 立即停止并释放当前 Ringtone 与 ToneGenerator，防止底层音频会话泄漏 */
    private fun stopActiveSoundNow() {
        try {
            activeRingtone?.stop()
        } catch (_: Exception) {
        }
        activeRingtone = null

        try {
            activeToneGenerator?.stopTone()
            activeToneGenerator?.release()
        } catch (_: Exception) {
        }
        activeToneGenerator = null
    }

    private fun getVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun vibrateLightTap() {
        try {
            val v = getVibrator() ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(18L, 90))
        } catch (_: Exception) {
        }
    }

    private fun vibrateMediumTap() {
        try {
            val v = getVibrator() ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(28L, 140))
        } catch (_: Exception) {
        }
    }

    private fun vibrateAlarmPulse() {
        try {
            val v = getVibrator() ?: return
            if (!v.hasVibrator()) return
            val pattern = longArrayOf(0L, 160L, 110L, 220L)
            val amplitudes = intArrayOf(0, 190, 0, 230)
            v.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
        } catch (_: Exception) {
        }
    }
}
