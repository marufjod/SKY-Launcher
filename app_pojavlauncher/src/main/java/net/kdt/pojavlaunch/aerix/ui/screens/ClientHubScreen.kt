package net.kdt.pojavlaunch.aerix.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.aerix.components.liquidGlass
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpack
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpackInstaller
import net.kdt.pojavlaunch.aerix.modpacks.AerixModpackVersion
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.sky.SkyBrandConfig
import net.kdt.pojavlaunch.sky.SkyRemoteClient

/** Kept for navigation compatibility with existing sub-pages. */
enum class ClientOwnerPage { OWNERS, SAHIL, MX_INSPIRE }

@Composable
fun ClientHubScreen(activity: FragmentActivity, page: ClientOwnerPage, onPageChange: (ClientOwnerPage) -> Unit) {
    val back = { onPageChange(ClientOwnerPage.OWNERS) }
    BackHandler(enabled = page != ClientOwnerPage.OWNERS, onBack = back)
    when (page) {
        ClientOwnerPage.SAHIL -> AerixClientScreen(activity, onBack = back)
        ClientOwnerPage.MX_INSPIRE -> FastClientScreen(activity, onBack = back)
        ClientOwnerPage.OWNERS -> RemoteClientsListScreen(activity)
    }
}

@Composable
private fun RemoteClientsListScreen(activity: FragmentActivity) {
    val accent = AerixThemeManager.currentAccent()
    val cfg = SkyBrandConfig.current
    val scope = rememberCoroutineScope()
    val clients = remember(cfg.clients, SkyBrandConfig.configRevision) {
        cfg.clients.filter { it.enabled && it.downloadUrl.isNotBlank() }
    }

    LaunchedEffect(AerixModpackInstaller.lastError) {
        AerixModpackInstaller.lastError?.let { err ->
            Toast.makeText(activity, err, Toast.LENGTH_LONG).show()
            AerixModpackInstaller.clearError()
        }
    }

    AerixPage(title = "Clients", subtitle = null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (AerixModpackInstaller.isInstalling) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AerixSurface.panel,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            AerixModpackInstaller.statusHeadline.ifBlank { "Installing client…" },
                            color = AerixSurface.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { AerixModpackInstaller.progressFraction.coerceIn(0f, 1f) },
                            color = accent,
                            trackColor = AerixSurface.borderSoft,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (clients.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AerixSurface.panel.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, AerixSurface.borderSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        net.kdt.pojavlaunch.sky.SkyBrandLogoImage(
                            fallbackRes = R.drawable.sky_app_logo,
                            contentDescription = null,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
                        )
                        Text(
                            "No clients added yet",
                            color = AerixSurface.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Clients added from your website Admin Panel will appear here automatically.",
                            color = AerixSurface.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                clients.forEach { client ->
                    RemoteClientCard(
                        activity = activity,
                        client = client,
                        accent = accent,
                        busy = AerixModpackInstaller.isInstalling,
                        onInstall = {
                            scope.launch {
                                val version = AerixModpackVersion(
                                    mcVersion = client.mcVersion,
                                    loader = client.loader,
                                    file = client.downloadUrl
                                )
                                val pack = AerixModpack(
                                    id = "sky_client_${client.id}",
                                    name = client.name,
                                    summary = client.description,
                                    file = client.downloadUrl,
                                    mcVersion = client.mcVersion,
                                    loader = client.loader,
                                    iconUrl = client.iconUrl,
                                    versions = listOf(version)
                                )
                                AerixModpackInstaller.install(activity, pack, version)
                                if (AerixModpackInstaller.installedInstance != null && AerixModpackInstaller.lastError == null) {
                                    Toast.makeText(activity, "${client.name} installed!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RemoteClientCard(
    activity: FragmentActivity,
    client: SkyRemoteClient,
    accent: Color,
    busy: Boolean,
    onInstall: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    var iconBitmap by remember(client.id, client.iconUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(client.id, client.iconUrl) {
        if (client.iconUrl.isNotBlank()) {
            iconBitmap = withContext(Dispatchers.IO) {
                SkyBrandConfig.loadCachedBitmap(activity, client.iconUrl, "client_${client.id}", 256)?.asImageBitmap()
            }
        } else {
            iconBitmap = null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = shape, tint = AerixSurface.glassTint, strength = 0.90f)
            .clip(shape)
            .background(AerixSurface.panel.copy(alpha = 0.80f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Color.Black)
                .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val bmp = iconBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = client.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                net.kdt.pojavlaunch.sky.SkyBrandLogoImage(
                    fallbackRes = R.drawable.sky_app_logo,
                    contentDescription = client.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = client.name,
                color = AerixSurface.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                client.mcVersion.takeIf { it.isNotBlank() },
                client.loader.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            if (client.description.isNotBlank()) {
                Text(
                    text = client.description,
                    color = AerixSurface.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Button(
            onClick = onInstall,
            enabled = !busy,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = AerixSurface.onAccent
            )
        ) {
            Text("Install", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun ClientOwnerBackButton(onBack: () -> Unit) {
    TextButton(onClick = onBack) {
        Icon(
            painterResource(R.drawable.aerix_ic_arrow_back),
            contentDescription = null,
            tint = AerixSurface.textPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text("Back", color = AerixSurface.textPrimary)
    }
}
