package net.kdt.pojavlaunch.sky

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.kdt.pojavlaunch.aerix.theme.AerixRadii
import net.kdt.pojavlaunch.aerix.theme.AerixSpacing
import net.kdt.pojavlaunch.aerix.theme.AerixSurface

private val THEME_PRESETS = listOf(
    "Sky Cyan" to "#15dbed",
    "Ocean" to "#0ea5e9",
    "Emerald" to "#10b981",
    "Lava" to "#ff5722",
    "Violet" to "#a855f7",
    "Crimson" to "#ef4444"
)

/** Entry point that shows a PIN gate until unlocked, then the full SKY Admin Panel dialog. */
@Composable
fun SkyAdminDialog(onDismiss: () -> Unit) {
    if (!SkyBrandConfig.adminUnlocked) {
        SkyAdminPinGateDialog(
            onUnlocked = { SkyBrandConfig.adminUnlocked = true },
            onDismiss = onDismiss
        )
    } else {
        SkyAdminControlPanelDialog(
            onLock = {
                SkyBrandConfig.adminUnlocked = false
                onDismiss()
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SkyAdminPinGateDialog(
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = SkyBrandConfig.current.primaryAccentColor
    val onAccent = SkyBrandConfig.current.onAccentColor
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(AerixRadii.dialog),
            color = AerixSurface.canvas.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${SkyBrandConfig.current.launcherName} ADMIN",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Enter Admin PIN",
                    color = AerixSurface.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Unlock live controls for branding, colors, Discord Rich Presence, banners, and remote config. (Default PIN: 2026 — change it inside the panel.)",
                    color = AerixSurface.textSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it
                        error = ""
                    },
                    label = { Text("Admin PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = adminFieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error.isNotBlank()) {
                    Text(error, color = AerixSurface.danger, fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = AerixSurface.textSecondary)
                    }
                    Spacer(Modifier.size(8.dp))
                    Button(
                        onClick = {
                            if (SkyBrandConfig.verifyPin(pin)) onUnlocked()
                            else error = "Wrong PIN. Try again."
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                    ) {
                        Text("Unlock", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkyAdminControlPanelDialog(
    onLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initial = SkyBrandConfig.current

    var launcherName by remember { mutableStateOf(initial.launcherName) }
    var shortName by remember { mutableStateOf(initial.shortName) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var tagline by remember { mutableStateOf(initial.tagline) }
    var ownerName by remember { mutableStateOf(initial.ownerName) }
    var ownerRole by remember { mutableStateOf(initial.ownerRole) }
    var ownerUrl by remember { mutableStateOf(initial.ownerUrl) }
    var coOwnerName by remember { mutableStateOf(initial.coOwnerName) }
    var coOwnerRole by remember { mutableStateOf(initial.coOwnerRole) }
    var coOwnerUrl by remember { mutableStateOf(initial.coOwnerUrl) }

    var primaryHex by remember { mutableStateOf(initial.primaryAccentHex) }
    var secondaryHex by remember { mutableStateOf(initial.secondaryAccentHex) }
    var onAccentHex by remember { mutableStateOf(initial.onAccentHex) }

    var websiteUrl by remember { mutableStateOf(initial.websiteUrl) }
    var discordInviteUrl by remember { mutableStateOf(initial.discordInviteUrl) }
    var githubRepo by remember { mutableStateOf(initial.githubRepo) }
    var modpacksCatalogUrl by remember { mutableStateOf(initial.modpacksCatalogUrl) }
    var modpacksBaseUrl by remember { mutableStateOf(initial.modpacksBaseUrl) }
    var defaultServerName by remember { mutableStateOf(initial.defaultServerName) }
    var defaultServerAddress by remember { mutableStateOf(initial.defaultServerAddress) }

    var discordAppId by remember { mutableStateOf(initial.discordAppId) }
    var discordUseCustomInGame by remember { mutableStateOf(initial.discordUseCustomIdInGame) }
    var discordLargeImage by remember { mutableStateOf(initial.discordLargeImage) }
    var discordSmallImage by remember { mutableStateOf(initial.discordSmallImage) }
    var discordLargeText by remember { mutableStateOf(initial.discordLargeText) }
    var discordLauncherDetails by remember { mutableStateOf(initial.discordLauncherDetails) }
    var discordButton1Label by remember { mutableStateOf(initial.discordButton1Label) }
    var discordButton1Url by remember { mutableStateOf(initial.discordButton1Url) }
    var discordButton2Label by remember { mutableStateOf(initial.discordButton2Label) }
    var discordButton2Url by remember { mutableStateOf(initial.discordButton2Url) }
    var discordClickableLinks by remember { mutableStateOf(initial.discordClickableLinks) }

    var announcementEnabled by remember { mutableStateOf(initial.announcementEnabled) }
    var announcementText by remember { mutableStateOf(initial.announcementText) }
    var announcementUrl by remember { mutableStateOf(initial.announcementUrl) }

    var remoteConfigUrl by remember { mutableStateOf(initial.remoteConfigUrl) }
    var newPin by remember { mutableStateOf("") }
    var pinSha256 by remember { mutableStateOf(initial.adminPinSha256) }

    val previewAccent = SkyBrandConfig.parseHexColor(primaryHex, initial.primaryAccentColor)
    val previewOnAccent = SkyBrandConfig.parseHexColor(
        onAccentHex,
        SkyBrandConfig.parseHexColor(SkyBrandConfig.autoOnAccentHex(primaryHex), Color(0xFF031F24))
    )

    fun buildConfig(): SkyConfigData = SkyConfigData(
        launcherName = launcherName,
        shortName = shortName,
        clientName = clientName,
        tagline = tagline,
        ownerName = ownerName,
        ownerRole = ownerRole,
        ownerUrl = ownerUrl,
        coOwnerName = coOwnerName,
        coOwnerRole = coOwnerRole,
        coOwnerUrl = coOwnerUrl,
        primaryAccentHex = primaryHex,
        secondaryAccentHex = secondaryHex,
        onAccentHex = onAccentHex,
        websiteUrl = websiteUrl,
        discordInviteUrl = discordInviteUrl,
        githubRepo = githubRepo,
        modpacksCatalogUrl = modpacksCatalogUrl,
        modpacksBaseUrl = modpacksBaseUrl,
        defaultServerName = defaultServerName,
        defaultServerAddress = defaultServerAddress,
        discordAppId = discordAppId,
        discordUseCustomIdInGame = discordUseCustomInGame,
        discordLargeImage = discordLargeImage,
        discordSmallImage = discordSmallImage,
        discordLargeText = discordLargeText,
        discordLauncherDetails = discordLauncherDetails,
        discordButton1Label = discordButton1Label,
        discordButton1Url = discordButton1Url,
        discordButton2Label = discordButton2Label,
        discordButton2Url = discordButton2Url,
        discordClickableLinks = discordClickableLinks,
        announcementEnabled = announcementEnabled,
        announcementText = announcementText,
        announcementUrl = announcementUrl,
        launchVoiceEnabled = false,
        remoteConfigUrl = remoteConfigUrl,
        adminPinSha256 = pinSha256
    )

    fun populateFrom(cfg: SkyConfigData) {
        launcherName = cfg.launcherName
        shortName = cfg.shortName
        clientName = cfg.clientName
        tagline = cfg.tagline
        ownerName = cfg.ownerName
        ownerRole = cfg.ownerRole
        ownerUrl = cfg.ownerUrl
        coOwnerName = cfg.coOwnerName
        coOwnerRole = cfg.coOwnerRole
        coOwnerUrl = cfg.coOwnerUrl
        primaryHex = cfg.primaryAccentHex
        secondaryHex = cfg.secondaryAccentHex
        onAccentHex = cfg.onAccentHex
        websiteUrl = cfg.websiteUrl
        discordInviteUrl = cfg.discordInviteUrl
        githubRepo = cfg.githubRepo
        modpacksCatalogUrl = cfg.modpacksCatalogUrl
        modpacksBaseUrl = cfg.modpacksBaseUrl
        defaultServerName = cfg.defaultServerName
        defaultServerAddress = cfg.defaultServerAddress
        discordAppId = cfg.discordAppId
        discordUseCustomInGame = cfg.discordUseCustomIdInGame
        discordLargeImage = cfg.discordLargeImage
        discordSmallImage = cfg.discordSmallImage
        discordLargeText = cfg.discordLargeText
        discordLauncherDetails = cfg.discordLauncherDetails
        discordButton1Label = cfg.discordButton1Label
        discordButton1Url = cfg.discordButton1Url
        discordButton2Label = cfg.discordButton2Label
        discordButton2Url = cfg.discordButton2Url
        discordClickableLinks = cfg.discordClickableLinks
        announcementEnabled = cfg.announcementEnabled
        announcementText = cfg.announcementText
        announcementUrl = cfg.announcementUrl
        remoteConfigUrl = cfg.remoteConfigUrl
        pinSha256 = cfg.adminPinSha256
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .widthIn(max = 860.dp),
            shape = RoundedCornerShape(AerixRadii.dialog),
            color = Color(0xF507131D),
            border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ADMIN CONTROL PANEL",
                            color = previewAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Live Branding, Colors, Discord & Remote Config",
                            color = AerixSurface.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onLock) {
                            Text("Lock", color = AerixSurface.danger, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Close", color = AerixSurface.textSecondary)
                        }
                    }
                }
                HorizontalDivider(color = AerixSurface.borderSoft)

                // Scrollable editor body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminSectionHeader("1. Theme Colors (Live Preview)", previewAccent)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(previewAccent)
                                .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        )
                        AdminTextField(
                            value = primaryHex,
                            onValueChange = {
                                primaryHex = it
                                onAccentHex = SkyBrandConfig.autoOnAccentHex(it)
                            },
                            label = "Primary Accent Hex",
                            accent = previewAccent,
                            modifier = Modifier.weight(1f)
                        )
                        AdminTextField(
                            value = secondaryHex,
                            onValueChange = { secondaryHex = it },
                            label = "Secondary Hex",
                            accent = previewAccent,
                            modifier = Modifier.weight(1f)
                        )
                        AdminTextField(
                            value = onAccentHex,
                            onValueChange = { onAccentHex = it },
                            label = "Button Text Hex",
                            accent = previewAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        THEME_PRESETS.forEach { (label, hex) ->
                            val chipColor = SkyBrandConfig.parseHexColor(hex, previewAccent)
                            Surface(
                                shape = CircleShape,
                                color = chipColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, chipColor.copy(alpha = 0.7f)),
                                modifier = Modifier.clickable {
                                    primaryHex = hex
                                    onAccentHex = SkyBrandConfig.autoOnAccentHex(hex)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(chipColor))
                                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AerixSurface.borderSoft)
                    AdminSectionHeader("2. Branding & Team", previewAccent)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(launcherName, { launcherName = it }, "Launcher Name", previewAccent, Modifier.weight(1.4f))
                        AdminTextField(shortName, { shortName = it }, "Short Name", previewAccent, Modifier.weight(0.6f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(clientName, { clientName = it }, "Client Name", previewAccent, Modifier.weight(1f))
                        AdminTextField(tagline, { tagline = it }, "Tagline", previewAccent, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(ownerName, { ownerName = it }, "Owner Name", previewAccent, Modifier.weight(1f))
                        AdminTextField(ownerRole, { ownerRole = it }, "Owner Role", previewAccent, Modifier.weight(1f))
                        AdminTextField(ownerUrl, { ownerUrl = it }, "Owner Website URL", previewAccent, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(coOwnerName, { coOwnerName = it }, "Co-Owner Name (optional)", previewAccent, Modifier.weight(1f))
                        AdminTextField(coOwnerRole, { coOwnerRole = it }, "Co-Owner Role", previewAccent, Modifier.weight(1f))
                        AdminTextField(coOwnerUrl, { coOwnerUrl = it }, "Co-Owner URL", previewAccent, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = AerixSurface.borderSoft)
                    AdminSectionHeader("3. Discord Rich Presence", previewAccent)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(discordAppId, { discordAppId = it.filter(Char::isDigit) }, "Discord Application ID", previewAccent, Modifier.weight(1f))
                        AdminTextField(discordLauncherDetails, { discordLauncherDetails = it }, "Launcher Details Text", previewAccent, Modifier.weight(1f))
                    }
                    AdminSwitchRow(
                        title = "Show SKY LAUNCHER while playing in-game",
                        summary = "ON: Discord shows \"Playing ${launcherName.ifBlank { "SKY LAUNCHER" }}\" even in Minecraft. OFF: Discord uses Minecraft's verified profile.",
                        checked = discordUseCustomInGame,
                        accent = previewAccent,
                        onCheckedChange = { discordUseCustomInGame = it }
                    )
                    AdminSwitchRow(
                        title = "Clickable links & buttons on Discord card",
                        summary = "Show custom action buttons and URLs when friends tap your Discord status.",
                        checked = discordClickableLinks,
                        accent = previewAccent,
                        onCheckedChange = { discordClickableLinks = it }
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(discordLargeImage, { discordLargeImage = it }, "Large Image (key like 'logo' or https URL)", previewAccent, Modifier.weight(1f))
                        AdminTextField(discordSmallImage, { discordSmallImage = it }, "Small Image (optional)", previewAccent, Modifier.weight(1f))
                    }
                    AdminTextField(discordLargeText, { discordLargeText = it }, "Large Image Hover Text", previewAccent, Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(discordButton1Label, { discordButton1Label = it }, "Button 1 Label", previewAccent, Modifier.weight(1f))
                        AdminTextField(discordButton1Url, { discordButton1Url = it }, "Button 1 URL (https://...)", previewAccent, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(discordButton2Label, { discordButton2Label = it }, "Button 2 Label", previewAccent, Modifier.weight(1f))
                        AdminTextField(discordButton2Url, { discordButton2Url = it }, "Button 2 URL (https://...)", previewAccent, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = AerixSurface.borderSoft)
                    AdminSectionHeader("4. Links, Updates & Default Server", previewAccent)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(websiteUrl, { websiteUrl = it }, "Website URL", previewAccent, Modifier.weight(1f))
                        AdminTextField(discordInviteUrl, { discordInviteUrl = it }, "Discord Invite URL", previewAccent, Modifier.weight(1f))
                    }
                    AdminTextField(githubRepo, { githubRepo = it }, "GitHub Repo for Updates (e.g. username/SKY-Launcher)", previewAccent, Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(modpacksCatalogUrl, { modpacksCatalogUrl = it }, "Modpacks JSON URL (optional)", previewAccent, Modifier.weight(1f))
                        AdminTextField(modpacksBaseUrl, { modpacksBaseUrl = it }, "Modpacks Base URL (optional)", previewAccent, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(defaultServerName, { defaultServerName = it }, "Default Server Name (optional)", previewAccent, Modifier.weight(1f))
                        AdminTextField(defaultServerAddress, { defaultServerAddress = it }, "Default Server IP (optional)", previewAccent, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = AerixSurface.borderSoft)
                    AdminSectionHeader("5. Home Announcement Banner", previewAccent)
                    AdminSwitchRow(
                        title = "Enable Announcement Banner",
                        summary = "Shows a live notice bar at the top of the Home screen.",
                        checked = announcementEnabled,
                        accent = previewAccent,
                        onCheckedChange = { announcementEnabled = it }
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminTextField(announcementText, { announcementText = it }, "Banner Message", previewAccent, Modifier.weight(1.4f))
                        AdminTextField(announcementUrl, { announcementUrl = it }, "Click URL (optional)", previewAccent, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = AerixSurface.borderSoft)
                    AdminSectionHeader("6. Remote Config Sync (Change for ALL Users Without Rebuilding APK)", previewAccent)
                    Text(
                        text = "Host your exported sky_config.json on GitHub Raw or a GitHub Gist Raw URL. When you edit that file online, every installed launcher syncs the new name, colors, Discord settings, links, and banner automatically.",
                        color = AerixSurface.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminTextField(
                            remoteConfigUrl,
                            { remoteConfigUrl = it },
                            "Remote sky_config.json https:// URL",
                            previewAccent,
                            Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                SkyBrandConfig.syncRemoteConfig(
                                    context = context,
                                    urlOverride = remoteConfigUrl,
                                    clearLocalOverridesOnSuccess = true
                                ) { ok, msg ->
                                    if (ok) populateFrom(SkyBrandConfig.current)
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            },
                            enabled = !SkyBrandConfig.syncingRemote,
                            colors = ButtonDefaults.buttonColors(containerColor = previewAccent, contentColor = previewOnAccent)
                        ) {
                            Text(if (SkyBrandConfig.syncingRemote) "Syncing..." else "Sync Now", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (SkyBrandConfig.lastRemoteSyncStatus.isNotBlank()) {
                        Text(SkyBrandConfig.lastRemoteSyncStatus, color = previewAccent, fontSize = 11.sp)
                    }

                    HorizontalDivider(color = AerixSurface.borderSoft)
                    AdminSectionHeader("7. Change Admin PIN", previewAccent)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminTextField(
                            newPin,
                            { newPin = it },
                            "New PIN (min 4 chars)",
                            previewAccent,
                            Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (newPin.trim().length < 4) {
                                    Toast.makeText(context, "PIN must be at least 4 characters", Toast.LENGTH_SHORT).show()
                                } else {
                                    pinSha256 = SkyBrandConfig.hashPin(newPin)
                                    newPin = ""
                                    Toast.makeText(context, "PIN updated! Tap Save & Apply Live to store it.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.6f))
                        ) {
                            Text("Set PIN", color = previewAccent)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Note: Android OS does not allow changing the home-screen app icon, app label, or package ID without rebuilding the APK. Everything inside the launcher updates live above.",
                        color = AerixSurface.textMuted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }

                // Footer action bar
                HorizontalDivider(color = AerixSurface.borderSoft)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            SkyBrandConfig.resetToDefaults(context)
                            populateFrom(SkyBrandConfig.current)
                            Toast.makeText(context, "Reset to built-in defaults", Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, AerixSurface.danger.copy(alpha = 0.6f))
                    ) {
                        Text("Reset", color = AerixSurface.danger)
                    }
                    OutlinedButton(
                        onClick = {
                            val json = buildConfig().toPrettyJson()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("sky_config.json", json))
                            Toast.makeText(context, "Copied sky_config.json to clipboard!", Toast.LENGTH_LONG).show()
                        },
                        border = BorderStroke(1.dp, previewAccent.copy(alpha = 0.65f))
                    ) {
                        Text("Copy JSON", color = previewAccent)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            val built = buildConfig()
                            SkyBrandConfig.saveLocalOverride(context, built)
                            populateFrom(SkyBrandConfig.current)
                            Toast.makeText(context, "Saved & applied live!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = previewAccent, contentColor = previewOnAccent)
                    ) {
                        Text("Save & Apply Live", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSectionHeader(title: String, accent: Color) {
    Text(
        text = title,
        color = accent,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.4.sp
    )
}

@Composable
private fun AdminTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
        singleLine = true,
        colors = adminFieldColors(accent),
        modifier = modifier
    )
}

@Composable
private fun AdminSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AerixRadii.control))
            .background(AerixSurface.panel.copy(alpha = 0.45f))
            .border(1.dp, AerixSurface.borderSoft, RoundedCornerShape(AerixRadii.control))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = AerixSurface.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(summary, color = AerixSurface.textSecondary, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun adminFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accent,
    unfocusedBorderColor = AerixSurface.borderSoft,
    focusedLabelColor = accent,
    unfocusedLabelColor = AerixSurface.textMuted,
    focusedTextColor = AerixSurface.textPrimary,
    unfocusedTextColor = AerixSurface.textPrimary,
    cursorColor = accent
)
