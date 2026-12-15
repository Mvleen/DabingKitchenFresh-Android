package com.home.dabingkitchenfresh.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.home.dabingkitchenfresh.R
import org.json.JSONObject

/**
 * 小米 18 Pro / 澎湃 OS 4 超级岛（Xiaomi Focus `miui.focus.param`）与
 * Android 16 Promoted Live Updates 双协议厨房通知管理器。
 *
 * 维护 3 个隔离通知渠道：
 * 1. `kitchen_timer_live`：超级岛实时倒计时胶囊（静默不打断）
 * 2. `kitchen_timer_alarm`：计时到点高优横幅与震动提醒
 * 3. `kitchen_daily_reminder`：每日 16:00 做菜与保鲜提醒
 */
class SuperIslandTimerNotifier(private val context: Context) {

    companion object {
        const val CHANNEL_TIMER_LIVE = "kitchen_timer_live"
        const val CHANNEL_TIMER_ALARM = "kitchen_timer_alarm"
        const val CHANNEL_DAILY_REMINDER = "kitchen_daily_reminder"

        const val NOTIF_ID_LIVE = 3101
        const val NOTIF_ID_ALARM = 3102
        const val NOTIF_ID_DAILY = 3103

        const val EXTRA_OPEN_TIMERS = "extra_open_timers"
        const val EXTRA_OPEN_DAILY_REMINDER = "extra_open_daily_reminder"
    }

    private val nm: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        ensureChannels()
    }

    /**
     * 确保三个厨房通知渠道已注册（幂等安全）
     */
    fun ensureChannels() {
        val live = NotificationChannel(
            CHANNEL_TIMER_LIVE,
            "厨房实时倒计时（焦点通知）",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "在状态栏与焦点通知胶囊展示厨房倒计时进度（静默不响铃）"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val alarm = NotificationChannel(
            CHANNEL_TIMER_ALARM,
            "厨房计时到点提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "菜肴倒计时结束时的高优提醒横幅与震动（提示音由厨房计时引擎独立控制，关闭即停响）"
            setSound(null, null)
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val daily = NotificationChannel(
            CHANNEL_DAILY_REMINDER,
            "每日做菜与保鲜提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "每日到点推送临期食材抢救与今日推荐菜谱提醒"
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannel(live)
        nm.createNotificationChannel(alarm)
        nm.createNotificationChannel(daily)
    }

    // MARK: - 系统权限与澎湃超级岛状态诊断

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            nm.areNotificationsEnabled()
        }
    }

    /**
     * 检测小米澎湃 OS 焦点通知 / 超级岛白名单与开关状态
     */
    fun canShowXiaomiFocus(): Boolean {
        return try {
            val args = Bundle().apply { putString("package", context.packageName) }
            val res = context.contentResolver.call(
                Uri.parse("content://miui.statusbar.notification.public"),
                "canShowFocus",
                null,
                args
            )
            res?.getBoolean("canShowFocus", false) == true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 检测 Android 16+ Promoted Live Updates 授权状态（反射安全调用，兼容 compileSdk=35）
     */
    fun canPostPromotedNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return try {
            val method = NotificationManager::class.java.getMethod("canPostPromotedNotifications")
            (method.invoke(nm) as? Boolean) == true
        } catch (_: Exception) {
            false
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        } catch (_: Exception) {
            false
        }
    }

    fun openNotificationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openPromotionSettingsIntent(): Intent {
        return Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS").apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openBatteryOptimizationIntent(): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    // MARK: - 实时超级岛倒计时与到点/每日提醒推送

    /**
     * 同步当前多路厨房计时器至小米 18 Pro 超级岛 & Android 16 实时更新胶囊。
     * 无活跃计时器时自动撤下常驻通知，绝不占用超级岛。
     */
    fun updateTimerLiveIsland(timers: List<KitchenTimer>) {
        if (timers.isEmpty()) {
            cancelLiveIsland()
            return
        }
        if (!hasNotificationPermission()) return

        // 优先展示已到点 > 剩余时间最短的运行中计时器 > 已暂停计时器
        val primary = timers.firstOrNull { it.isFinished }
            ?: timers.filter { !it.isPaused && !it.isFinished }.minByOrNull { it.remainingSeconds }
            ?: timers.minByOrNull { it.remainingSeconds }
            ?: return

        val totalCount = timers.size
        val extraSuffix = if (totalCount > 1) " (+${totalCount - 1})" else ""
        val timeDisplay = if (primary.isFinished) "到点啦" else primary.formattedRemaining
        val shortTitle = primary.title.take(8)

        val capsuleTitle = when {
            primary.isFinished -> "⏰ $shortTitle · 到点啦$extraSuffix"
            primary.isPaused -> "⏸ $shortTitle · $timeDisplay$extraSuffix"
            else -> "🔥 $shortTitle · $timeDisplay$extraSuffix"
        }

        val contentText = buildString {
            when {
                primary.isFinished -> append("「${primary.title}」倒计时结束，快去看看火候！")
                primary.isPaused -> append("「${primary.title}」已暂停，剩余 $timeDisplay")
                else -> append("「${primary.title}」正在倒计时，剩余 $timeDisplay")
            }
            if (totalCount > 1) {
                append(" · 共 $totalCount 路计时")
            }
        }

        val shortChip = when {
            primary.isFinished -> "到点啦"
            primary.isPaused -> "暂停 $timeDisplay"
            else -> timeDisplay
        }

        val isRunning = !primary.isPaused && !primary.isFinished
        val builder = Notification.Builder(context, CHANNEL_TIMER_LIVE)
            .setSmallIcon(R.drawable.ic_stat_kitchen)
            .setContentTitle(capsuleTitle)
            .setContentText(contentText)
            .setContentIntent(openMainPendingIntent(reqCode = 5101, openTimers = true))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)

        if (isRunning && primary.endTimeMs != null && primary.endTimeMs > System.currentTimeMillis()) {
            builder.setUsesChronometer(true)
            builder.setChronometerCountDown(true)
            builder.setWhen(primary.endTimeMs)
            builder.setShowWhen(true)
        } else {
            builder.setUsesChronometer(false)
            builder.setShowWhen(false)
        }

        attachPromotedAndSuperIslandExtras(
            builder = builder,
            shortChip = shortChip,
            leftTitle = shortTitle,
            leftContent = when {
                primary.isFinished -> "已到点"
                primary.isPaused -> "已暂停"
                else -> if (totalCount > 1) "${totalCount}路计时" else "厨房计时"
            },
            rightTitle = timeDisplay,
            rightContent = if (totalCount > 1) "共${totalCount}路" else "大饼鲜厨记",
            ticker = capsuleTitle,
            baseTitle = capsuleTitle,
            baseContent = contentText,
            expandFloat = false
        )

        try {
            nm.notify(NOTIF_ID_LIVE, builder.build())
        } catch (_: Exception) {
        }
    }

    /**
     * 撤下超级岛常驻倒计时通知
     */
    fun cancelLiveIsland() {
        try {
            nm.cancel(NOTIF_ID_LIVE)
        } catch (_: Exception) {
        }
    }

    /**
     * 推送厨房计时到点高优横幅与超级岛弹浮提醒
     */
    fun notifyTimerFinished(timer: KitchenTimer) {
        if (!hasNotificationPermission()) return

        val title = "⏰ 厨房计时到点啦"
        val body = "「${timer.title}」倒计时结束，快去看看火候吧！"
        val builder = Notification.Builder(context, CHANNEL_TIMER_ALARM)
            .setSmallIcon(R.drawable.ic_stat_kitchen)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(openMainPendingIntent(reqCode = 5102, openTimers = true))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(false)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_ALARM)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())

        attachPromotedAndSuperIslandExtras(
            builder = builder,
            shortChip = "到点啦",
            leftTitle = timer.title.take(8),
            leftContent = "计时结束",
            rightTitle = "00:00",
            rightContent = "快看火候",
            ticker = "⏰ ${timer.title} 到点啦",
            baseTitle = title,
            baseContent = body,
            expandFloat = true
        )

        try {
            nm.notify(NOTIF_ID_ALARM, builder.build())
        } catch (_: Exception) {
        }
    }

    /**
     * 清除已弹出的到点横幅（用户点击关闭或 +1 分时立即调用）
     */
    fun cancelTimerAlarm() {
        try {
            nm.cancel(NOTIF_ID_ALARM)
        } catch (_: Exception) {
        }
    }

    /**
     * 推送每日 16:00 做菜与保鲜抢救提醒
     */
    fun notifyDailyDinnerReminder(title: String, body: String) {
        if (!hasNotificationPermission()) return

        val builder = Notification.Builder(context, CHANNEL_DAILY_REMINDER)
            .setSmallIcon(R.drawable.ic_stat_kitchen)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(openMainPendingIntent(reqCode = 5103, openDailyReminder = true))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())

        try {
            nm.notify(NOTIF_ID_DAILY, builder.build())
        } catch (_: Exception) {
        }
    }

    // MARK: - 双协议载荷构造（Android 16 Promoted + 小米澎湃超级岛 V3 JSON）

    private fun attachPromotedAndSuperIslandExtras(
        builder: Notification.Builder,
        shortChip: String,
        leftTitle: String,
        leftContent: String,
        rightTitle: String,
        rightContent: String,
        ticker: String,
        baseTitle: String,
        baseContent: String,
        expandFloat: Boolean
    ) {
        // Android 16/17 实时更新反射安全调用（compileSdk=35 下零报错）
        if (Build.VERSION.SDK_INT >= 36) {
            try {
                Notification.Builder::class.java
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            } catch (_: Exception) {
            }
            try {
                Notification.Builder::class.java
                    .getMethod("setShortCriticalText", CharSequence::class.java)
                    .invoke(builder, shortChip)
            } catch (_: Exception) {
            }
        }

        val extras = Bundle().apply {
            putBoolean("android.requestPromotedOngoing", true)
            putCharSequence("android.shortCriticalText", shortChip)

            val pics = Bundle().apply {
                val icon = Icon.createWithResource(context, R.drawable.ic_stat_kitchen)
                putParcelable("miui.focus.pic_app", icon)
                putParcelable("miui.focus.pic_state", icon)
            }
            putBundle("miui.focus.pics", pics)
            putString(
                "miui.focus.param",
                buildXiaomiFocusParamJson(
                    leftTitle = leftTitle,
                    leftContent = leftContent,
                    rightTitle = rightTitle,
                    rightContent = rightContent,
                    ticker = ticker,
                    baseTitle = baseTitle,
                    baseContent = baseContent,
                    expandFloat = expandFloat
                )
            )
        }
        builder.addExtras(extras)
    }

    private fun buildXiaomiFocusParamJson(
        leftTitle: String,
        leftContent: String,
        rightTitle: String,
        rightContent: String,
        ticker: String,
        baseTitle: String,
        baseContent: String,
        expandFloat: Boolean
    ): String {
        val paramIsland = JSONObject().apply {
            put("islandProperty", 1)
            put(
                "bigIslandArea",
                JSONObject().apply {
                    put(
                        "imageTextInfoLeft",
                        JSONObject().apply {
                            put("type", 1)
                            put("picInfo", JSONObject().put("type", 1).put("pic", "miui.focus.pic_app"))
                            put(
                                "textInfo",
                                JSONObject()
                                    .put("title", leftTitle.take(10))
                                    .put("content", leftContent.take(12))
                            )
                        }
                    )
                    put(
                        "imageTextInfoRight",
                        JSONObject().apply {
                            put("type", 2)
                            put(
                                "textInfo",
                                JSONObject()
                                    .put("title", rightTitle.take(10))
                                    .put("content", rightContent.take(14))
                            )
                        }
                    )
                }
            )
            put(
                "smallIslandArea",
                JSONObject().apply {
                    put("picInfo", JSONObject().put("type", 1).put("pic", "miui.focus.pic_state"))
                }
            )
        }

        val paramV2 = JSONObject().apply {
            put("protocol", 1)
            put("enableFloat", expandFloat)
            put("islandFirstFloat", expandFloat)
            put("updatable", true)
            put("ticker", ticker.take(28))
            put("tickerPic", "miui.focus.pic_app")
            put("aodTitle", baseTitle.take(28))
            put("aodPic", "miui.focus.pic_app")
            put(
                "baseInfo",
                JSONObject()
                    .put("type", 1)
                    .put("title", baseTitle.take(32))
                    .put("content", baseContent.take(64))
            )
            put("param_island", paramIsland)
        }

        return JSONObject().put("param_v2", paramV2).toString()
    }

    private fun openMainPendingIntent(
        reqCode: Int,
        openTimers: Boolean = false,
        openDailyReminder: Boolean = false
    ): PendingIntent {
        val intent = Intent().apply {
            setClassName(context.packageName, "com.home.dabingkitchenfresh.MainActivity")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NEW_TASK
            if (openTimers) putExtra(EXTRA_OPEN_TIMERS, true)
            if (openDailyReminder) putExtra(EXTRA_OPEN_DAILY_REMINDER, true)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
