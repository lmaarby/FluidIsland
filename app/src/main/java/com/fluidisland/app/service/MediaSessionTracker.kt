package com.fluidisland.app.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import com.fluidisland.app.data.model.IslandEvent
import com.fluidisland.app.data.repository.IslandStateRepository
import com.fluidisland.app.util.BitmapScaler
import com.fluidisland.app.util.ColorExtractor

class MediaSessionTracker(
    private val context: Context,
    private val listenerComponent: ComponentName
) : IslandStateRepository.MediaControlCallback {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var enabled: Boolean = true

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentMedia()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentMedia()
        }

        override fun onSessionDestroyed() {
            detachController()
            IslandStateRepository.removeEvent("media_active")
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectBestController(controllers.orEmpty())
        }

    fun start() {
        IslandStateRepository.mediaControlCallback = this
        sessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        try {
            sessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, listenerComponent)
            val current = sessionManager?.getActiveSessions(listenerComponent).orEmpty()
            selectBestController(current)
        } catch (_: SecurityException) {
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (!isEnabled) {
            IslandStateRepository.removeEvent("media_active")
        } else {
            pushCurrentMedia()
        }
    }

    fun stop() {
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {
        }
        detachController()
        IslandStateRepository.mediaControlCallback = null
        IslandStateRepository.removeEvent("media_active")
    }

    private fun selectBestController(controllers: List<MediaController>) {
        if (controllers.isEmpty()) {
            detachController()
            IslandStateRepository.removeEvent("media_active")
            return
        }

        val playing = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        val chosen = playing ?: controllers.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        } ?: controllers.first()

        if (activeController?.sessionToken != chosen.sessionToken) {
            detachController()
            activeController = chosen
            try {
                chosen.registerCallback(controllerCallback)
            } catch (_: Exception) {
            }
        }
        pushCurrentMedia()
    }

    private fun detachController() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {
        }
        activeController = null
    }

    private fun pushCurrentMedia() {
        if (!enabled) return
        val controller = activeController ?: return
        val state = controller.playbackState
        val metadata = controller.metadata

        val playState = state?.state ?: PlaybackState.STATE_NONE
        if (playState == PlaybackState.STATE_STOPPED || playState == PlaybackState.STATE_NONE) {
            IslandStateRepository.removeEvent("media_active")
            return
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Now Playing"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: controller.packageName

        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        // Downsample album art strictly for Android 17 RAM limits
        val smallArt = BitmapScaler.downsample(rawArt, 128)

        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val pos = state?.position?.coerceAtLeast(0L) ?: 0L
        val updateTime = state?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
        val speed = state?.playbackSpeed ?: 1f
        val isPlaying = playState == PlaybackState.STATE_PLAYING || playState == PlaybackState.STATE_BUFFERING

        val accent = ColorExtractor.extractVibrantAccent(smallArt)

        IslandStateRepository.upsertEvent(
            IslandEvent.Media(
                id = "media_active",
                packageName = controller.packageName,
                title = title,
                artist = artist,
                albumArt = smallArt,
                isPlaying = isPlaying,
                durationMs = duration,
                positionMs = pos,
                positionUpdateTimeMs = updateTime,
                playbackSpeed = speed,
                accentColor = accent,
                contentIntent = controller.sessionActivity
            )
        )
    }

    override fun playPause() {
        val controller = activeController ?: return
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    override fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    override fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    override fun seekTo(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs)
    }
}
