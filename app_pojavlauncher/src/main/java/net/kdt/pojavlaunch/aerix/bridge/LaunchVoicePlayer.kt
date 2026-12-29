package net.kdt.pojavlaunch.aerix.bridge

import android.content.Context

/**
 * Legacy launch-voice hook kept as a clean no-op so old SKY voice clips never play.
 * Controlled by `SkyBrandConfig.current.launchVoiceEnabled` (disabled by default).
 */
object LaunchVoicePlayer {
    enum class Track { JAVA, FAST_CLIENT }

    fun play(context: Context, track: Track) {
        // Intentionally disabled: old SKY LAUNCHER spoken audio assets were removed for SKY LAUNCHER.
    }
}
