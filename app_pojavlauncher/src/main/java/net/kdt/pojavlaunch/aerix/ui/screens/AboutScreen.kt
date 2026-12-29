package net.kdt.pojavlaunch.aerix.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.BuildConfig
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.aerix.bridge.DeviceReport
import net.kdt.pojavlaunch.aerix.bridge.PojavDeviceBridge
import net.kdt.pojavlaunch.aerix.bridge.PojavNavigator
import net.kdt.pojavlaunch.aerix.components.AerixGhostButton
import net.kdt.pojavlaunch.aerix.components.GlassPanel
import net.kdt.pojavlaunch.aerix.components.MetaPill
import net.kdt.pojavlaunch.aerix.components.SectionLabel
import net.kdt.pojavlaunch.aerix.theme.AerixSpacing
import net.kdt.pojavlaunch.aerix.theme.AerixSurface
import net.kdt.pojavlaunch.aerix.theme.AerixThemeManager
import net.kdt.pojavlaunch.sky.SkyAdminDialog
import net.kdt.pojavlaunch.sky.SkyBrandConfig

private const val UI_SOURCE_URL = "https://github.com/ZalithLauncher/ZalithLauncher2"
private const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(activity: FragmentActivity) {
    val cfg = SkyBrandConfig.current
    var tapCount by remember { mutableIntStateOf(0) }
    var showAdmin by remember { mutableStateOf(false) }

    AerixPage(
        title = stringResource(R.string.aerix_about_title),
        subtitle = cfg.ownerName.ifBlank { cfg.launcherName }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AerixSpacing.md)
        ) {
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AerixSpacing.lg),
                    modifier = Modifier.clickable {
                        tapCount++
                        if (tapCount >= 5) {
                            tapCount = 0
                            showAdmin = true
                        }
                    }
                ) {
                    Image(painter = painterResource(R.drawable.sky_app_logo), contentDescription = cfg.launcherName, modifier = Modifier.size(72.dp))
                    Column {
                        Text(text = cfg.launcherName, color = AerixSurface.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text(text = stringResource(R.string.aerix_about_version, BuildConfig.VERSION_NAME), color = AerixSurface.textSecondary, fontSize = 12.sp)
                        Text(text = BuildConfig.APPLICATION_ID, color = AerixSurface.textMuted, fontSize = 11.sp)
                    }
                }
            }
            DeviceReportPanel(activity)
            GlassPanel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(title = stringResource(R.string.aerix_about_license))
                Text(
                    text = stringResource(R.string.aerix_about_credits),
                    color = AerixSurface.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AerixSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AerixSpacing.sm)
                ) {
                    if (SkyBrandConfig.isSafeHttpUrl(cfg.websiteUrl)) {
                        AerixGhostButton(stringResource(R.string.aerix_about_website), R.drawable.aerix_ic_public, { PojavNavigator.openWebsite(activity) })
                    }
                    if (SkyBrandConfig.isSafeHttpUrl(cfg.discordInviteUrl)) {
                        AerixGhostButton("Discord", R.drawable.aerix_ic_link, { PojavNavigator.openDiscord(activity) })
                    }
                    AerixGhostButton("Admin Panel", R.drawable.aerix_ic_settings_filled, { showAdmin = true })
                    AerixGhostButton(stringResource(R.string.aerix_about_ui_source), R.drawable.aerix_ic_style_outlined, { PojavNavigator.openUrl(activity, UI_SOURCE_URL) })
                    AerixGhostButton("GPL-3.0", R.drawable.aerix_ic_copyright_outlined, { PojavNavigator.openUrl(activity, LICENSE_URL) })
                }
            }
        }
    }

    if (showAdmin) {
        SkyAdminDialog(onDismiss = { showAdmin = false })
    }
}

/**
 * Device and graphics compatibility report.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceReportPanel(activity: FragmentActivity) {
    val report by produceState<DeviceReport?>(initialValue = null) { value = PojavDeviceBridge.report(activity) }
    val accent = AerixThemeManager.currentAccent()
    GlassPanel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(title = stringResource(R.string.aerix_device_title))
        val r = report
        if (r == null) {
            Text(stringResource(R.string.aerix_device_probing), color = AerixSurface.textSecondary, fontSize = 12.sp)
            return@GlassPanel
        }
        DeviceLine(stringResource(R.string.aerix_device_model), "${r.manufacturer} ${r.model}")
        DeviceLine(stringResource(R.string.aerix_device_soc), r.soc)
        DeviceLine(stringResource(R.string.aerix_device_android), "${r.androidRelease} (API ${r.sdk})")
        DeviceLine(
            stringResource(R.string.aerix_device_abi),
            r.abis.joinToString(", ") + " · " + r.architecture +
                if (r.is32BitOnly) " · " + stringResource(R.string.aerix_device_32bit) else ""
        )
        DeviceLine(stringResource(R.string.aerix_device_ram), stringResource(R.string.aerix_device_ram_value, r.totalRamMb, r.freeRamMb))
        DeviceLine(stringResource(R.string.aerix_device_gles), "${r.glVendor} ${r.glRenderer} · GLES ${r.glesMajor}")
        val vk = r.vulkan
        if (vk == null) {
            DeviceLine(stringResource(R.string.aerix_device_vulkan), stringResource(R.string.aerix_device_vulkan_none), AerixSurface.warning)
        } else {
            val levelText = if (vk.level >= 0) " · " + stringResource(R.string.aerix_device_vulkan_level, vk.level) else ""
            val deqpText = vk.deqpDate?.let { " · dEQP $it" } ?: ""
            DeviceLine(stringResource(R.string.aerix_device_vulkan), vk.versionString + levelText + deqpText)
            DeviceLine(
                stringResource(R.string.aerix_device_vulkan_baseline),
                stringResource(if (vk.meetsBaseline) R.string.aerix_device_vulkan_ok else R.string.aerix_device_vulkan_low),
                if (vk.meetsBaseline) AerixSurface.success else AerixSurface.warning
            )
        }
        DeviceLine(stringResource(R.string.aerix_device_current_renderer), r.currentRenderer, accent)
        Text(stringResource(R.string.aerix_device_renderers), color = AerixSurface.textSecondary, fontSize = 12.sp)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AerixSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(AerixSpacing.xs)
        ) {
            r.compatibleRenderers.forEach { MetaPill(it) }
        }
    }
}

@Composable
private fun DeviceLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = AerixSurface.textPrimary) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AerixSpacing.md)) {
        Text(label, color = AerixSurface.textMuted, fontSize = 12.sp, modifier = Modifier.weight(0.35f))
        Text(value.ifBlank { "—" }, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.65f))
    }
}
