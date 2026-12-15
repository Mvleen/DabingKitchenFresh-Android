package com.home.dabingkitchenfresh

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.home.dabingkitchenfresh.service.SuperIslandTimerNotifier
import com.home.dabingkitchenfresh.ui.MainShell
import com.home.dabingkitchenfresh.ui.components.KitchenPermissionRationales
import com.home.dabingkitchenfresh.ui.components.PermissionRationaleDialog
import com.home.dabingkitchenfresh.ui.components.PrivacyConsentGateScreen
import com.home.dabingkitchenfresh.ui.theme.KitchenFreshTheme
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 集中式防息屏令牌协调器（引用计数管理 WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON）：
 * 详情页手动常亮、全屏大字跟做模式、大厨跟做指引各自持有独立令牌，互不冲突误关。
 */
object KeepScreenOnCoordinator {
    private val activeTokens = linkedSetOf<String>()
    private val _isKeepScreenOn = MutableStateFlow(false)
    val isKeepScreenOn: StateFlow<Boolean> = _isKeepScreenOn.asStateFlow()

    @Synchronized
    fun acquire(token: String) {
        if (activeTokens.add(token)) {
            _isKeepScreenOn.value = activeTokens.isNotEmpty()
        }
    }

    @Synchronized
    fun release(token: String) {
        if (activeTokens.remove(token)) {
            _isKeepScreenOn.value = activeTokens.isNotEmpty()
        }
    }

    @Synchronized
    fun setToken(token: String, enabled: Boolean) {
        if (enabled) acquire(token) else release(token)
    }
}

/**
 * 「大饼鲜厨记」小米 18 Pro / 澎湃 OS 4 主 Activity：
 * - Edge-to-Edge 全屏沉浸 + 动态状态栏/导航栏明暗图标
 * - 集中式防息屏 FLAG_KEEP_SCREEN_ON 引用计数
 * - Android 13+ 首次按需申请通知权限（支持超级岛与到点响铃）
 * - ON_RESUME 节流触发极空间同步、跨午夜日期刷新与多路计时器校准
 * - 支持超级岛/每日提醒通知点击直达对应面板
 */
class MainActivity : ComponentActivity() {

    private var launchSplashFinished: Boolean = false
    private var openDailyReminderSignal by mutableIntStateOf(0)
    private var showNotifRationaleDialog by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // 授权后立即刷新通知与焦点倒计时状态
        KitchenFreshApp.from(this).timerEngine.refreshNow()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.argb(0x22, 0x00, 0x00, 0x00)
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.argb(0x22, 0x00, 0x00, 0x00)
            )
        )
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.decorView.isForceDarkAllowed = false
        }

        val container = KitchenFreshApp.from(this)
        handleIncomingIntent(intent, container)

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    container.repository.refreshTodayDateIfNeeded()
                    container.timerEngine.refreshNow()
                    if (container.prefs.hasAcceptedPrivacyPolicy && launchSplashFinished) {
                        container.syncEngine.syncOnForeground()
                    }
                }
            }
        )

        setContent {
            val appearanceMode by container.prefs.appearanceModeFlow.collectAsState()
            val hasAcceptedPrivacy by container.prefs.hasAcceptedPrivacyPolicyFlow.collectAsState()
            val keepScreenOn by KeepScreenOnCoordinator.isKeepScreenOn.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (appearanceMode.lowercase()) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }

            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            KitchenFreshTheme(appearanceMode = appearanceMode) {
                val bgArgb = KitchenTheme.colors.groupedBackground.toArgb()

                DisposableEffect(isDark, bgArgb) {
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            scrim = AndroidColor.TRANSPARENT,
                            darkScrim = AndroidColor.argb(0x22, 0x00, 0x00, 0x00)
                        )
                    }
                    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isNavigationBarContrastEnforced = false
                    }
                    window.setBackgroundDrawable(ColorDrawable(bgArgb))
                    onDispose {}
                }

                if (!hasAcceptedPrivacy) {
                    PrivacyConsentGateScreen(
                        onAgree = {
                            container.prefs.hasAcceptedPrivacyPolicy = true
                        },
                        onDeclineAndExit = {
                            finishAndRemoveTask()
                        }
                    )
                } else {
                    MainShell(
                        container = container,
                        openDailyReminderSignal = openDailyReminderSignal,
                        onSplashFinished = {
                            launchSplashFinished = true
                        },
                        onRequestNotificationPermission = {
                            requestNotificationPermissionWithRationale()
                        },
                        onKeepScreenOnChange = { token, enabled ->
                            KeepScreenOnCoordinator.setToken(token, enabled)
                        }
                    )

                    if (showNotifRationaleDialog) {
                        PermissionRationaleDialog(
                            icon = KitchenPermissionRationales.notificationIcon,
                            title = KitchenPermissionRationales.NOTIFICATION_TITLE,
                            purpose = KitchenPermissionRationales.NOTIFICATION_PURPOSE,
                            onConfirm = {
                                showNotifRationaleDialog = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onDismiss = { showNotifRationaleDialog = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent, KitchenFreshApp.from(this))
    }

    private fun handleIncomingIntent(intent: Intent?, container: AppContainer) {
        if (intent == null) return
        if (intent.getBooleanExtra(SuperIslandTimerNotifier.EXTRA_OPEN_TIMERS, false)) {
            container.timerEngine.showingSheet.value = true
            intent.removeExtra(SuperIslandTimerNotifier.EXTRA_OPEN_TIMERS)
        }
        if (intent.getBooleanExtra(SuperIslandTimerNotifier.EXTRA_OPEN_DAILY_REMINDER, false)) {
            openDailyReminderSignal += 1
            intent.removeExtra(SuperIslandTimerNotifier.EXTRA_OPEN_DAILY_REMINDER)
        }
    }

    private fun requestNotificationPermissionWithRationale() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            showNotifRationaleDialog = true
        }
    }
}
