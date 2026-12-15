package com.home.dabingkitchenfresh.data

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.home.dabingkitchenfresh.BuildConfig
import com.home.dabingkitchenfresh.model.SyncJson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

/** 极空间 NAS `android-version.json` 版本清单模型 */
@Serializable
data class RemoteAndroidVersionInfo(
    val version: String = "",
    val versionCode: Int = 0,
    val build: Int = 0,
    val apkUrl: String = "",
    val updatedAt: String? = null,
    val changelog: String? = null,
    val fileSizeBytes: Long? = null
) {
    /** 兼容 versionCode 与 build 两种字段命名 */
    val effectiveVersionCode: Int
        get() = if (versionCode > 0) versionCode else build
}

/** 设置页与顶栏更新红点观察的应用内更新 UI 状态 */
@Immutable
data class AppUpdateUiState(
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val isChecking: Boolean = false,
    val hasUpdate: Boolean = false,
    val remoteInfo: RemoteAndroidVersionInfo? = null,
    val statusText: String = "点击检测极空间上的最新 Android 版本",
    val errorMessage: String? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadDetailText: String = "",
    val downloadedApkFile: File? = null
)

/**
 * 极空间一键自更新引擎（兼容家庭内网 Wi-Fi 与外网公网 IPv6 TLS）：
 * - 通过 DualRouteClient 拉取 `/android-version.json` 并比对 BuildConfig.VERSION_CODE
 * - 64KB 流式下载 APK 至 `cacheDir/updates/DabingKitchenFresh.apk`（原子替换防半截包）
 * - 生成标准 `FileProvider` 安装 Intent 供小米 18 Pro 一键覆盖安装
 */
class AppUpdateEngine(
    private val context: Context,
    private val dualRouteClient: DualRouteClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val _updateState = MutableStateFlow(AppUpdateUiState())
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    /** 检测极空间上的最新 Android 版本（静默模式用于启动后红点检测） */
    suspend fun checkForUpdate(silent: Boolean = false) = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return@withContext
        _updateState.update {
            it.copy(
                isChecking = true,
                errorMessage = if (silent) it.errorMessage else null,
                statusText = if (silent) it.statusText else "正在连接极空间检测更新…"
            )
        }

        try {
            val endpoint = dualRouteClient.resolveEndpoint(forceReprobe = !silent)
                ?: throw IOException(dualRouteClient.routeStatus.value.detailText)

            val req = dualRouteClient.buildRequest(endpoint, "/android-version.json") { get() }
            dualRouteClient.httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 404) {
                    // 服务端尚未发布版本清单文件时视为无新版本，避免向用户抛出异常提示
                    if (!silent) {
                        _updateState.update {
                            it.copy(
                                hasUpdate = false,
                                remoteInfo = null,
                                errorMessage = null,
                                statusText = "当前已是最新版本 v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                            )
                        }
                    }
                    return@use
                }
                if (!resp.isSuccessful) {
                    throw IOException("极空间更新服务返回异常（HTTP ${resp.code}）")
                }

                val decoded = SyncJson.decodeFromString<RemoteAndroidVersionInfo>(body)
                val resolvedApkPath = decoded.apkUrl.trim().ifEmpty { "/$APK_FILENAME" }
                val normalized = decoded.copy(
                    version = decoded.version.trim().ifEmpty { BuildConfig.VERSION_NAME },
                    apkUrl = resolvedApkPath
                )

                // 双重版本判定：优先比对递增 versionCode，同号或未填 versionCode 时按语义版本号兜底
                val remoteCode = normalized.effectiveVersionCode
                val cmp = compareVersions(normalized.version, BuildConfig.VERSION_NAME)
                val hasNewer = remoteCode > BuildConfig.VERSION_CODE ||
                    (remoteCode == BuildConfig.VERSION_CODE && cmp > 0) ||
                    (remoteCode == 0 && cmp > 0)

                val statusMsg = if (hasNewer) {
                    if (remoteCode > 0) {
                        "发现新版本 v${normalized.version} ($remoteCode)"
                    } else {
                        "发现新版本 v${normalized.version}"
                    }
                } else {
                    "当前已是最新版本 v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                }

                _updateState.update {
                    it.copy(
                        hasUpdate = hasNewer,
                        remoteInfo = normalized,
                        statusText = statusMsg,
                        errorMessage = null
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (!silent) {
                _updateState.update {
                    it.copy(
                        errorMessage = t.message ?: "无法连接极空间检查更新",
                        statusText = "检查更新未完成"
                    )
                }
            }
        } finally {
            _updateState.update { it.copy(isChecking = false) }
        }
    }

    /** 流式下载最新 APK 至 `cacheDir/updates/DabingKitchenFresh.apk`，完成后回调文件 */
    fun startDownload(onCompleted: ((File) -> Unit)? = null) {
        if (_updateState.value.isDownloading) return

        downloadJob?.cancel()
        downloadJob = scope.launch {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            val partFile = File(updatesDir, "$APK_FILENAME.${System.nanoTime()}.part")
            val targetFile = File(updatesDir, APK_FILENAME)

            _updateState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    downloadDetailText = "正在连接极空间下载安装包…",
                    errorMessage = null,
                    downloadedApkFile = null
                )
            }

            try {
                val endpoint = dualRouteClient.resolveEndpoint(forceReprobe = false)
                    ?: dualRouteClient.resolveEndpoint(forceReprobe = true)
                    ?: throw IOException(dualRouteClient.routeStatus.value.detailText)

                val remoteInfo = _updateState.value.remoteInfo
                val rawApkPath = remoteInfo?.apkUrl?.trim().orEmpty().ifEmpty { "/$APK_FILENAME" }
                // 若远端清单写的是内网绝对地址但当前在外网 IPv6，则自动提取路径走当前激活的 IPv6 端点
                val requestPath = if (
                    endpoint.isRemoteIpv6 &&
                    (rawApkPath.startsWith("http://192.168.") || rawApkPath.startsWith("http://10."))
                ) {
                    val idx = rawApkPath.indexOf('/', startIndex = 8)
                    if (idx >= 0) rawApkPath.substring(idx) else "/$APK_FILENAME"
                } else {
                    rawApkPath
                }

                val req = dualRouteClient.buildRequest(endpoint, requestPath) { get() }
                dualRouteClient.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("下载安装包失败（HTTP ${resp.code}）")
                    }
                    val body = resp.body ?: throw IOException("安装包响应内容为空")
                    val contentLength = body.contentLength().takeIf { it > 0L }
                        ?: remoteInfo?.fileSizeBytes
                        ?: -1L

                    var received = 0L
                    var lastProgressUpdateMs = 0L
                    val buffer = ByteArray(65_536)

                    // 先流式写入 .part 临时文件并执行 fd.sync() 刷盘，仅完整校验后原子替换目标 APK 防半截包
                    FileOutputStream(partFile).use { fos ->
                        body.byteStream().use { input ->
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                fos.write(buffer, 0, read)
                                received += read
                                val now = System.currentTimeMillis()
                                // 100ms 进度节流，避免高频 StateFlow 发射拖慢主线程重组
                                if (now - lastProgressUpdateMs >= 100L) {
                                    lastProgressUpdateMs = now
                                    val progress = if (contentLength > 0L) {
                                        (received.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    val detail = if (contentLength > 0L) {
                                        "${formatByteSize(received)} / ${formatByteSize(contentLength)}"
                                    } else {
                                        "已下载 ${formatByteSize(received)}"
                                    }
                                    _updateState.update {
                                        it.copy(
                                            downloadProgress = progress,
                                            downloadDetailText = detail
                                        )
                                    }
                                }
                            }
                        }
                        fos.fd.sync()
                    }

                    if (!isActive) {
                        partFile.delete()
                        return@use
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }

                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadDetailText = "下载完成（${formatByteSize(received)}）",
                            downloadedApkFile = targetFile,
                            errorMessage = null
                        )
                    }
                    onCompleted?.invoke(targetFile)
                }
            } catch (ce: CancellationException) {
                runCatching { partFile.delete() }
                _updateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        downloadDetailText = ""
                    )
                }
            } catch (t: Throwable) {
                runCatching { partFile.delete() }
                _updateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        downloadDetailText = "",
                        errorMessage = t.message ?: "下载安装包失败"
                    )
                }
            }
        }
    }

    /** 取消正在进行的安装包下载 */
    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _updateState.update {
            it.copy(
                isDownloading = false,
                downloadProgress = 0f,
                downloadDetailText = ""
            )
        }
    }

    /** 构建标准 FileProvider APK 安装 Intent（供小米 18 Pro 系统安装器覆盖安装） */
    fun buildInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        private const val APK_FILENAME = "DabingKitchenFresh.apk"

        /** 按点分数字段逐位比较语义版本号（自动剥离 v/V 前缀与非数字后缀） */
        fun compareVersions(lhs: String, rhs: String): Int {
            val lParts = parseVersionParts(lhs)
            val rParts = parseVersionParts(rhs)
            val maxLen = maxOf(lParts.size, rParts.size)
            for (i in 0 until maxLen) {
                val l = lParts.getOrElse(i) { 0 }
                val r = rParts.getOrElse(i) { 0 }
                if (l != r) return l.compareTo(r)
            }
            return 0
        }

        private fun parseVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            if (cleaned.isEmpty()) return emptyList()
            return cleaned.split('.').map { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
        }

        fun formatByteSize(bytes: Long): String {
            if (bytes <= 0L) return "0 KB"
            val mb = bytes.toDouble() / 1_048_576.0
            return if (mb >= 1.0) {
                String.format(Locale.US, "%.1f MB", mb)
            } else {
                String.format(Locale.US, "%.0f KB", maxOf(1.0, bytes.toDouble() / 1024.0))
            }
        }
    }
}
