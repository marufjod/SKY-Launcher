package net.kdt.pojavlaunch.sky

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import net.kdt.pojavlaunch.Tools
import net.kdt.pojavlaunch.aerix.bridge.AerixColorTheme
import net.kdt.pojavlaunch.aerix.bridge.AerixPreferences
import net.kdt.pojavlaunch.aerix.discord.AerixDiscordPresence
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

@Immutable
data class SkyRemoteSkin(
    val id: String,
    val name: String,
    val modelType: String = "Classic",
    val isSlim: Boolean = false,
    val avatarUrl: String = "",
    val skinUrl: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("modelType", modelType)
        .put("isSlim", isSlim)
        .put("avatarUrl", avatarUrl)
        .put("skinUrl", skinUrl)
}

@Immutable
data class SkyRemoteWallpaper(
    val id: String,
    val title: String,
    val subtitle: String = "SKY Launcher",
    val imageUrl: String,
    val accentHex: String = "#15dbed"
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("subtitle", subtitle)
        .put("imageUrl", imageUrl)
        .put("accentHex", accentHex)
}

@Immutable
data class SkyRemoteClient(
    val id: String,
    val name: String,
    val description: String = "",
    val mcVersion: String = "",
    val loader: String = "Fabric",
    val iconUrl: String = "",
    val downloadUrl: String = "",
    val enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("description", description)
        .put("mcVersion", mcVersion)
        .put("loader", loader)
        .put("iconUrl", iconUrl)
        .put("downloadUrl", downloadUrl)
        .put("enabled", enabled)
}

@Immutable
data class SkyPinnedServer(
    val name: String,
    val address: String,
    val pinned: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject()
        .put("name", name)
        .put("address", address)
        .put("pinned", pinned)
}

@Immutable
data class SkyWardrobeItem(
    val id: String,
    val name: String,
    val category: String = "dress",
    val description: String = "",
    val iconUrl: String = "",
    val textureUrl: String = "",
    val crackedOnly: Boolean = false,
    val comingSoon: Boolean = false,
    val enabled: Boolean = true,
    val isSlim: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("category", category)
        .put("description", description)
        .put("iconUrl", iconUrl)
        .put("textureUrl", textureUrl)
        .put("crackedOnly", crackedOnly)
        .put("comingSoon", comingSoon)
        .put("enabled", enabled)
        .put("isSlim", isSlim)
}

/**
 * Single source of truth for SKY LAUNCHER configuration, remotely controlled by your PHP website
 * Admin Panel (`web_admin/api.php`).
 *
 * Load precedence:
 * 1. Cached JSON synced from [remoteConfigUrl].
 * 2. Bundled `app_pojavlauncher/src/main/assets/sky_config.json`.
 */
@Immutable
data class SkyConfigData(
    val launcherName: String = DEFAULT_LAUNCHER_NAME,
    val shortName: String = "SKY",
    val clientName: String = "SKY Client",
    val tagline: String = "Minecraft: Java Edition on Android",
    val ownerName: String = "SKY LAUNCHER Team",
    val ownerRole: String = "Developer / Owner",
    val ownerUrl: String = "",
    val coOwnerName: String = "",
    val coOwnerRole: String = "Co-owner",
    val coOwnerUrl: String = "",
    val primaryAccentHex: String = DEFAULT_ACCENT_HEX,
    val secondaryAccentHex: String = DEFAULT_SECONDARY_HEX,
    val onAccentHex: String = DEFAULT_ON_ACCENT_HEX,
    val websiteUrl: String = "",
    val appLogoUrl: String = "",
    val websiteLogoUrl: String = "",
    val websiteFaviconUrl: String = "",
    val websiteHeroImageUrl: String = "",
    val discordInviteUrl: String = "",
    val githubRepo: String = "marufjod/SKY-Launcher",
    val modpacksCatalogUrl: String = "",
    val modpacksBaseUrl: String = "",
    val defaultServerName: String = "",
    val defaultServerAddress: String = "",
    val discordEnabled: Boolean = true,
    val discordAppId: String = DEFAULT_DISCORD_APP_ID,
    val discordUseCustomIdInGame: Boolean = true,
    val discordLargeImage: String = DEFAULT_DISCORD_LOGO_URL,
    val discordSmallImage: String = "",
    val discordLargeText: String = DEFAULT_LAUNCHER_NAME,
    val discordLauncherDetails: String = "In the launcher",
    val discordButton1Label: String = DEFAULT_LAUNCHER_NAME,
    val discordButton1Url: String = "",
    val discordButton2Label: String = "Join Discord",
    val discordButton2Url: String = "",
    val discordClickableLinks: Boolean = true,
    val announcementEnabled: Boolean = false,
    val announcementText: String = "",
    val announcementUrl: String = "",
    val launchVoiceEnabled: Boolean = false,
    val loadingStyle: String = "glow_pulse",
    val loadingTitle: String = DEFAULT_LAUNCHER_NAME,
    val loadingSubtitle: String = "Minecraft: Java Edition on Android",
    val loadingBgHex: String = "#000000",
    val loadingAccentHex: String = DEFAULT_ACCENT_HEX,
    val loadingDurationMs: Int = 1650,
    val loadingMediaUrl: String = "",
    val youtubeHomeUrl: String = DEFAULT_YOUTUBE_HOME_URL,
    val latestVersion: String = "1.0.0",
    val updateDownloadUrl: String = "",
    val updateNotes: String = "",
    val hiddenSkinIds: List<String> = emptyList(),
    val skins: List<SkyRemoteSkin> = emptyList(),
    val hiddenWallpaperIds: List<String> = emptyList(),
    val wallpapers: List<SkyRemoteWallpaper> = emptyList(),
    val clients: List<SkyRemoteClient> = emptyList(),
    val pinnedServers: List<SkyPinnedServer> = emptyList(),
    val wardrobeComingSoon: Boolean = true,
    val wardrobeItems: List<SkyWardrobeItem> = emptyList(),
    val remoteConfigUrl: String = ""
) {
    val primaryAccentColor: Color
        get() = SkyBrandConfig.parseHexColor(primaryAccentHex, Color(0xFF15DBED))

    val secondaryAccentColor: Color
        get() = SkyBrandConfig.parseHexColor(secondaryAccentHex, Color(0xFF7DEEFF))

    val onAccentColor: Color
        get() = SkyBrandConfig.parseHexColor(
            onAccentHex,
            if (primaryAccentColor.luminance() > 0.45f) Color(0xFF031F24) else Color.White
        )

    val sanitizedDiscordAppId: String
        get() = discordAppId.trim().filter { it.isDigit() }

    val sanitizedGithubRepo: String
        get() {
            val cleaned = githubRepo.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .trim('/')
            return if (GITHUB_REPO_REGEX.matches(cleaned)) cleaned else ""
        }

    val effectiveYoutubeHomeUrl: String
        get() {
            val cleaned = youtubeHomeUrl.trim()
            return if (SkyBrandConfig.isSafeHttpUrl(cleaned)) cleaned else DEFAULT_YOUTUBE_HOME_URL
        }

    fun isSkinHidden(vararg keys: String): Boolean {
        if (hiddenSkinIds.isEmpty()) return false
        val normalized = hiddenSkinIds.mapNotNull { normalizeSkinKey(it) }.toSet()
        return keys.any { key ->
            val k = normalizeSkinKey(key)
            k != null && k in normalized
        }
    }

    fun isWallpaperHidden(id: String): Boolean {
        if (hiddenWallpaperIds.isEmpty()) return false
        val target = id.trim().lowercase()
        return hiddenWallpaperIds.any { it.trim().lowercase() == target }
    }

    fun effectivePinnedServers(): List<SkyPinnedServer> {
        val explicit = pinnedServers.filter { it.pinned && it.address.isNotBlank() }
        if (explicit.isNotEmpty()) return explicit
        val fallbackAddr = defaultServerAddress.trim()
        if (fallbackAddr.isNotEmpty()) {
            return listOf(
                SkyPinnedServer(
                    name = defaultServerName.trim().ifBlank { fallbackAddr },
                    address = fallbackAddr,
                    pinned = true
                )
            )
        }
        return emptyList()
    }

    fun toJson(): JSONObject = JSONObject()
        .put("launcherName", launcherName)
        .put("shortName", shortName)
        .put("clientName", clientName)
        .put("tagline", tagline)
        .put("ownerName", ownerName)
        .put("ownerRole", ownerRole)
        .put("ownerUrl", ownerUrl)
        .put("coOwnerName", coOwnerName)
        .put("coOwnerRole", coOwnerRole)
        .put("coOwnerUrl", coOwnerUrl)
        .put("primaryAccentHex", normalizeHex(primaryAccentHex, DEFAULT_ACCENT_HEX))
        .put("secondaryAccentHex", normalizeHex(secondaryAccentHex, DEFAULT_SECONDARY_HEX))
        .put("onAccentHex", normalizeHex(onAccentHex, DEFAULT_ON_ACCENT_HEX))
        .put("websiteUrl", websiteUrl)
        .put("appLogoUrl", appLogoUrl)
        .put("websiteLogoUrl", websiteLogoUrl)
        .put("websiteFaviconUrl", websiteFaviconUrl)
        .put("websiteHeroImageUrl", websiteHeroImageUrl)
        .put("discordInviteUrl", discordInviteUrl)
        .put("githubRepo", sanitizedGithubRepo)
        .put("modpacksCatalogUrl", modpacksCatalogUrl)
        .put("modpacksBaseUrl", modpacksBaseUrl)
        .put("defaultServerName", defaultServerName)
        .put("defaultServerAddress", defaultServerAddress)
        .put("discordEnabled", discordEnabled)
        .put("discordAppId", sanitizedDiscordAppId)
        .put("discordUseCustomIdInGame", discordUseCustomIdInGame)
        .put("discordLargeImage", discordLargeImage)
        .put("discordSmallImage", discordSmallImage)
        .put("discordLargeText", discordLargeText)
        .put("discordLauncherDetails", discordLauncherDetails)
        .put("discordButton1Label", discordButton1Label)
        .put("discordButton1Url", discordButton1Url)
        .put("discordButton2Label", discordButton2Label)
        .put("discordButton2Url", discordButton2Url)
        .put("discordClickableLinks", discordClickableLinks)
        .put("announcementEnabled", announcementEnabled)
        .put("announcementText", announcementText)
        .put("announcementUrl", announcementUrl)
        .put("launchVoiceEnabled", launchVoiceEnabled)
        .put("loadingStyle", loadingStyle)
        .put("loadingTitle", loadingTitle)
        .put("loadingSubtitle", loadingSubtitle)
        .put("loadingBgHex", normalizeHex(loadingBgHex, "#000000"))
        .put("loadingAccentHex", normalizeHex(loadingAccentHex, DEFAULT_ACCENT_HEX))
        .put("loadingDurationMs", loadingDurationMs)
        .put("loadingMediaUrl", loadingMediaUrl)
        .put("youtubeHomeUrl", effectiveYoutubeHomeUrl)
        .put("latestVersion", latestVersion)
        .put("updateDownloadUrl", updateDownloadUrl)
        .put("updateNotes", updateNotes)
        .put("hiddenSkinIds", JSONArray(hiddenSkinIds))
        .put("skins", JSONArray().apply { skins.forEach { put(it.toJson()) } })
        .put("hiddenWallpaperIds", JSONArray(hiddenWallpaperIds))
        .put("wallpapers", JSONArray().apply { wallpapers.forEach { put(it.toJson()) } })
        .put("clients", JSONArray().apply { clients.forEach { put(it.toJson()) } })
        .put("pinnedServers", JSONArray().apply { pinnedServers.forEach { put(it.toJson()) } })
        .put("wardrobeComingSoon", wardrobeComingSoon)
        .put("wardrobeItems", JSONArray().apply { wardrobeItems.forEach { put(it.toJson()) } })
        .put("remoteConfigUrl", remoteConfigUrl)

    companion object {
        const val DEFAULT_LAUNCHER_NAME = "SKY LAUNCHER"
        const val DEFAULT_ACCENT_HEX = "#15dbed"
        const val DEFAULT_SECONDARY_HEX = "#7DEEFF"
        const val DEFAULT_ON_ACCENT_HEX = "#031F24"
        const val DEFAULT_DISCORD_APP_ID = "1587471556597121157"
        const val DEFAULT_DISCORD_LOGO_URL =
            "https://raw.githubusercontent.com/marufjod/SKY-Launcher/main/app_pojavlauncher/src/main/res/drawable-nodpi/sky_app_logo.png"
        const val DEFAULT_YOUTUBE_HOME_URL = "https://music.youtube.com"

        private val GITHUB_REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

        fun normalizeSkinKey(raw: String?): String? {
            val cleaned = raw?.trim()?.lowercase()
                ?.replace(' ', '_')
                ?.replace('-', '_')
                ?.takeIf { it.isNotEmpty() }
            return cleaned
        }

        fun normalizeHex(raw: String, fallback: String): String {
            val cleaned = raw.trim().removePrefix("#")
            return when {
                cleaned.matches(Regex("^[0-9a-fA-F]{6}$")) -> "#${cleaned.lowercase()}"
                cleaned.matches(Regex("^[0-9a-fA-F]{8}$")) -> "#${cleaned.substring(2).lowercase()}"
                else -> fallback
            }
        }
    }
}

object SkyBrandConfig {
    private const val TAG = "SkyBrandConfig"
    private const val ASSET_FILE = "sky_config.json"
    private const val PREFS_NAME = "sky_remote_config"
    private const val KEY_REMOTE_JSON = "remote_json"
    private const val KEY_REMOTE_URL = "remote_url_override"
    private const val KEY_BUNDLED_URL_SNAPSHOT = "bundled_url_snapshot"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"
    private const val KEY_LAST_SYNCED_ACCENT = "last_synced_accent"
    private const val KEY_LOADING_MEDIA_URL = "loading_media_url"
    private const val KEY_LOADING_MEDIA_FILE = "loading_media_file"
    private const val KEY_APP_LOGO_URL = "app_logo_url"
    private const val KEY_APP_LOGO_FILE = "app_logo_file"
    private const val FALLBACK_POINTER_URL =
        "https://raw.githubusercontent.com/marufjod/SKY-Launcher/main/app_pojavlauncher/src/main/assets/sky_config.json"
    private const val CACHE_DIR_NAME = "sky_cache"
    private const val AUTO_SYNC_INTERVAL_MS = 45L * 1000L
    private const val MAX_REMOTE_BYTES = 256 * 1024
    private const val MAX_MEDIA_BYTES = 15 * 1024 * 1024
    private const val MAX_ICON_BYTES = 8 * 1024 * 1024

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var initialized = false

    @Volatile
    private var baseConfig = SkyConfigData()

    var current by mutableStateOf(SkyConfigData())
        private set

    var configRevision by mutableIntStateOf(0)
        private set

    var syncingRemote by mutableStateOf(false)
        private set

    var lastRemoteSyncStatus by mutableStateOf("")
        private set

    var cachedAppLogoBitmap by mutableStateOf<Bitmap?>(null)
        private set

    @Volatile
    private var cachedAppLogoUrl: String = ""

    @JvmStatic
    fun init(context: Context?) {
        val app = context?.applicationContext ?: return
        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        synchronized(this) {
            baseConfig = loadBundledConfig(app)
            var merged = baseConfig
            prefs.getString(KEY_REMOTE_JSON, null)?.let { raw ->
                runCatching { merged = mergeJson(merged, JSONObject(raw)) }
            }
            val prevBundledUrl = prefs.getString(KEY_BUNDLED_URL_SNAPSHOT, null).orEmpty()
            val savedOverrideUrl = prefs.getString(KEY_REMOTE_URL, null).orEmpty().trim()
            val effectiveUrl = when {
                baseConfig.remoteConfigUrl.isNotBlank() && baseConfig.remoteConfigUrl != prevBundledUrl -> {
                    prefs.edit()
                        .putString(KEY_BUNDLED_URL_SNAPSHOT, baseConfig.remoteConfigUrl)
                        .putString(KEY_REMOTE_URL, baseConfig.remoteConfigUrl)
                        .apply()
                    baseConfig.remoteConfigUrl
                }
                isSafeHttpUrl(savedOverrideUrl) -> savedOverrideUrl
                else -> baseConfig.remoteConfigUrl
            }
            merged = merged.copy(remoteConfigUrl = effectiveUrl)
            applyInMemory(merged)
            preloadCachedAppLogo(app, prefs, merged.appLogoUrl)
            initialized = true
        }
        maybeAutoSyncRemote(app, prefs)
    }

    @JvmStatic
    fun ensureInitialized(context: Context?) {
        if (!initialized && context != null) {
            init(context)
        }
    }

    @JvmStatic
    fun syncIfStale(context: Context?) {
        val app = context?.applicationContext ?: return
        ensureInitialized(app)
        val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        maybeAutoSyncRemote(app, prefs)
    }

    fun builtInDefaults(): SkyConfigData = baseConfig

    fun isSafeHttpUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    fun parseHexColor(hex: String, fallback: Color): Color {
        val cleaned = hex.trim().removePrefix("#")
        return runCatching {
            when (cleaned.length) {
                6 -> Color((0xFF000000L or cleaned.toLong(16)).toInt())
                8 -> Color(cleaned.toLong(16).toInt())
                else -> fallback
            }
        }.getOrDefault(fallback)
    }

    fun autoOnAccentHex(primaryHex: String): String {
        val c = parseHexColor(primaryHex, Color(0xFF15DBED))
        return if (c.luminance() > 0.45f) "#031f24" else "#ffffff"
    }

    fun cachedLoadingMediaFile(context: Context): File? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedUrl = prefs.getString(KEY_LOADING_MEDIA_URL, null).orEmpty()
        val desiredUrl = current.loadingMediaUrl.trim()
        if (desiredUrl.isEmpty() || storedUrl != desiredUrl) return null
        val path = prefs.getString(KEY_LOADING_MEDIA_FILE, null) ?: return null
        val file = File(path)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    fun cachedAppLogoFile(context: Context): File? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedUrl = prefs.getString(KEY_APP_LOGO_URL, null).orEmpty()
        val desiredUrl = current.appLogoUrl.trim()
        if (desiredUrl.isEmpty() || storedUrl != desiredUrl) return null
        val path = prefs.getString(KEY_APP_LOGO_FILE, null) ?: return null
        val file = File(path)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    @JvmStatic
    fun loadCachedAppLogoBitmap(context: Context, maxPx: Int = 512): Bitmap? {
        val desiredUrl = current.appLogoUrl.trim()
        if (!isSafeHttpUrl(desiredUrl)) return null
        val mem = cachedAppLogoBitmap
        if (mem != null && !mem.isRecycled && cachedAppLogoUrl == desiredUrl) return mem
        val file = cachedAppLogoFile(context) ?: return null
        return decodeSampledBitmap(file, maxPx)?.also { bmp ->
            cachedAppLogoUrl = desiredUrl
            cachedAppLogoBitmap = bmp
        }
    }

    private fun preloadCachedAppLogo(app: Context, prefs: SharedPreferences, rawUrl: String) {
        val url = rawUrl.trim()
        if (!isSafeHttpUrl(url)) {
            cachedAppLogoUrl = ""
            cachedAppLogoBitmap = null
            return
        }
        val storedUrl = prefs.getString(KEY_APP_LOGO_URL, null).orEmpty()
        val path = prefs.getString(KEY_APP_LOGO_FILE, null)
        if (storedUrl == url && path != null) {
            val file = File(path)
            if (file.isFile && file.length() > 0L) {
                decodeSampledBitmap(file, 512)?.let { bmp ->
                    cachedAppLogoUrl = url
                    cachedAppLogoBitmap = bmp
                }
            }
        }
    }

    private fun cacheAppLogoIfNeeded(app: Context, prefs: SharedPreferences, rawUrl: String): Bitmap? {
        val url = rawUrl.trim()
        val cacheDir = File(app.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
        val prevUrl = prefs.getString(KEY_APP_LOGO_URL, null).orEmpty()
        val prevFilePath = prefs.getString(KEY_APP_LOGO_FILE, null)

        if (!isSafeHttpUrl(url)) {
            prevFilePath?.let { runCatching { File(it).delete() } }
            prefs.edit().remove(KEY_APP_LOGO_URL).remove(KEY_APP_LOGO_FILE).apply()
            return null
        }
        if (url == prevUrl && prevFilePath != null) {
            val existing = File(prevFilePath)
            if (existing.isFile && existing.length() > 0L) {
                return decodeSampledBitmap(existing, 512)
            }
        }
        val hash = sha256(url).take(12)
        val target = File(cacheDir, "app_logo_$hash.bin")
        val tmp = File(cacheDir, "${target.name}.tmp")
        val ok = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SKYLauncher/Media")
            }
            try {
                if (conn.responseCode != 200) return@runCatching false
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val n = input.read(buf)
                            if (n == -1) break
                            total += n
                            if (total > MAX_ICON_BYTES) error("App logo exceeds 8 MB")
                            out.write(buf, 0, n)
                        }
                    }
                }
                if (tmp.length() <= 0L) return@runCatching false
                if (target.exists()) target.delete()
                tmp.renameTo(target)
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
        if (ok) {
            if (prevFilePath != null && prevFilePath != target.absolutePath) {
                runCatching { File(prevFilePath).delete() }
            }
            prefs.edit()
                .putString(KEY_APP_LOGO_URL, url)
                .putString(KEY_APP_LOGO_FILE, target.absolutePath)
                .apply()
            return decodeSampledBitmap(target, 512)
        }
        tmp.delete()
        Log.w(TAG, "Failed to cache app logo from $url")
        return null
    }

    fun loadCachedBitmap(context: Context, url: String, cacheKey: String, maxPx: Int = 512): Bitmap? {
        val trimmed = url.trim()
        if (!isSafeHttpUrl(trimmed)) return null
        val dir = File(context.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
        val hash = sha256(trimmed).take(16)
        val safeKey = cacheKey.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
        val target = File(dir, "img_${safeKey}_$hash.bin")
        if (!target.isFile || target.length() <= 0L) {
            val tmp = File(dir, "${target.name}.tmp")
            val downloaded = runCatching {
                val conn = (URL(trimmed).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 12_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "SKYLauncher/Media")
                }
                try {
                    if (conn.responseCode != 200) return null
                    conn.inputStream.use { input ->
                        FileOutputStream(tmp).use { out ->
                            val buf = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val n = input.read(buf)
                                if (n == -1) break
                                total += n
                                if (total > MAX_ICON_BYTES) error("Image too large")
                                out.write(buf, 0, n)
                            }
                        }
                    }
                    tmp.length() > 0L && tmp.renameTo(target)
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
            if (!downloaded) {
                tmp.delete()
                return null
            }
        }
        return decodeSampledBitmap(target, maxPx)
    }

    fun decodeSampledBitmap(file: File, maxPx: Int = 1080): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxPx || bounds.outHeight / sample > maxPx) {
            sample *= 2
        }
        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }.getOrNull()

    fun syncRemoteConfig(
        context: Context,
        urlOverride: String? = null,
        allowFallback: Boolean = true,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        val app = context.applicationContext
        val targetUrl = (urlOverride ?: current.remoteConfigUrl).trim()
        if (!isSafeHttpUrl(targetUrl)) {
            val msg = "No remote API URL configured."
            mainHandler.post {
                lastRemoteSyncStatus = msg
                onComplete?.invoke(false, msg)
            }
            return
        }
        mainHandler.post {
            syncingRemote = true
            lastRemoteSyncStatus = "Syncing config..."
        }
        ioExecutor.execute {
            val result = runCatching {
                val sep = if (targetUrl.contains('?')) '&' else '?'
                val freshUrl = "$targetUrl${sep}_sky_t=${System.currentTimeMillis()}"
                val conn = (URL(freshUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "SKYLauncher/ConfigSync")
                }
                try {
                    val code = conn.responseCode
                    require(code == 200) { "HTTP $code from remote config" }
                    val bytes = conn.inputStream.use { input ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        while (out.size() <= MAX_REMOTE_BYTES) {
                            val n = input.read(buf)
                            if (n == -1) break
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    }
                    require(bytes.size <= MAX_REMOTE_BYTES) { "Remote config JSON exceeds 256 KB" }
                    val json = JSONObject(bytes.toString(Charsets.UTF_8))
                    val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val prevSyncedAccent = prefs.getString(KEY_LAST_SYNCED_ACCENT, null)
                    val hasRemoteAccent = json.has("primaryAccentHex") && !json.isNull("primaryAccentHex")
                    val advertisedUrl = json.optString("remoteConfigUrl").trim()
                    val nextRemoteUrl = if (isSafeHttpUrl(advertisedUrl) &&
                        advertisedUrl.startsWith("https://", ignoreCase = true)
                    ) advertisedUrl else targetUrl
                    val merged = mergeJson(baseConfig, json).copy(remoteConfigUrl = nextRemoteUrl)

                    val editor = prefs.edit()
                        .putString(KEY_REMOTE_JSON, json.toString())
                        .putString(KEY_REMOTE_URL, nextRemoteUrl)
                        .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
                    val shouldApplyAccent = hasRemoteAccent &&
                        !merged.primaryAccentHex.equals(prevSyncedAccent, ignoreCase = true)
                    if (hasRemoteAccent) {
                        editor.putString(KEY_LAST_SYNCED_ACCENT, merged.primaryAccentHex)
                    }
                    editor.apply()

                    cacheLoadingMediaIfNeeded(app, prefs, merged.loadingMediaUrl)
                    val freshLogoBmp = cacheAppLogoIfNeeded(app, prefs, merged.appLogoUrl)
                    Triple(merged, shouldApplyAccent, freshLogoBmp)
                } finally {
                    conn.disconnect()
                }
            }
            mainHandler.post {
                syncingRemote = false
                result.onSuccess { (merged, shouldApplyAccent, freshLogoBmp) ->
                    if (isSafeHttpUrl(merged.appLogoUrl)) {
                        if (freshLogoBmp != null) {
                            cachedAppLogoUrl = merged.appLogoUrl.trim()
                            cachedAppLogoBitmap = freshLogoBmp
                        }
                    } else {
                        cachedAppLogoUrl = ""
                        cachedAppLogoBitmap = null
                    }
                    applyInMemory(merged)
                    if (shouldApplyAccent) {
                        AerixPreferences.saveCustomColor(merged.primaryAccentColor.toArgb())
                        AerixPreferences.saveColorTheme(AerixColorTheme.CUSTOM)
                    }
                    AerixDiscordPresence.syncSettingsChanged(app)
                    val msg = "Synced live config successfully"
                    lastRemoteSyncStatus = msg
                    onComplete?.invoke(true, msg)
                }.onFailure { err ->
                    val msg = "Sync failed: ${err.message ?: "network error"}"
                    Log.w(TAG, msg)
                    lastRemoteSyncStatus = msg
                    if (allowFallback) {
                        tryFallbackPointer(app, targetUrl)
                    }
                    onComplete?.invoke(false, msg)
                }
            }
        }
    }

    private fun tryFallbackPointer(app: Context, failedUrl: String) {
        ioExecutor.execute {
            val nextUrl = runCatching {
                val sep = if (FALLBACK_POINTER_URL.contains('?')) '&' else '?'
                val conn = (URL("$FALLBACK_POINTER_URL${sep}_sky_t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    if (conn.responseCode != 200) return@runCatching ""
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    JSONObject(body).optString("remoteConfigUrl").trim()
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault("")
            if (nextUrl.startsWith("https://", ignoreCase = true) && !nextUrl.equals(failedUrl, ignoreCase = true)) {
                app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putString(KEY_REMOTE_URL, nextUrl)
                    .apply()
                syncRemoteConfig(app, urlOverride = nextUrl, allowFallback = false)
            }
        }
    }

    private fun cacheLoadingMediaIfNeeded(app: Context, prefs: SharedPreferences, rawUrl: String) {
        val url = rawUrl.trim()
        val cacheDir = File(app.filesDir, CACHE_DIR_NAME).apply { mkdirs() }
        val prevUrl = prefs.getString(KEY_LOADING_MEDIA_URL, null).orEmpty()
        val prevFilePath = prefs.getString(KEY_LOADING_MEDIA_FILE, null)

        if (!isSafeHttpUrl(url)) {
            prevFilePath?.let { runCatching { File(it).delete() } }
            prefs.edit().remove(KEY_LOADING_MEDIA_URL).remove(KEY_LOADING_MEDIA_FILE).apply()
            return
        }
        if (url == prevUrl && prevFilePath != null && File(prevFilePath).let { it.isFile && it.length() > 0L }) {
            return
        }
        val cleanPath = url.substringBefore('?').substringBefore('#').lowercase()
        val ext = when {
            cleanPath.endsWith(".mp4") -> "mp4"
            cleanPath.endsWith(".webm") -> "webm"
            cleanPath.endsWith(".gif") -> "gif"
            cleanPath.endsWith(".png") -> "png"
            cleanPath.endsWith(".webp") -> "webp"
            cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg") -> "jpg"
            else -> "bin"
        }
        val target = File(cacheDir, "loading_media.$ext")
        val tmp = File(cacheDir, "loading_media.$ext.tmp")
        val ok = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 25_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SKYLauncher/Media")
            }
            try {
                if (conn.responseCode != 200) return@runCatching false
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(16 * 1024)
                        var total = 0
                        while (true) {
                            val n = input.read(buf)
                            if (n == -1) break
                            total += n
                            if (total > MAX_MEDIA_BYTES) error("Loading media exceeds 15 MB")
                            out.write(buf, 0, n)
                        }
                    }
                }
                if (tmp.length() <= 0L) return@runCatching false
                if (target.exists()) target.delete()
                tmp.renameTo(target)
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
        if (ok) {
            if (prevFilePath != null && prevFilePath != target.absolutePath) {
                runCatching { File(prevFilePath).delete() }
            }
            prefs.edit()
                .putString(KEY_LOADING_MEDIA_URL, url)
                .putString(KEY_LOADING_MEDIA_FILE, target.absolutePath)
                .apply()
        } else {
            tmp.delete()
            Log.w(TAG, "Failed to cache loading media from $url")
        }
    }

    private fun maybeAutoSyncRemote(app: Context, prefs: SharedPreferences) {
        val url = current.remoteConfigUrl.trim()
        if (!isSafeHttpUrl(url)) return
        val last = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        val hasCache = prefs.contains(KEY_REMOTE_JSON)
        if (hasCache && System.currentTimeMillis() - last < AUTO_SYNC_INTERVAL_MS) return
        syncRemoteConfig(app, urlOverride = url)
    }

    private fun applyInMemory(data: SkyConfigData) {
        current = data
        Tools.APP_NAME = data.launcherName
        configRevision++
    }

    private fun loadBundledConfig(app: Context): SkyConfigData = runCatching {
        val raw = app.assets.open(ASSET_FILE).bufferedReader(Charsets.UTF_8).use { it.readText() }
        mergeJson(SkyConfigData(), JSONObject(raw))
    }.getOrElse { err ->
        Log.w(TAG, "Falling back to built-in SkyConfigData: ${err.message}")
        SkyConfigData()
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    private fun mergeJson(base: SkyConfigData, json: JSONObject): SkyConfigData {
        fun str(key: String, fallback: String): String =
            if (json.has(key) && !json.isNull(key)) json.optString(key, fallback) else fallback

        fun bool(key: String, fallback: Boolean): Boolean =
            if (json.has(key) && !json.isNull(key)) json.optBoolean(key, fallback) else fallback

        fun int(key: String, fallback: Int): Int =
            if (json.has(key) && !json.isNull(key)) json.optInt(key, fallback) else fallback

        val accent = SkyConfigData.normalizeHex(str("primaryAccentHex", base.primaryAccentHex), base.primaryAccentHex)
        val hiddenSkins = if (json.has("hiddenSkinIds") && !json.isNull("hiddenSkinIds")) {
            val arr = json.optJSONArray("hiddenSkinIds") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }
        } else base.hiddenSkinIds

        val skinsList = if (json.has("skins") && !json.isNull("skins")) {
            val arr = json.optJSONArray("skins") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val skinUrl = o.optString("skinUrl").trim()
                    val name = o.optString("name").trim()
                    if (name.isEmpty() || !isSafeHttpUrl(skinUrl)) continue
                    val isSlim = o.optBoolean("isSlim", o.optString("modelType").equals("Slim", true))
                    val id = o.optString("id").trim().ifBlank { sha256("$name|$skinUrl").take(12) }
                    add(
                        SkyRemoteSkin(
                            id = id,
                            name = name.take(40),
                            modelType = if (isSlim) "Slim" else "Classic",
                            isSlim = isSlim,
                            avatarUrl = o.optString("avatarUrl").trim().takeIf { isSafeHttpUrl(it) } ?: skinUrl,
                            skinUrl = skinUrl
                        )
                    )
                }
            }
        } else base.skins

        val hiddenWallpapers = if (json.has("hiddenWallpaperIds") && !json.isNull("hiddenWallpaperIds")) {
            val arr = json.optJSONArray("hiddenWallpaperIds") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                }
            }
        } else base.hiddenWallpaperIds

        val wallpapersList = if (json.has("wallpapers") && !json.isNull("wallpapers")) {
            val arr = json.optJSONArray("wallpapers") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val imgUrl = o.optString("imageUrl").trim()
                    val title = o.optString("title").trim()
                    if (title.isEmpty() || !isSafeHttpUrl(imgUrl)) continue
                    val id = o.optString("id").trim().ifBlank { sha256("$title|$imgUrl").take(12) }
                    add(
                        SkyRemoteWallpaper(
                            id = id,
                            title = title.take(64),
                            subtitle = o.optString("subtitle").trim().ifBlank { "SKY Launcher" }.take(80),
                            imageUrl = imgUrl,
                            accentHex = SkyConfigData.normalizeHex(o.optString("accentHex"), accent)
                        )
                    )
                }
            }
        } else base.wallpapers

        val clientsList = if (json.has("clients") && !json.isNull("clients")) {
            val arr = json.optJSONArray("clients") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    val dlUrl = o.optString("downloadUrl").trim()
                    if (name.isEmpty() || !isSafeHttpUrl(dlUrl)) continue
                    val id = o.optString("id").trim().ifBlank { sha256("$name|$dlUrl").take(12) }
                    add(
                        SkyRemoteClient(
                            id = id,
                            name = name.take(64),
                            description = o.optString("description").trim().take(240),
                            mcVersion = o.optString("mcVersion").trim().take(24),
                            loader = o.optString("loader").trim().ifBlank { "Fabric" }.take(24),
                            iconUrl = o.optString("iconUrl").trim().takeIf { isSafeHttpUrl(it) }.orEmpty(),
                            downloadUrl = dlUrl,
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } else base.clients

        val serversList = if (json.has("pinnedServers") && !json.isNull("pinnedServers")) {
            val arr = json.optJSONArray("pinnedServers") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val addr = o.optString("address").trim()
                    if (addr.isEmpty()) continue
                    val name = o.optString("name").trim().ifBlank { addr }
                    add(
                        SkyPinnedServer(
                            name = name.take(80),
                            address = addr.take(300),
                            pinned = o.optBoolean("pinned", true)
                        )
                    )
                }
            }
        } else base.pinnedServers

        val wardrobeList = if (json.has("wardrobeItems") && !json.isNull("wardrobeItems")) {
            val arr = json.optJSONArray("wardrobeItems") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) continue
                    val iconUrl = o.optString("iconUrl").trim().takeIf { isSafeHttpUrl(it) }.orEmpty()
                    val textureUrl = o.optString("textureUrl").trim().takeIf { isSafeHttpUrl(it) }.orEmpty()
                    val id = o.optString("id").trim().ifBlank { sha256("$name|$iconUrl|$textureUrl").take(12) }
                    val category = o.optString("category").trim().lowercase().ifBlank { "dress" }.take(32)
                    add(
                        SkyWardrobeItem(
                            id = id,
                            name = name.take(64),
                            category = category,
                            description = o.optString("description").trim().take(240),
                            iconUrl = iconUrl,
                            textureUrl = textureUrl,
                            crackedOnly = o.optBoolean("crackedOnly", false),
                            comingSoon = o.optBoolean("comingSoon", false),
                            enabled = o.optBoolean("enabled", true),
                            isSlim = o.optBoolean("isSlim", false)
                        )
                    )
                }
            }
        } else base.wardrobeItems

        val rawAppLogo = str("appLogoUrl", base.appLogoUrl).trim().takeIf { isSafeHttpUrl(it) }.orEmpty()
        val rawWebsiteLogo = str("websiteLogoUrl", base.websiteLogoUrl).trim().takeIf { isSafeHttpUrl(it) }.orEmpty()
        val rawWebsiteFavicon = str("websiteFaviconUrl", base.websiteFaviconUrl).trim().takeIf { isSafeHttpUrl(it) }.orEmpty()
        val rawWebsiteHero = str("websiteHeroImageUrl", base.websiteHeroImageUrl).trim().takeIf { isSafeHttpUrl(it) }.orEmpty()

        val rawLargeImage = str("discordLargeImage", base.discordLargeImage).trim()
        val resolvedLargeImage = when {
            rawLargeImage.equals("logo", ignoreCase = true) || rawLargeImage.isEmpty() ->
                rawAppLogo.ifBlank { SkyConfigData.DEFAULT_DISCORD_LOGO_URL }
            else -> rawLargeImage
        }

        return base.copy(
            launcherName = str("launcherName", base.launcherName).trim().ifBlank { base.launcherName },
            shortName = str("shortName", base.shortName).trim().ifBlank { base.shortName },
            clientName = str("clientName", base.clientName).trim().ifBlank { base.clientName },
            tagline = str("tagline", base.tagline).trim(),
            ownerName = str("ownerName", base.ownerName).trim(),
            ownerRole = str("ownerRole", base.ownerRole).trim(),
            ownerUrl = str("ownerUrl", base.ownerUrl).trim(),
            coOwnerName = str("coOwnerName", base.coOwnerName).trim(),
            coOwnerRole = str("coOwnerRole", base.coOwnerRole).trim(),
            coOwnerUrl = str("coOwnerUrl", base.coOwnerUrl).trim(),
            primaryAccentHex = accent,
            secondaryAccentHex = SkyConfigData.normalizeHex(str("secondaryAccentHex", base.secondaryAccentHex), base.secondaryAccentHex),
            onAccentHex = SkyConfigData.normalizeHex(str("onAccentHex", base.onAccentHex), autoOnAccentHex(accent)),
            websiteUrl = str("websiteUrl", base.websiteUrl).trim(),
            appLogoUrl = rawAppLogo,
            websiteLogoUrl = rawWebsiteLogo,
            websiteFaviconUrl = rawWebsiteFavicon,
            websiteHeroImageUrl = rawWebsiteHero,
            discordInviteUrl = str("discordInviteUrl", base.discordInviteUrl).trim(),
            githubRepo = str("githubRepo", base.githubRepo).trim(),
            modpacksCatalogUrl = str("modpacksCatalogUrl", base.modpacksCatalogUrl).trim(),
            modpacksBaseUrl = str("modpacksBaseUrl", base.modpacksBaseUrl).trim(),
            defaultServerName = str("defaultServerName", base.defaultServerName).trim(),
            defaultServerAddress = str("defaultServerAddress", base.defaultServerAddress).trim(),
            discordEnabled = bool("discordEnabled", base.discordEnabled),
            discordAppId = str("discordAppId", base.discordAppId).trim().filter { it.isDigit() },
            discordUseCustomIdInGame = bool("discordUseCustomIdInGame", base.discordUseCustomIdInGame),
            discordLargeImage = resolvedLargeImage,
            discordSmallImage = str("discordSmallImage", base.discordSmallImage).trim(),
            discordLargeText = str("discordLargeText", base.discordLargeText).trim(),
            discordLauncherDetails = str("discordLauncherDetails", base.discordLauncherDetails).trim(),
            discordButton1Label = str("discordButton1Label", base.discordButton1Label).trim(),
            discordButton1Url = str("discordButton1Url", base.discordButton1Url).trim(),
            discordButton2Label = str("discordButton2Label", base.discordButton2Label).trim(),
            discordButton2Url = str("discordButton2Url", base.discordButton2Url).trim(),
            discordClickableLinks = bool("discordClickableLinks", base.discordClickableLinks),
            announcementEnabled = bool("announcementEnabled", base.announcementEnabled),
            announcementText = str("announcementText", base.announcementText).trim(),
            announcementUrl = str("announcementUrl", base.announcementUrl).trim(),
            launchVoiceEnabled = bool("launchVoiceEnabled", base.launchVoiceEnabled),
            loadingStyle = str("loadingStyle", base.loadingStyle).trim().lowercase().ifBlank { "glow_pulse" },
            loadingTitle = str("loadingTitle", base.loadingTitle).trim(),
            loadingSubtitle = str("loadingSubtitle", base.loadingSubtitle).trim(),
            loadingBgHex = SkyConfigData.normalizeHex(str("loadingBgHex", base.loadingBgHex), "#000000"),
            loadingAccentHex = SkyConfigData.normalizeHex(str("loadingAccentHex", base.loadingAccentHex), accent),
            loadingDurationMs = int("loadingDurationMs", base.loadingDurationMs).coerceIn(700, 8000),
            loadingMediaUrl = str("loadingMediaUrl", base.loadingMediaUrl).trim(),
            youtubeHomeUrl = str("youtubeHomeUrl", base.youtubeHomeUrl).trim().ifBlank { SkyConfigData.DEFAULT_YOUTUBE_HOME_URL },
            latestVersion = str("latestVersion", base.latestVersion).trim(),
            updateDownloadUrl = str("updateDownloadUrl", base.updateDownloadUrl).trim(),
            updateNotes = str("updateNotes", base.updateNotes).trim(),
            hiddenSkinIds = hiddenSkins,
            skins = skinsList,
            hiddenWallpaperIds = hiddenWallpapers,
            wallpapers = wallpapersList,
            clients = clientsList,
            pinnedServers = serversList,
            wardrobeComingSoon = bool("wardrobeComingSoon", base.wardrobeComingSoon),
            wardrobeItems = wardrobeList,
            remoteConfigUrl = str("remoteConfigUrl", base.remoteConfigUrl).trim()
        )
    }
}
