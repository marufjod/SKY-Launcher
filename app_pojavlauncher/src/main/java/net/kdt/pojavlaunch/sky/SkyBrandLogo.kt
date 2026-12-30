package net.kdt.pojavlaunch.sky

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Displays the live Admin-controlled launcher logo (`SkyBrandConfig.current.appLogoUrl`) when set
 * and reachable/cached, falling back seamlessly to the bundled drawable resource.
 */
@Composable
fun SkyBrandLogoImage(
    @DrawableRes fallbackRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    val logoUrl = SkyBrandConfig.current.appLogoUrl.trim()
    val configRev = SkyBrandConfig.configRevision
    val memBmp = SkyBrandConfig.cachedAppLogoBitmap

    var remoteBitmap by remember(logoUrl, configRev) {
        mutableStateOf<ImageBitmap?>(
            if (logoUrl.isNotEmpty() && memBmp != null && !memBmp.isRecycled) {
                runCatching { memBmp.asImageBitmap() }.getOrNull()
            } else null
        )
    }

    LaunchedEffect(logoUrl, configRev) {
        if (!SkyBrandConfig.isSafeHttpUrl(logoUrl)) {
            remoteBitmap = null
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            SkyBrandConfig.loadCachedAppLogoBitmap(context, 512)
                ?: SkyBrandConfig.loadCachedBitmap(context, logoUrl, "app_logo", 512)
        }
        remoteBitmap = if (loaded != null && !loaded.isRecycled) {
            runCatching { loaded.asImageBitmap() }.getOrNull()
        } else {
            null
        }
    }

    val bmp = remoteBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
