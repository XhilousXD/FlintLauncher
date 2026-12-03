/*
 * Zalith Launcher 2
 * Copyright (C) 2025 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.path.DOWNLOAD_OKHTTP_CLIENT
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.SUPABASE_PUBLISHABLE_KEY
import com.movtery.zalithlauncher.path.URL_NETLIFY_BASE
import com.movtery.zalithlauncher.path.URL_SUPABASE_PROJECT
import com.movtery.zalithlauncher.path.URL_USER_AGENT
import com.movtery.zalithlauncher.path.isSupabaseHost
import com.movtery.zalithlauncher.path.resolveUpdateFeedUrls
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.ui.components.MarqueeText
import com.movtery.zalithlauncher.ui.components.SimpleListDialog
import com.movtery.zalithlauncher.ui.screens.content.elements.DisabledAlpha
import com.movtery.zalithlauncher.ui.upgrade.UpgradeDialog
import com.movtery.zalithlauncher.ui.upgrade.UpgradeFilesDialog
import com.movtery.zalithlauncher.upgrade.RemoteData
import com.movtery.zalithlauncher.upgrade.TooFrequentOperationException
import com.movtery.zalithlauncher.utils.file.formatFileSize
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.network.safeBodyAsJson
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.File
import java.io.IOException
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "LauncherUpgradeVM"

sealed interface LauncherUpgradeOperation {
    data object None : LauncherUpgradeOperation
    /** 已检查到启动器存在新版本，展示更新信息 */
    data class Upgrade(val data: RemoteData) : LauncherUpgradeOperation
    /** 选择要安装的安装包文件 */
    data class SelectApk(val data: RemoteData) : LauncherUpgradeOperation
    /** Downloading and verifying APK inside Flint Launcher */
    data class Downloading(
        val file: RemoteData.RemoteFile,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val verifying: Boolean = false
    ) : LauncherUpgradeOperation
    /** Verified APK ready to launch Android package installer */
    data class InstallReady(
        val file: RemoteData.RemoteFile,
        val apkFile: File
    ) : LauncherUpgradeOperation
    /** Download or verification failed */
    data class DownloadError(
        val file: RemoteData.RemoteFile,
        val message: String
    ) : LauncherUpgradeOperation
    /** 打开网盘分享 */
    data class OpenCloudDrive(val cloudDrive: RemoteData.CloudDrive) : LauncherUpgradeOperation
}

/**
 * ViewModel managing Flint Launcher update checks and verified in-app APK downloads against Flint Web.
 */
class LauncherUpgradeViewModel : ViewModel() {
    var operation by mutableStateOf<LauncherUpgradeOperation>(LauncherUpgradeOperation.None)

    private val checkMutex = Mutex()
    private var downloadJob: Job? = null

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var realtimeSocket: WebSocket? = null
    private var realtimeHeartbeatJob: Job? = null
    private var realtimeReconnectJob: Job? = null
    private val phoenixRef = AtomicInteger(1)
    @Volatile
    private var appOnline: Boolean = false
    @Volatile
    private var wasPreviouslyOnline: Boolean? = null

    private fun isWithinRateLimit(
        time: Long,
        lastCheckTime: Long
    ): Boolean {
        val currentTime = System.currentTimeMillis()
        if (lastCheckTime > currentTime) return false
        return currentTime - lastCheckTime < time
    }

    private fun updateLastCheckTime() {
        AllSettings.lastUpgradeCheck.save(System.currentTimeMillis())
    }

    private fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Watches Wi-Fi and Mobile Data transitions and keeps a lightweight Supabase Realtime listener active
     * so new APK releases trigger immediate in-app upgrade prompts as soon as they are published.
     */
    fun observeNetworkAndRealtime(context: Context) {
        if (networkCallback != null) return
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        connectivityManager = cm

        appOnline = isNetworkConnected(appContext)
        wasPreviouslyOnline = appOnline
        if (appOnline) {
            connectRealtimeListener()
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val prev = wasPreviouslyOnline
                appOnline = true
                wasPreviouslyOnline = true
                connectRealtimeListener()
                if (prev == false) {
                    checkSilently(minCooldownMs = 5_000L, respectIgnored = true)
                }
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                val prev = wasPreviouslyOnline
                appOnline = hasInternet
                wasPreviouslyOnline = hasInternet
                if (hasInternet) {
                    connectRealtimeListener()
                    if (prev == false) {
                        checkSilently(minCooldownMs = 5_000L, respectIgnored = true)
                    }
                }
            }

            override fun onLost(network: Network) {
                val stillOnline = isNetworkConnected(appContext)
                appOnline = stillOnline
                wasPreviouslyOnline = stillOnline
                if (!stillOnline) {
                    disconnectRealtimeListener()
                }
            }
        }
        networkCallback = callback
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
        }.onFailure {
            networkCallback = null
        }
    }

    fun stopNetworkAndRealtime() {
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        connectivityManager = null
        disconnectRealtimeListener()
    }

    override fun onCleared() {
        stopNetworkAndRealtime()
        super.onCleared()
    }

    /**
     * Checks cleanly when returning to the foreground on Wi-Fi or Mobile Data.
     */
    fun checkOnResume(context: Context) {
        val online = isNetworkConnected(context)
        appOnline = online
        if (!online) return
        connectRealtimeListener()
        if (operation == LauncherUpgradeOperation.None) {
            checkSilently(minCooldownMs = TimeUnit.SECONDS.toMillis(15L), respectIgnored = true)
        }
    }

    private fun checkSilently(
        minCooldownMs: Long,
        respectIgnored: Boolean
    ) {
        viewModelScope.launch {
            checkMutex.withLock {
                if (minCooldownMs > 0L && isWithinRateLimit(minCooldownMs, AllSettings.lastUpgradeCheck.getValue())) {
                    return@withLock
                }
                val data = fetchRemoteData()
                if (data != null) {
                    checkForUpgrade(
                        data = data,
                        lastIgnored = AllSettings.lastIgnoredVersion.getValue(),
                        ignoreDismissedVersions = respectIgnored,
                        onUpgrade = { upgrade ->
                            if (operation == LauncherUpgradeOperation.None) {
                                operation = LauncherUpgradeOperation.Upgrade(upgrade)
                            }
                        }
                    )
                    updateLastCheckTime()
                }
            }
        }
    }

    private fun connectRealtimeListener() {
        if (realtimeSocket != null) return
        val wsUrl = URL_SUPABASE_PROJECT.replaceFirst("https://", "wss://") +
            "/realtime/v1/websocket?apikey=$SUPABASE_PUBLISHABLE_KEY&vsn=1.0.0"

        val request = Request.Builder()
            .url(wsUrl)
            .header("User-Agent", URL_USER_AGENT)
            .build()

        realtimeReconnectJob?.cancel()
        realtimeSocket = DOWNLOAD_OKHTTP_CLIENT.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Logger.info(TAG, "Supabase Realtime connected for instant release alerts")
                val joinMsg = """
                    {"topic":"realtime:public:flint_releases","event":"phx_join","payload":{"config":{"broadcast":{"self":false},"presence":{"key":""},"postgres_changes":[{"event":"*","schema":"public","table":"flint_releases"}]}},"ref":"${phoenixRef.getAndIncrement()}"}
                """.trimIndent()
                webSocket.send(joinMsg)

                realtimeHeartbeatJob?.cancel()
                realtimeHeartbeatJob = viewModelScope.launch(Dispatchers.IO) {
                    while (isActive && realtimeSocket === webSocket) {
                        delay(25_000L)
                        val hb = """{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${phoenixRef.getAndIncrement()}"}"""
                        webSocket.send(hb)
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("\"postgres_changes\"")) {
                    Logger.info(TAG, "Realtime release update received from Supabase; refreshing immediately")
                    checkSilently(minCooldownMs = 0L, respectIgnored = true)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (realtimeSocket === webSocket) {
                    realtimeSocket = null
                }
                realtimeHeartbeatJob?.cancel()
                Logger.info(TAG, "Supabase Realtime disconnected: ${t.message}")
                scheduleRealtimeReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (realtimeSocket === webSocket) {
                    realtimeSocket = null
                }
                realtimeHeartbeatJob?.cancel()
                if (appOnline) {
                    scheduleRealtimeReconnect()
                }
            }
        })
    }

    private fun scheduleRealtimeReconnect() {
        if (!appOnline || realtimeReconnectJob?.isActive == true) return
        realtimeReconnectJob = viewModelScope.launch(Dispatchers.IO) {
            delay(10_000L)
            if (appOnline) {
                connectRealtimeListener()
            }
        }
    }

    private fun disconnectRealtimeListener() {
        realtimeReconnectJob?.cancel()
        realtimeReconnectJob = null
        realtimeHeartbeatJob?.cancel()
        realtimeHeartbeatJob = null
        realtimeSocket?.close(1000, "Client detached")
        realtimeSocket = null
    }

    /**
     * Checks for updates automatically when the app starts, respecting user-ignored versions.
     */
    fun checkOnAppStart(
        onIsLatest: suspend () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (
                isWithinRateLimit(
                    time = TimeUnit.SECONDS.toMillis(30L),
                    lastCheckTime = AllSettings.lastUpgradeCheck.getValue()
                )
            ) {
                Logger.info(TAG, "App start update check: within cooldown, skipping")
                return@launch
            }

            val data = fetchRemoteData()
            if (data != null) {
                checkForUpgrade(
                    data = data,
                    lastIgnored = AllSettings.lastIgnoredVersion.getValue(),
                    ignoreDismissedVersions = true,
                    onUpgrade = { upgrade ->
                        operation = LauncherUpgradeOperation.Upgrade(upgrade)
                    },
                    onIsLatest = onIsLatest
                )
                updateLastCheckTime()
            }
        }
    }

    fun startApkDownload(
        context: Context,
        file: RemoteData.RemoteFile,
        onReadyToInstall: (File) -> Unit
    ) {
        downloadJob?.cancel()
        val appContext = context.applicationContext
        operation = LauncherUpgradeOperation.Downloading(
            file = file,
            downloadedBytes = 0L,
            totalBytes = file.size
        )

        downloadJob = viewModelScope.launch(Dispatchers.IO) {
            val updatesDir = File(appContext.externalCacheDir ?: appContext.cacheDir, "updates").apply {
                mkdirs()
            }
            val safeName = file.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val finalFile = File(updatesDir, safeName)
            val partFile = File(updatesDir, "$safeName.part")

            // Remove old cached APKs except a matching already-verified one
            updatesDir.listFiles()?.forEach { child ->
                if (child.name != safeName && child.name != "$safeName.part") {
                    child.delete()
                }
            }

            try {
                if (finalFile.exists() && isValidDownloadedApk(finalFile, file)) {
                    withContext(Dispatchers.Main) {
                        operation = LauncherUpgradeOperation.InstallReady(file, finalFile)
                        onReadyToInstall(finalFile)
                    }
                    return@launch
                }

                if (partFile.exists()) partFile.delete()

                val request = Request.Builder()
                    .url(file.uri)
                    .header("User-Agent", URL_USER_AGENT)
                    .build()

                DOWNLOAD_OKHTTP_CLIENT.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code} ${response.message}")
                    }
                    val body = response.body
                    val totalBytes = if (body.contentLength() > 0L) body.contentLength() else file.size
                    val digest = MessageDigest.getInstance("SHA-256")
                    var downloaded = 0L
                    var lastUiUpdate = 0L

                    body.byteStream().use { input ->
                        partFile.outputStream().buffered(64 * 1024).use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                ensureActive()
                                val read = input.read(buf)
                                if (read < 0) break
                                output.write(buf, 0, read)
                                digest.update(buf, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastUiUpdate >= 120L) {
                                    lastUiUpdate = now
                                    withContext(Dispatchers.Main) {
                                        operation = LauncherUpgradeOperation.Downloading(
                                            file = file,
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes
                                        )
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    withContext(Dispatchers.Main) {
                        operation = LauncherUpgradeOperation.Downloading(
                            file = file,
                            downloadedBytes = downloaded,
                            totalBytes = totalBytes,
                            verifying = true
                        )
                    }

                    if (file.size > 0L && downloaded != file.size) {
                        throw IOException("Incomplete download ($downloaded / ${file.size} bytes)")
                    }
                    val actualSha = digest.digest().joinToString("") { "%02X".format(it) }
                    if (!file.sha256.isNullOrBlank() && !actualSha.equals(file.sha256, ignoreCase = true)) {
                        throw IOException(appContext.getString(R.string.upgrade_verify_failed))
                    }
                }

                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }

                withContext(Dispatchers.Main) {
                    operation = LauncherUpgradeOperation.InstallReady(file, finalFile)
                    onReadyToInstall(finalFile)
                }
            } catch (e: CancellationException) {
                partFile.delete()
                throw e
            } catch (e: Exception) {
                partFile.delete()
                if (finalFile.exists() && !isValidDownloadedApk(finalFile, file)) {
                    finalFile.delete()
                }
                Logger.warning(TAG, "In-app update download failed for ${file.uri}", e)
                withContext(Dispatchers.Main) {
                    operation = LauncherUpgradeOperation.DownloadError(
                        file = file,
                        message = e.message ?: "Unknown error"
                    )
                }
            }
        }
    }

    fun cancelApkDownload() {
        downloadJob?.cancel()
        downloadJob = null
        operation = LauncherUpgradeOperation.None
    }

    private fun isValidDownloadedApk(candidate: File, remoteFile: RemoteData.RemoteFile): Boolean {
        if (!candidate.isFile || candidate.length() < 1024L) return false
        if (remoteFile.size > 0L && candidate.length() != remoteFile.size) return false
        val expectedSha = remoteFile.sha256?.takeIf { it.isNotBlank() } ?: return true
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            candidate.inputStream().buffered(64 * 1024).use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val r = input.read(buf)
                    if (r < 0) break
                    digest.update(buf, 0, r)
                }
            }
            val actual = digest.digest().joinToString("") { "%02X".format(it) }
            actual.equals(expectedSha, ignoreCase = true)
        }.getOrDefault(false)
    }

    /**
     * Checks for updates manually from Settings / About. Shows the update dialog even if previously ignored.
     */
    suspend fun checkManually(
        onInProgress: suspend () -> Unit = {},
        onIsLatest: suspend () -> Unit = {}
    ): Boolean {
        return checkMutex.withLock {
            if (
                isWithinRateLimit(
                    time = TimeUnit.SECONDS.toMillis(5L),
                    lastCheckTime = AllSettings.lastUpgradeCheck.getValue()
                )
            ) throw TooFrequentOperationException()

            onInProgress()

            val data = fetchRemoteData()
            if (data != null) {
                checkForUpgrade(
                    data = data,
                    lastIgnored = AllSettings.lastIgnoredVersion.getValue(),
                    ignoreDismissedVersions = false,
                    onUpgrade = { upgrade ->
                        operation = LauncherUpgradeOperation.Upgrade(upgrade)
                    },
                    onIsLatest = onIsLatest
                )
                updateLastCheckTime()
            }
            data != null
        }
    }

    private fun resolveRelativeFileUris(feedUrl: String, data: RemoteData): RemoteData {
        val baseOrigin = runCatching {
            val u = URI(feedUrl)
            when {
                isSupabaseHost(u.host ?: "") -> URL_NETLIFY_BASE
                u.scheme != null && u.authority != null -> "${u.scheme}://${u.authority}"
                else -> URL_NETLIFY_BASE
            }
        }.getOrDefault(URL_NETLIFY_BASE)

        return data.copy(
            files = data.files.map { file ->
                if (file.uri.startsWith("/")) {
                    file.copy(uri = "$baseOrigin${file.uri}")
                } else {
                    file
                }
            }
        )
    }

    private suspend fun fetchRemoteData(): RemoteData? {
        return withContext(Dispatchers.IO) {
            val candidates = resolveUpdateFeedUrls(AllSettings.updateServerUrl.getValue())
            val ts = System.currentTimeMillis()
            for (feedUrl in candidates) {
                val isLocal = feedUrl.startsWith("http://127.0.0.1") || feedUrl.startsWith("http://10.0.2.2")
                val requestUrl = if (!isLocal && '?' !in feedUrl) "$feedUrl?ts=$ts" else feedUrl
                val parsed = runCatching {
                    val data = GLOBAL_CLIENT.get(requestUrl) {
                        header(HttpHeaders.CacheControl, "no-cache")
                        header("Pragma", "no-cache")
                        if (feedUrl.contains("supabase.co")) {
                            header("apikey", SUPABASE_PUBLISHABLE_KEY)
                        }
                        timeout {
                            connectTimeoutMillis = if (isLocal) 1500L else 6000L
                            requestTimeoutMillis = if (isLocal) 3500L else 12000L
                        }
                    }.safeBodyAsJson<RemoteData>()
                    resolveRelativeFileUris(feedUrl, data)
                }.onFailure { e ->
                    Logger.info(TAG, "Update endpoint unavailable ($feedUrl): ${e.message}")
                }.getOrNull()

                if (parsed != null) {
                    Logger.info(TAG, "Fetched release metadata v${parsed.version} (${parsed.code}) from $feedUrl")
                    return@withContext parsed
                }
            }
            Logger.warning(TAG, "Failed to reach any configured Flint Web update bridge endpoints")
            null
        }
    }

    private suspend fun checkForUpgrade(
        data: RemoteData,
        lastIgnored: Int?,
        ignoreDismissedVersions: Boolean,
        onUpgrade: suspend (RemoteData) -> Unit,
        onIsLatest: suspend () -> Unit = {}
    ) {
        val currentVersionCode = BuildConfig.VERSION_CODE
        if (currentVersionCode < data.code) {
            when {
                ignoreDismissedVersions && lastIgnored == data.code -> {
                    Logger.info(TAG, "Launcher update detected: $currentVersionCode -> ${data.code}, ignored by user")
                }
                else -> {
                    Logger.info(TAG, "Launcher update detected: $currentVersionCode -> ${data.code}, presenting dialog")
                    onUpgrade(data)
                }
            }
        } else {
            Logger.info(TAG, "Launcher is running the latest version: $currentVersionCode (remote: ${data.code})")
            onIsLatest()
        }
    }
}

@Composable
fun LauncherUpgradeOperation(
    operation: LauncherUpgradeOperation,
    onChanged: (LauncherUpgradeOperation) -> Unit,
    onIgnoredClick: (code: Int) -> Unit,
    onLinkClick: (String) -> Unit,
    onDownloadFile: (RemoteData.RemoteFile) -> Unit = { onLinkClick(it.uri) },
    onCancelDownload: () -> Unit = { onChanged(LauncherUpgradeOperation.None) },
    onInstallApk: (File) -> Unit = {},
    onOpenInstallPermission: () -> Unit = {}
) {
    val context = LocalContext.current
    when (operation) {
        is LauncherUpgradeOperation.None -> {}
        is LauncherUpgradeOperation.Upgrade -> {
            UpgradeDialog(
                data = operation.data,
                onDismissRequest = {
                    onChanged(LauncherUpgradeOperation.None)
                },
                onFilesClick = {
                    onChanged(LauncherUpgradeOperation.SelectApk(operation.data))
                },
                onIgnored = {
                    onIgnoredClick(operation.data.code)
                },
                onLinkClick = onLinkClick,
                onCloudDriveClick = { cloudDrive ->
                    onChanged(LauncherUpgradeOperation.OpenCloudDrive(cloudDrive))
                }
            )
        }
        is LauncherUpgradeOperation.SelectApk -> {
            UpgradeFilesDialog(
                data = operation.data,
                onDismissRequest = {
                    onChanged(LauncherUpgradeOperation.None)
                },
                onFileSelected = { file ->
                    onDownloadFile(file)
                }
            )
        }
        is LauncherUpgradeOperation.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(text = stringResource(R.string.upgrade_download_in_app))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (operation.verifying) {
                                stringResource(R.string.upgrade_verifying_apk)
                            } else {
                                stringResource(R.string.upgrade_downloading_file, operation.file.fileName)
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (operation.verifying || operation.totalBytes <= 0L) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            val progress = (operation.downloadedBytes.toFloat() / operation.totalBytes.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${formatFileSize(operation.downloadedBytes)} / ${formatFileSize(operation.totalBytes)} (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { onLinkClick(operation.file.uri) }) {
                        Text(text = stringResource(R.string.upgrade_open_in_browser))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancelDownload) {
                        Text(text = stringResource(R.string.generic_cancel))
                    }
                }
            )
        }
        is LauncherUpgradeOperation.InstallReady -> {
            val needsInstallPerm = remember(operation) {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()
            }
            AlertDialog(
                onDismissRequest = { onChanged(LauncherUpgradeOperation.None) },
                title = {
                    Text(
                        text = if (needsInstallPerm) {
                            stringResource(R.string.upgrade_install_permission_title)
                        } else {
                            operation.file.fileName
                        }
                    )
                },
                text = {
                    Text(
                        text = if (needsInstallPerm) {
                            stringResource(R.string.upgrade_install_permission_message)
                        } else {
                            "${operation.file.fileName} (${formatFileSize(operation.apkFile.length())}) verified and ready to install."
                        }
                    )
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (needsInstallPerm) {
                            FilledTonalButton(onClick = onOpenInstallPermission) {
                                Text(text = stringResource(R.string.upgrade_grant_install_permission))
                            }
                        }
                        Button(onClick = {
                            onInstallApk(operation.apkFile)
                            if (!needsInstallPerm) {
                                onChanged(LauncherUpgradeOperation.None)
                            }
                        }) {
                            Text(text = stringResource(R.string.upgrade_install_now))
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onChanged(LauncherUpgradeOperation.None) }) {
                        Text(text = stringResource(R.string.generic_close))
                    }
                }
            )
        }
        is LauncherUpgradeOperation.DownloadError -> {
            AlertDialog(
                onDismissRequest = { onChanged(LauncherUpgradeOperation.None) },
                title = {
                    Text(text = stringResource(R.string.generic_warning))
                },
                text = {
                    Text(text = stringResource(R.string.upgrade_download_failed, operation.message))
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            onLinkClick(operation.file.uri)
                            onChanged(LauncherUpgradeOperation.None)
                        }) {
                            Text(text = stringResource(R.string.upgrade_open_in_browser))
                        }
                        Button(onClick = { onDownloadFile(operation.file) }) {
                            Text(text = stringResource(R.string.generic_refresh))
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onChanged(LauncherUpgradeOperation.None) }) {
                        Text(text = stringResource(R.string.generic_close))
                    }
                }
            )
        }
        is LauncherUpgradeOperation.OpenCloudDrive -> {
            val current by remember(operation) {
                mutableStateOf<RemoteData.CloudDrive.Link?>(null)
            }
            SimpleListDialog(
                title = stringResource(R.string.upgrade_cloud_drive),
                items = operation.cloudDrive.links,
                onItemSelected = { link ->
                    onLinkClick(link.link)
                },
                onDismissRequest = {
                    onChanged(LauncherUpgradeOperation.None)
                },
                current = current,
                itemLayout = { item, isCurrent, onClick ->
                    CloudDriveLayout(
                        link = item,
                        selected = isCurrent,
                        onClick = onClick
                    )
                },
                showConfirm = true,
                confirmText = {
                    MarqueeText(text = stringResource(R.string.generic_confirm))
                }
            )
        }
    }
}


@Composable
private fun CloudDriveLayout(
    link: RemoteData.CloudDrive.Link,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .clip(shape = MaterialTheme.shapes.large)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            enabled = enabled
        )
        Column(
            modifier = Modifier.alpha(if (enabled) 1.0f else DisabledAlpha),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            //网盘名称
            MarqueeText(
                modifier = Modifier.fillMaxWidth(),
                text = link.name,
                style = MaterialTheme.typography.labelMedium
            )
            //网盘链接
            MarqueeText(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(0.7f),
                text = link.link,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}