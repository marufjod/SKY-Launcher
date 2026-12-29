package net.kdt.pojavlaunch.aerix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.aerix.bridge.PojavNavigator
import net.kdt.pojavlaunch.aerix.theme.AerixRadii
import net.kdt.pojavlaunch.aerix.theme.AerixSpacing
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.aerix.ui.LauncherSection
import net.kdt.pojavlaunch.sky.SkyAdminDialog
import net.kdt.pojavlaunch.sky.SkyBrandConfig

@Composable
fun SkyHubScreen(
    activity: FragmentActivity,
    navigate: (LauncherSection) -> Unit
) {
    val accent = AerixThemeManager.currentAccent()
    val cfg = SkyBrandConfig.current
    var showAdmin by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AerixRadii.hero),
            color = AerixSurface.panel,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
        ) {
            Column(
                Modifier
                    .background(accent.copy(alpha = 0.08f))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "OFFICIAL HUB",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = cfg.launcherName,
                    color = AerixSurface.textPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = cfg.tagline.ifBlank { "Minecraft: Java Edition on Android" },
                    color = AerixSurface.textSecondary,
                    fontSize = 13.sp
                )
                if (SkyBrandConfig.isSafeHttpUrl(cfg.websiteUrl)) {
                    Button(
                        onClick = { PojavNavigator.openWebsite(activity) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = AerixSurface.onAccent
                        )
                    ) { Text("Visit Website", fontWeight = FontWeight.Bold) }
                }
            }
        }

        LauncherUpdateCheckButton(
            activity = activity,
            modifier = Modifier.fillMaxWidth(),
            label = "Check ${cfg.launcherName} Updates"
        )

        InfoCard(
            title = "About ${cfg.launcherName}",
            body = "${cfg.launcherName} is a customized Android launcher for Minecraft: Java Edition built on open-source PojavLauncher / MojoLauncher and Zalith Launcher 2 components."
        )
        InfoCard(
            title = "Highlights",
            body = "• Minecraft Java Edition profiles, vanilla & modded instances.\n\n" +
                "• Microsoft, offline and external-auth accounts with skin & cape wardrobe.\n\n" +
                "• Custom #15dbed theme palette, wallpapers, HD clips and local music playlists.\n\n" +
                "• Custom Discord Rich Presence powered by your own Discord Application ID.\n\n" +
                "• Built-in Admin Panel & Remote Config JSON so branding, colors, links and announcements can be changed anytime."
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (SkyBrandConfig.isSafeHttpUrl(cfg.discordInviteUrl)) {
                Button(
                    onClick = { PojavNavigator.openDiscord(activity) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = AerixSurface.onAccent
                    )
                ) { Text("Join Discord", fontWeight = FontWeight.Bold) }
            }
            OutlinedButton(
                onClick = { showAdmin = true },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                Text("Open Admin Panel", color = accent, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(AerixSpacing.sm))
    }

    if (showAdmin) {
        SkyAdminDialog(onDismiss = { showAdmin = false })
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AerixRadii.cardLarge),
        color = AerixSurface.panel,
        border = BorderStroke(1.dp, AerixSurface.borderSoft)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = AerixSurface.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(body, color = AerixSurface.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}
