package net.kdt.pojavlaunch.aerix.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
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

/** Shared intro playback flag so popups, tours, and video wallpapers wait until the intro finishes. */
object AerixIntroState {
    var active by mutableStateOf(false)
        internal set
}

/**
 * Branded SKY LAUNCHER animated splash screen (replaces the old bundled SKY video).
 * Reads name and accent color live from [SkyBrandConfig].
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

    private var finishing = false
    private var cleanedUp = false

    private val finishRunnable = Runnable { finishIntro(animate = true) }

    init {
        AerixIntroState.active = true
        SkyBrandConfig.ensureInitialized(activity)
        val cfg = SkyBrandConfig.current
        val accentArgb = cfg.primaryAccentColor.toArgb()

        activity.window.setBackgroundDrawable(ColorDrawable(Color.BLACK))

        introContainer = FrameLayout(activity).apply {
            setBackgroundColor(Color.BLACK)
            clipChildren = false
            clipToPadding = false
        }

        // Radial cyan glow behind the logo
        val glowSize = dp(280)
        val glow = View(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                gradientType = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = glowSize / 2f
                colors = intArrayOf(
                    Color.argb(95, Color.red(accentArgb), Color.green(accentArgb), Color.blue(accentArgb)),
                    Color.TRANSPARENT
                )
            }
            alpha = 0f
            scaleX = 0.7f
            scaleY = 0.7f
        }
        introContainer.addView(
            glow,
            FrameLayout.LayoutParams(glowSize, glowSize, Gravity.CENTER)
        )

        val centerStack = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            alpha = 0f
            scaleX = 0.86f
            scaleY = 0.86f
        }

        val logoSize = dp(132)
        val logoView = ImageView(activity).apply {
            setImageResource(R.drawable.sky_app_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        centerStack.addView(logoView, LinearLayout.LayoutParams(logoSize, logoSize))

        val titleView = TextView(activity).apply {
            text = cfg.launcherName
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(4))
        }
        centerStack.addView(
            titleView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        val subtitleView = TextView(activity).apply {
            text = cfg.tagline.ifBlank { "Minecraft: Java Edition on Android" }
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

        // Minimal sleek progress bar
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
        centerStack.addView(track, LinearLayout.LayoutParams(barWidth, barHeight))

        introContainer.addView(
            centerStack,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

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

        glow.animate()
            .alpha(1f)
            .scaleX(1.15f)
            .scaleY(1.15f)
            .setDuration(900L)
            .setInterpolator(DecelerateInterpolator())
            .start()
        centerStack.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(520L)
            .setInterpolator(DecelerateInterpolator())
            .start()
        fill.animate()
            .scaleX(1f)
            .setDuration(SPLASH_DURATION_MS - 200L)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        handler.postDelayed(finishRunnable, SPLASH_DURATION_MS)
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
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)
        (introContainer.parent as? ViewGroup)?.removeView(introContainer)
        mainContent.alpha = 1f
        activity.window.setBackgroundDrawable(null)
        AerixIntroState.active = false
        onFinished()
    }

    companion object {
        private const val SPLASH_DURATION_MS = 1_650L
        private const val FADE_OUT_MS = 280L
    }
}
