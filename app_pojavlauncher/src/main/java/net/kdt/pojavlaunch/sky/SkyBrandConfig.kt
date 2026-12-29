package net.kdt.pojavlaunch.sky

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import net.kdt.pojavlaunch.Tools
import net.kdt.pojavlaunch.aerix.bridge.AerixColorTheme
import net.kdt.pojavlaunch.aerix.bridge.AerixPreferences
import net.kdt.pojavlaunch.aerix.discord.AerixDiscordPresence
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.Executors

/**
 * Single source of truth for SKY LAUNCHER branding, theme colors, links, Discord Rich Presence,
 * announcement banner, update repository, and remote JSON overrides.
 *
 * Load precedence (highest wins):
 * 1. Local overrides saved through the in-app Admin Panel.
 * 2. Cached JSON fetched from [remoteConfigUrl] (GitHub raw / Gist raw).
 * 3. Bundled `app_pojavlauncher/src/main/assets/sky_config.json`.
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
    val discordInviteUrl: String = "",
    val githubRepo: String = "",
    val modpacksCatalogUrl: String = "",
    val modpacksBaseUrl: String = "",
    val defaultServerName: String = "",
    val defaultServerAddress: String = "",
    val discordAppId: String = DEFAULT_DISCORD_APP_ID,
    val discordUseCustomIdInGame: Boolean = true,
    val discordLargeImage: String = "logo",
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
    val remoteConfigUrl: String = "",
    val adminPinSha256: String = DEFAULT_PIN_SHA256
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
        .put("discordInviteUrl", discordInviteUrl)
        .put("githubRepo", sanitizedGithubRepo)
        .put("modpacksCatalogUrl", modpacksCatalogUrl)
        .put("modpacksBaseUrl", modpacksBaseUrl)
        .put("defaultServerName", defaultServerName)
        .put("defaultServerAddress", defaultServerAddress)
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
        .put("remoteConfigUrl", remoteConfigUrl)
        .put("adminPinSha256", adminPinSha256)

    fun toPrettyJson(): String = toJson().toString(2)

    companion object {
        const val DEFAULT_LAUNCHER_NAME = "SKY LAUNCHER"
        const val DEFAULT_ACCENT_HEX = "#15dbed"
        const val DEFAULT_SECONDARY_HEX = "#7DEEFF"
        const val DEFAULT_ON_ACCENT_HEX = "#031F24"
        const val DEFAULT_DISCORD_APP_ID = "1587471556597121157"
        // SHA-256 of default PIN "2026"
        const val DEFAULT_PIN_SHA256 =
            "158a323a7ba44870f23d96f1516dd70aa48e9a72db4ebb026b0a89e212a208ab"

        private val GITHUB_REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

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
    private const val PREFS_NAME = "sky_admin_config"
    private const val KEY_REMOTE_JSON = "remote_json"
    private const val KEY_LOCAL_OVERRIDE_JSON = "local_override_json"
    private const val KEY_REMOTE_URL = "remote_url_override"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"
    private const val AUTO_SYNC_INTERVAL_MS = 30L * 60L * 1000L
    private const val MAX_REMOTE_BYTES = 128 * 1024

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var initialized = false

    @Volatile
    private var baseConfig = SkyConfigData()

    var current by mutableStateOf(SkyConfigData())
        private set

    var syncingRemote by mutableStateOf(false)
        private set

    var lastRemoteSyncStatus by mutableStateOf("")
        private set

    var adminUnlocked by mutableStateOf(false)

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
            prefs.getString(KEY_LOCAL_OVERRIDE_JSON, null)?.let { raw ->
                runCatching { merged = mergeJson(merged, JSONObject(raw)) }
            }
            prefs.getString(KEY_REMOTE_URL, null)?.takeIf { it.isNotBlank() }?.let { url ->
                merged = merged.copy(remoteConfigUrl = url)
            }
            applyInMemory(merged)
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

    fun builtInDefaults(): SkyConfigData = baseConfig

    fun saveLocalOverride(context: Context, updated: SkyConfigData) {
        val app = context.applicationContext
        val sanitized = updated.copy(
            launcherName = updated.launcherName.trim().ifBlank { SkyConfigData.DEFAULT_LAUNCHER_NAME },
            shortName = updated.shortName.trim().ifBlank { "SKY" },
            clientName = updated.clientName.trim().ifBlank { "SKY Client" },
            primaryAccentHex = SkyConfigData.normalizeHex(updated.primaryAccentHex, SkyConfigData.DEFAULT_ACCENT_HEX),
            secondaryAccentHex = SkyConfigData.normalizeHex(updated.secondaryAccentHex, SkyConfigData.DEFAULT_SECONDARY_HEX),
            onAccentHex = SkyConfigData.normalizeHex(
                updated.onAccentHex,
                autoOnAccentHex(SkyConfigData.normalizeHex(updated.primaryAccentHex, SkyConfigData.DEFAULT_ACCENT_HEX))
            ),
            discordAppId = updated.sanitizedDiscordAppId,
            githubRepo = updated.sanitizedGithubRepo,
            remoteConfigUrl = updated.remoteConfigUrl.trim()
        )
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_LOCAL_OVERRIDE_JSON, sanitized.toJson().toString())
            .putString(KEY_REMOTE_URL, sanitized.remoteConfigUrl)
            .apply()
        applyInMemory(sanitized)
        // Immediately repaint theme accent & buttons across Compose shell.
        AerixPreferences.saveCustomColor(sanitized.primaryAccentColor.toArgb())
        AerixPreferences.saveColorTheme(AerixColorTheme.CUSTOM)
        AerixPreferences.saveDiscordClickableLinks(sanitized.discordClickableLinks)
        AerixDiscordPresence.syncSettingsChanged(app)
    }

    fun resetToDefaults(context: Context) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_LOCAL_OVERRIDE_JSON)
            .remove(KEY_REMOTE_JSON)
            .remove(KEY_REMOTE_URL)
            .remove(KEY_LAST_SYNC_AT)
            .apply()
        val fresh = loadBundledConfig(app)
        baseConfig = fresh
        applyInMemory(fresh)
        lastRemoteSyncStatus = "Reset to built-in defaults"
        AerixPreferences.saveCustomColor(fresh.primaryAccentColor.toArgb())
        AerixPreferences.saveColorTheme(AerixColorTheme.CUSTOM)
        AerixPreferences.saveDiscordClickableLinks(fresh.discordClickableLinks)
        AerixDiscordPresence.syncSettingsChanged(app)
    }

    fun verifyPin(pin: String): Boolean {
        val expected = current.adminPinSha256.trim().lowercase()
        if (expected.isEmpty()) return true
        return sha256(pin.trim()) == expected
    }

    fun hashPin(pin: String): String = sha256(pin.trim())

    fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    fun isSafeHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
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

    fun syncRemoteConfig(
        context: Context,
        urlOverride: String? = null,
        clearLocalOverridesOnSuccess: Boolean = false,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        val app = context.applicationContext
        val targetUrl = (urlOverride ?: current.remoteConfigUrl).trim()
        if (!targetUrl.startsWith("https://", ignoreCase = true) &&
            !targetUrl.startsWith("http://", ignoreCase = true)
        ) {
            val msg = "Enter a valid https:// URL for sky_config.json"
            mainHandler.post {
                lastRemoteSyncStatus = msg
                onComplete?.invoke(false, msg)
            }
            return
        }
        mainHandler.post {
            syncingRemote = true
            lastRemoteSyncStatus = "Syncing remote config..."
        }
        ioExecutor.execute {
            val result = runCatching {
                val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "SKYLauncher/ConfigSync")
                }
                try {
                    val code = conn.responseCode
                    require(code == 200) { "HTTP $code from remote config" }
                    val bytes = conn.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        while (out.size() <= MAX_REMOTE_BYTES) {
                            val n = input.read(buf)
                            if (n == -1) break
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    }
                    require(bytes.size <= MAX_REMOTE_BYTES) { "Remote config JSON exceeds 128 KB" }
                    val json = JSONObject(bytes.toString(Charsets.UTF_8))
                    val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val editor = prefs.edit()
                        .putString(KEY_REMOTE_JSON, json.toString())
                        .putString(KEY_REMOTE_URL, targetUrl)
                        .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
                    if (clearLocalOverridesOnSuccess) {
                        editor.remove(KEY_LOCAL_OVERRIDE_JSON)
                    }
                    editor.apply()

                    var merged = mergeJson(baseConfig, json).copy(remoteConfigUrl = targetUrl)
                    if (!clearLocalOverridesOnSuccess) {
                        prefs.getString(KEY_LOCAL_OVERRIDE_JSON, null)?.let { localRaw ->
                            runCatching { merged = mergeJson(merged, JSONObject(localRaw)) }
                        }
                    }
                    merged
                } finally {
                    conn.disconnect()
                }
            }
            mainHandler.post {
                syncingRemote = false
                result.onSuccess { merged ->
                    applyInMemory(merged)
                    if (clearLocalOverridesOnSuccess) {
                        AerixPreferences.saveCustomColor(merged.primaryAccentColor.toArgb())
                        AerixPreferences.saveColorTheme(AerixColorTheme.CUSTOM)
                        AerixPreferences.saveDiscordClickableLinks(merged.discordClickableLinks)
                    }
                    AerixDiscordPresence.syncSettingsChanged(app)
                    val msg = "Synced live config successfully"
                    lastRemoteSyncStatus = msg
                    onComplete?.invoke(true, msg)
                }.onFailure { err ->
                    val msg = "Sync failed: ${err.message ?: "network error"}"
                    Log.w(TAG, msg)
                    lastRemoteSyncStatus = msg
                    onComplete?.invoke(false, msg)
                }
            }
        }
    }

    private fun maybeAutoSyncRemote(app: Context, prefs: SharedPreferences) {
        val url = current.remoteConfigUrl.trim()
        if (url.isEmpty()) return
        val last = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        if (System.currentTimeMillis() - last < AUTO_SYNC_INTERVAL_MS) return
        syncRemoteConfig(app, urlOverride = url, clearLocalOverridesOnSuccess = false)
    }

    private fun applyInMemory(data: SkyConfigData) {
        current = data
        Tools.APP_NAME = data.launcherName
    }

    private fun loadBundledConfig(app: Context): SkyConfigData = runCatching {
        val raw = app.assets.open(ASSET_FILE).bufferedReader(Charsets.UTF_8).use { it.readText() }
        mergeJson(SkyConfigData(), JSONObject(raw))
    }.getOrElse { err ->
        Log.w(TAG, "Falling back to built-in SkyConfigData: ${err.message}")
        SkyConfigData()
    }

    private fun mergeJson(base: SkyConfigData, json: JSONObject): SkyConfigData {
        fun str(key: String, fallback: String): String =
            if (json.has(key) && !json.isNull(key)) json.optString(key, fallback) else fallback

        fun bool(key: String, fallback: Boolean): Boolean =
            if (json.has(key) && !json.isNull(key)) json.optBoolean(key, fallback) else fallback

        val accent = SkyConfigData.normalizeHex(str("primaryAccentHex", base.primaryAccentHex), base.primaryAccentHex)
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
            discordInviteUrl = str("discordInviteUrl", base.discordInviteUrl).trim(),
            githubRepo = str("githubRepo", base.githubRepo).trim(),
            modpacksCatalogUrl = str("modpacksCatalogUrl", base.modpacksCatalogUrl).trim(),
            modpacksBaseUrl = str("modpacksBaseUrl", base.modpacksBaseUrl).trim(),
            defaultServerName = str("defaultServerName", base.defaultServerName).trim(),
            defaultServerAddress = str("defaultServerAddress", base.defaultServerAddress).trim(),
            discordAppId = str("discordAppId", base.discordAppId).trim().filter { it.isDigit() },
            discordUseCustomIdInGame = bool("discordUseCustomIdInGame", base.discordUseCustomIdInGame),
            discordLargeImage = str("discordLargeImage", base.discordLargeImage).trim(),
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
            remoteConfigUrl = str("remoteConfigUrl", base.remoteConfigUrl).trim(),
            adminPinSha256 = str("adminPinSha256", base.adminPinSha256).trim().lowercase()
        )
    }
}
