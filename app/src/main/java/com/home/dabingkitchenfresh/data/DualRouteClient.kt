package com.home.dabingkitchenfresh.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

/** 当前激活的极空间连接线路类型 */
enum class ActiveRoute {
    NONE,
    LAN,
    IPV6
}

/** 当前双模直连线路状态快照（供设置页徽章实时渲染） */
data class RouteStatus(
    val route: ActiveRoute = ActiveRoute.NONE,
    val activeBaseUrl: String = "",
    val latencyMs: Long = 0L,
    val hasGlobalIpv6: Boolean = false,
    val detailText: String = "尚未探测极空间线路"
)

/** 已解析成功的极空间有效端点信息 */
data class ResolvedEndpoint(
    val baseUrl: String,
    val route: ActiveRoute,
    val isRemoteIpv6: Boolean,
    val token: String,
    val latencyMs: Long
)

/**
 * 内网 Wi-Fi / 外网公网 IPv6 TLS 双模智能直连引擎：
 * - 使用 `Proxy.NO_PROXY` 绕开手机代理直连家庭网络，并通过 `ipv6FirstDns` 实现 AAAA 优先解析
 * - 纯蜂窝 4G/5G 时自动跳过 650ms 内网探测，毫秒级直连公网 IPv6 TLS (`https://sync.example.com:15056`)
 * - Wi-Fi/有线时先 650ms 极速探活局域网 (`http://192.168.1.100:8899`)，不通自动回退公网 IPv6 TLS
 * - 外网 HTTPS 链路自动附加 `X-Kitchen-Token` 请求头保障公网同步与更新安全
 */
class DualRouteClient(
    private val context: Context,
    private val prefs: AppPrefs
) {
    private val probeMutex = Mutex()
    @Volatile
    private var cachedEndpoint: ResolvedEndpoint? = null
    @Volatile
    private var cachedAtMs: Long = 0L
    @Volatile
    private var networkCallbackRegistered: Boolean = false
    @Volatile
    private var lastIpv6AuthRejected: Boolean = false

    private val _routeStatus = MutableStateFlow(
        RouteStatus(hasGlobalIpv6 = hasActiveGlobalIpv6())
    )
    val routeStatus: StateFlow<RouteStatus> = _routeStatus.asStateFlow()

    /** AAAA 优先 DNS：在双栈环境下优先返回公网 IPv6 记录 */
    private val ipv6FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            val v6 = all.filterIsInstance<Inet6Address>()
            val others = all.filterNot { it is Inet6Address }
            return v6 + others
        }
    }

    /** 供同步与 APK 更新复用的主 HTTP 客户端（绕过手机代理、IPv6 优先） */
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .dns(ipv6FirstDns)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** 内网 650ms 极速探活客户端 */
    private val lanProbeClient: OkHttpClient = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .connectTimeout(650, TimeUnit.MILLISECONDS)
        .readTimeout(650, TimeUnit.MILLISECONDS)
        .callTimeout(1000, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .build()

    /** 公网 IPv6 TLS 探活客户端 */
    private val ipv6ProbeClient: OkHttpClient = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .dns(ipv6FirstDns)
        .connectTimeout(2800, TimeUnit.MILLISECONDS)
        .readTimeout(2800, TimeUnit.MILLISECONDS)
        .callTimeout(4000, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .build()

    // 监听默认网络切换与 IPv6 RA 晚到事件：网络变化立即清缓存，公网 IPv6 就绪时允许从离线态自动升回直连
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            invalidateCache()
        }

        override fun onLost(network: Network) {
            invalidateCache()
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            val hasV6 = hasGlobalIpv6(linkProperties)
            val current = _routeStatus.value
            if (current.hasGlobalIpv6 != hasV6) {
                _routeStatus.value = current.copy(hasGlobalIpv6 = hasV6)
                if (hasV6 && current.route == ActiveRoute.NONE) {
                    invalidateCache()
                }
            }
        }
    }

    init {
        if (com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) {
            registerNetworkMonitor()
        }
    }

    private fun registerNetworkMonitor() {
        if (networkCallbackRegistered) return
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        }
    }

    /** 清理当前缓存端点（切网、改地址或改密钥后立即生效） */
    fun invalidateCache() {
        cachedEndpoint = null
        cachedAtMs = 0L
        if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) return
        val hasV6 = hasActiveGlobalIpv6()
        _routeStatus.value = _routeStatus.value.copy(hasGlobalIpv6 = hasV6)
    }

    /**
     * 解析并探活当前可用最优极空间端点。
     * @param forceReprobe 为 true 时忽略短缓存强制重新探活
     */
    suspend fun resolveEndpoint(forceReprobe: Boolean = false): ResolvedEndpoint? =
        withContext(Dispatchers.IO) {
            if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) {
                return@withContext null
            }
            // 使用互斥锁防并发重复探活；仅当 25s 缓存未过期且路由模式、基地址与密钥均未变更时才复用缓存
            probeMutex.withLock {
                val now = System.currentTimeMillis()
                val cached = cachedEndpoint
                if (!forceReprobe && cached != null && (now - cachedAtMs) < CACHE_TTL_MS) {
                    val modeMatches = when (prefs.routeMode) {
                        RouteMode.AUTO -> true
                        RouteMode.LAN_ONLY -> cached.route == ActiveRoute.LAN
                        RouteMode.IPV6_ONLY -> cached.route == ActiveRoute.IPV6
                    }
                    val expectedBase = if (cached.route == ActiveRoute.LAN) prefs.lanBaseUrl else prefs.ipv6BaseUrl
                    val expectedToken = prefs.remoteSyncToken
                    if (modeMatches && cached.baseUrl == expectedBase && cached.token == expectedToken) {
                        return@withLock cached
                    }
                }

                val hasV6 = hasActiveGlobalIpv6()
                val lanUrl = prefs.lanBaseUrl
                val ipv6Url = prefs.ipv6BaseUrl
                val token = prefs.remoteSyncToken
                lastIpv6AuthRejected = false

                val resolved: ResolvedEndpoint? = when (prefs.routeMode) {
                    RouteMode.LAN_ONLY -> {
                        probeLan(lanUrl, token)
                    }

                    RouteMode.IPV6_ONLY -> {
                        probeIpv6(ipv6Url, token)
                    }

                    RouteMode.AUTO -> {
                        // 纯蜂窝 4G/5G 下直接跳过 650ms 内网探测，毫秒直连公网 IPv6 TLS
                        val lanHit = if (!isOnCellularOnly()) {
                            probeLan(lanUrl, token)
                        } else {
                            null
                        }
                        lanHit ?: probeIpv6(ipv6Url, token)
                    }
                }

                if (resolved != null) {
                    cachedEndpoint = resolved
                    cachedAtMs = System.currentTimeMillis()
                    _routeStatus.value = RouteStatus(
                        route = resolved.route,
                        activeBaseUrl = resolved.baseUrl,
                        latencyMs = resolved.latencyMs,
                        hasGlobalIpv6 = hasV6,
                        detailText = when (resolved.route) {
                            ActiveRoute.LAN -> "内网 Wi-Fi 直连 · ${resolved.latencyMs}ms"
                            ActiveRoute.IPV6 -> "外网 IPv6 TLS 直连 · ${resolved.latencyMs}ms"
                            ActiveRoute.NONE -> "离线待同步"
                        }
                    )
                } else {
                    cachedEndpoint = null
                    cachedAtMs = 0L
                    val reason = when {
                        lastIpv6AuthRejected -> "外网 IPv6 密钥（X-Kitchen-Token）未填写或校验失败"
                        prefs.routeMode == RouteMode.LAN_ONLY -> "内网极空间不可达（已锁定仅内网）"
                        prefs.routeMode == RouteMode.IPV6_ONLY -> "外网 IPv6 不可达（请检查地址与密钥）"
                        isOnCellularOnly() && !hasV6 -> "当前蜂窝网络无公网 IPv6，暂处于离线模式"
                        else -> "未连接极空间（离线使用不受影响）"
                    }
                    _routeStatus.value = RouteStatus(
                        route = ActiveRoute.NONE,
                        activeBaseUrl = "",
                        latencyMs = 0L,
                        hasGlobalIpv6 = hasV6,
                        detailText = reason
                    )
                }

                resolved
            }
        }

    /** 基于已解析端点构建标准请求，仅对 HTTPS 加密链路附加 `X-Kitchen-Token`（严禁明文 HTTP 泄露外网密钥） */
    fun buildRequest(
        endpoint: ResolvedEndpoint,
        path: String,
        configure: (Request.Builder.() -> Unit)? = null
    ): Request {
        val fullUrl = resolveUrl(endpoint.baseUrl, path)
        val builder = Request.Builder()
            .url(fullUrl)
            .header("Cache-Control", "no-cache")
        val isHttps = fullUrl.startsWith("https://", ignoreCase = true)
        if (endpoint.token.isNotBlank() && isHttps) {
            builder.header(HEADER_KITCHEN_TOKEN, endpoint.token)
        }
        configure?.invoke(builder)
        return builder.build()
    }

    /** 将相对路径或完整 URL 与当前激活的基地址拼接 */
    fun resolveUrl(baseUrl: String, pathOrUrl: String): String {
        val trimmed = pathOrUrl.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val cleanBase = baseUrl.trimEnd('/')
        val suffix = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        return "$cleanBase$suffix"
    }

    /** 检测当前是否仅使用蜂窝移动网络（无 Wi-Fi / 有线） */
    fun isOnCellularOnly(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            val hasCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val hasLan = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            hasCellular && !hasLan
        }.getOrDefault(false)
    }

    /** 检测当前活跃网络接口是否拥有全球单播公网 IPv6 地址（2000::/3） */
    fun hasActiveGlobalIpv6(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val net = cm.activeNetwork ?: return false
            val lp = cm.getLinkProperties(net) ?: return false
            hasGlobalIpv6(lp)
        }.getOrDefault(false)
    }

    // 校验首字节高 3 位是否为 001（2000::/3 全球单播段），排除 ULA(fc00::/7) 与链路本地(fe80::/10)
    private fun hasGlobalIpv6(lp: LinkProperties): Boolean {
        return lp.linkAddresses.any { la ->
            val addr = la.address
            if (addr !is Inet6Address) return@any false
            val b0 = addr.address.firstOrNull()?.toInt()?.and(0xFF) ?: return@any false
            val isGlobalUnicast = (b0 and 0xE0) == 0x20
            isGlobalUnicast &&
                !addr.isLoopbackAddress &&
                !addr.isLinkLocalAddress &&
                !addr.isMulticastAddress &&
                !addr.isAnyLocalAddress
        }
    }

    private fun probeLan(baseUrl: String, token: String): ResolvedEndpoint? {
        if (baseUrl.isBlank()) return null
        val start = System.currentTimeMillis()
        val probeUrl = resolveUrl(baseUrl, "/api/v1/health")
        return runCatching {
            val builder = Request.Builder()
                .url(probeUrl)
                .header("Cache-Control", "no-cache")
                .get()
            // 明文 http:// 探测绝不发送外网密钥，防止在公共 Wi-Fi 同网段泄露 Token
            if (token.isNotBlank() && probeUrl.startsWith("https://", ignoreCase = true)) {
                builder.header(HEADER_KITCHEN_TOKEN, token)
            }
            lanProbeClient.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && isValidKitchenHealthBody(body)) {
                    val elapsed = maxOf(1L, System.currentTimeMillis() - start)
                    ResolvedEndpoint(
                        baseUrl = baseUrl,
                        route = ActiveRoute.LAN,
                        isRemoteIpv6 = false,
                        token = token,
                        latencyMs = elapsed
                    )
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun probeIpv6(baseUrl: String, token: String): ResolvedEndpoint? {
        if (baseUrl.isBlank()) return null
        val start = System.currentTimeMillis()
        val probeUrl = resolveUrl(baseUrl, "/api/v1/health")
        return runCatching {
            val builder = Request.Builder()
                .url(probeUrl)
                .header("Cache-Control", "no-cache")
                .get()
            if (token.isNotBlank() && probeUrl.startsWith("https://", ignoreCase = true)) {
                builder.header(HEADER_KITCHEN_TOKEN, token)
            }
            ipv6ProbeClient.newCall(builder.build()).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) {
                    lastIpv6AuthRejected = true
                    return null
                }
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && isValidKitchenHealthBody(body)) {
                    val elapsed = maxOf(1L, System.currentTimeMillis() - start)
                    ResolvedEndpoint(
                        baseUrl = baseUrl,
                        route = ActiveRoute.IPV6,
                        isRemoteIpv6 = true,
                        token = token,
                        latencyMs = elapsed
                    )
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    /** 校验健康检查响应体服务标识，防止公共 Wi-Fi 认证页或同网段其他服务造成误判 */
    private fun isValidKitchenHealthBody(body: String): Boolean {
        return body.contains("kitchenfresh-nas")
    }

    companion object {
        const val HEADER_KITCHEN_TOKEN = "X-Kitchen-Token"
        private const val CACHE_TTL_MS = 25_000L
    }
}
