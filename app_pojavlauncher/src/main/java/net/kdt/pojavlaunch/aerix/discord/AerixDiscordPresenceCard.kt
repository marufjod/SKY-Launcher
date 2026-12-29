package net.kdt.pojavlaunch.aerix.discord

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.aerix.bridge.AerixPreferences
import net.kdt.pojavlaunch.aerix.components.CardPosition
import net.kdt.pojavlaunch.aerix.components.MiraiSettingsCard
import net.kdt.pojavlaunch.aerix.components.MiraiSwitchSettingsCard
import net.kdt.pojavlaunch.aerix.components.SettingsCardColumn
import net.kdt.pojavlaunch.aerix.theme.AerixSpacing
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.sky.SkyBrandConfig

/**
 * Discord Rich Presence settings card + live interactive preview driven by [SkyBrandConfig].
 */
@Composable
fun DiscordPresenceSettingsCard() {
    val activityContext = LocalContext.current
    val appContext = activityContext.applicationContext
    val cfg = SkyBrandConfig.current
    var enabled by remember { mutableStateOf(AerixPreferences.discordPresenceEnabled) }
    var clickableLinks by remember { mutableStateOf(AerixPreferences.discordClickableLinks) }
    var previewInGame by remember { mutableStateOf(true) }

    val openUrl: (String) -> Unit = { url ->
        if (SkyBrandConfig.isSafeHttpUrl(url)) {
            runCatching {
                activityContext.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    val button1Url = cfg.discordButton1Url.ifBlank { cfg.websiteUrl }
    val button2Url = cfg.discordButton2Url.ifBlank { cfg.discordInviteUrl }

    SettingsCardColumn(modifier = Modifier.fillMaxWidth()) {
        MiraiSwitchSettingsCard(
            position = CardPosition.Top,
            title = "Discord Rich Presence",
            summary = "Shows \"Playing ${if (cfg.discordUseCustomIdInGame) cfg.launcherName else "Minecraft"}\" on your Discord profile (App ID: ${cfg.sanitizedDiscordAppId.ifBlank { "not set" }}). Edit everything inside the Admin Panel.",
            checked = enabled,
            onCheckedChange = { on ->
                enabled = on
                AerixPreferences.saveDiscordPresenceEnabled(on)
                if (on) {
                    AerixDiscordPresence.syncSettingsChanged(appContext)
                } else {
                    AerixDiscordPresence.clearAndDetach(appContext)
                }
            }
        )

        MiraiSwitchSettingsCard(
            position = CardPosition.Middle,
            title = "Server art, clickable links & buttons",
            summary = "Attach custom action buttons and clickable website / Discord invite links configured in Admin Panel.",
            checked = clickableLinks,
            enabled = enabled,
            onCheckedChange = { on ->
                clickableLinks = on
                AerixPreferences.saveDiscordClickableLinks(on)
                if (enabled) AerixDiscordPresence.syncSettingsChanged(appContext)
            }
        )

        MiraiSettingsCard(
            position = CardPosition.Middle,
            innerPadding = PaddingValues(16.dp)
        ) {
            DiscordRichPresenceLivePreview(
                enabled = enabled,
                previewInGame = previewInGame,
                onPreviewModeChange = { previewInGame = it },
                clickableLinks = clickableLinks,
                onOpenButton1 = { openUrl(button1Url) },
                onOpenButton2 = { openUrl(button2Url) }
            )
        }
    }
}

@Composable
private fun DiscordRichPresenceLivePreview(
    enabled: Boolean,
    previewInGame: Boolean,
    onPreviewModeChange: (Boolean) -> Unit,
    clickableLinks: Boolean,
    onOpenButton1: () -> Unit,
    onOpenButton2: () -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    val cfg = SkyBrandConfig.current
    val useOfficialMinecraft = previewInGame && !cfg.discordUseCustomIdInGame
    val activeTitle = if (useOfficialMinecraft) "Minecraft" else cfg.launcherName
    val cardHeader = if (useOfficialMinecraft) "Playing a game" else "Playing ${cfg.launcherName}"
    val detailsLine = if (previewInGame) {
        "Playing Minecraft · Fabric 1.21.1 · via ${cfg.launcherName}"
    } else {
        cfg.discordLauncherDetails.ifBlank { "In the launcher" }
    }
    val stateLine = if (previewInGame) "Survival World · 42 mods" else "Browsing the dashboard"
    val btn1Url = cfg.discordButton1Url.ifBlank { cfg.websiteUrl }
    val btn2Url = cfg.discordButton2Url.ifBlank { cfg.discordInviteUrl }
    val hasBtn1 = cfg.discordButton1Label.isNotBlank() && SkyBrandConfig.isSafeHttpUrl(btn1Url)
    val hasBtn2 = cfg.discordButton2Label.isNotBlank() && SkyBrandConfig.isSafeHttpUrl(btn2Url)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Discord Card Preview",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PreviewStageChip(
                    label = "Launcher",
                    selected = !previewInGame,
                    accent = accent,
                    onClick = { onPreviewModeChange(false) }
                )
                PreviewStageChip(
                    label = "In-Game",
                    selected = previewInGame,
                    accent = accent,
                    onClick = { onPreviewModeChange(true) }
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF111214).copy(alpha = 0.88f),
            border = BorderStroke(AerixSpacing.hairline, AerixSurface.borderSoft)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cardHeader.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.68f),
                        letterSpacing = 0.6.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (previewInGame) "VIA ${cfg.launcherName.uppercase()}" else cfg.shortName.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(62.dp)) {
                        Image(
                            painter = painterResource(R.drawable.sky_app_logo),
                            contentDescription = "${cfg.launcherName} Cover Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E1F22))
                        )
                        if (previewInGame) {
                            Image(
                                painter = painterResource(R.drawable.sky_app_logo),
                                contentDescription = "${cfg.launcherName} Badge",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 4.dp, y = 4.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color(0xFF111214), CircleShape)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = activeTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (clickableLinks && hasBtn1) TextDecoration.Underline else TextDecoration.None
                        )
                        Text(
                            text = detailsLine,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stateLine,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "00:14:28 elapsed",
                            fontSize = 11.sp,
                            color = Color(0xFF23A55A),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (clickableLinks && (hasBtn1 || hasBtn2)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasBtn1) {
                            DiscordActionButtonPreview(
                                label = cfg.discordButton1Label,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenButton1
                            )
                        }
                        if (hasBtn2) {
                            DiscordActionButtonPreview(
                                label = cfg.discordButton2Label,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenButton2
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Tip: Upload your logo in Discord Developer Portal → Rich Presence → Art Assets with key \"${cfg.discordLargeImage.ifBlank { "logo" }}\" (or paste an https:// image URL in Admin Panel).",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.62f)
        )
    }
}

@Composable
private fun PreviewStageChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else AerixSurface.panelTrack,
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.65f) else AerixSurface.borderSoft
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accent else Color.White.copy(alpha = 0.72f)
        )
    }
}

@Composable
private fun DiscordActionButtonPreview(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF2B2D31),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
