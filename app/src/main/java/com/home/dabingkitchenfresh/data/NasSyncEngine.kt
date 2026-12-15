package com.home.dabingkitchenfresh.data

import android.graphics.BitmapFactory
import androidx.compose.runtime.Immutable
import com.home.dabingkitchenfresh.model.CookingLog
import com.home.dabingkitchenfresh.model.Ingredient
import com.home.dabingkitchenfresh.model.IsoTime
import com.home.dabingkitchenfresh.model.KitchenDatabaseSnapshot
import com.home.dabingkitchenfresh.model.Recipe
import com.home.dabingkitchenfresh.model.ReminderSettings
import com.home.dabingkitchenfresh.model.ShoppingItem
import com.home.dabingkitchenfresh.model.StockBatch
import com.home.dabingkitchenfresh.model.SyncJson
import com.home.dabingkitchenfresh.model.VisionSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicInteger

@Serializable
private data class NasSyncMetaResponse(
    val revision: Int = 0,
    val updatedAt: String = "",
    val updatedBy: String = "",
    val contentHash: String = "",
    val hasData: Boolean = false,
    val images: List<String> = emptyList()
)

@Serializable
private data class NasSyncDataResponse(
    val revision: Int = 0,
    val updatedAt: String = "",
    val updatedBy: String = "",
    val contentHash: String = "",
    val hasData: Boolean = false,
    val snapshot: KitchenDatabaseSnapshot? = null
)

@Serializable
private data class NasSyncPushRequest(
    val baseRevision: Int,
    val deviceName: String,
    val force: Boolean,
    val snapshot: KitchenDatabaseSnapshot
)

@Serializable
private data class NasSyncPushSuccessResponse(
    val ok: Boolean = true,
    val revision: Int = 0,
    val updatedAt: String = "",
    val contentHash: String = ""
)

@Serializable
private data class NasSyncConflictResponse(
    val error: String = "conflict",
    val revision: Int = 0,
    val updatedAt: String = "",
    val updatedBy: String = "",
    val snapshot: KitchenDatabaseSnapshot? = null
)

private sealed interface PushOutcome {
    data class Success(val response: NasSyncPushSuccessResponse) : PushOutcome
    data class Conflict(val response: NasSyncConflictResponse) : PushOutcome
}

private data class ImageSyncSummary(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val failedCount: Int,
    val totalLocalCount: Int
)

private class NasSyncHttpException(
    val statusCode: Int,
    val detail: String
) : IOException(
    if (detail.isBlank()) "极空间同步服务返回异常（HTTP $statusCode）"
    else "极空间同步失败（HTTP $statusCode）：$detail"
)

/** 设置页与全局顶栏观察的同步 UI 状态 */
@Immutable
data class SyncUiState(
    val isSyncing: Boolean = false,
    val statusText: String = "尚未与极空间同步",
    val lastError: String? = null,
    val revision: Int = 0,
    val syncedImageCount: Int = 0,
    val lastSyncedAt: String = "",
    val lastRemoteDevice: String = "",
    val activeRoute: ActiveRoute = ActiveRoute.NONE,
    val latencyMs: Long = 0L,
    val hasPendingLocalChanges: Boolean = false
)

/**
 * 极空间 NAS 跨端无损双向同步引擎（iPadOS ⇄ Xiaomi 18 Pro 共用 v1 REST API 契约）：
 * - 内网 Wi-Fi 与外网公网 IPv6 TLS 自动路由切换（依赖 DualRouteClient）
 * - 本地写操作 2.5s 防抖静默推送、启动与回前台 >= 20s 节流同步
 * - 完整 5 路状态分流 + HTTP 409 Conflict UUID 确定性无损合并重试
 * - 严格按当前快照实际引用图片清单进行增量双向实拍图同步（防止历史已删旧图回流复活）
 */
class NasSyncEngine(
    private val prefs: AppPrefs,
    private val imageStorage: ImageStorage,
    private val repository: KitchenRepository,
    private val dualRouteClient: DualRouteClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val mutationGeneration = AtomicInteger(0)

    private var debounceJob: Job? = null
    private var followUpJob: Job? = null
    @Volatile
    private var needsFollowUpSync: Boolean = false
    @Volatile
    private var lastForegroundSyncMs: Long = 0L

    private val _syncState = MutableStateFlow(
        SyncUiState(
            statusText = when {
                prefs.hasPendingLocalChanges -> "离线待同步（连回网络自动补推）"
                prefs.lastSyncedRevision > 0 -> "上次已同步 rev #${prefs.lastSyncedRevision}"
                else -> "尚未与极空间同步"
            },
            revision = prefs.lastSyncedRevision,
            syncedImageCount = imageStorage.allImageFilenames().size,
            lastSyncedAt = prefs.lastSyncedAtIso,
            lastRemoteDevice = prefs.lastRemoteDeviceName,
            hasPendingLocalChanges = prefs.hasPendingLocalChanges
        )
    )
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    init {
        if (com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) {
            repository.onUserMutationForSync = { handleLocalUserMutation() }
        }
    }

    /** 开屏退场后静默触发首次同步 */
    fun syncOnLaunch() {
        if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC || !prefs.isAutoSyncEnabled) return
        lastForegroundSyncMs = System.currentTimeMillis()
        scope.launch {
            syncNow(silent = true)
        }
    }

    /** 回到前台时按 >= 20 秒节流静默双向同步 */
    fun syncOnForeground() {
        if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC || !prefs.isAutoSyncEnabled || syncMutex.isLocked) return
        val now = System.currentTimeMillis()
        if (now - lastForegroundSyncMs < FOREGROUND_THROTTLE_MS) return
        lastForegroundSyncMs = now
        scope.launch {
            syncNow(silent = true)
        }
    }

    /** 设置页开关自动同步变化时联动防抖任务 */
    fun onAutoSyncToggled(enabled: Boolean) {
        if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) return
        prefs.isAutoSyncEnabled = enabled
        if (!enabled) {
            debounceJob?.cancel()
            debounceJob = null
        } else if (prefs.hasPendingLocalChanges) {
            scheduleDebouncedMutationSync()
        }
    }

    /** 测试当前网络配置连通性（刷新双模线路状态） */
    suspend fun testConnection(): Result<RouteStatus> = withContext(Dispatchers.IO) {
        if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) {
            return@withContext Result.failure(IOException("当前版本不支持同步服务"))
        }
        dualRouteClient.invalidateCache()
        val endpoint = dualRouteClient.resolveEndpoint(forceReprobe = true)
        val status = dualRouteClient.routeStatus.value
        _syncState.update {
            it.copy(
                activeRoute = status.route,
                latencyMs = status.latencyMs
            )
        }
        if (endpoint != null) {
            Result.success(status)
        } else {
            Result.failure(IOException(status.detailText))
        }
    }

    /**
     * 执行一次完整的极空间双向无损同步：
     * - 通过非阻塞 `syncMutex.tryLock()` 防并发重入，静默触发冲突时置位 [needsFollowUpSync] 合并补跑；
     * - 依据远端版本与本地待推标记分流 5 种状态：A 初始化远端 / B 远端领先拉取 / C 本地领先推送 / D 双端并发合并 / E 仅补齐图片差集。
     */
    suspend fun syncNow(silent: Boolean = false) = withContext(Dispatchers.IO) {
        if (!com.home.dabingkitchenfresh.BuildConfig.ENABLE_NAS_SYNC) return@withContext
        if (!syncMutex.tryLock()) {
            if (silent) {
                needsFollowUpSync = true
            }
            return@withContext
        }

        if (!silent) {
            debounceJob?.cancel()
            debounceJob = null
        }

        needsFollowUpSync = false
        _syncState.update {
            it.copy(
                isSyncing = true,
                lastError = if (silent) it.lastError else null,
                statusText = "正在连接极空间同步…"
            )
        }

        try {
            val endpoint = dualRouteClient.resolveEndpoint(forceReprobe = !silent)
                ?: throw IOException(dualRouteClient.routeStatus.value.detailText)

            updateRouteFromEndpoint(endpoint)

            val meta = fetchMeta(endpoint)
            if (meta.updatedBy.isNotBlank()) {
                prefs.lastRemoteDeviceName = meta.updatedBy
            }

            val remoteRev = meta.revision
            val remoteHasData = meta.hasData && remoteRev > 0
            val localRev = prefs.lastSyncedRevision
            val pending = prefs.hasPendingLocalChanges

            when {
                !remoteHasData -> handleCaseAInitializeRemote(endpoint, meta, silent)
                remoteRev > localRev && !pending -> handleCaseBPullRemote(endpoint, meta, silent)
                remoteRev == localRev && pending -> handleCaseCPushLocal(endpoint, meta, silent)
                pending || remoteRev < localRev -> handleCaseDMergeAndPush(
                    endpoint = endpoint,
                    remoteMeta = meta,
                    prefetchedSnapshot = null,
                    prefetchedRevision = null,
                    allowConflictRetry = true,
                    silent = silent
                )
                else -> {
                    // 情况 E：版本一致，仅核对快照实际引用图片的双向差集
                    val activeImages = referencedImageFilenames(repository.exportSyncSnapshot())
                    val imgSummary = syncImagesBidirectionally(endpoint, meta.images, activeImages)
                    val nowIso = IsoTime.nowIso()
                    prefs.lastSyncedAtIso = nowIso
                    _syncState.update {
                        it.copy(
                            revision = remoteRev,
                            syncedImageCount = imgSummary.totalLocalCount,
                            lastSyncedAt = nowIso,
                            lastRemoteDevice = prefs.lastRemoteDeviceName,
                            lastError = null,
                            hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                            statusText = makeImageAwareStatus("已是最新（rev #$remoteRev）", imgSummary)
                        )
                    }
                    if (!silent) {
                        val deltaImgs = imgSummary.uploadedCount + imgSummary.downloadedCount
                        if (deltaImgs > 0) {
                            repository.showToast("数据已是最新，已补齐 $deltaImgs 张实拍图")
                        } else {
                            repository.showToast("已与极空间保持同步（rev #$remoteRev）")
                        }
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleSyncFailure(t, silent)
        } finally {
            _syncState.update { it.copy(isSyncing = false) }
            syncMutex.unlock()
            if (needsFollowUpSync && prefs.isAutoSyncEnabled && prefs.hasPendingLocalChanges) {
                needsFollowUpSync = false
                scheduleFollowUpSync()
            }
        }
    }

    /** 强制从极空间拉取覆盖本机业务数据（100% 保留本机 Gemini API Key 与提醒配置） */
    suspend fun forcePullFromNas() = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) return@withContext
        debounceJob?.cancel()
        followUpJob?.cancel()

        _syncState.update {
            it.copy(
                isSyncing = true,
                lastError = null,
                statusText = "正在从极空间强制拉取覆盖本机…"
            )
        }

        try {
            val endpoint = dualRouteClient.resolveEndpoint(forceReprobe = true)
                ?: throw IOException(dualRouteClient.routeStatus.value.detailText)
            updateRouteFromEndpoint(endpoint)

            val meta = fetchMeta(endpoint)
            if (!meta.hasData || meta.revision <= 0) {
                throw IOException("极空间上尚无已同步的厨房数据")
            }
            val dataResp = fetchData(endpoint)
            val remoteSnapshot = dataResp.snapshot
                ?: throw IOException("极空间上尚无已同步的厨房数据")

            val activeImages = referencedImageFilenames(remoteSnapshot)
            val imgSummary = syncImagesBidirectionally(
                endpoint = endpoint,
                remoteImages = meta.images,
                referencedFilenames = activeImages,
                uploadMissingLocal = false,
                downloadMissingRemote = true
            )

            repository.applyMergedBusinessSnapshot(remoteSnapshot)
            imageStorage.cleanupOrphanedImages(activeImages)

            val nowIso = IsoTime.nowIso()
            prefs.lastSyncedRevision = dataResp.revision
            prefs.lastSyncedAtIso = nowIso
            if (dataResp.updatedBy.isNotBlank()) {
                prefs.lastRemoteDeviceName = dataResp.updatedBy
            }
            prefs.hasPendingLocalChanges = false

            val localImgCount = imageStorage.allImageFilenames().size
            _syncState.update {
                it.copy(
                    revision = dataResp.revision,
                    syncedImageCount = localImgCount,
                    lastSyncedAt = nowIso,
                    lastRemoteDevice = prefs.lastRemoteDeviceName,
                    lastError = null,
                    hasPendingLocalChanges = false,
                    statusText = makeImageAwareStatus("已从极空间覆盖恢复（rev #${dataResp.revision}）", imgSummary)
                )
            }
            repository.showToast("已用极空间数据覆盖本机（rev #${dataResp.revision}）")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleSyncFailure(t, silent = false)
        } finally {
            _syncState.update { it.copy(isSyncing = false) }
            syncMutex.unlock()
        }
    }

    /** 强制推送本机业务数据覆盖极空间（force = true）并补传缺失实拍图 */
    suspend fun forcePushToNas() = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) return@withContext
        debounceJob?.cancel()
        followUpJob?.cancel()

        _syncState.update {
            it.copy(
                isSyncing = true,
                lastError = null,
                statusText = "正在强制推送本机数据到极空间…"
            )
        }

        try {
            val endpoint = dualRouteClient.resolveEndpoint(forceReprobe = true)
                ?: throw IOException(dualRouteClient.routeStatus.value.detailText)
            updateRouteFromEndpoint(endpoint)

            val capturedGen = mutationGeneration.get()
            val localSnapshot = repository.exportSyncSnapshot()

            when (val outcome = pushSnapshot(endpoint, prefs.lastSyncedRevision, force = true, localSnapshot)) {
                is PushOutcome.Success -> {
                    val res = outcome.response
                    val remoteMeta = runCatching { fetchMeta(endpoint) }.getOrNull()
                    val activeImages = referencedImageFilenames(localSnapshot)
                    val imgSummary = syncImagesBidirectionally(
                        endpoint = endpoint,
                        remoteImages = remoteMeta?.images ?: emptyList(),
                        referencedFilenames = activeImages,
                        uploadMissingLocal = true,
                        downloadMissingRemote = false
                    )
                    val nowIso = IsoTime.nowIso()
                    prefs.lastSyncedRevision = res.revision
                    prefs.lastSyncedAtIso = nowIso
                    prefs.lastRemoteDeviceName = prefs.deviceName
                    finalizePendingFlag(capturedGen)

                    _syncState.update {
                        it.copy(
                            revision = res.revision,
                            syncedImageCount = imgSummary.totalLocalCount,
                            lastSyncedAt = nowIso,
                            lastRemoteDevice = prefs.deviceName,
                            lastError = null,
                            hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                            statusText = makeImageAwareStatus("已强制覆盖极空间（rev #${res.revision}）", imgSummary)
                        )
                    }
                    repository.showToast("已强制覆盖推送至极空间（rev #${res.revision}）")
                }

                is PushOutcome.Conflict -> {
                    throw NasSyncHttpException(409, "极空间拒绝了强制覆盖请求，请检查服务端版本")
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            handleSyncFailure(t, silent = false)
        } finally {
            _syncState.update { it.copy(isSyncing = false) }
            syncMutex.unlock()
        }
    }

    // MARK: - 5 路同步分支实现

    private suspend fun handleCaseAInitializeRemote(
        endpoint: ResolvedEndpoint,
        remoteMeta: NasSyncMetaResponse,
        silent: Boolean
    ) {
        val capturedGen = mutationGeneration.get()
        val localSnapshot = repository.exportSyncSnapshot()
        val activeImages = referencedImageFilenames(localSnapshot)

        if (isBusinessDataEmpty(localSnapshot)) {
            val imgSummary = syncImagesBidirectionally(endpoint, remoteMeta.images, activeImages)
            val nowIso = IsoTime.nowIso()
            prefs.lastSyncedAtIso = nowIso
            _syncState.update {
                it.copy(
                    syncedImageCount = imgSummary.totalLocalCount,
                    lastSyncedAt = nowIso,
                    lastError = null,
                    statusText = "极空间已就绪（暂无业务数据）"
                )
            }
            if (!silent) repository.showToast("极空间同步服务连接正常")
            return
        }

        _syncState.update { it.copy(statusText = "正在初始化同步数据到极空间…") }
        when (val outcome = pushSnapshot(endpoint, baseRevision = 0, force = false, snapshot = localSnapshot)) {
            is PushOutcome.Success -> {
                val res = outcome.response
                val imgSummary = syncImagesBidirectionally(endpoint, remoteMeta.images, activeImages)
                val nowIso = IsoTime.nowIso()
                prefs.lastSyncedRevision = res.revision
                prefs.lastSyncedAtIso = nowIso
                prefs.lastRemoteDeviceName = prefs.deviceName
                finalizePendingFlag(capturedGen)

                _syncState.update {
                    it.copy(
                        revision = res.revision,
                        syncedImageCount = imgSummary.totalLocalCount,
                        lastSyncedAt = nowIso,
                        lastRemoteDevice = prefs.deviceName,
                        lastError = null,
                        hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                        statusText = makeImageAwareStatus("已初始化同步至极空间（rev #${res.revision}）", imgSummary)
                    )
                }
                if (!silent) repository.showToast("已将本机厨房数据初始化至极空间（rev #${res.revision}）")
            }

            is PushOutcome.Conflict -> {
                handleCaseDMergeAndPush(
                    endpoint = endpoint,
                    remoteMeta = remoteMeta,
                    prefetchedSnapshot = outcome.response.snapshot,
                    prefetchedRevision = outcome.response.revision,
                    allowConflictRetry = false,
                    silent = silent
                )
            }
        }
    }

    private suspend fun handleCaseBPullRemote(
        endpoint: ResolvedEndpoint,
        remoteMeta: NasSyncMetaResponse,
        silent: Boolean
    ) {
        val capturedGen = mutationGeneration.get()
        _syncState.update { it.copy(statusText = "正在从极空间拉取最新数据…") }
        val dataResp = fetchData(endpoint)
        val remoteSnapshot = dataResp.snapshot ?: throw IOException("极空间上尚无已同步的厨房数据")

        val activeImages = referencedImageFilenames(remoteSnapshot)
        val imgSummary = syncImagesBidirectionally(endpoint, remoteMeta.images, activeImages)

        // 若拉取期间用户刚刚修改了本地数据，立即升级为情况 D 无损合并防止覆盖本地新修改
        if (mutationGeneration.get() != capturedGen) {
            handleCaseDMergeAndPush(
                endpoint = endpoint,
                remoteMeta = remoteMeta,
                prefetchedSnapshot = remoteSnapshot,
                prefetchedRevision = dataResp.revision,
                allowConflictRetry = true,
                silent = silent
            )
            return
        }

        repository.applyMergedBusinessSnapshot(remoteSnapshot)
        imageStorage.cleanupOrphanedImages(activeImages)

        val nowIso = IsoTime.nowIso()
        prefs.lastSyncedRevision = dataResp.revision
        prefs.lastSyncedAtIso = nowIso
        if (dataResp.updatedBy.isNotBlank()) {
            prefs.lastRemoteDeviceName = dataResp.updatedBy
        }
        prefs.hasPendingLocalChanges = false

        val localImgCount = imageStorage.allImageFilenames().size
        _syncState.update {
            it.copy(
                revision = dataResp.revision,
                syncedImageCount = localImgCount,
                lastSyncedAt = nowIso,
                lastRemoteDevice = prefs.lastRemoteDeviceName,
                lastError = null,
                hasPendingLocalChanges = false,
                statusText = makeImageAwareStatus("已拉取最新数据（rev #${dataResp.revision}）", imgSummary)
            )
        }
        if (!silent) repository.showToast("已同步极空间最新数据（rev #${dataResp.revision}）")
    }

    private suspend fun handleCaseCPushLocal(
        endpoint: ResolvedEndpoint,
        remoteMeta: NasSyncMetaResponse,
        silent: Boolean
    ) {
        val capturedGen = mutationGeneration.get()
        val localSnapshot = repository.exportSyncSnapshot()
        val activeImages = referencedImageFilenames(localSnapshot)

        _syncState.update { it.copy(statusText = "正在推送本地改动到极空间…") }
        when (val outcome = pushSnapshot(endpoint, prefs.lastSyncedRevision, force = false, localSnapshot)) {
            is PushOutcome.Success -> {
                val res = outcome.response
                val imgSummary = syncImagesBidirectionally(endpoint, remoteMeta.images, activeImages)
                val nowIso = IsoTime.nowIso()
                prefs.lastSyncedRevision = res.revision
                prefs.lastSyncedAtIso = nowIso
                prefs.lastRemoteDeviceName = prefs.deviceName
                finalizePendingFlag(capturedGen)

                _syncState.update {
                    it.copy(
                        revision = res.revision,
                        syncedImageCount = imgSummary.totalLocalCount,
                        lastSyncedAt = nowIso,
                        lastRemoteDevice = prefs.deviceName,
                        lastError = null,
                        hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                        statusText = makeImageAwareStatus("已同步至极空间（rev #${res.revision}）", imgSummary)
                    )
                }
                if (!silent) repository.showToast("已将本地修改同步至极空间（rev #${res.revision}）")
            }

            is PushOutcome.Conflict -> {
                handleCaseDMergeAndPush(
                    endpoint = endpoint,
                    remoteMeta = remoteMeta,
                    prefetchedSnapshot = outcome.response.snapshot,
                    prefetchedRevision = outcome.response.revision,
                    allowConflictRetry = false,
                    silent = silent
                )
            }
        }
    }

    private suspend fun handleCaseDMergeAndPush(
        endpoint: ResolvedEndpoint,
        remoteMeta: NasSyncMetaResponse,
        prefetchedSnapshot: KitchenDatabaseSnapshot?,
        prefetchedRevision: Int?,
        allowConflictRetry: Boolean,
        silent: Boolean
    ) {
        _syncState.update { it.copy(statusText = "双端均有更新，正在无损合并…") }

        val remoteSnapshot: KitchenDatabaseSnapshot
        val remoteRev: Int
        if (prefetchedSnapshot != null && prefetchedRevision != null) {
            remoteSnapshot = prefetchedSnapshot
            remoteRev = prefetchedRevision
        } else {
            val dataResp = fetchData(endpoint)
            remoteSnapshot = dataResp.snapshot ?: throw IOException("极空间上尚无已同步的厨房数据")
            remoteRev = dataResp.revision
        }

        val effectiveMeta = if (prefetchedSnapshot != null) {
            runCatching { fetchMeta(endpoint) }.getOrDefault(remoteMeta)
        } else {
            remoteMeta
        }

        val remoteReferenced = referencedImageFilenames(remoteSnapshot)
        val preDownload = syncImagesBidirectionally(
            endpoint = endpoint,
            remoteImages = effectiveMeta.images,
            referencedFilenames = remoteReferenced,
            uploadMissingLocal = false,
            downloadMissingRemote = true
        )

        val capturedGen = mutationGeneration.get()
        val latestLocal = repository.exportSyncSnapshot()
        val merged = mergeSnapshots(local = latestLocal, remote = remoteSnapshot)
        val activeImages = referencedImageFilenames(merged)

        // 先应用合并结果到本机内存与磁盘（不反向触发同步钩子）
        repository.applyMergedBusinessSnapshot(merged)

        _syncState.update { it.copy(statusText = "正在将合并结果推送到极空间…") }
        when (val outcome = pushSnapshot(endpoint, baseRevision = remoteRev, force = false, snapshot = merged)) {
            is PushOutcome.Success -> {
                val res = outcome.response
                val latestMeta = runCatching { fetchMeta(endpoint) }.getOrDefault(effectiveMeta)
                val postImg = syncImagesBidirectionally(endpoint, latestMeta.images, activeImages)
                if (mutationGeneration.get() == capturedGen) {
                    imageStorage.cleanupOrphanedImages(activeImages)
                }
                val refreshedLocalCount = imageStorage.allImageFilenames().size
                val combined = ImageSyncSummary(
                    uploadedCount = preDownload.uploadedCount + postImg.uploadedCount,
                    downloadedCount = preDownload.downloadedCount + postImg.downloadedCount,
                    failedCount = preDownload.failedCount + postImg.failedCount,
                    totalLocalCount = refreshedLocalCount
                )
                val nowIso = IsoTime.nowIso()
                prefs.lastSyncedRevision = res.revision
                prefs.lastSyncedAtIso = nowIso
                prefs.lastRemoteDeviceName = prefs.deviceName
                finalizePendingFlag(capturedGen)

                _syncState.update {
                    it.copy(
                        revision = res.revision,
                        syncedImageCount = refreshedLocalCount,
                        lastSyncedAt = nowIso,
                        lastRemoteDevice = prefs.deviceName,
                        lastError = null,
                        hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                        statusText = makeImageAwareStatus("双端已无损合并（rev #${res.revision}）", combined)
                    )
                }
                if (!silent) repository.showToast("已无损合并双端改动并同步（rev #${res.revision}）")
            }

            is PushOutcome.Conflict -> {
                if (allowConflictRetry) {
                    handleCaseDMergeAndPush(
                        endpoint = endpoint,
                        remoteMeta = remoteMeta,
                        prefetchedSnapshot = outcome.response.snapshot,
                        prefetchedRevision = outcome.response.revision,
                        allowConflictRetry = false,
                        silent = silent
                    )
                } else {
                    throw NasSyncHttpException(409, "另一端正在并发写入，请稍后重试同步")
                }
            }
        }
    }

    // MARK: - 防抖调度与错误处理

    private fun handleLocalUserMutation() {
        mutationGeneration.incrementAndGet()
        prefs.hasPendingLocalChanges = true

        if (syncMutex.isLocked) {
            needsFollowUpSync = true
            _syncState.update { it.copy(hasPendingLocalChanges = true) }
            return
        }

        _syncState.update {
            it.copy(
                hasPendingLocalChanges = true,
                statusText = if (prefs.isAutoSyncEnabled) {
                    "检测到本地变更，稍后自动同步…"
                } else {
                    "有未同步的本地改动"
                }
            )
        }

        if (prefs.isAutoSyncEnabled) {
            scheduleDebouncedMutationSync()
        }
    }

    private fun scheduleDebouncedMutationSync() {
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(DEBOUNCE_DELAY_MS)
            if (prefs.isAutoSyncEnabled) {
                syncNow(silent = true)
            }
        }
    }

    private fun scheduleFollowUpSync() {
        followUpJob?.cancel()
        followUpJob = scope.launch {
            delay(FOLLOW_UP_DELAY_MS)
            if (prefs.isAutoSyncEnabled && prefs.hasPendingLocalChanges) {
                syncNow(silent = true)
            }
        }
    }

    /** 代次校验：仅当推送期间本地未发生新写入时才清除脏标记，否则保留待同步并安排补偿同步 */
    private fun finalizePendingFlag(capturedGen: Int) {
        if (mutationGeneration.get() == capturedGen) {
            prefs.hasPendingLocalChanges = false
        } else {
            prefs.hasPendingLocalChanges = true
            needsFollowUpSync = true
        }
    }

    private fun updateRouteFromEndpoint(endpoint: ResolvedEndpoint) {
        _syncState.update {
            it.copy(
                activeRoute = endpoint.route,
                latencyMs = endpoint.latencyMs
            )
        }
    }

    private fun handleSyncFailure(error: Throwable, silent: Boolean) {
        val isHttpErr = error is NasSyncHttpException
        val routeStatus = dualRouteClient.routeStatus.value
        val isAuthErr = error is NasSyncHttpException && (error.statusCode == 401 || error.statusCode == 403)

        if (!isHttpErr) {
            dualRouteClient.invalidateCache()
        }

        if (silent && !isHttpErr) {
            _syncState.update {
                it.copy(
                    activeRoute = ActiveRoute.NONE,
                    latencyMs = 0L,
                    lastError = null,
                    hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                    statusText = if (prefs.hasPendingLocalChanges) {
                        "离线待同步（恢复网络后自动补推）"
                    } else {
                        "未连接极空间（离线使用不受影响）"
                    }
                )
            }
            return
        }

        val errMsg = when {
            isAuthErr -> "外网同步密钥（X-Kitchen-Token）校验未通过，请在设置中核对密钥"
            isHttpErr -> error.message ?: "极空间同步服务异常"
            else -> error.message ?: routeStatus.detailText
        }

        _syncState.update {
            it.copy(
                activeRoute = if (isHttpErr) it.activeRoute else ActiveRoute.NONE,
                latencyMs = if (isHttpErr) it.latencyMs else 0L,
                lastError = errMsg,
                hasPendingLocalChanges = prefs.hasPendingLocalChanges,
                statusText = if (isAuthErr) "外网访问密钥错误" else if (isHttpErr) "同步遇到异常" else "未能连接到极空间"
            )
        }
        if (!silent) {
            repository.showToast("极空间同步未完成，请查看同步状态提示")
        }
    }

    private fun makeImageAwareStatus(baseText: String, summary: ImageSyncSummary): String {
        val parts = mutableListOf<String>()
        if (summary.uploadedCount > 0) parts.add("上传 ${summary.uploadedCount} 图")
        if (summary.downloadedCount > 0) parts.add("下载 ${summary.downloadedCount} 图")
        if (summary.failedCount > 0) parts.add("${summary.failedCount} 图待重试")
        return if (parts.isEmpty()) baseText else "$baseText · ${parts.joinToString("，")}"
    }

    // MARK: - 网络层 REST API 调用

    private fun fetchMeta(endpoint: ResolvedEndpoint): NasSyncMetaResponse {
        val req = dualRouteClient.buildRequest(endpoint, "/api/v1/sync/meta") { get() }
        dualRouteClient.httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw NasSyncHttpException(resp.code, extractErrorSnippet(body))
            }
            return SyncJson.decodeFromString(body)
        }
    }

    private fun fetchData(endpoint: ResolvedEndpoint): NasSyncDataResponse {
        val req = dualRouteClient.buildRequest(endpoint, "/api/v1/sync/data") { get() }
        dualRouteClient.httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw NasSyncHttpException(resp.code, extractErrorSnippet(body))
            }
            return SyncJson.decodeFromString(body)
        }
    }

    private fun pushSnapshot(
        endpoint: ResolvedEndpoint,
        baseRevision: Int,
        force: Boolean,
        snapshot: KitchenDatabaseSnapshot
    ): PushOutcome {
        val payload = NasSyncPushRequest(
            baseRevision = baseRevision,
            deviceName = prefs.deviceName,
            force = force,
            snapshot = snapshot
        )
        val jsonBody = SyncJson.encodeToString(payload)
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val req = dualRouteClient.buildRequest(endpoint, "/api/v1/sync/data") {
            put(jsonBody)
        }

        dualRouteClient.httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (resp.isSuccessful) {
                return PushOutcome.Success(SyncJson.decodeFromString(body))
            }
            if (resp.code == 409) {
                return PushOutcome.Conflict(SyncJson.decodeFromString(body))
            }
            throw NasSyncHttpException(resp.code, extractErrorSnippet(body))
        }
    }

    // MARK: - 双向增量实拍图同步

    /**
     * 仅对当前快照实际引用且通过 [ImageStorage.isSafeFilename] 安全校验的图片做双向增量差集同步：
     * 上传 `referenced ∩ local \ remote`，下载 `referenced ∩ remote \ local`，避免历史已删图片回流复活。
     */
    private fun syncImagesBidirectionally(
        endpoint: ResolvedEndpoint,
        remoteImages: List<String>,
        referencedFilenames: Set<String>,
        uploadMissingLocal: Boolean = true,
        downloadMissingRemote: Boolean = true
    ): ImageSyncSummary {
        val localSet = imageStorage.allImageFilenames().toSet()
        val remoteSet = remoteImages.filter(ImageStorage::isSafeFilename).toSet()

        val toUpload = if (uploadMissingLocal) {
            (referencedFilenames intersect localSet subtract remoteSet).sorted()
        } else {
            emptyList()
        }
        val toDownload = if (downloadMissingRemote) {
            (referencedFilenames intersect remoteSet subtract localSet).sorted()
        } else {
            emptyList()
        }

        var uploaded = 0
        var downloaded = 0
        var failed = 0

        if (toUpload.isNotEmpty()) {
            _syncState.update { it.copy(statusText = "正在上传 ${toUpload.size} 张实拍图至极空间…") }
            for (name in toUpload) {
                if (uploadSingleImage(endpoint, name)) uploaded++ else failed++
            }
        }

        if (toDownload.isNotEmpty()) {
            _syncState.update { it.copy(statusText = "正在下载 ${toDownload.size} 张实拍图至本机…") }
            for (name in toDownload) {
                if (downloadSingleImage(endpoint, name)) downloaded++ else failed++
            }
        }

        return ImageSyncSummary(
            uploadedCount = uploaded,
            downloadedCount = downloaded,
            failedCount = failed,
            totalLocalCount = imageStorage.allImageFilenames().size
        )
    }

    private fun uploadSingleImage(endpoint: ResolvedEndpoint, filename: String): Boolean {
        if (!ImageStorage.isSafeFilename(filename)) return false
        val bytes = imageStorage.readImageBytes(filename) ?: return false
        if (bytes.isEmpty()) return false
        val encoded = URLEncoder.encode(filename, "UTF-8").replace("+", "%20")
        val body = bytes.toRequestBody("application/octet-stream".toMediaType())
        val req = dualRouteClient.buildRequest(endpoint, "/api/v1/sync/images/$encoded") {
            put(body)
        }
        return runCatching {
            dualRouteClient.httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun downloadSingleImage(endpoint: ResolvedEndpoint, filename: String): Boolean {
        if (!ImageStorage.isSafeFilename(filename)) return false
        val encoded = URLEncoder.encode(filename, "UTF-8").replace("+", "%20")
        val req = dualRouteClient.buildRequest(endpoint, "/api/v1/sync/images/$encoded") { get() }
        return runCatching {
            dualRouteClient.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val bytes = resp.body?.bytes() ?: return@use false
                if (bytes.isEmpty()) return@use false
                // 校验合法图片头，避免将错误页 HTML 落盘
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (opts.outWidth <= 0 || opts.outHeight <= 0) return@use false
                imageStorage.writeImageBytes(bytes, filename)
            }
        }.getOrDefault(false)
    }

    private fun extractErrorSnippet(body: String): String {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return ""
        runCatching {
            val obj = SyncJson.decodeFromString<JsonObject>(trimmed)
            val msg = obj["message"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (msg.isNotEmpty()) return msg
            val err = obj["error"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (err.isNotEmpty()) return err
        }
        return trimmed.take(120)
    }

    companion object {
        private const val DEBOUNCE_DELAY_MS = 2_500L
        private const val FOLLOW_UP_DELAY_MS = 1_200L
        private const val FOREGROUND_THROTTLE_MS = 20_000L

        fun referencedImageFilenames(snapshot: KitchenDatabaseSnapshot): Set<String> {
            val set = mutableSetOf<String>()
            snapshot.recipes.mapNotNullTo(set) { it.imageFilename?.takeIf(ImageStorage::isSafeFilename) }
            snapshot.ingredients.mapNotNullTo(set) { it.imageFilename?.takeIf(ImageStorage::isSafeFilename) }
            return set
        }

        private fun isBusinessDataEmpty(snapshot: KitchenDatabaseSnapshot): Boolean {
            return snapshot.ingredients.isEmpty() &&
                snapshot.stockBatches.isEmpty() &&
                snapshot.recipes.isEmpty() &&
                snapshot.cookingLogs.isEmpty() &&
                snapshot.shoppingItems.isEmpty()
        }

        /**
         * 确定性无损双端合并纯函数（1:1 对齐 iOS NASSyncManager.mergeSnapshots）：
         * 按 UUID 合并 5 张业务表，不丢任一端新增条目；剥离隐私与提醒设置字段。
         */
        fun mergeSnapshots(
            local: KitchenDatabaseSnapshot,
            remote: KitchenDatabaseSnapshot
        ): KitchenDatabaseSnapshot {
            val mergedIngredients = mergeIngredients(local.ingredients, remote.ingredients)
            val validIngredientIds = mergedIngredients.map { it.id }.toSet()

            val mergedBatches = mergeStockBatches(local.stockBatches, remote.stockBatches, validIngredientIds)
            val mergedRecipes = mergeRecipes(local.recipes, remote.recipes)
            val mergedLogs = mergeCookingLogs(local.cookingLogs, remote.cookingLogs)
            val mergedShopping = mergeShoppingItems(local.shoppingItems, remote.shoppingItems, validIngredientIds)

            return KitchenDatabaseSnapshot(
                schemaVersion = maxOf(local.schemaVersion, remote.schemaVersion, 2),
                ingredients = mergedIngredients,
                stockBatches = mergedBatches,
                recipes = mergedRecipes,
                cookingLogs = mergedLogs,
                shoppingItems = mergedShopping,
                reminderSettings = ReminderSettings(),
                visionSettings = VisionSettings()
            )
        }

        private fun mergeIngredients(local: List<Ingredient>, remote: List<Ingredient>): List<Ingredient> {
            val remoteById = remote.associateBy { it.id }
            val result = mutableListOf<Ingredient>()
            val seen = mutableSetOf<String>()
            for (l in local) {
                seen.add(l.id)
                val r = remoteById[l.id]
                result.add(if (r != null) mergeSingleIngredient(l, r) else l)
            }
            for (r in remote) {
                if (r.id !in seen) {
                    seen.add(r.id)
                    result.add(r)
                }
            }
            return result
        }

        /** 同 UUID 食材合并：以信息丰富度（图片/备注/单位）高者为主体，并补齐缺失的图片与备注 */
        private fun mergeSingleIngredient(local: Ingredient, remote: Ingredient): Ingredient {
            if (local == remote) return local
            val lScore = ingredientRichness(local)
            val rScore = ingredientRichness(remote)
            var winner = if (rScore > lScore) remote else local
            val other = if (rScore > lScore) local else remote

            if (winner.imageFilename.isNullOrBlank() && !other.imageFilename.isNullOrBlank()) {
                winner = winner.copy(imageFilename = other.imageFilename)
            }
            if (winner.notes.trim().isEmpty() && other.notes.trim().isNotEmpty()) {
                winner = winner.copy(notes = other.notes)
            }
            return winner
        }

        private fun ingredientRichness(item: Ingredient): Int {
            var score = 0
            if (!item.imageFilename.isNullOrBlank()) score += 4
            val trimmedNotes = item.notes.trim()
            if (trimmedNotes.isNotEmpty()) score += 2 + minOf(2, trimmedNotes.length / 12)
            if (item.unit.trim().isNotEmpty()) score += 1
            return score
        }

        /** 合并库存批次并按 [validIngredientIds] 过滤孤立外键与零库存批次 */
        private fun mergeStockBatches(
            local: List<StockBatch>,
            remote: List<StockBatch>,
            validIngredientIds: Set<String>
        ): List<StockBatch> {
            val remoteById = remote.associateBy { it.id }
            val result = mutableListOf<StockBatch>()
            val seen = mutableSetOf<String>()
            for (l in local) {
                seen.add(l.id)
                val r = remoteById[l.id]
                val chosen = if (r != null) mergeSingleBatch(l, r) else l
                if (chosen.quantity > 0.0001 && chosen.ingredientId in validIngredientIds) {
                    result.add(chosen)
                }
            }
            for (r in remote) {
                if (r.id !in seen) {
                    seen.add(r.id)
                    if (r.quantity > 0.0001 && r.ingredientId in validIngredientIds) {
                        result.add(r)
                    }
                }
            }
            return result
        }

        /** 同 UUID 批次合并：购买时间更新者胜出；同时间则保守取较小库存防已消耗批次虚增，过期日取较晚者 */
        private fun mergeSingleBatch(local: StockBatch, remote: StockBatch): StockBatch {
            if (local == remote) return local
            val lPurchase = IsoTime.parseInstant(local.purchaseDate)
            val rPurchase = IsoTime.parseInstant(remote.purchaseDate)
            var merged = when {
                lPurchase != null && rPurchase != null && rPurchase.isAfter(lPurchase) -> {
                    local.copy(
                        purchaseDate = remote.purchaseDate,
                        expirationDate = remote.expirationDate,
                        quantity = remote.quantity
                    )
                }
                lPurchase != null && rPurchase != null && lPurchase.isAfter(rPurchase) -> local
                else -> {
                    val lExp = IsoTime.parseInstant(local.expirationDate)
                    val rExp = IsoTime.parseInstant(remote.expirationDate)
                    val latestExp = if (lExp != null && rExp != null && rExp.isAfter(lExp)) {
                        remote.expirationDate
                    } else {
                        local.expirationDate
                    }
                    local.copy(
                        quantity = minOf(local.quantity, remote.quantity),
                        expirationDate = latestExp
                    )
                }
            }
            if (merged.note.trim().isEmpty() && remote.note.trim().isNotEmpty()) {
                merged = merged.copy(note = remote.note)
            }
            return merged
        }

        private fun mergeRecipes(local: List<Recipe>, remote: List<Recipe>): List<Recipe> {
            val remoteById = remote.associateBy { it.id }
            val result = mutableListOf<Recipe>()
            val seen = mutableSetOf<String>()
            for (l in local) {
                seen.add(l.id)
                val r = remoteById[l.id]
                result.add(if (r != null) mergeSingleRecipe(l, r) else l)
            }
            for (r in remote) {
                if (r.id !in seen) {
                    seen.add(r.id)
                    result.add(r)
                }
            }
            return result
        }

        /** 同 UUID 菜谱合并：按完整度评分选主版本，保留较早创建时间并补全封面与备注 */
        private fun mergeSingleRecipe(local: Recipe, remote: Recipe): Recipe {
            if (local == remote) return local
            val lScore = recipeRichness(local)
            val rScore = recipeRichness(remote)
            var winner = if (rScore > lScore) remote else local
            val other = if (rScore > lScore) local else remote

            if (winner.imageFilename.isNullOrBlank() && !other.imageFilename.isNullOrBlank()) {
                winner = winner.copy(imageFilename = other.imageFilename)
            }
            if (winner.notes.trim().isEmpty() && other.notes.trim().isNotEmpty()) {
                winner = winner.copy(notes = other.notes)
            }
            val lCreated = IsoTime.parseInstant(local.createdAt)
            val rCreated = IsoTime.parseInstant(remote.createdAt)
            val earliestCreated = if (lCreated != null && rCreated != null && rCreated.isBefore(lCreated)) {
                remote.createdAt
            } else {
                local.createdAt
            }
            return winner.copy(createdAt = earliestCreated)
        }

        private fun recipeRichness(recipe: Recipe): Int {
            var score = 0
            if (!recipe.imageFilename.isNullOrBlank()) score += 5
            score += recipe.ingredients.size * 2
            score += recipe.steps.size * 2
            val trimmedNotes = recipe.notes.trim()
            if (trimmedNotes.isNotEmpty()) score += 2 + minOf(3, trimmedNotes.length / 15)
            return score
        }

        /** 合并烹饪日志：撤销状态单调或运算（任一端撤销即撤销），并按烹饪时间倒序稳定排列 */
        private fun mergeCookingLogs(local: List<CookingLog>, remote: List<CookingLog>): List<CookingLog> {
            val merged = LinkedHashMap<String, CookingLog>()
            for (l in local) merged[l.id] = l
            for (r in remote) {
                val existing = merged[r.id]
                if (existing != null) {
                    merged[r.id] = existing.copy(
                        isReverted = existing.isReverted || r.isReverted,
                        deductions = if (r.deductions.size > existing.deductions.size) r.deductions else existing.deductions
                    )
                } else {
                    merged[r.id] = r
                }
            }
            return merged.values.sortedWith { lhs, rhs ->
                val lTime = IsoTime.parseInstant(lhs.cookedAt)
                val rTime = IsoTime.parseInstant(rhs.cookedAt)
                when {
                    lTime != null && rTime != null && lTime != rTime -> rTime.compareTo(lTime)
                    else -> lhs.id.compareTo(rhs.id)
                }
            }
        }

        /** 合并买菜清单：过滤已删食材外键，勾选状态单调或运算，数量优先取较新时间戳（同时则取较大值） */
        private fun mergeShoppingItems(
            local: List<ShoppingItem>,
            remote: List<ShoppingItem>,
            validIngredientIds: Set<String>
        ): List<ShoppingItem> {
            val merged = LinkedHashMap<String, ShoppingItem>()
            for (l in local) {
                if (l.ingredientId in validIngredientIds) merged[l.id] = l
            }
            for (r in remote) {
                if (r.ingredientId !in validIngredientIds) continue
                val existing = merged[r.id]
                if (existing != null) {
                    val eTime = IsoTime.parseInstant(existing.addedAt)
                    val rTime = IsoTime.parseInstant(r.addedAt)
                    val nextQty: Double
                    val nextAdded: String
                    if (eTime != null && rTime != null && rTime.isAfter(eTime)) {
                        nextQty = r.quantity
                        nextAdded = r.addedAt
                    } else if (eTime == rTime) {
                        nextQty = maxOf(existing.quantity, r.quantity)
                        nextAdded = existing.addedAt
                    } else {
                        nextQty = existing.quantity
                        nextAdded = existing.addedAt
                    }
                    merged[r.id] = existing.copy(
                        isChecked = existing.isChecked || r.isChecked,
                        quantity = nextQty,
                        addedAt = nextAdded
                    )
                } else {
                    merged[r.id] = r
                }
            }
            return merged.values.sortedWith { lhs, rhs ->
                val lTime = IsoTime.parseInstant(lhs.addedAt)
                val rTime = IsoTime.parseInstant(rhs.addedAt)
                when {
                    lTime != null && rTime != null && lTime != rTime -> rTime.compareTo(lTime)
                    else -> lhs.id.compareTo(rhs.id)
                }
            }
        }
    }
}
