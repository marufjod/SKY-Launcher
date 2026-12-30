package net.kdt.pojavlaunch.aerix.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.sky.SkyBrandConfig
import java.io.File

/** Shared intro playback flag so popups, tours, and video wallpapers wait until the intro finishes. */
object AerixIntroState {
    var active by mutableStateOf(false)
        internal set
}

/**
 * Branded SKY LAUNCHER animated splash screen controlled remotely via the PHP Admin Panel.
 * Supported `loadingStyle` values: `glow_pulse`, `ripple_rings`, `bounce_logo`, `minimal_bar`,
 * `image`, and `video`. Always falls back gracefully to `glow_pulse` if cached media is missing.
 */
class AerixIntroController(
    private val activity: Activity,
    private val mainContent: View,
    private val onFinished: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val contentRoot = activity.findViewById<ViewGroup>(android.R.id.content)
    private val introContainer: FrameLayout
    private val touchBlocker: View

    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var finishing = false
    private var cleanedUp = false

    private val finishRunnable = Runnable { finishIntro(animate = true) }

    init {
        AerixIntroState.active = true
        SkyBrandConfig.ensureInitialized(activity)
        val cfg = SkyBrandConfig.current
        val bgArgb = SkyBrandConfig.parseHexColor(cfg.loadingBgHex, androidx.compose.ui.graphics.Color.Black).toArgb()
        val accentArgb = SkyBrandConfig.parseHexColor(
            cfg.loadingAccentHex,
            cfg.primaryAccentColor
        ).toArgb()
        val durationMs = cfg.loadingDurationMs.coerceIn(700, 8000).toLong()
        val titleText = cfg.loadingTitle.ifBlank { cfg.launcherName }
        val subtitleText = cfg.loadingSubtitle.ifBlank { cfg.tagline.ifBlank { "Minecraft: Java Edition on Android" } }
        val requestedStyle = cfg.loadingStyle.trim().lowercase()
        val cachedMedia = SkyBrandConfig.cachedLoadingMediaFile(activity)

        activity.window.setBackgroundDrawable(ColorDrawable(bgArgb))

        introContainer = FrameLayout(activity).apply {
            setBackgroundColor(bgArgb)
            clipChildren = false
            clipToPadding = false
        }

        val resolvedStyle = when (requestedStyle) {
            "video" -> if (cachedMedia != null && isVideoFile(cachedMedia)) "video" else "glow_pulse"
            "image" -> if (cachedMedia != null && !isVideoFile(cachedMedia)) "image" else "glow_pulse"
            "ripple_rings", "bounce_logo", "minimal_bar" -> requestedStyle
            else -> "glow_pulse"
        }

        var watchdogMs = durationMs
        when (resolvedStyle) {
            "video" -> {
                watchdogMs = maxOf(durationMs, 8_000L)
                setupVideoSplash(cachedMedia!!, accentArgb, titleText, subtitleText)
            }
            "image" -> {
                val bmp = SkyBrandConfig.decodeSampledBitmap(cachedMedia!!, 1280)
                if (bmp != null) {
                    setupImageSplash(bmp, accentArgb, titleText, subtitleText, durationMs)
                } else {
                    setupAnimatedSplash("glow_pulse", accentArgb, titleText, subtitleText, durationMs)
                }
            }
            else -> setupAnimatedSplash(resolvedStyle, accentArgb, titleText, subtitleText, durationMs)
        }

        touchBlocker = View(activity).apply {
            isClickable = true
            isFocusable = true
            setOnTouchListener { _, _ -> true }
        }

        contentRoot.addView(
            introContainer,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        contentRoot.addView(
            touchBlocker,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        handler.postDelayed(finishRunnable, watchdogMs)
    }

    private fun isVideoFile(file: File): Boolean {
        val name = file.name.lowercase()
        return name.endsWith(".mp4") || name.endsWith(".webm")
    }

    private fun setupVideoSplash(
        file: File,
        accentArgb: Int,
        titleText: String,
        subtitleText: String
    ) {
        val textureView = TextureView(activity)
        introContainer.addView(
            textureView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        val overlay = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(12), dp(24), dp(28))
            addView(TextView(activity).apply {
                text = titleText
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.12f
                gravity = Gravity.CENTER
            })
            if (subtitleText.isNotBlank()) {
                addView(TextView(activity).apply {
                    text = subtitleText
                    setTextColor(accentArgb)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(2), 0, 0)
                })
            }
        }
        introContainer.addView(
            overlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                if (cleanedUp || finishing) return
                runCatching {
                    val s = Surface(surface)
                    videoSurface = s
                    val mp = MediaPlayer().apply {
                        setDataSource(file.absolutePath)
                        setSurface(s)
                        setVolume(0f, 0f)
                        isLooping = false
                        setOnPreparedListener { player ->
                            if (cleanedUp || finishing) return@setOnPreparedListener
                            applyCenterCrop(textureView, player.videoWidth, player.videoHeight)
                            player.start()
                        }
                        setOnCompletionListener { finishIntro(animate = true) }
                        setOnErrorListener { _, _, _ ->
                            finishIntro(animate = true)
                            true
                        }
                        prepareAsync()
                    }
                    mediaPlayer = mp
                }.onFailure {
                    finishIntro(animate = true)
                }
            }

            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                val mp = mediaPlayer ?: return
                applyCenterCrop(textureView, mp.videoWidth, mp.videoHeight)
            }

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
        }
    }

    private fun applyCenterCrop(view: TextureView, videoWidth: Int, videoHeight: Int) {
        if (videoWidth <= 0 || videoHeight <= 0 || view.width <= 0 || view.height <= 0) return
        val viewRatio = view.width.toFloat() / view.height.toFloat()
        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, view.width / 2f, view.height / 2f)
        view.setTransform(matrix)
    }

    private fun setupImageSplash(
        bitmap: android.graphics.Bitmap,
        accentArgb: Int,
        titleText: String,
        subtitleText: String,
        durationMs: Long
    ) {
        val imageView = ImageView(activity).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0f
        }
        introContainer.addView(
            imageView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        val scrim = View(activity).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.TRANSPARENT, Color.argb(175, 0, 0, 0))
            )
        }
        introContainer.addView(
            scrim,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180), Gravity.BOTTOM)
        )
        val bottomStack = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), 0, dp(24), dp(26))
        }
        bottomStack.addView(TextView(activity).apply {
            text = titleText
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
        })
        if (subtitleText.isNotBlank()) {
            bottomStack.addView(TextView(activity).apply {
                text = subtitleText
                setTextColor(accentArgb)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
                setPadding(0, dp(2), 0, dp(12))
            })
        }
        val fill = addProgressBar(bottomStack, accentArgb)
        introContainer.addView(
            bottomStack,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        imageView.animate().alpha(1f).setDuration(380L).start()
        fill.animate()
            .scaleX(1f)
            .setDuration((durationMs - 180L).coerceAtLeast(400L))
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }

    private fun setupAnimatedSplash(
        style: String,
        accentArgb: Int,
        titleText: String,
        subtitleText: String,
        durationMs: Long
    ) {
        if (style == "glow_pulse") {
            val glowSize = dp(280)
            val glow = View(activity).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    gradientType = GradientDrawable.RADIAL_GRADIENT
                    gradientRadius = glowSize / 2f
                    colors = intArrayOf(
                        Color.argb(105, Color.red(accentArgb), Color.green(accentArgb), Color.blue(accentArgb)),
                        Color.TRANSPARENT
                    )
                }
                alpha = 0f
                scaleX = 0.7f
                scaleY = 0.7f
            }
            introContainer.addView(glow, FrameLayout.LayoutParams(glowSize, glowSize, Gravity.CENTER))
            glow.animate()
                .alpha(1f)
                .scaleX(1.22f)
                .scaleY(1.22f)
                .setDuration((durationMs * 0.65f).toLong().coerceAtLeast(450L))
                .setInterpolator(DecelerateInterpolator())
                .start()
        } else if (style == "ripple_rings") {
            listOf(0L, 260L).forEach { delay ->
                val ringSize = dp(180)
                val ring = View(activity).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.TRANSPARENT)
                        setStroke(dp(3), accentArgb)
                    }
                    alpha = 0.85f
                    scaleX = 0.6f
                    scaleY = 0.6f
                }
                introContainer.addView(ring, FrameLayout.LayoutParams(ringSize, ringSize, Gravity.CENTER))
                ring.animate()
                    .scaleX(1.9f)
                    .scaleY(1.9f)
                    .alpha(0f)
                    .setStartDelay(delay)
                    .setDuration((durationMs * 0.85f).toLong().coerceAtLeast(600L))
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
        }

        val centerStack = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            alpha = 0f
            scaleX = if (style == "bounce_logo") 0.55f else 0.86f
            scaleY = if (style == "bounce_logo") 0.55f else 0.86f
        }

        val logoSize = if (style == "minimal_bar") dp(92) else dp(132)
        val logoView = ImageView(activity).apply {
            val customLogo = SkyBrandConfig.loadCachedAppLogoBitmap(activity, 512)
            if (customLogo != null && !customLogo.isRecycled) {
                setImageBitmap(customLogo)
            } else {
                setImageResource(R.drawable.sky_app_logo)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        centerStack.addView(logoView, LinearLayout.LayoutParams(logoSize, logoSize))

        val titleView = TextView(activity).apply {
            text = titleText
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (style == "minimal_bar") 18f else 24f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, dp(4))
        }
        centerStack.addView(
            titleView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        if (style != "minimal_bar" && subtitleText.isNotBlank()) {
            val subtitleView = TextView(activity).apply {
                text = subtitleText
                setTextColor(accentArgb)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                letterSpacing = 0.06f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(18))
            }
            centerStack.addView(
                subtitleView,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }

        val fill = addProgressBar(centerStack, accentArgb)

        introContainer.addView(
            centerStack,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        centerStack.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(if (style == "bounce_logo") 620L else 500L)
            .setInterpolator(if (style == "bounce_logo") OvershootInterpolator(1.35f) else DecelerateInterpolator())
            .start()
        fill.animate()
            .scaleX(1f)
            .setDuration((durationMs - 180L).coerceAtLeast(400L))
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()
    }

    private fun addProgressBar(parent: LinearLayout, accentArgb: Int): View {
        val barWidth = dp(180)
        val barHeight = dp(4)
        val track = FrameLayout(activity).apply {
            background = GradientDrawable().apply {
                cornerRadius = barHeight.toFloat()
                setColor(Color.argb(60, 255, 255, 255))
            }
        }
        val fill = View(activity).apply {
            background = GradientDrawable().apply {
                cornerRadius = barHeight.toFloat()
                setColor(accentArgb)
            }
            pivotX = 0f
            scaleX = 0.08f
        }
        track.addView(fill, FrameLayout.LayoutParams(barWidth, barHeight))
        parent.addView(track, LinearLayout.LayoutParams(barWidth, barHeight))
        return fill
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        activity.resources.displayMetrics
    ).toInt()

    fun onPause() {
        finishIntro(animate = false)
    }

    fun onDestroy() {
        finishIntro(animate = false)
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.setOnPreparedListener(null)
            mediaPlayer?.setOnErrorListener(null)
            mediaPlayer?.stop()
        }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { videoSurface?.release() }
        videoSurface = null
    }

    private fun finishIntro(animate: Boolean) {
        if (cleanedUp) return
        if (finishing) {
            if (!animate) cleanup()
            return
        }
        finishing = true
        handler.removeCallbacks(finishRunnable)
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)

        mainContent.alpha = 1f
        if (!animate || activity.isFinishing || activity.isDestroyed) {
            introContainer.animate().cancel()
            cleanup()
            return
        }

        introContainer.animate()
            .alpha(0f)
            .setDuration(FADE_OUT_MS)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction { cleanup() }
            .start()
    }

    private fun cleanup() {
        if (cleanedUp) return
        cleanedUp = true
        finishing = true
        handler.removeCallbacks(finishRunnable)
        releasePlayer()
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)
        (introContainer.parent as? ViewGroup)?.removeView(introContainer)
        mainContent.alpha = 1f
        activity.window.setBackgroundDrawable(null)
        AerixIntroState.active = false
        onFinished()
    }

    companion object {
        private const val FADE_OUT_MS = 280L
    }
}
