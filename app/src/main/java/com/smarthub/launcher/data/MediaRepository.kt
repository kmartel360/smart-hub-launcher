package com.smarthub.launcher.data

import android.app.SearchManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.MediaQueueTrack
import com.smarthub.launcher.data.model.MediaSessionInfo
import com.smarthub.launcher.data.model.MediaSourceApp
import com.smarthub.launcher.media.SmartHubMediaListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Live Media Controller repository backed by Android's [MediaSessionManager] + [AudioManager].
 * Works universally across Spotify, YouTube Music, YouTube, podcasts, and Cast with zero API keys.
 */
class MediaRepository(private val context: Context) {

    private val mediaSessionManager: MediaSessionManager =
        context.getSystemService(MediaSessionManager::class.java)
    private val audioManager: AudioManager =
        context.getSystemService(AudioManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        MediaPlaybackState(
            hasNotificationAccess = SmartHubMediaListenerService.isAccessGranted(context),
            mediaVolumePercent = readCurrentVolumePercent(),
        ),
    )
    val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

    private val activeControllers = mutableListOf<MediaController>()
    private val controllerCallbacks = mutableMapOf<Int, MediaController.Callback>()
    private var isSessionListenerRegistered = false

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateControllers(controllers.orEmpty())
        }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            _state.update { it.copy(mediaVolumePercent = readCurrentVolumePercent()) }
        }
    }

    init {
        registerVolumeListener()
        refreshAccessAndSessions()
    }

    fun onNotificationListenerConnected() {
        refreshAccessAndSessions()
    }

    fun refreshAccessAndSessions() {
        val granted = SmartHubMediaListenerService.isAccessGranted(context)
        _state.update {
            it.copy(
                hasNotificationAccess = granted,
                mediaVolumePercent = readCurrentVolumePercent(),
            )
        }

        if (!granted) {
            clearControllers()
            _state.update { it.copy(sessions = emptyList(), selectedIndex = 0) }
            return
        }

        val listenerComponent = SmartHubMediaListenerService.componentName(context)
        if (!isSessionListenerRegistered) {
            runCatching {
                mediaSessionManager.addOnActiveSessionsChangedListener(
                    sessionsChangedListener,
                    listenerComponent,
                    mainHandler,
                )
                isSessionListenerRegistered = true
            }
        }

        val controllers = runCatching {
            mediaSessionManager.getActiveSessions(listenerComponent)
        }.getOrDefault(emptyList())
        updateControllers(controllers)
    }

    private fun updateControllers(newControllers: List<MediaController>) {
        clearControllers()

        val sorted = newControllers.sortedWith(
            compareByDescending<MediaController> { isControllerPlaying(it) }
                .thenByDescending { controllerPriority(it.packageName) },
        )

        activeControllers.addAll(sorted)
        for (controller in sorted) {
            val tokenHash = controller.sessionToken.hashCode()
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = emitSnapshot()
                override fun onMetadataChanged(metadata: MediaMetadata?) = emitSnapshot()
                override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) = emitSnapshot()
                override fun onSessionDestroyed() = refreshAccessAndSessions()
            }
            controllerCallbacks[tokenHash] = cb
            runCatching { controller.registerCallback(cb, mainHandler) }
        }
        emitSnapshot()
    }

    private fun clearControllers() {
        for (controller in activeControllers) {
            val cb = controllerCallbacks[controller.sessionToken.hashCode()]
            if (cb != null) {
                runCatching { controller.unregisterCallback(cb) }
            }
        }
        activeControllers.clear()
        controllerCallbacks.clear()
    }

    private fun emitSnapshot() {
        val infos = activeControllers.mapNotNull { mapController(it) }
        _state.update { current ->
            val clampedIndex = if (infos.isEmpty()) {
                0
            } else {
                // If current selection isn't playing but session 0 is actively playing, auto-focus session 0
                val currentSelection = infos.getOrNull(current.selectedIndex)
                if (currentSelection != null && !currentSelection.isPlaying && infos.first().isPlaying) {
                    0
                } else {
                    current.selectedIndex.coerceIn(0, infos.lastIndex)
                }
            }
            current.copy(
                sessions = infos,
                selectedIndex = clampedIndex,
                mediaVolumePercent = readCurrentVolumePercent(),
            )
        }
    }

    private fun mapController(controller: MediaController): MediaSessionInfo? {
        val metadata = controller.metadata
        val playback = controller.playbackState
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.trim()
            ?: return null

        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim()
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.trim()
            ?: ""

        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim().orEmpty()
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val pkg = controller.packageName
        val sourceApp = MediaSourceApp.fromPackage(pkg)
        val sourceLabel = if (sourceApp != MediaSourceApp.OTHER) {
            sourceApp.displayName
        } else {
            runCatching {
                val appInfo = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault("Media")
        }

        val actions = playback?.actions ?: 0L
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val activeQueueId = playback?.activeQueueItemId ?: MediaSession.QueueItem.UNKNOWN_ID.toLong()
        val rawQueue = runCatching { controller.queue.orEmpty() }.getOrDefault(emptyList())
        val activeIdx = rawQueue.indexOfFirst { it.queueId == activeQueueId }
        val upcomingRaw = if (activeIdx >= 0 && activeIdx + 1 < rawQueue.size) {
            rawQueue.drop(activeIdx + 1)
        } else {
            rawQueue
        }
        val queueTracks = upcomingRaw.mapNotNull { item ->
            val desc = item.description
            val qTitle = desc.title?.toString()?.trim().orEmpty()
            if (qTitle.isEmpty()) return@mapNotNull null
            MediaQueueTrack(
                queueId = item.queueId,
                title = qTitle,
                subtitle = desc.subtitle?.toString()?.trim().orEmpty(),
            )
        }.take(12)

        return MediaSessionInfo(
            sessionTokenHash = controller.sessionToken.hashCode(),
            packageName = pkg,
            sourceApp = sourceApp,
            sourceLabel = sourceLabel,
            title = title,
            artist = artist,
            album = album,
            albumArt = art,
            isPlaying = isControllerPlaying(controller),
            positionMillis = playback?.position?.coerceAtLeast(0L) ?: 0L,
            durationMillis = duration,
            lastPositionUpdateElapsedMillis = playback?.lastPositionUpdateTime ?: 0L,
            playbackSpeed = playback?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            canSkipNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
            canSkipPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
            canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L && duration > 0L,
            queueItems = queueTracks,
        )
    }

    private fun currentController(): MediaController? {
        val activeInfo = _state.value.activeSession ?: return activeControllers.firstOrNull()
        return activeControllers.firstOrNull {
            it.sessionToken.hashCode() == activeInfo.sessionTokenHash
        } ?: activeControllers.firstOrNull()
    }

    fun togglePlayPause() {
        val controller = currentController() ?: return
        if (isControllerPlaying(controller)) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        currentController()?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        currentController()?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMillis: Long) {
        currentController()?.transportControls?.seekTo(positionMillis.coerceAtLeast(0L))
    }

    fun skipToQueueItem(queueId: Long) {
        currentController()?.transportControls?.skipToQueueItem(queueId)
    }

    fun selectNextSession() {
        _state.update { current ->
            if (current.sessions.size <= 1) current
            else current.copy(selectedIndex = (current.selectedIndex + 1) % current.sessions.size)
        }
    }

    fun openActiveMediaApp(): Boolean {
        val controller = currentController() ?: return false
        controller.sessionActivity?.let { pendingIntent ->
            val sent = runCatching {
                pendingIntent.send()
                true
            }.getOrDefault(false)
            if (sent) return true
        }
        return launchPackage(controller.packageName)
    }

    fun launchSpotify(): Boolean = launchPackage(MediaSourceApp.SPOTIFY.packageName)

    fun launchYouTubeMusic(): Boolean = launchPackage(MediaSourceApp.YOUTUBE_MUSIC.packageName)

    /**
     * Triggers "Play <query>" directly on Spotify or YouTube Music via Android's standard
     * media search intent — also ready for Gemini Live voice tool calling.
     */
    fun playFromSearch(query: String, targetPackage: String? = null): Boolean {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, query)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun setMediaVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIndex = ((clamped / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
        }
        _state.update { it.copy(mediaVolumePercent = clamped) }
    }

    fun createNotificationAccessIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    private fun launchPackage(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun readCurrentVolumePercent(): Int {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current.toFloat() / maxVol.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    private fun registerVolumeListener() {
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        context.registerReceiver(volumeReceiver, filter, Context.RECEIVER_EXPORTED)
    }

    private fun isControllerPlaying(controller: MediaController): Boolean {
        val state = controller.playbackState?.state ?: return false
        return state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
    }

    private fun controllerPriority(packageName: String): Int = when (MediaSourceApp.fromPackage(packageName)) {
        MediaSourceApp.SPOTIFY -> 3
        MediaSourceApp.YOUTUBE_MUSIC -> 3
        MediaSourceApp.YOUTUBE -> 2
        MediaSourceApp.OTHER -> 1
    }
}
