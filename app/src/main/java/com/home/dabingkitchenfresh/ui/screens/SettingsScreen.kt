package com.home.dabingkitchenfresh.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.home.dabingkitchenfresh.AppContainer
import com.home.dabingkitchenfresh.BuildConfig
import com.home.dabingkitchenfresh.data.ActiveRoute
import com.home.dabingkitchenfresh.data.AppUpdateEngine
import com.home.dabingkitchenfresh.data.AppUpdateUiState
import com.home.dabingkitchenfresh.data.GeminiConnectionTestResult
import com.home.dabingkitchenfresh.data.GeminiKitchenService
import com.home.dabingkitchenfresh.data.OpenAiConfig
import com.home.dabingkitchenfresh.data.OpenAiProviderPreset
import com.home.dabingkitchenfresh.data.RouteMode
import com.home.dabingkitchenfresh.data.RouteStatus
import com.home.dabingkitchenfresh.data.SyncUiState
import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.QuantityFormatter
import com.home.dabingkitchenfresh.model.ReminderSettings
import com.home.dabingkitchenfresh.model.VisionSettings
import com.home.dabingkitchenfresh.ui.components.LegalDocType
import com.home.dabingkitchenfresh.ui.components.LegalDocumentDialog
import com.home.dabingkitchenfresh.ui.theme.KitchenTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalTime
import java.util.Locale

/**
 * 分级设置页路由枚举（将原先 2100 行平铺表单收纳为清爽分组主页 + 按需进入子页）
 */
enum class SettingsSubpage(val title: String) {
    HOME("设置"),
    CHEF_RIG("小厨娘动画与音效"),
    NOTIFICATIONS("提醒与通知"),
    HISTORY("最近做过的菜"),
    BACKUP("备份与数据管理"),
    AI("识菜与 AI 助手"),
    NAS_SYNC("跨端数据同步"),
    APP_UPDATE("应用更新"),
    ABOUT("关于与隐私")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    initialSubpage: SettingsSubpage = SettingsSubpage.HOME,
    onNavigateBack: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onPreviewCookingAnimation: () -> Unit,
    onPreviewLaunchSplash: () -> Unit,
    onPreviewDailyReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val semantic = KitchenTheme.colors

    val uiState by container.repository.state.collectAsState()
    val syncState by container.syncEngine.syncState.collectAsState()
    val routeStatus by container.dualRouteClient.routeStatus.collectAsState()
    val updateState by container.updateEngine.updateState.collectAsState()
    val appearanceMode by container.prefs.appearanceModeFlow.collectAsState()
    val cookingAnimEnabled by container.prefs.cookingAnimationEnabledFlow.collectAsState()
    val cookingSoundEnabled by container.prefs.cookingAnimationSoundEnabledFlow.collectAsState()
    val autoSyncEnabled by container.prefs.isAutoSyncEnabledFlow.collectAsState()
    val savedOpenAiConfig by container.prefs.openAiConfigFlow.collectAsState()

    var activeSubpage by remember(initialSubpage) { mutableStateOf(initialSubpage) }

    BackHandler {
        if (activeSubpage != SettingsSubpage.HOME) {
            activeSubpage = SettingsSubpage.HOME
        } else {
            onNavigateBack()
        }
    }

    // 1. 自用版网络同步草稿状态
    var networkConfigExpanded by remember { mutableStateOf(false) }
    var lanUrlDraft by remember { mutableStateOf(container.prefs.lanBaseUrl) }
    var ipv6UrlDraft by remember { mutableStateOf(container.prefs.ipv6BaseUrl) }
    var routeModeDraft by remember { mutableStateOf(container.prefs.routeMode) }
    var syncTokenDraft by remember { mutableStateOf(container.prefs.remoteSyncToken) }
    var showSyncTokenPlain by remember { mutableStateOf(false) }
    var deviceNameDraft by remember { mutableStateOf(container.prefs.deviceName) }
    var isTestingRoute by remember { mutableStateOf(false) }
    var routeTestFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // 2. 系统通知与焦点通知能力诊断
    var hasNotifPerm by remember { mutableStateOf(container.superIslandNotifier.hasNotificationPermission()) }
    var hasXiaomiFocus by remember { mutableStateOf(container.superIslandNotifier.canShowXiaomiFocus()) }
    var hasPromotedNotif by remember { mutableStateOf(container.superIslandNotifier.canPostPromotedNotifications()) }
    var hasBatteryWhitelist by remember { mutableStateOf(container.superIslandNotifier.isIgnoringBatteryOptimizations()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = container.superIslandNotifier.hasNotificationPermission()
                hasXiaomiFocus = container.superIslandNotifier.canShowXiaomiFocus()
                hasPromotedNotif = container.superIslandNotifier.canPostPromotedNotifications()
                hasBatteryWhitelist = container.superIslandNotifier.isIgnoringBatteryOptimizations()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 3. 自用版 Gemini AI 配置草稿
    var geminiApiKeyDraft by remember { mutableStateOf(uiState.visionSettings.geminiApiKey) }
    var geminiModelDraft by remember { mutableStateOf(uiState.visionSettings.geminiModel) }
    var autoSavePhotoDraft by remember { mutableStateOf(uiState.visionSettings.autoSaveCapturedPhoto) }
    var showGeminiKeyPlain by remember { mutableStateOf(false) }
    var isTestingAi by remember { mutableStateOf(false) }
    var aiTestJob by remember { mutableStateOf<Job?>(null) }
    var aiTestResult by remember { mutableStateOf<GeminiConnectionTestResult?>(null) }

    // 4. 商店版 OpenAI 兼容接口配置草稿
    var openAiPresetDraft by remember { mutableStateOf(savedOpenAiConfig.presetId) }
    var openAiBaseUrlDraft by remember { mutableStateOf(savedOpenAiConfig.baseUrl) }
    var openAiKeyDraft by remember { mutableStateOf(savedOpenAiConfig.apiKey) }
    var openAiVisionModelDraft by remember { mutableStateOf(savedOpenAiConfig.visionModel) }
    var openAiChatModelDraft by remember { mutableStateOf(savedOpenAiConfig.chatModel) }
    var showOpenAiKeyPlain by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.visionSettings) {
        val validModels = GeminiKitchenService.supportedModels.map { it.first }.toSet()
        geminiModelDraft = if (uiState.visionSettings.geminiModel in validModels) {
            uiState.visionSettings.geminiModel
        } else {
            GeminiKitchenService.DEFAULT_MODEL
        }
        autoSavePhotoDraft = uiState.visionSettings.autoSaveCapturedPhoto
        if (geminiApiKeyDraft.isBlank() && uiState.visionSettings.geminiApiKey.isNotBlank()) {
            geminiApiKeyDraft = uiState.visionSettings.geminiApiKey
        }
    }

    DisposableEffect(Unit) {
        onDispose { aiTestJob?.cancel() }
    }

    // 5. 各类确认弹窗状态
    var showForcePullDialog by remember { mutableStateOf(false) }
    var showForcePushDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showResetSampleDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonDraft by remember { mutableStateOf("") }
    var importErrorText by remember { mutableStateOf<String?>(null) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    var showUnknownSourcesDialog by remember { mutableStateOf(false) }
    var showAllHistory by remember { mutableStateOf(false) }
    var readingLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }

    fun persistVisionSilently(
        key: String = geminiApiKeyDraft,
        model: String = geminiModelDraft,
        autoSave: Boolean = autoSavePhotoDraft
    ) {
        val cleaned = GeminiKitchenService.sanitizeApiKey(key)
        val next = VisionSettings(
            geminiApiKey = cleaned,
            geminiModel = model,
            autoSaveCapturedPhoto = autoSave
        )
        if (next != uiState.visionSettings) {
            container.repository.updateVisionSettings(next)
        }
    }

    fun buildOpenAiDraft(): OpenAiConfig = OpenAiConfig(
        presetId = openAiPresetDraft,
        baseUrl = openAiBaseUrlDraft,
        apiKey = openAiKeyDraft,
        visionModel = openAiVisionModelDraft,
        chatModel = openAiChatModelDraft
    ).sanitized()

    fun launchApkInstall(apkFile: File) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            showUnknownSourcesDialog = true
            return
        }
        runCatching {
            val intent = container.updateEngine.buildInstallIntent(apkFile)
            context.startActivity(intent)
        }.onFailure { err ->
            container.repository.showToast("无法调起系统安装器：${err.message ?: "请检查安装权限"}")
        }
    }

    fun openSystemAppDetails() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = semantic.groupedBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = activeSubpage.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (activeSubpage != SettingsSubpage.HOME) {
                            activeSubpage = SettingsSubpage.HOME
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回"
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeSubpage) {
                SettingsSubpage.HOME -> {
                    // 分组 1：厨房体验
                    item(key = "grp_experience") {
                        SettingsGroupContainer(header = "厨房体验") {
                            AppearanceInlineSelectorRow(
                                appearanceMode = appearanceMode,
                                onAppearanceChange = { container.prefs.appearanceMode = it }
                            )
                            HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = semantic.purpleAccent,
                                title = "小厨娘动画与音效",
                                valueText = when {
                                    !cookingAnimEnabled -> "已关闭"
                                    cookingSoundEnabled -> "动画 + 配音"
                                    else -> "仅动画"
                                },
                                onClick = { activeSubpage = SettingsSubpage.CHEF_RIG }
                            )
                            HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.NotificationsActive,
                                iconTint = semantic.sakuraPink,
                                title = "每日提醒与倒计时通知",
                                valueText = if (uiState.reminderSettings.isEnabled) {
                                    "每天 ${uiState.reminderSettings.formattedTime}"
                                } else {
                                    "已关闭"
                                },
                                onClick = { activeSubpage = SettingsSubpage.NOTIFICATIONS }
                            )
                        }
                    }

                    // 分组 2：记录与数据
                    item(key = "grp_data") {
                        SettingsGroupContainer(header = "记录与数据") {
                            SettingsNavRow(
                                icon = Icons.Rounded.History,
                                iconTint = semantic.tealAccent,
                                title = "最近做过的菜",
                                valueText = "${uiState.cookingLogs.size} 条",
                                onClick = { activeSubpage = SettingsSubpage.HISTORY }
                            )
                            HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.UploadFile,
                                iconTint = semantic.indigoAccent,
                                title = "本地备份与示例管理",
                                valueText = "导入 / 导出 / 清空",
                                onClick = { activeSubpage = SettingsSubpage.BACKUP }
                            )

                            if (BuildConfig.ENABLE_NAS_SYNC) {
                                HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                                val activeRoute = if (syncState.activeRoute != ActiveRoute.NONE) syncState.activeRoute else routeStatus.route
                                val routeSummary = when (activeRoute) {
                                    ActiveRoute.LAN -> "内网已连"
                                    ActiveRoute.IPV6 -> "外网已连"
                                    ActiveRoute.NONE -> if (syncState.revision > 0) "rev #${syncState.revision}" else "待连接"
                                }
                                SettingsNavRow(
                                    icon = Icons.Rounded.Sync,
                                    iconTint = Color(0xFF2196F3),
                                    title = "极空间跨端数据同步",
                                    valueText = routeSummary,
                                    onClick = { activeSubpage = SettingsSubpage.NAS_SYNC }
                                )
                            }

                            if (BuildConfig.ENABLE_SELF_UPDATE) {
                                HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                                SettingsNavRow(
                                    icon = Icons.Rounded.SystemUpdate,
                                    iconTint = semantic.warmOrange,
                                    title = "应用更新",
                                    valueText = if (updateState.hasUpdate) "发现新版" else "v${BuildConfig.VERSION_NAME}",
                                    highlightBadge = updateState.hasUpdate,
                                    onClick = { activeSubpage = SettingsSubpage.APP_UPDATE }
                                )
                            }
                        }
                    }

                    // 分组 3：智能识菜与 AI
                    item(key = "grp_ai") {
                        SettingsGroupContainer(header = "智能识菜与扩展") {
                            val aiSummary = if (BuildConfig.IS_STORE_EDITION) {
                                if (savedOpenAiConfig.hasApiKey) "AI 扩展已启用" else "本机免费离线识图"
                            } else {
                                if (uiState.visionSettings.hasGeminiKey) "Gemini AI 已开启" else "离线词库"
                            }
                            SettingsNavRow(
                                icon = Icons.Rounded.SmartToy,
                                iconTint = semantic.freshGreen,
                                title = if (BuildConfig.IS_STORE_EDITION) "拍照识菜与 AI 助手" else "Gemini AI 识菜与大厨现查",
                                valueText = aiSummary,
                                onClick = { activeSubpage = SettingsSubpage.AI }
                            )
                        }
                    }

                    // 分组 4：关于与隐私
                    item(key = "grp_about") {
                        SettingsGroupContainer(header = "关于与合规") {
                            SettingsNavRow(
                                icon = Icons.Rounded.Info,
                                iconTint = semantic.warmOrange,
                                title = "关于「大饼鲜厨记」与权限说明",
                                valueText = "v${BuildConfig.VERSION_NAME}",
                                onClick = { activeSubpage = SettingsSubpage.ABOUT }
                            )
                            HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.Policy,
                                iconTint = semantic.freshGreen,
                                title = "隐私政策",
                                valueText = "查看",
                                onClick = { readingLegalDoc = LegalDocType.PRIVACY }
                            )
                            HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 14.dp))
                            SettingsNavRow(
                                icon = Icons.Rounded.Description,
                                iconTint = semantic.secondaryText,
                                title = "用户协议",
                                valueText = "查看",
                                onClick = { readingLegalDoc = LegalDocType.TERMS }
                            )
                        }
                    }
                }

                SettingsSubpage.CHEF_RIG -> {
                    item(key = "sub_chef_rig") {
                        ChefRigAnimationSubpage(
                            cookingAnimEnabled = cookingAnimEnabled,
                            cookingSoundEnabled = cookingSoundEnabled,
                            onToggleCookingAnim = { container.prefs.cookingAnimationEnabled = it },
                            onToggleCookingSound = { container.prefs.cookingAnimationSoundEnabled = it },
                            onPreviewCookingAnimation = onPreviewCookingAnimation,
                            onPreviewLaunchSplash = onPreviewLaunchSplash
                        )
                    }
                }

                SettingsSubpage.NOTIFICATIONS -> {
                    item(key = "sub_notifications") {
                        NotificationsAndReminderSubpage(
                            reminderSettings = uiState.reminderSettings,
                            hasNotifPerm = hasNotifPerm,
                            hasSuperIslandCap = hasXiaomiFocus || hasPromotedNotif,
                            hasXiaomiFocus = hasXiaomiFocus,
                            hasPromotedNotif = hasPromotedNotif,
                            showBatteryWhitelistRow = !BuildConfig.IS_STORE_EDITION,
                            hasBatteryWhitelist = hasBatteryWhitelist,
                            onRequestNotifPermission = onRequestNotificationPermission,
                            onOpenNotifSettings = {
                                runCatching {
                                    context.startActivity(container.superIslandNotifier.openNotificationSettingsIntent())
                                }
                            },
                            onOpenSuperIslandSettings = {
                                runCatching {
                                    context.startActivity(container.superIslandNotifier.openPromotionSettingsIntent())
                                }.onFailure {
                                    runCatching {
                                        context.startActivity(container.superIslandNotifier.openNotificationSettingsIntent())
                                    }
                                }
                            },
                            onOpenBatterySettings = {
                                runCatching {
                                    context.startActivity(container.superIslandNotifier.openBatteryOptimizationIntent())
                                }.onFailure {
                                    runCatching {
                                        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(fallback)
                                    }
                                }
                            },
                            onToggleReminderEnabled = { enabled ->
                                container.repository.updateReminderSettings(
                                    uiState.reminderSettings.copy(isEnabled = enabled)
                                )
                                if (enabled && !hasNotifPerm) {
                                    onRequestNotificationPermission()
                                }
                            },
                            onPickReminderTime = { showReminderTimeDialog = true },
                            onPreviewDailyReminder = onPreviewDailyReminder
                        )
                    }
                }

                SettingsSubpage.HISTORY -> {
                    item(key = "sub_history") {
                        CookingHistoryCard(
                            logs = uiState.cookingLogs,
                            showAll = showAllHistory,
                            onToggleShowAll = { showAllHistory = !showAllHistory },
                            onRevertLog = { logId -> container.repository.revertCookingLog(logId) }
                        )
                    }
                }

                SettingsSubpage.BACKUP -> {
                    item(key = "sub_backup") {
                        BackupAndDataCard(
                            onExportClick = { showExportDialog = true },
                            onImportClick = {
                                importJsonDraft = ""
                                importErrorText = null
                                showImportDialog = true
                            },
                            onClearClick = { showClearDataDialog = true },
                            onResetSampleClick = { showResetSampleDialog = true }
                        )
                    }
                }

                SettingsSubpage.AI -> {
                    if (BuildConfig.IS_STORE_EDITION) {
                        item(key = "sub_store_ai") {
                            StoreAiExtensionSubpage(
                                presetId = openAiPresetDraft,
                                baseUrl = openAiBaseUrlDraft,
                                apiKey = openAiKeyDraft,
                                visionModel = openAiVisionModelDraft,
                                chatModel = openAiChatModelDraft,
                                showKeyPlain = showOpenAiKeyPlain,
                                autoSavePhoto = autoSavePhotoDraft,
                                hasSavedKey = savedOpenAiConfig.hasApiKey,
                                isTesting = isTestingAi,
                                testResult = aiTestResult,
                                onSelectPreset = { preset ->
                                    aiTestJob?.cancel()
                                    isTestingAi = false
                                    aiTestResult = null
                                    openAiPresetDraft = preset.id
                                    openAiBaseUrlDraft = preset.defaultBaseUrl
                                    openAiVisionModelDraft = preset.defaultVisionModel
                                    openAiChatModelDraft = preset.defaultChatModel
                                },
                                onBaseUrlChange = { openAiBaseUrlDraft = it; aiTestResult = null },
                                onApiKeyChange = { openAiKeyDraft = it; aiTestResult = null },
                                onVisionModelChange = { openAiVisionModelDraft = it; aiTestResult = null },
                                onChatModelChange = { openAiChatModelDraft = it; aiTestResult = null },
                                onToggleShowKey = { showOpenAiKeyPlain = !showOpenAiKeyPlain },
                                onToggleAutoSavePhoto = { enabled ->
                                    autoSavePhotoDraft = enabled
                                    persistVisionSilently(autoSave = enabled)
                                },
                                onSave = {
                                    val cfg = buildOpenAiDraft()
                                    container.prefs.openAiConfig = cfg
                                    openAiBaseUrlDraft = cfg.baseUrl
                                    openAiKeyDraft = cfg.apiKey
                                    openAiVisionModelDraft = cfg.visionModel
                                    openAiChatModelDraft = cfg.chatModel
                                    container.repository.showToast(
                                        if (cfg.hasApiKey) "已保存 AI 接口配置" else "已切回默认本机免费离线识图"
                                    )
                                },
                                onTestConnection = {
                                    aiTestJob?.cancel()
                                    val cfg = buildOpenAiDraft()
                                    container.prefs.openAiConfig = cfg
                                    isTestingAi = true
                                    aiTestResult = null
                                    aiTestJob = scope.launch {
                                        val res = container.aiCoordinator.testOpenAiConnection(cfg)
                                        isTestingAi = false
                                        aiTestResult = res
                                    }
                                },
                                onClearKey = {
                                    aiTestJob?.cancel()
                                    isTestingAi = false
                                    aiTestResult = null
                                    openAiKeyDraft = ""
                                    container.prefs.openAiConfig = buildOpenAiDraft().copy(apiKey = "")
                                    container.repository.showToast("已清除 API Key，继续使用本机免费离线识图")
                                }
                            )
                        }
                    } else {
                        item(key = "sub_personal_gemini") {
                            GeminiVisionSettingsCard(
                                hasSavedKey = uiState.visionSettings.hasGeminiKey,
                                apiKeyDraft = geminiApiKeyDraft,
                                showKeyPlain = showGeminiKeyPlain,
                                selectedModel = geminiModelDraft,
                                autoSavePhoto = autoSavePhotoDraft,
                                isTesting = isTestingAi,
                                testResult = aiTestResult,
                                onApiKeyChange = { newValue ->
                                    aiTestJob?.cancel()
                                    isTestingAi = false
                                    aiTestResult = null
                                    geminiApiKeyDraft = newValue
                                    persistVisionSilently(key = newValue)
                                },
                                onToggleShowKey = { showGeminiKeyPlain = !showGeminiKeyPlain },
                                onSelectModel = { modelId ->
                                    aiTestJob?.cancel()
                                    isTestingAi = false
                                    aiTestResult = null
                                    geminiModelDraft = modelId
                                    persistVisionSilently(model = modelId)
                                },
                                onToggleAutoSavePhoto = { enabled ->
                                    autoSavePhotoDraft = enabled
                                    persistVisionSilently(autoSave = enabled)
                                },
                                onSaveWithToast = {
                                    val cleaned = GeminiKitchenService.sanitizeApiKey(geminiApiKeyDraft)
                                    geminiApiKeyDraft = cleaned
                                    persistVisionSilently(key = cleaned)
                                    container.repository.showToast(
                                        if (cleaned.isNotEmpty()) "已启用 Gemini AI 拍照识菜与大厨现查"
                                        else "已切换为离线词库识菜模式"
                                    )
                                },
                                onTestConnection = {
                                    aiTestJob?.cancel()
                                    val cleaned = GeminiKitchenService.sanitizeApiKey(geminiApiKeyDraft)
                                    geminiApiKeyDraft = cleaned
                                    persistVisionSilently(key = cleaned)
                                    val snapshotSettings = VisionSettings(
                                        geminiApiKey = cleaned,
                                        geminiModel = geminiModelDraft,
                                        autoSaveCapturedPhoto = autoSavePhotoDraft
                                    )
                                    isTestingAi = true
                                    aiTestResult = null
                                    aiTestJob = scope.launch {
                                        val res = container.aiCoordinator.testGeminiConnection(snapshotSettings)
                                        isTestingAi = false
                                        aiTestResult = res
                                        if (res.success && res.usedModel != geminiModelDraft) {
                                            geminiModelDraft = res.usedModel
                                            persistVisionSilently(model = res.usedModel)
                                        }
                                    }
                                },
                                onClearKey = {
                                    aiTestJob?.cancel()
                                    isTestingAi = false
                                    aiTestResult = null
                                    geminiApiKeyDraft = ""
                                    persistVisionSilently(key = "")
                                    container.repository.showToast("已清除 Gemini API Key")
                                }
                            )
                        }
                    }
                }

                SettingsSubpage.NAS_SYNC -> {
                    if (BuildConfig.ENABLE_NAS_SYNC) {
                        item(key = "sub_nas_sync") {
                            NasSyncSettingsCard(
                                syncState = syncState,
                                routeStatus = routeStatus,
                                autoSyncEnabled = autoSyncEnabled,
                                networkConfigExpanded = networkConfigExpanded,
                                lanUrlDraft = lanUrlDraft,
                                ipv6UrlDraft = ipv6UrlDraft,
                                routeModeDraft = routeModeDraft,
                                syncTokenDraft = syncTokenDraft,
                                showSyncTokenPlain = showSyncTokenPlain,
                                deviceNameDraft = deviceNameDraft,
                                isTestingRoute = isTestingRoute,
                                routeTestFeedback = routeTestFeedback,
                                onToggleAutoSync = { container.syncEngine.onAutoSyncToggled(it) },
                                onSyncNow = { scope.launch { container.syncEngine.syncNow(silent = false) } },
                                onForcePullClick = { showForcePullDialog = true },
                                onForcePushClick = { showForcePushDialog = true },
                                onToggleNetworkExpanded = { networkConfigExpanded = !networkConfigExpanded },
                                onLanUrlChange = { lanUrlDraft = it },
                                onIpv6UrlChange = { ipv6UrlDraft = it },
                                onRouteModeChange = { routeModeDraft = it },
                                onSyncTokenChange = { syncTokenDraft = it },
                                onToggleShowToken = { showSyncTokenPlain = !showSyncTokenPlain },
                                onDeviceNameChange = { deviceNameDraft = it },
                                onSaveAndTestRoute = {
                                    container.prefs.lanBaseUrl = lanUrlDraft
                                    container.prefs.ipv6BaseUrl = ipv6UrlDraft
                                    container.prefs.routeMode = routeModeDraft
                                    container.prefs.remoteSyncToken = syncTokenDraft
                                    container.prefs.deviceName = deviceNameDraft
                                    lanUrlDraft = container.prefs.lanBaseUrl
                                    ipv6UrlDraft = container.prefs.ipv6BaseUrl
                                    deviceNameDraft = container.prefs.deviceName
                                    isTestingRoute = true
                                    routeTestFeedback = null
                                    scope.launch {
                                        val result = container.syncEngine.testConnection()
                                        isTestingRoute = false
                                        routeTestFeedback = result.fold(
                                            onSuccess = { status -> true to "✅ 已连通：${status.detailText}" },
                                            onFailure = { err -> false to "⚠️ ${err.message ?: "连接同步服务失败，请检查地址与密钥"}" }
                                        )
                                    }
                                },
                                onResetNetworkDefaults = {
                                    container.prefs.resetNetworkDefaults()
                                    lanUrlDraft = container.prefs.lanBaseUrl
                                    ipv6UrlDraft = container.prefs.ipv6BaseUrl
                                    routeModeDraft = container.prefs.routeMode
                                    routeTestFeedback = null
                                    container.dualRouteClient.invalidateCache()
                                    container.repository.showToast("已恢复默认内外网同步地址")
                                }
                            )
                        }
                    }
                }

                SettingsSubpage.APP_UPDATE -> {
                    if (BuildConfig.ENABLE_SELF_UPDATE) {
                        item(key = "sub_app_update") {
                            AppUpdateSettingsCard(
                                updateState = updateState,
                                onCheckUpdate = {
                                    scope.launch { container.updateEngine.checkForUpdate(silent = false) }
                                },
                                onDownloadAndInstall = {
                                    val cachedApk = updateState.downloadedApkFile
                                    if (cachedApk != null && cachedApk.exists() && !updateState.isDownloading) {
                                        launchApkInstall(cachedApk)
                                    } else {
                                        container.updateEngine.startDownload { downloadedFile ->
                                            scope.launch { launchApkInstall(downloadedFile) }
                                        }
                                    }
                                },
                                onCancelDownload = { container.updateEngine.cancelDownload() }
                            )
                        }
                    }
                }

                SettingsSubpage.ABOUT -> {
                    item(key = "sub_about") {
                        AboutAndPrivacySubpage(
                            onOpenPrivacy = { readingLegalDoc = LegalDocType.PRIVACY },
                            onOpenTerms = { readingLegalDoc = LegalDocType.TERMS },
                            onOpenSystemPermissions = ::openSystemAppDetails
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    // MARK: - 弹窗集合

    val activeLegal = readingLegalDoc
    if (activeLegal != null) {
        LegalDocumentDialog(docType = activeLegal, onDismiss = { readingLegalDoc = null })
    }

    if (showForcePullDialog) {
        AlertDialog(
            onDismissRequest = { showForcePullDialog = false },
            title = { Text("确认从极空间拉取覆盖本机？", fontWeight = FontWeight.Bold) },
            text = { Text("将使用极空间上的最新菜谱、库存、买菜清单与实拍图覆盖本机数据（本机 API Key 与每日提醒设置会安全保留）。") },
            confirmButton = {
                Button(
                    onClick = {
                        showForcePullDialog = false
                        scope.launch { container.syncEngine.forcePullFromNas() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.warmOrange)
                ) { Text("确认拉取覆盖") }
            },
            dismissButton = { TextButton(onClick = { showForcePullDialog = false }) { Text("取消") } }
        )
    }

    if (showForcePushDialog) {
        AlertDialog(
            onDismissRequest = { showForcePushDialog = false },
            title = { Text("确认强制覆盖推送到极空间？", fontWeight = FontWeight.Bold) },
            text = { Text("将以当前手机上的业务数据与实拍图强行覆盖云端快照（不会上传本机私密 Key）。") },
            confirmButton = {
                Button(
                    onClick = {
                        showForcePushDialog = false
                        scope.launch { container.syncEngine.forcePushToNas() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.coralRed)
                ) { Text("确认强制推送") }
            },
            dismissButton = { TextButton(onClick = { showForcePushDialog = false }) { Text("取消") } }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("确认清空菜谱与库存？", fontWeight = FontWeight.Bold) },
            text = { Text("将清空现有菜谱、冰箱库存批次与买菜清单，保留常用蔬菜档案方便你从零开始录入。") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDataDialog = false
                        container.repository.clearUserInventoryAndRecipes()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.coralRed)
                ) { Text("确认清空") }
            },
            dismissButton = { TextButton(onClick = { showClearDataDialog = false }) { Text("取消") } }
        )
    }

    if (showResetSampleDialog) {
        AlertDialog(
            onDismissRequest = { showResetSampleDialog = false },
            title = { Text("确认恢复内置示例数据？", fontWeight = FontWeight.Bold) },
            text = { Text("将重置为内置示例菜谱与演示库存（保留你的 AI 配置与每日提醒设置）。") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetSampleDialog = false
                        container.repository.resetToSampleData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.warmOrange)
                ) { Text("恢复示例数据") }
            },
            dismissButton = { TextButton(onClick = { showResetSampleDialog = false }) { Text("取消") } }
        )
    }

    if (showUnknownSourcesDialog && BuildConfig.ENABLE_SELF_UPDATE) {
        AlertDialog(
            onDismissRequest = { showUnknownSourcesDialog = false },
            title = { Text("需要授予「安装未知应用」权限", fontWeight = FontWeight.Bold) },
            text = { Text("安装包已下载完成，请在系统设置中允许「大饼鲜厨记」安装应用，返回后再点一次即可覆盖更新。") },
            confirmButton = {
                Button(
                    onClick = {
                        showUnknownSourcesDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(intent)
                            }
                        }
                    }
                ) { Text("前往授权") }
            },
            dismissButton = { TextButton(onClick = { showUnknownSourcesDialog = false }) { Text("稍后") } }
        )
    }

    if (showReminderTimeDialog) {
        ReminderTimePickerDialog(
            initialHour = uiState.reminderSettings.hour,
            initialMinute = uiState.reminderSettings.minute,
            onDismiss = { showReminderTimeDialog = false },
            onConfirm = { hour, minute ->
                showReminderTimeDialog = false
                val now = LocalTime.now()
                val targetMin = hour * 60 + minute
                val nowMin = now.hour * 60 + now.minute
                val next = uiState.reminderSettings.copy(
                    hour = hour,
                    minute = minute,
                    lastAutoShownDateKey = if (targetMin > nowMin) "" else uiState.reminderSettings.lastAutoShownDateKey
                )
                container.repository.updateReminderSettings(next)
                container.repository.showToast("每日推荐时间已更新为 ${next.formattedTime}")
            }
        )
    }

    if (showExportDialog) {
        val exportedJson = remember { container.repository.exportJsonBackup() }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("导出 JSON 数据备份", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "已自动脱敏隐藏本机私密 API Key，可复制保存到备忘录随时恢复。",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.subtleFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 260.dp)
                    ) {
                        Text(
                            text = exportedJson,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("DabingKitchenFreshBackup", exportedJson))
                        container.repository.showToast("已复制 JSON 备份到剪贴板")
                        showExportDialog = false
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("一键复制")
                }
            },
            dismissButton = { TextButton(onClick = { showExportDialog = false }) { Text("关闭") } }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("从 JSON 备份恢复数据", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "粘贴此前导出的 JSON 备份内容，将覆盖当前菜谱与冰箱库存：",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.secondaryText
                    )
                    OutlinedTextField(
                        value = importJsonDraft,
                        onValueChange = {
                            importJsonDraft = it
                            importErrorText = null
                        },
                        placeholder = { Text("{ \"schemaVersion\": 2, ... }") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                    )
                    if (!importErrorText.isNullOrBlank()) {
                        Text(
                            text = "导入失败：$importErrorText",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.coralRed
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = importJsonDraft.isNotBlank(),
                    onClick = {
                        val res = container.repository.importJsonBackup(importJsonDraft)
                        res.fold(
                            onSuccess = { showImportDialog = false },
                            onFailure = { err -> importErrorText = err.message ?: "JSON 格式无效" }
                        )
                    }
                ) { Text("开始恢复") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("取消") } }
        )
    }
}

// MARK: - 主页清爽分组清单组件

@Composable
private fun SettingsGroupContainer(
    header: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val semantic = KitchenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = semantic.secondaryText,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = semantic.cardSurface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    valueText: String,
    highlightBadge: Boolean = false,
    onClick: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (highlightBadge) {
            Surface(
                shape = CircleShape,
                color = semantic.coralRed
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.secondaryText,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = semantic.secondaryText.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AppearanceInlineSelectorRow(
    appearanceMode: String,
    onAppearanceChange: (String) -> Unit
) {
    val semantic = KitchenTheme.colors
    val modes = listOf("system" to "跟随系统", "light" to "明亮", "dark" to "深色 OLED")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(semantic.warmOrange.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(19.dp))
            }
            Text("外观主题", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modes.forEach { (id, label) ->
                val selected = appearanceMode == id
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onAppearanceChange(id) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) semantic.warmOrange else semantic.subtleFill
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

// MARK: - 子页 1：小厨娘动画与音效

@Composable
private fun ChefRigAnimationSubpage(
    cookingAnimEnabled: Boolean,
    cookingSoundEnabled: Boolean,
    onToggleCookingAnim: (Boolean) -> Unit,
    onToggleCookingSound: (Boolean) -> Unit,
    onPreviewCookingAnimation: () -> Unit,
    onPreviewLaunchSplash: () -> Unit
) {
    val semantic = KitchenTheme.colors
    SettingsSectionCard(
        icon = Icons.Rounded.AutoAwesome,
        iconTint = semantic.purpleAccent,
        title = "大饼小厨娘互动动画",
        subtitle = "5 版开屏 × 5 版做菜随机盲盒骨骼动画与温暖厨房音效"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("确认做菜时播放开火动画", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("颠勺 / 刀光 / 魔法洒盐 / 掀盖 / 偷尝", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
            }
            Switch(checked = cookingAnimEnabled, onCheckedChange = onToggleCookingAnim)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("开火动画厨房配音", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("柔和炒菜音效，不打断后台音乐", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
            }
            Switch(
                checked = cookingSoundEnabled,
                enabled = cookingAnimEnabled,
                onCheckedChange = onToggleCookingSound
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onPreviewCookingAnimation,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = semantic.warmOrange.copy(alpha = 0.14f),
                    contentColor = semantic.warmOrange
                )
            ) { Text("🎲 试播做菜动画", fontWeight = FontWeight.Bold, maxLines = 1) }

            FilledTonalButton(
                onClick = onPreviewLaunchSplash,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = semantic.sakuraPink.copy(alpha = 0.14f),
                    contentColor = semantic.sakuraPink
                )
            ) { Text("🌸 重播开屏动画", fontWeight = FontWeight.Bold, maxLines = 1) }
        }
    }
}

// MARK: - 子页 2：每日提醒与通知

@Composable
private fun NotificationsAndReminderSubpage(
    reminderSettings: ReminderSettings,
    hasNotifPerm: Boolean,
    hasSuperIslandCap: Boolean,
    hasXiaomiFocus: Boolean,
    hasPromotedNotif: Boolean,
    showBatteryWhitelistRow: Boolean,
    hasBatteryWhitelist: Boolean,
    onRequestNotifPermission: () -> Unit,
    onOpenNotifSettings: () -> Unit,
    onOpenSuperIslandSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onToggleReminderEnabled: (Boolean) -> Unit,
    onPickReminderTime: () -> Unit,
    onPreviewDailyReminder: () -> Unit
) {
    val semantic = KitchenTheme.colors

    SettingsSectionCard(
        icon = Icons.Rounded.NotificationsActive,
        iconTint = semantic.sakuraPink,
        title = "每日做菜提醒与倒计时通知",
        subtitle = "每日临期食材推荐与厨房实时倒计时状态展示"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("每日自动做菜推荐", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("到点弹出临期食材与今日晚餐推荐", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
            }
            Switch(checked = reminderSettings.isEnabled, onCheckedChange = onToggleReminderEnabled)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(semantic.subtleFill)
                .clickable(enabled = reminderSettings.isEnabled, onClick = onPickReminderTime)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = semantic.warmOrange)
                Text("每日推荐时间", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "${reminderSettings.formattedTime}  ›",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (reminderSettings.isEnabled) semantic.warmOrange else semantic.secondaryText
            )
        }

        FilledTonalButton(
            onClick = onPreviewDailyReminder,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("立即预览今日晚餐推荐", fontWeight = FontWeight.SemiBold)
        }

        HorizontalDivider(color = semantic.cardBorder)

        PermissionStatusRow(
            icon = Icons.Rounded.NotificationsActive,
            title = "通知权限",
            detail = if (hasNotifPerm) "已授权，计时到点与每日提醒可正常送达" else "未开启，无法显示计时倒计时与到点提醒",
            isGranted = hasNotifPerm,
            actionLabel = if (hasNotifPerm) "管理" else "去开启",
            onClick = { if (hasNotifPerm) onOpenNotifSettings() else onRequestNotifPermission() }
        )

        val islandDetail = when {
            hasXiaomiFocus && hasPromotedNotif -> "焦点通知与实时倒计时胶囊已就绪"
            hasXiaomiFocus -> "系统焦点通知倒计时已就绪"
            hasPromotedNotif -> "系统实时更新倒计时已就绪"
            else -> "支持在系统通知设置中开启焦点通知以显示实时倒计时"
        }
        PermissionStatusRow(
            icon = Icons.Rounded.Security,
            title = "焦点通知 / 实时倒计时",
            detail = islandDetail,
            isGranted = hasSuperIslandCap,
            actionLabel = if (hasSuperIslandCap) "查看" else "去设置",
            onClick = onOpenSuperIslandSettings
        )

        if (showBatteryWhitelistRow) {
            PermissionStatusRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "电池白名单防杀后台",
                detail = if (hasBatteryWhitelist) "已加入无限制白名单，炖汤长计时不断连" else "可设为无限制防止息屏休眠打断长计时",
                isGranted = hasBatteryWhitelist,
                actionLabel = if (hasBatteryWhitelist) "已保护" else "去设置",
                onClick = onOpenBatterySettings
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    detail: String,
    isGranted: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val tint = if (isGranted) semantic.freshGreen else semantic.amberWarning
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isGranted) "已就绪" else "待开启",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
        }
        TextButton(onClick = onClick) {
            Text(actionLabel, fontWeight = FontWeight.Bold)
        }
    }
}

// MARK: - 子页 3：商店版「本机免费识图 + OpenAI 兼容扩展」

@Composable
private fun StoreAiExtensionSubpage(
    presetId: String,
    baseUrl: String,
    apiKey: String,
    visionModel: String,
    chatModel: String,
    showKeyPlain: Boolean,
    autoSavePhoto: Boolean,
    hasSavedKey: Boolean,
    isTesting: Boolean,
    testResult: GeminiConnectionTestResult?,
    onSelectPreset: (OpenAiProviderPreset) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onVisionModelChange: (String) -> Unit,
    onChatModelChange: (String) -> Unit,
    onToggleShowKey: () -> Unit,
    onToggleAutoSavePhoto: (Boolean) -> Unit,
    onSave: () -> Unit,
    onTestConnection: () -> Unit,
    onClearKey: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 默认免费本机离线识图状态说明卡
        SettingsSectionCard(
            icon = Icons.Rounded.CameraAlt,
            iconTint = semantic.freshGreen,
            title = "默认引擎：本机免费离线识图",
            subtitle = "内置轻量视觉模型 + 153 种食材词库，零联网、照片不上传服务器"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("拍照识菜默认保存实拍图为食材封面", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = autoSavePhoto, onCheckedChange = onToggleAutoSavePhoto)
            }
        }

        // 可选 OpenAI 兼容接口扩展卡（支持国内主流大模型）
        SettingsSectionCard(
            icon = Icons.Rounded.SmartToy,
            iconTint = semantic.purpleAccent,
            title = "OpenAI 兼容接口扩展（可选）",
            subtitle = "填入自备 API Key 可升级高精度云端识菜与「大厨」AI 实时查菜谱，Key 严格仅存本机"
        ) {
            Text(
                text = "快速选择国内兼容厂商预设：",
                style = MaterialTheme.typography.labelMedium,
                color = semantic.secondaryText
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OpenAiProviderPreset.entries.forEach { preset ->
                    val selected = preset.id == presetId
                    Surface(
                        onClick = { onSelectPreset(preset) },
                        shape = CircleShape,
                        color = if (selected) semantic.purpleAccent else semantic.subtleFill
                    ) {
                        Text(
                            text = "${preset.displayName} · ${preset.badge}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = onBaseUrlChange,
                label = { Text("接口地址 (Base URL，需 HTTPS)") },
                placeholder = { Text("https://open.bigmodel.cn/api/paas/v4") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = onApiKeyChange,
                label = { Text("API Key（留空则纯本机离线使用）") },
                placeholder = { Text("粘贴你在大模型平台申请的 API Key") },
                singleLine = true,
                visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onToggleShowKey) {
                        Icon(
                            imageVector = if (showKeyPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKeyPlain) "隐藏" else "显示"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = visionModel,
                    onValueChange = onVisionModelChange,
                    label = { Text("识图模型（可留空）") },
                    placeholder = { Text("glm-4v-flash") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = chatModel,
                    onValueChange = onChatModelChange,
                    label = { Text("菜谱模型") },
                    placeholder = { Text("glm-4-flash") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("保存配置") }

                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = apiKey.isNotBlank() && !isTesting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("测试中…")
                    } else {
                        Text("测试连通性")
                    }
                }

                if (hasSavedKey) {
                    TextButton(onClick = onClearKey) {
                        Text("清除", color = semantic.coralRed)
                    }
                }
            }

            if (testResult != null) {
                val tint = if (testResult.success) semantic.freshGreen else semantic.coralRed
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tint.copy(alpha = 0.11f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(testResult.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = tint)
                        if (!testResult.detail.isNullOrBlank()) {
                            Text(testResult.detail, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 子页 4：关于与隐私合规页

@Composable
private fun AboutAndPrivacySubpage(
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenSystemPermissions: () -> Unit
) {
    val semantic = KitchenTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsSectionCard(
            icon = Icons.Rounded.Info,
            iconTint = semantic.warmOrange,
            title = "大饼鲜厨记",
            subtitle = "版本 v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${if (BuildConfig.IS_STORE_EDITION) "公开标准版" else "家庭自用版"}"
        ) {
            Text(
                text = "专注家庭日常买菜、冰箱保鲜倒计时、按菜选谱与全屏大字跟做的轻量厨房助手。无账号打扰、无广告追踪，所有菜谱与库存默认安心保存在你的手机本地。",
                style = MaterialTheme.typography.bodySmall,
                color = semantic.secondaryText
            )

            if (BuildConfig.ICP_FILING_NUMBER.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.subtleFill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "工信部 APP 备案号：${BuildConfig.ICP_FILING_NUMBER}",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantic.secondaryText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenPrivacy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("查看隐私政策", fontWeight = FontWeight.Bold) }

                FilledTonalButton(
                    onClick = onOpenTerms,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("查看用户协议", fontWeight = FontWeight.Bold) }
            }
        }

        SettingsSectionCard(
            icon = Icons.Rounded.Security,
            iconTint = semantic.freshGreen,
            title = "系统权限使用透明清单",
            subtitle = "所有权限均严格遵循最小必要原则，按需触发申请"
        ) {
            Text("• 相机权限：仅用于「拍照识菜」与拍摄菜谱/蔬菜本地实拍封面，可随时拒绝并使用相册或词库。", style = MaterialTheme.typography.bodySmall)
            Text("• 通知权限：仅用于厨房多路倒计时到点响铃、焦点通知进度条与每日晚餐提醒。", style = MaterialTheme.typography.bodySmall)
            Text("• 网络权限：默认完全离线运行，仅在你主动填写第三方 AI 接口 Key 并发起识图或查谱时通过 HTTPS 访问对应服务。", style = MaterialTheme.typography.bodySmall)

            OutlinedButton(
                onClick = onOpenSystemPermissions,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("前往系统应用权限管理", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// MARK: - 自用版专属子页：极空间同步 & 自更新 & Gemini AI

@Composable
private fun NasSyncSettingsCard(
    syncState: SyncUiState,
    routeStatus: RouteStatus,
    autoSyncEnabled: Boolean,
    networkConfigExpanded: Boolean,
    lanUrlDraft: String,
    ipv6UrlDraft: String,
    routeModeDraft: RouteMode,
    syncTokenDraft: String,
    showSyncTokenPlain: Boolean,
    deviceNameDraft: String,
    isTestingRoute: Boolean,
    routeTestFeedback: Pair<Boolean, String>?,
    onToggleAutoSync: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onForcePullClick: () -> Unit,
    onForcePushClick: () -> Unit,
    onToggleNetworkExpanded: () -> Unit,
    onLanUrlChange: (String) -> Unit,
    onIpv6UrlChange: (String) -> Unit,
    onRouteModeChange: (RouteMode) -> Unit,
    onSyncTokenChange: (String) -> Unit,
    onToggleShowToken: () -> Unit,
    onDeviceNameChange: (String) -> Unit,
    onSaveAndTestRoute: () -> Unit,
    onResetNetworkDefaults: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val activeRoute = if (syncState.activeRoute != ActiveRoute.NONE) syncState.activeRoute else routeStatus.route
    val latency = if (syncState.latencyMs > 0L) syncState.latencyMs else routeStatus.latencyMs

    val (routeBadgeText, routeBadgeColor) = when (activeRoute) {
        ActiveRoute.LAN -> "🟢 内网 Wi-Fi 直连 · ${latency}ms" to semantic.freshGreen
        ActiveRoute.IPV6 -> "🔵 外网 IPv6 TLS 直连 · ${latency}ms" to Color(0xFF2196F3)
        ActiveRoute.NONE -> "⚪ 离线待同步" to semantic.secondaryText
    }

    SettingsSectionCard(
        icon = Icons.Rounded.Sync,
        iconTint = Color(0xFF2196F3),
        title = "极空间跨端数据同步",
        subtitle = "iPad ⇄ 手机无损双向合并 · 自动剥离本机私密 Key"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = routeBadgeColor.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, routeBadgeColor.copy(alpha = 0.28f))
            ) {
                Text(
                    text = routeBadgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = routeBadgeColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Surface(shape = RoundedCornerShape(999.dp), color = semantic.subtleFill) {
                Text(
                    text = "rev #${syncState.revision}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (syncState.revision > 0) Color(0xFF2196F3) else semantic.secondaryText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(syncState.statusText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            val lastTimeText = if (syncState.lastSyncedAt.isNotBlank()) "上次同步 ${IsoTime.formatShortDateTime(syncState.lastSyncedAt)}" else "尚未完成同步"
            val deviceSuffix = if (syncState.lastRemoteDevice.isNotBlank()) " · 来源：${syncState.lastRemoteDevice}" else ""
            Text("$lastTimeText · 实拍图 ${syncState.syncedImageCount} 张$deviceSuffix", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
        }

        if (!syncState.lastError.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(12.dp), color = semantic.coralRed.copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = semantic.coralRed, modifier = Modifier.size(18.dp))
                    Text(syncState.lastError, style = MaterialTheme.typography.bodySmall, color = semantic.coralRed)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("自动双向同步", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("启动、回前台及修改数据 2.5 秒后自动同步", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
            }
            Switch(checked = autoSyncEnabled, onCheckedChange = onToggleAutoSync)
        }

        Button(
            onClick = onSyncNow,
            enabled = !syncState.isSyncing,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (syncState.isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("正在同步…", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("立即双向同步", fontWeight = FontWeight.Bold)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onForcePullClick, enabled = !syncState.isSyncing, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("拉取覆盖本机", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onForcePushClick,
                enabled = !syncState.isSyncing,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.coralRed)
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("强推覆盖云端", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        HorizontalDivider(color = semantic.cardBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleNetworkExpanded)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Router, contentDescription = null, tint = semantic.warmOrange, modifier = Modifier.size(20.dp))
                Column {
                    Text("网络与外网密钥配置", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("路由：${routeModeDraft.displayLabel} · IPv6 ${if (routeStatus.hasGlobalIpv6) "可用" else "未检测到"}", style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                }
            }
            Icon(if (networkConfigExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = semantic.secondaryText)
        }

        AnimatedVisibility(visible = networkConfigExpanded) {
            Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RouteMode.entries.forEach { mode ->
                        val selected = routeModeDraft == mode
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onRouteModeChange(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) semantic.warmOrange else semantic.subtleFill
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)) {
                                Text(mode.displayLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = lanUrlDraft,
                    onValueChange = onLanUrlChange,
                    label = { Text("局域网同步地址") },
                    placeholder = { Text(BuildConfig.DEFAULT_LAN_URL.ifEmpty { "http://局域网IP:8899" }) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ipv6UrlDraft,
                    onValueChange = onIpv6UrlChange,
                    label = { Text("外网 IPv6 TLS 地址") },
                    placeholder = { Text(BuildConfig.DEFAULT_IPV6_URL.ifEmpty { "https://外网域名:端口" }) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = syncTokenDraft,
                    onValueChange = onSyncTokenChange,
                    label = { Text("外网访问密钥 (X-Kitchen-Token)") },
                    singleLine = true,
                    visualTransformation = if (showSyncTokenPlain) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(onClick = onToggleShowToken) {
                            Icon(if (showSyncTokenPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deviceNameDraft,
                    onValueChange = onDeviceNameChange,
                    label = { Text("本机同步设备名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onSaveAndTestRoute, enabled = !isTestingRoute, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        if (isTestingRoute) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("测通中…")
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("保存并测试")
                        }
                    }
                    OutlinedButton(onClick = onResetNetworkDefaults, shape = RoundedCornerShape(12.dp)) { Text("恢复默认") }
                }

                if (routeTestFeedback != null) {
                    val (ok, msg) = routeTestFeedback
                    Surface(shape = RoundedCornerShape(10.dp), color = (if (ok) semantic.freshGreen else semantic.coralRed).copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = if (ok) semantic.freshGreen else semantic.coralRed, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUpdateSettingsCard(
    updateState: AppUpdateUiState,
    onCheckUpdate: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onCancelDownload: () -> Unit
) {
    val semantic = KitchenTheme.colors
    SettingsSectionCard(
        icon = Icons.Rounded.SystemUpdate,
        iconTint = semantic.warmOrange,
        title = "极空间一键更新",
        subtitle = "内网 Wi-Fi 与外网 IPv6 均可拉取新版覆盖安装"
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("当前版本 v${updateState.currentVersionName} (${updateState.currentVersionCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(updateState.statusText, style = MaterialTheme.typography.bodySmall, color = if (updateState.hasUpdate) semantic.warmOrange else semantic.secondaryText)
            }
            if (updateState.hasUpdate) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(semantic.flameStart, semantic.flameEnd)))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("新版 v${updateState.remoteInfo?.version.orEmpty()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        val remote = updateState.remoteInfo
        if (remote != null && (!remote.changelog.isNullOrBlank() || (remote.fileSizeBytes ?: 0L) > 0L)) {
            Surface(shape = RoundedCornerShape(12.dp), color = semantic.subtleFill, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("版本说明 v${remote.version}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        val sizeBytes = remote.fileSizeBytes ?: 0L
                        if (sizeBytes > 0L) {
                            Text(AppUpdateEngine.formatByteSize(sizeBytes), style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                        }
                    }
                    if (!remote.changelog.isNullOrBlank()) {
                        Text(remote.changelog, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (!updateState.errorMessage.isNullOrBlank()) {
            Text("⚠️ ${updateState.errorMessage}", style = MaterialTheme.typography.bodySmall, color = semantic.coralRed)
        }

        if (updateState.isDownloading) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (updateState.downloadProgress > 0f) {
                    LinearProgressIndicator(progress = { updateState.downloadProgress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)), color = semantic.warmOrange)
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)), color = semantic.warmOrange)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(updateState.downloadDetailText.ifBlank { "正在下载…" }, style = MaterialTheme.typography.bodySmall, color = semantic.secondaryText)
                    TextButton(onClick = onCancelDownload) { Text("取消下载", color = semantic.coralRed) }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCheckUpdate, enabled = !updateState.isChecking && !updateState.isDownloading, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                if (updateState.isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("检查中…")
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("检查更新")
                }
            }
            if (updateState.hasUpdate || updateState.downloadedApkFile != null) {
                Button(onClick = onDownloadAndInstall, enabled = !updateState.isDownloading, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = semantic.warmOrange)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (updateState.downloadedApkFile?.exists() == true) "立即安装" else "下载安装", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GeminiVisionSettingsCard(
    hasSavedKey: Boolean,
    apiKeyDraft: String,
    showKeyPlain: Boolean,
    selectedModel: String,
    autoSavePhoto: Boolean,
    isTesting: Boolean,
    testResult: GeminiConnectionTestResult?,
    onApiKeyChange: (String) -> Unit,
    onToggleShowKey: () -> Unit,
    onSelectModel: (String) -> Unit,
    onToggleAutoSavePhoto: (Boolean) -> Unit,
    onSaveWithToast: () -> Unit,
    onTestConnection: () -> Unit,
    onClearKey: () -> Unit
) {
    val semantic = KitchenTheme.colors
    val cleanedKey = GeminiKitchenService.sanitizeApiKey(apiKeyDraft)

    SettingsSectionCard(
        icon = Icons.Rounded.SmartToy,
        iconTint = semantic.freshGreen,
        title = "Gemini AI 拍照识菜与大厨现查",
        subtitle = "支持 Google AI Studio 新版 AQ. Auth Key 与传统 AIza Key（仅存本机）"
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("当前识图引擎", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (hasSavedKey) "✨ Gemini AI 精准识菜" else "📱 离线词库快捷识菜",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (hasSavedKey) semantic.freshGreen else semantic.secondaryText
            )
        }

        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = onApiKeyChange,
            label = { Text("Gemini API Key (AQ. / AIza)") },
            placeholder = { Text("粘贴 API Key（留空则纯离线使用）") },
            singleLine = true,
            visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleShowKey) {
                    Icon(if (showKeyPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("首选视觉与菜谱模型（遇限流自动兜底切换）", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
            GeminiKitchenService.supportedModels.forEach { (modelId, label) ->
                val isSelected = selectedModel == modelId
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSelectModel(modelId) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) semantic.freshGreen.copy(alpha = 0.14f) else semantic.subtleFill,
                    border = if (isSelected) BorderStroke(1.dp, semantic.freshGreen.copy(alpha = 0.4f)) else null
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) semantic.freshGreen else MaterialTheme.colorScheme.onSurface)
                        if (isSelected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = semantic.freshGreen, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("拍照识菜默认保存实拍图为蔬菜封面", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = autoSavePhoto, onCheckedChange = onToggleAutoSavePhoto)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onSaveWithToast, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("保存配置") }
            OutlinedButton(onClick = onTestConnection, enabled = cleanedKey.isNotEmpty() && !isTesting, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                if (isTesting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("测试中…")
                } else {
                    Text("测试连通性")
                }
            }
            if (hasSavedKey) TextButton(onClick = onClearKey) { Text("清除", color = semantic.coralRed) }
        }

        if (testResult != null) {
            val tint = if (testResult.success) semantic.freshGreen else semantic.coralRed
            Surface(shape = RoundedCornerShape(12.dp), color = tint.copy(alpha = 0.11f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(testResult.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = tint)
                    if (!testResult.detail.isNullOrBlank()) {
                        Text(testResult.detail, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                    }
                }
            }
        }
    }
}

// MARK: - 烹饪历史与备份子页组件

@Composable
private fun CookingHistoryCard(
    logs: List<CookingLog>,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onRevertLog: (String) -> Unit
) {
    val semantic = KitchenTheme.colors
    val displayed = if (showAll) logs else logs.take(15)

    SettingsSectionCard(
        icon = Icons.Rounded.History,
        iconTint = semantic.tealAccent,
        title = "最近做过的菜（共 ${logs.size} 条）",
        subtitle = "支持一键撤销扣减并退回原始保质期批次"
    ) {
        if (logs.isEmpty()) {
            Text(
                text = "还没有做菜记录。在「今日」或「菜谱」确认做菜后，这里会自动记录每次扣减明细。",
                style = MaterialTheme.typography.bodySmall,
                color = semantic.secondaryText
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                displayed.forEachIndexed { idx, log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = log.recipeEmoji, fontSize = 24.sp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = log.recipeName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (log.isReverted) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (log.isReverted) semantic.secondaryText else MaterialTheme.colorScheme.onSurface
                                )
                                if (log.isReverted) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = semantic.subtleFill) {
                                        Text("已撤销", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text(IsoTime.formatShortDateTime(log.cookedAt), style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                            if (log.deductions.isNotEmpty()) {
                                val summary = log.deductions.joinToString(" · ") {
                                    "${it.ingredientName} -${QuantityFormatter.format(it.deductedAmount)}${it.unit}"
                                }
                                Text("库存变动：$summary", style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (!log.isReverted) {
                            OutlinedButton(onClick = { onRevertLog(log.id) }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("撤销", style = MaterialTheme.typography.labelMedium, color = semantic.warmOrange)
                            }
                        }
                    }
                    if (idx < displayed.lastIndex) HorizontalDivider(color = semantic.cardBorder)
                }
            }
            if (logs.size > 15) {
                TextButton(onClick = onToggleShowAll, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(if (showAll) "收起更多记录" else "展开全部 ${logs.size} 条记录")
                }
            }
        }
    }
}

@Composable
private fun BackupAndDataCard(
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onClearClick: () -> Unit,
    onResetSampleClick: () -> Unit
) {
    val semantic = KitchenTheme.colors
    SettingsSectionCard(
        icon = Icons.Rounded.UploadFile,
        iconTint = semantic.indigoAccent,
        title = "本地 JSON 备份与示例管理",
        subtitle = "支持脱敏导出与跨设备恢复（清空/重置均需二次确认）"
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onExportClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("导出 JSON")
            }
            FilledTonalButton(onClick = onImportClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("导入 JSON")
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onClearClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.coralRed)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("清空库存菜谱", maxLines = 1)
            }
            OutlinedButton(onClick = onResetSampleClick, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("恢复示例数据", maxLines = 1)
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val semantic = KitchenTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = semantic.cardSurface,
        border = BorderStroke(1.dp, semantic.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = semantic.secondaryText)
                }
            }
            content()
        }
    }
}

@Composable
private fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val semantic = KitchenTheme.colors
    var hour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置每日自动推荐时间", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(String.format(Locale.US, "%02d:%02d", hour, minute), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = semantic.warmOrange)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("小时", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { hour = (hour + 23) % 24 }) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                            Text(String.format(Locale.US, "%02d", hour), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { hour = (hour + 1) % 24 }) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("分钟", style = MaterialTheme.typography.labelMedium, color = semantic.secondaryText)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { minute = (minute + 55) % 60 }) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                            Text(String.format(Locale.US, "%02d", minute), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { minute = (minute + 5) % 60 }) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(11 to 0, 16 to 0, 17 to 30).forEach { (h, m) ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.subtleFill,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { hour = h; minute = m }
                        ) {
                            Text(String.format(Locale.US, "%02d:%02d", h, m), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(hour, minute) }) { Text("保存时间") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
