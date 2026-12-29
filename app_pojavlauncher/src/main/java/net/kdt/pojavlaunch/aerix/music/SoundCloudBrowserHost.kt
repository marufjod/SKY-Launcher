package net.kdt.pojavlaunch.aerix.music

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.sky.SkyBrandConfig

private enum class MusicProvider(val label: String) {
    YT_MUSIC("YT Music"),
    YOUTUBE("YouTube"),
    SOUNDCLOUD("SoundCloud")
}

/**
 * Single persistent WebView kept mounted while navigating across launcher pages and in-game menu.
 * Defaults to the official YouTube Music mobile web player (with YouTube & SoundCloud tabs),
 * keeping playback inside the official web player without unofficial APIs or stream scraping.
 */
@SuppressLint("SetJavaScriptEnabled")
private class SkyMusicWebSession(context: Context) {
    val container = FrameLayout(context).apply { setBackgroundColor(AndroidColor.BLACK) }
    private var browser: WebView? = null
    private var loadedProvider: MusicProvider? = null

    private fun webView(): WebView {
        browser?.let { return it }
        val created = WebView(container.context).apply {
            setBackgroundColor(AndroidColor.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            }
            CookieManager.getInstance().setAcceptCookie(true)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val scheme = request.url.scheme?.lowercase()
                    // Keep playback inside the embedded web player; block external intent:// hijacks.
                    return scheme != "https" && scheme != "http"
                }
            }
        }
        browser = created
        container.addView(
            created,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        return created
    }

    private fun homeUrlFor(provider: MusicProvider): String = when (provider) {
        MusicProvider.YT_MUSIC -> SkyBrandConfig.current.effectiveYoutubeHomeUrl
        MusicProvider.YOUTUBE -> "https://m.youtube.com/"
        MusicProvider.SOUNDCLOUD -> "https://m.soundcloud.com/"
    }

    fun openIfNeeded(provider: MusicProvider) {
        if (loadedProvider == provider) return
        loadedProvider = provider
        webView().loadUrl(homeUrlFor(provider))
    }

    fun switchProvider(provider: MusicProvider) {
        if (loadedProvider == provider && browser != null) return
        loadedProvider = provider
        webView().loadUrl(homeUrlFor(provider))
    }

    fun search(provider: MusicProvider, query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            home(provider)
            return
        }
        loadedProvider = provider
        val target = when (provider) {
            MusicProvider.YT_MUSIC -> Uri.parse("https://music.youtube.com/search")
                .buildUpon()
                .appendQueryParameter("q", clean)
                .build()
            MusicProvider.YOUTUBE -> Uri.parse("https://m.youtube.com/results")
                .buildUpon()
                .appendQueryParameter("search_query", clean)
                .build()
            MusicProvider.SOUNDCLOUD -> Uri.parse("https://m.soundcloud.com/search/sounds")
                .buildUpon()
                .appendQueryParameter("q", clean)
                .build()
        }
        webView().loadUrl(target.toString())
    }

    fun home(provider: MusicProvider) {
        loadedProvider = provider
        webView().loadUrl(homeUrlFor(provider))
    }

    fun back(provider: MusicProvider) {
        val view = webView()
        if (view.canGoBack()) view.goBack() else home(provider)
    }

    fun pause() {
        browser?.evaluateJavascript(
            "(function(){document.querySelectorAll('audio,video').forEach(function(m){m.pause();});return true;})()",
            null
        )
    }

    fun destroy() {
        container.removeAllViews()
        browser?.let { view ->
            view.stopLoading()
            view.loadUrl("about:blank")
            view.removeAllViews()
            view.destroy()
        }
        browser = null
        loadedProvider = null
    }
}

@Composable
fun SoundCloudBrowserHost(
    activity: Context,
    visible: Boolean,
    onOpenLocalMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = AerixThemeManager.currentAccent()
    val session = remember(activity) { SkyMusicWebSession(activity) }
    var query by rememberSaveable { mutableStateOf("") }
    var providerName by rememberSaveable { mutableStateOf(MusicProvider.YT_MUSIC.name) }
    val provider = remember(providerName) {
        runCatching { MusicProvider.valueOf(providerName) }.getOrDefault(MusicProvider.YT_MUSIC)
    }

    DisposableEffect(session) {
        onDispose { session.destroy() }
    }
    LaunchedEffect(visible, provider) {
        if (visible) session.openIfNeeded(provider)
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { session.container },
            modifier = Modifier.fillMaxSize()
        )

        if (visible) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(AerixSurface.canvas.copy(alpha = 0.96f))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicProvider.values().forEach { item ->
                        val active = item == provider
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) accent else AerixSurface.panel,
                            onClick = {
                                providerName = item.name
                                session.switchProvider(item)
                            }
                        ) {
                            Text(
                                text = item.label,
                                color = if (active) AerixSurface.onAccent else AerixSurface.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AerixSurface.panel,
                        onClick = onOpenLocalMusic
                    ) {
                        Text(
                            text = "My Music",
                            color = AerixSurface.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it.take(120) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = AerixSurface.borderSoft,
                            cursorColor = accent
                        ),
                        label = { Text("Search ${provider.label}") },
                        placeholder = { Text("Song, artist, Bangla, Hindi, phonk…") }
                    )
                    Button(
                        onClick = { session.search(provider, query) },
                        enabled = query.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = AerixSurface.onAccent
                        )
                    ) {
                        Text("Search", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { session.back(provider) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("Back", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                    Button(
                        onClick = { session.home(provider) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("Home", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                    Button(
                        onClick = { session.pause() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AerixSurface.panel)
                    ) { Text("Pause audio", color = AerixSurface.textPrimary, fontSize = 10.sp) }
                }
            }
        }
    }
}
