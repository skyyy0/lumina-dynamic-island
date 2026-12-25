package com.example.core.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.core.model.MediaTrackInfo
import com.example.core.state.IslandRuntimeBus
import com.example.core.util.ColorExtractor

/**
 * Tracks real active MediaSessions (Spotify, YouTube Music, Apple Music, etc.)
 * using Android's MediaSessionManager via the enabled NotificationListenerService.
 */
class MediaSessionTracker(
    private val context: Context,
    private val listenerComponent: ComponentName
) {
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeController: MediaController? = null
    private var lastArtBitmap: Bitmap? = null
    private var lastAccentArgb: Long = 0xFF38BDF8L
    private var lastArtTitleKey: String = ""

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentState()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentState()
        }

        override fun onSessionDestroyed() {
            detachController()
            refreshActiveSessions()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        pickBestController(controllers.orEmpty())
    }

    private val progressTicker = object : Runnable {
        override fun run() {
            val ctrl = activeController
            val state = ctrl?.playbackState
            if (ctrl != null && state != null && state.state == PlaybackState.STATE_PLAYING) {
                pushCurrentState()
                mainHandler.postDelayed(this, 1000L)
            }
        }
    }

    fun start() {
        IslandRuntimeBus.onMediaPlayPause = { togglePlayPause() }
        IslandRuntimeBus.onMediaSkipNext = { skipNext() }
        IslandRuntimeBus.onMediaSkipPrevious = { skipPrevious() }
        IslandRuntimeBus.onMediaSeekTo = { pos -> seekTo(pos) }
        IslandRuntimeBus.onOpenMediaApp = { openActiveMediaApp() }

        runCatching {
            mediaSessionManager?.addOnActiveSessionsChangedListener(
                sessionsListener,
                listenerComponent,
                mainHandler
            )
            refreshActiveSessions()
        }
    }

    fun stop() {
        mainHandler.removeCallbacks(progressTicker)
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        }
        detachController()
        IslandRuntimeBus.onMediaPlayPause = null
        IslandRuntimeBus.onMediaSkipNext = null
        IslandRuntimeBus.onMediaSkipPrevious = null
        IslandRuntimeBus.onMediaSeekTo = null
        IslandRuntimeBus.onOpenMediaApp = null
    }

    fun refreshActiveSessions() {
        runCatching {
            val controllers = mediaSessionManager?.getActiveSessions(listenerComponent).orEmpty()
            pickBestController(controllers)
        }
    }

    private fun pickBestController(controllers: List<MediaController>) {
        if (controllers.isEmpty()) {
            detachController()
            IslandRuntimeBus.updateMedia(null)
            return
        }
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        } ?: controllers.first()

        if (activeController?.sessionToken != preferred.sessionToken) {
            detachController()
            activeController = preferred
            preferred.registerCallback(controllerCallback, mainHandler)
        }
        pushCurrentState()
    }

    private fun detachController() {
        mainHandler.removeCallbacks(progressTicker)
        activeController?.let {
            runCatching { it.unregisterCallback(controllerCallback) }
        }
        activeController = null
    }

    private fun pushCurrentState() {
        val ctrl = activeController ?: run {
            IslandRuntimeBus.updateMedia(null)
            return
        }
        val meta = ctrl.metadata
        val playback = ctrl.playbackState

        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        if (title.isBlank()) {
            IslandRuntimeBus.updateMedia(null)
            return
        }

        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: resolveAppName(ctrl.packageName)

        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING

        val computedPosition = if (playback != null) {
            val base = playback.position.coerceAtLeast(0L)
            if (isPlaying && playback.lastPositionUpdateTime > 0L) {
                val elapsed = (SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime)
                    .coerceAtLeast(0L)
                val speed = if (playback.playbackSpeed > 0f) playback.playbackSpeed else 1f
                (base + (elapsed * speed).toLong()).let { pos ->
                    if (duration > 0L) pos.coerceAtMost(duration) else pos
                }
            } else {
                base
            }
        } else 0L

        val artKey = "${ctrl.packageName}|$title|$artist"
        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        if (rawArt != null && !rawArt.isRecycled && artKey != lastArtTitleKey) {
            lastArtTitleKey = artKey
            lastArtBitmap = runCatching {
                Bitmap.createScaledBitmap(rawArt, 160, 160, true)
            }.getOrNull()
            lastAccentArgb = ColorExtractor.extractVibrantColor(lastArtBitmap, defaultBrandColor(ctrl.packageName))
        } else if (rawArt == null && artKey != lastArtTitleKey) {
            lastArtTitleKey = artKey
            lastArtBitmap = null
            lastAccentArgb = defaultBrandColor(ctrl.packageName)
        }

        IslandRuntimeBus.updateMedia(
            MediaTrackInfo(
                packageName = ctrl.packageName,
                appName = resolveAppName(ctrl.packageName),
                title = title,
                artist = artist,
                album = album,
                albumArt = lastArtBitmap,
                accentColorArgb = lastAccentArgb,
                durationMs = duration,
                positionMs = computedPosition,
                isPlaying = isPlaying,
                updatedAtMs = System.currentTimeMillis()
            )
        )

        mainHandler.removeCallbacks(progressTicker)
        if (isPlaying) {
            mainHandler.postDelayed(progressTicker, 1000L)
        }
    }

    private fun togglePlayPause() {
        val ctrl = activeController ?: return
        val state = ctrl.playbackState?.state
        runCatching {
            if (state == PlaybackState.STATE_PLAYING) {
                ctrl.transportControls.pause()
            } else {
                ctrl.transportControls.play()
            }
        }
    }

    private fun skipNext() {
        runCatching { activeController?.transportControls?.skipToNext() }
    }

    private fun skipPrevious() {
        runCatching { activeController?.transportControls?.skipToPrevious() }
    }

    private fun seekTo(positionMs: Long) {
        runCatching { activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    private fun openActiveMediaApp() {
        val pkg = activeController?.packageName ?: return
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(launchIntent) }
    }

    private fun resolveAppName(pkg: String): String {
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    private fun defaultBrandColor(pkg: String): Long {
        val p = pkg.lowercase()
        return when {
            "spotify" in p -> 0xFF1DB954L
            "youtube" in p -> 0xFFFF4D6DL
            "apple" in p -> 0xFFFA4B68L
            "soundcloud" in p -> 0xFFFF7A2FL
            "deezer" in p -> 0xFFA78BFAL
            "tidal" in p -> 0xFF67E8F9L
            else -> 0xFF38BDF8L
        }
    }
}
