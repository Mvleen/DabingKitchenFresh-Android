package com.home.dabingkitchenfresh.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.home.dabingkitchenfresh.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 网络路由偏好模式（用于小米 18 Pro 内网 Wi-Fi 与外网公网 IPv6 双模切换）。
 */
enum class RouteMode(val rawValue: String, val displayLabel: String) {
    AUTO("AUTO", "智能自动"),
    LAN_ONLY("LAN_ONLY", "仅家中内网"),
    IPV6_ONLY("IPV6_ONLY", "仅外网 IPv6");

    companion object {
        fun fromRaw(raw: String?): RouteMode =
            entries.firstOrNull { it.rawValue.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

/**
 * 应用本机偏好与同步水位持久化管理器（不随跨端快照上传，严格本地隔离）。
 */
class AppPrefs(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // 响应式外显配置流（便于 Compose 设置页与主题层实时响应变更）
    private val _appearanceModeFlow = MutableStateFlow(appearanceMode)
    val appearanceModeFlow: StateFlow<String> = _appearanceModeFlow.asStateFlow()

    private val _cookingAnimationEnabledFlow = MutableStateFlow(cookingAnimationEnabled)
    val cookingAnimationEnabledFlow: StateFlow<Boolean> = _cookingAnimationEnabledFlow.asStateFlow()

    private val _cookingAnimationSoundEnabledFlow = MutableStateFlow(cookingAnimationSoundEnabled)
    val cookingAnimationSoundEnabledFlow: StateFlow<Boolean> = _cookingAnimationSoundEnabledFlow.asStateFlow()

    private val _isAutoSyncEnabledFlow = MutableStateFlow(isAutoSyncEnabled)
    val isAutoSyncEnabledFlow: StateFlow<Boolean> = _isAutoSyncEnabledFlow.asStateFlow()

    private val _hasAcceptedPrivacyPolicyFlow = MutableStateFlow(hasAcceptedPrivacyPolicy)
    val hasAcceptedPrivacyPolicyFlow: StateFlow<Boolean> = _hasAcceptedPrivacyPolicyFlow.asStateFlow()

    private val _dismissedSampleBannerFlow = MutableStateFlow(dismissedSampleBanner)
    val dismissedSampleBannerFlow: StateFlow<Boolean> = _dismissedSampleBannerFlow.asStateFlow()

    private val _openAiConfigFlow = MutableStateFlow(openAiConfig)
    val openAiConfigFlow: StateFlow<OpenAiConfig> = _openAiConfigFlow.asStateFlow()

    var lanBaseUrl: String
        get() = normalizeBaseUrl(
            sp.getString(KEY_LAN_BASE_URL, BuildConfig.DEFAULT_LAN_URL),
            BuildConfig.DEFAULT_LAN_URL
        )
        set(value) {
            val normalized = normalizeBaseUrl(value, BuildConfig.DEFAULT_LAN_URL)
            sp.edit().putString(KEY_LAN_BASE_URL, normalized).apply()
        }

    var ipv6BaseUrl: String
        get() = normalizeBaseUrl(
            sp.getString(KEY_IPV6_BASE_URL, BuildConfig.DEFAULT_IPV6_URL),
            BuildConfig.DEFAULT_IPV6_URL
        )
        set(value) {
            val normalized = normalizeBaseUrl(value, BuildConfig.DEFAULT_IPV6_URL)
            sp.edit().putString(KEY_IPV6_BASE_URL, normalized).apply()
        }

    var remoteSyncToken: String
        get() {
            val saved = sp.getString(KEY_REMOTE_SYNC_TOKEN, null)
            return if (saved != null) saved.trim() else BuildConfig.DEFAULT_SYNC_TOKEN.trim()
        }
        set(value) {
            sp.edit().putString(KEY_REMOTE_SYNC_TOKEN, value.trim()).apply()
        }

    var routeMode: RouteMode
        get() = RouteMode.fromRaw(sp.getString(KEY_ROUTE_MODE, RouteMode.AUTO.rawValue))
        set(value) {
            sp.edit().putString(KEY_ROUTE_MODE, value.rawValue).apply()
        }

    var isAutoSyncEnabled: Boolean
        get() = if (!BuildConfig.ENABLE_NAS_SYNC) false else sp.getBoolean(KEY_AUTO_SYNC_ENABLED, true)
        set(value) {
            val effective = BuildConfig.ENABLE_NAS_SYNC && value
            sp.edit().putBoolean(KEY_AUTO_SYNC_ENABLED, effective).apply()
            _isAutoSyncEnabledFlow.value = effective
        }

    /** 隐私政策与用户协议是否已同意（商店版首次启动强制确认，同意前零网络/零权限） */
    var hasAcceptedPrivacyPolicy: Boolean
        get() = if (!BuildConfig.IS_STORE_EDITION) true else sp.getBoolean(KEY_ACCEPTED_PRIVACY_POLICY, false)
        set(value) {
            sp.edit().putBoolean(KEY_ACCEPTED_PRIVACY_POLICY, value).apply()
            _hasAcceptedPrivacyPolicyFlow.value = value
        }

    /** 是否已收起首页「体验示例数据」轻量引导提示条 */
    var dismissedSampleBanner: Boolean
        get() = sp.getBoolean(KEY_DISMISSED_SAMPLE_BANNER, false)
        set(value) {
            sp.edit().putBoolean(KEY_DISMISSED_SAMPLE_BANNER, value).apply()
            _dismissedSampleBannerFlow.value = value
        }

    /** 商店版可选 OpenAI 兼容接口配置（严格仅存本机，永不随同步或备份外发） */
    var openAiConfig: OpenAiConfig
        get() = OpenAiConfig(
            presetId = sp.getString(KEY_OPENAI_PRESET_ID, OpenAiProviderPreset.ZHIPU.id) ?: OpenAiProviderPreset.ZHIPU.id,
            baseUrl = sp.getString(KEY_OPENAI_BASE_URL, OpenAiProviderPreset.ZHIPU.defaultBaseUrl) ?: OpenAiProviderPreset.ZHIPU.defaultBaseUrl,
            apiKey = sp.getString(KEY_OPENAI_API_KEY, "") ?: "",
            visionModel = sp.getString(KEY_OPENAI_VISION_MODEL, OpenAiProviderPreset.ZHIPU.defaultVisionModel) ?: OpenAiProviderPreset.ZHIPU.defaultVisionModel,
            chatModel = sp.getString(KEY_OPENAI_CHAT_MODEL, OpenAiProviderPreset.ZHIPU.defaultChatModel) ?: OpenAiProviderPreset.ZHIPU.defaultChatModel
        )
        set(value) {
            val sanitized = value.sanitized()
            sp.edit()
                .putString(KEY_OPENAI_PRESET_ID, sanitized.presetId)
                .putString(KEY_OPENAI_BASE_URL, sanitized.baseUrl)
                .putString(KEY_OPENAI_API_KEY, sanitized.apiKey)
                .putString(KEY_OPENAI_VISION_MODEL, sanitized.visionModel)
                .putString(KEY_OPENAI_CHAT_MODEL, sanitized.chatModel)
                .apply()
            _openAiConfigFlow.value = sanitized
        }

    var deviceName: String
        get() {
            val saved = sp.getString(KEY_DEVICE_NAME, null)?.trim().orEmpty()
            return saved.ifEmpty { defaultDeviceName() }
        }
        set(value) {
            val cleaned = value.trim().ifEmpty { defaultDeviceName() }
            sp.edit().putString(KEY_DEVICE_NAME, cleaned).apply()
        }

    var lastSyncedRevision: Int
        get() = sp.getInt(KEY_LAST_SYNCED_REVISION, 0)
        set(value) {
            sp.edit().putInt(KEY_LAST_SYNCED_REVISION, value).apply()
        }

    var hasPendingLocalChanges: Boolean
        get() = sp.getBoolean(KEY_HAS_PENDING_LOCAL_CHANGES, false)
        set(value) {
            sp.edit().putBoolean(KEY_HAS_PENDING_LOCAL_CHANGES, value).apply()
        }

    var lastSyncedAtIso: String
        get() = sp.getString(KEY_LAST_SYNCED_AT_ISO, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_LAST_SYNCED_AT_ISO, value).apply()
        }

    var lastRemoteDeviceName: String
        get() = sp.getString(KEY_LAST_REMOTE_DEVICE_NAME, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_LAST_REMOTE_DEVICE_NAME, value).apply()
        }

    /** 外观模式："system" / "light" / "dark" */
    var appearanceMode: String
        get() {
            val raw = sp.getString(KEY_APPEARANCE_MODE, "system") ?: "system"
            return if (raw in setOf("system", "light", "dark")) raw else "system"
        }
        set(value) {
            val valid = if (value in setOf("system", "light", "dark")) value else "system"
            sp.edit().putString(KEY_APPEARANCE_MODE, valid).apply()
            _appearanceModeFlow.value = valid
        }

    var cookingAnimationEnabled: Boolean
        get() = sp.getBoolean(KEY_COOKING_ANIM_ENABLED, true)
        set(value) {
            sp.edit().putBoolean(KEY_COOKING_ANIM_ENABLED, value).apply()
            _cookingAnimationEnabledFlow.value = value
        }

    var cookingAnimationSoundEnabled: Boolean
        get() = sp.getBoolean(KEY_COOKING_ANIM_SOUND_ENABLED, true)
        set(value) {
            sp.edit().putBoolean(KEY_COOKING_ANIM_SOUND_ENABLED, value).apply()
            _cookingAnimationSoundEnabledFlow.value = value
        }

    var lastCookVariantId: String
        get() = sp.getString(KEY_LAST_COOK_VARIANT_ID, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_LAST_COOK_VARIANT_ID, value).apply()
        }

    var lastSplashVariantId: String
        get() = sp.getString(KEY_LAST_SPLASH_VARIANT_ID, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_LAST_SPLASH_VARIANT_ID, value).apply()
        }

    fun resetNetworkDefaults() {
        lanBaseUrl = BuildConfig.DEFAULT_LAN_URL
        ipv6BaseUrl = BuildConfig.DEFAULT_IPV6_URL
        routeMode = RouteMode.AUTO
    }

    companion object {
        private const val PREFS_NAME = "kitchen_fresh_prefs"
        private const val KEY_LAN_BASE_URL = "lan_base_url"
        private const val KEY_IPV6_BASE_URL = "ipv6_base_url"
        private const val KEY_REMOTE_SYNC_TOKEN = "remote_sync_token"
        private const val KEY_ROUTE_MODE = "route_mode"
        private const val KEY_AUTO_SYNC_ENABLED = "is_auto_sync_enabled"
        private const val KEY_DEVICE_NAME = "device_name"
        private const val KEY_LAST_SYNCED_REVISION = "last_synced_revision"
        private const val KEY_HAS_PENDING_LOCAL_CHANGES = "has_pending_local_changes"
        private const val KEY_LAST_SYNCED_AT_ISO = "last_synced_at_iso"
        private const val KEY_LAST_REMOTE_DEVICE_NAME = "last_remote_device_name"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_COOKING_ANIM_ENABLED = "cooking_animation_enabled"
        private const val KEY_COOKING_ANIM_SOUND_ENABLED = "cooking_animation_sound_enabled"
        private const val KEY_LAST_COOK_VARIANT_ID = "last_cook_variant_id"
        private const val KEY_LAST_SPLASH_VARIANT_ID = "last_splash_variant_id"
        private const val KEY_ACCEPTED_PRIVACY_POLICY = "accepted_privacy_policy_v1"
        private const val KEY_DISMISSED_SAMPLE_BANNER = "dismissed_sample_banner"
        private const val KEY_OPENAI_PRESET_ID = "openai_preset_id"
        private const val KEY_OPENAI_BASE_URL = "openai_base_url"
        private const val KEY_OPENAI_API_KEY = "openai_api_key"
        private const val KEY_OPENAI_VISION_MODEL = "openai_vision_model"
        private const val KEY_OPENAI_CHAT_MODEL = "openai_chat_model"

        fun defaultDeviceName(): String {
            val brand = Build.BRAND?.trim().orEmpty()
            val model = Build.MODEL?.trim().orEmpty()
            if (model.isEmpty() || model.equals("unknown", ignoreCase = true)) {
                return "Android 手机"
            }
            return if (brand.isNotEmpty() && !model.startsWith(brand, ignoreCase = true)) {
                "$brand $model"
            } else {
                model
            }
        }

        fun normalizeBaseUrl(raw: String?, fallback: String): String {
            var cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return fallback.trimEnd('/')
            if (!cleaned.contains("://")) {
                cleaned = if (fallback.startsWith("https://")) {
                    "https://$cleaned"
                } else {
                    "http://$cleaned"
                }
            }
            return cleaned.trimEnd('/')
        }
    }
}
