/*
 * Flint Launcher
 * In-App Skins Browser powered by The Skindex (https://www.minecraftskins.com/)
 */

package com.movtery.zalithlauncher.ui.screens.content.download

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.TitledNavKey
import com.movtery.zalithlauncher.ui.theme.flintPalette
import com.movtery.zalithlauncher.viewmodel.EventViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val SKINDEX_HOME_URL = "https://www.minecraftskins.com/"

private data class SkindexCategory(
    val label: String,
    val url: String
)

private val SKINDEX_CATEGORIES = listOf(
    SkindexCategory("Top", "https://www.minecraftskins.com/"),
    SkindexCategory("Latest", "https://www.minecraftskins.com/latest/"),
    SkindexCategory("Christmas", "https://www.minecraftskins.com/search/skin/christmas/1/"),
    SkindexCategory("Boy", "https://www.minecraftskins.com/search/skin/boy/1/"),
    SkindexCategory("Girl", "https://www.minecraftskins.com/search/skin/girl/1/"),
    SkindexCategory("Anime", "https://www.minecraftskins.com/search/skin/anime/1/")
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DownloadSkinsScreen(
    mainScreenKey: TitledNavKey?,
    downloadScreenKey: TitledNavKey?,
    eventViewModel: EventViewModel
) {
    BaseScreen(
        levels1 = listOf(
            Pair(NormalNavKey.DownloadSkins::class.java, mainScreenKey),
            Pair(NormalNavKey.DownloadSkins::class.java, downloadScreenKey)
        ),
        Triple(NormalNavKey.DownloadSkins, downloadScreenKey, false)
    ) {
        val context = LocalContext.current
        val palette = flintPalette()
        val scope = rememberCoroutineScope()
        val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()

        var searchQuery by remember { mutableStateOf("") }
        var isLoading by remember { mutableStateOf(true) }
        var canGoBack by remember { mutableStateOf(false) }
        var canGoForward by remember { mutableStateOf(false) }
        var currentUrl by remember { mutableStateOf(SKINDEX_HOME_URL) }
        var lastDownloadedSkin by remember { mutableStateOf<File?>(null) }
        var isDownloading by remember { mutableStateOf(false) }
        val webViewRef = remember { mutableStateOf<WebView?>(null) }

        fun loadSearch(rawQuery: String) {
            val q = rawQuery.trim()
            val targetUrl = if (q.isEmpty()) {
                SKINDEX_HOME_URL
            } else {
                "https://www.minecraftskins.com/search/skin/${Uri.encode(q)}/1/"
            }
            currentUrl = targetUrl
            webViewRef.value?.loadUrl(targetUrl)
        }

        fun downloadSkinFile(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
            if (isDownloading) return
            isDownloading = true
            val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            scope.launch {
                val savedFile = withContext(Dispatchers.IO) {
                    runCatching {
                        val skinsDir = File(PathManager.DIR_FILES_EXTERNAL, "skins").apply { mkdirs() }
                        val guessed = URLUtil.guessFileName(url, contentDisposition, mimeType ?: "image/png")
                            .let { name -> if (name.endsWith(".png", ignoreCase = true)) name else "$name.png" }
                            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                        val outFile = File(skinsDir, guessed)
                        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                            instanceFollowRedirects = true
                            connectTimeout = 15000
                            readTimeout = 20000
                            if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                            if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
                            setRequestProperty("Referer", SKINDEX_HOME_URL)
                        }
                        try {
                            if (conn.responseCode in 200..299) {
                                conn.inputStream.use { input ->
                                    outFile.outputStream().use { output -> input.copyTo(output) }
                                }
                                outFile
                            } else {
                                null
                            }
                        } finally {
                            conn.disconnect()
                        }
                    }.getOrNull()
                }
                isDownloading = false
                if (savedFile != null && savedFile.length() > 0L) {
                    lastDownloadedSkin = savedFile
                    Toast.makeText(context, "Skin saved: ${savedFile.name}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        context,
                        "Could not download skin directly. Try opening in browser.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Toolbar: Search + Navigation
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { webViewRef.value?.goBack() },
                        enabled = canGoBack,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "Back",
                            tint = if (canGoBack) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { webViewRef.value?.goForward() },
                        enabled = canGoForward,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_keyboard_arrow_right),
                            contentDescription = "Forward",
                            tint = if (canGoForward) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { webViewRef.value?.reload() },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = "Reload",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Search box
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.cardSubtleBg)
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search skins on The Skindex...",
                                fontSize = 11.5.sp,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.textPrimary, fontSize = 11.5.sp),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { loadSearch(searchQuery) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent,
                        modifier = Modifier
                            .height(32.dp)
                            .clickable { loadSearch(searchQuery) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Search",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = { eventViewModel.sendEvent(EventViewModel.Event.OpenLink(currentUrl)) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_link),
                            contentDescription = "Open in Browser",
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Quick Category Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SKINDEX_CATEGORIES.forEach { cat ->
                    val selected = currentUrl.equals(cat.url, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) palette.accent else palette.cardBg,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                        modifier = Modifier.clickable {
                            currentUrl = cat.url
                            webViewRef.value?.loadUrl(cat.url)
                        }
                    ) {
                        Text(
                            text = cat.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Embedded Skindex Browser
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                }
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        url?.let { currentUrl = it }
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        url?.let { currentUrl = it }
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val reqUrl = request?.url?.toString() ?: return false
                                        if (reqUrl.contains("/skin/download/") || reqUrl.endsWith(".png", ignoreCase = true)) {
                                            downloadSkinFile(reqUrl, settings.userAgentString, null, "image/png")
                                            return true
                                        }
                                        return false
                                    }
                                }
                                setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                                    downloadSkinFile(url, userAgent, contentDisposition, mimeType)
                                }
                                loadUrl(SKINDEX_HOME_URL)
                                webViewRef.value = this
                            }
                        }
                    )

                    if (isLoading || isDownloading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(),
                            color = palette.accent
                        )
                    }

                    // Bottom bar after downloading a skin
                    lastDownloadedSkin?.let { skinFile ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(8.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardBg,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Skin Saved",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = skinFile.name,
                                        fontSize = 9.5.sp,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                if (account != null) {
                                    Button(
                                        onClick = {
                                            val currentAcc = account ?: return@Button
                                            scope.launch {
                                                val ok = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        val target = currentAcc.getSkinFile()
                                                        target.parentFile?.mkdirs()
                                                        skinFile.copyTo(target, overwrite = true)
                                                        true
                                                    }.getOrDefault(false)
                                                }
                                                if (ok) {
                                                    AccountsManager.refreshWardrobe()
                                                    Toast.makeText(
                                                        context,
                                                        "Skin applied to ${currentAcc.username}!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "Failed to apply skin.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "Apply",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = "Close",
                                    fontSize = 10.5.sp,
                                    color = palette.textMuted,
                                    modifier = Modifier
                                        .clickable { lastDownloadedSkin = null }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                webViewRef.value?.destroy()
                webViewRef.value = null
            }
        }
    }
}
