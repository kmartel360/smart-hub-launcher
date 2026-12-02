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
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.LastPlayedLocalTrack
import com.smarthub.launcher.data.model.MediaCustomActionClassifier
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.MediaQueueTrack
import com.smarthub.launcher.data.model.MediaRepeatMode
import com.smarthub.launcher.data.model.MediaSessionInfo
import com.smarthub.launcher.data.model.MediaSourceApp
import com.smarthub.launcher.media.SmartHubMediaListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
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
    private val lastTrackPrefs = context.getSharedPreferences("smart_hub_last_media", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        MediaPlaybackState(
            hasNotificationAccess = SmartHubMediaListenerService.isAccessGranted(context),
            mediaVolumePercent = readCurrentVolumePercent(),
            lastLocalTrack = readRecentLocalTracks().firstOrNull() ?: readLastLocalTrack(),
            recentLocalTracks = readRecentLocalTracks(),
        ),
    )
    val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

    private val activeControllers = mutableListOf<MediaController>()
    private val controllerCallbacks = mutableMapOf<Int, MediaController.Callback>()
    private val compatControllers = mutableMapOf<Int, MediaControllerCompat>()
    private val compatCallbacks = mutableMapOf<Int, MediaControllerCompat.Callback>()
    private var isSessionListenerRegistered = false
    private var lastRebindRequestMillis = 0L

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

        var fetchFailed = false
        val controllers = runCatching {
            mediaSessionManager.getActiveSessions(listenerComponent)
        }.getOrElse {
            fetchFailed = true
            emptyList()
        }

        // On Android 15+, in-place APK upgrades can leave NotificationListenerService unbound
        // even though access is granted. Gently ask the system to rebind so live Now Playing recovers!
        if (controllers.isEmpty() || fetchFailed) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastRebindRequestMillis > 10_000L) {
                lastRebindRequestMillis = now
                runCatching { NotificationListenerService.requestRebind(listenerComponent) }
            }
        }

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

            runCatching {
                val compatToken = MediaSessionCompat.Token.fromToken(controller.sessionToken)
                val compat = MediaControllerCompat(context, compatToken)
                val compatCb = object : MediaControllerCompat.Callback() {
                    override fun onShuffleModeChanged(shuffleMode: Int) = emitSnapshot()
                    override fun onRepeatModeChanged(repeatMode: Int) = emitSnapshot()
                    override fun onSessionReady() = emitSnapshot()
                }
                compatControllers[tokenHash] = compat
                compatCallbacks[tokenHash] = compatCb
                compat.registerCallback(compatCb, mainHandler)
            }
        }
        emitSnapshot()
    }

    private fun clearControllers() {
        for (controller in activeControllers) {
            val tokenHash = controller.sessionToken.hashCode()
            controllerCallbacks[tokenHash]?.let { cb ->
                runCatching { controller.unregisterCallback(cb) }
            }
            compatControllers[tokenHash]?.let { compat ->
                compatCallbacks[tokenHash]?.let { cb ->
                    runCatching { compat.unregisterCallback(cb) }
                }
            }
        }
        activeControllers.clear()
        controllerCallbacks.clear()
        compatControllers.clear()
        compatCallbacks.clear()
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
            val activeInfo = infos.getOrNull(clampedIndex)
            val updatedRecent = if (activeInfo != null) {
                val track = LastPlayedLocalTrack(
                    title = activeInfo.title,
                    artist = activeInfo.artist,
                    sourceApp = activeInfo.sourceApp,
                    sourceLabel = activeInfo.sourceLabel,
                    playedAtMillis = System.currentTimeMillis(),
                )
                val merged = mergeRecentTrack(current.recentLocalTracks, track)
                saveLastLocalTrack(track)
                saveRecentLocalTracks(merged)
                merged
            } else {
                current.recentLocalTracks
            }
            current.copy(
                sessions = infos,
                selectedIndex = clampedIndex,
                mediaVolumePercent = readCurrentVolumePercent(),
                lastLocalTrack = updatedRecent.firstOrNull() ?: current.lastLocalTrack,
                recentLocalTracks = updatedRecent,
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

        val tokenHash = controller.sessionToken.hashCode()
        val compat = compatControllers[tokenHash]
        val customActions = playback?.customActions.orEmpty().map { ca ->
            MediaCustomActionClassifier.classify(
                actionId = ca.action.orEmpty(),
                label = ca.name?.toString().orEmpty(),
            )
        }
        val shuffleCustom = customActions.firstOrNull { it.kind == com.smarthub.launcher.data.model.MediaCustomActionKind.SHUFFLE }
        val repeatCustom = customActions.firstOrNull { it.kind == com.smarthub.launcher.data.model.MediaCustomActionKind.REPEAT }

        val compatShuffle = runCatching { compat?.shuffleMode ?: PlaybackStateCompat.SHUFFLE_MODE_NONE }
            .getOrDefault(PlaybackStateCompat.SHUFFLE_MODE_NONE)
        val isShuffleEnabled = when {
            compatShuffle == PlaybackStateCompat.SHUFFLE_MODE_ALL ||
                compatShuffle == PlaybackStateCompat.SHUFFLE_MODE_GROUP -> true
            shuffleCustom != null -> shuffleCustom.isActive
            else -> false
        }

        val compatRepeat = runCatching { compat?.repeatMode ?: PlaybackStateCompat.REPEAT_MODE_NONE }
            .getOrDefault(PlaybackStateCompat.REPEAT_MODE_NONE)
        val repeatMode = when (compatRepeat) {
            PlaybackStateCompat.REPEAT_MODE_ONE -> MediaRepeatMode.ONE
            PlaybackStateCompat.REPEAT_MODE_ALL, PlaybackStateCompat.REPEAT_MODE_GROUP -> MediaRepeatMode.ALL
            else -> {
                if (repeatCustom != null && repeatCustom.isActive) {
                    val lower = "${repeatCustom.actionId} ${repeatCustom.label}".lowercase()
                    if (lower.contains("one") || lower.contains("1")) MediaRepeatMode.ONE else MediaRepeatMode.ALL
                } else {
                    MediaRepeatMode.OFF
                }
            }
        }

        return MediaSessionInfo(
            sessionTokenHash = tokenHash,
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
            isShuffleEnabled = isShuffleEnabled,
            repeatMode = repeatMode,
            customActions = customActions,
            queueItems = queueTracks,
        )
    }

    private fun currentController(): MediaController? {
        val activeInfo = _state.value.activeSession ?: return activeControllers.firstOrNull()
        return activeControllers.firstOrNull {
            it.sessionToken.hashCode() == activeInfo.sessionTokenHash
        } ?: activeControllers.firstOrNull()
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
        mainHandler.postDelayed({ refreshAccessAndSessions() }, 650L)
        mainHandler.postDelayed({ refreshAccessAndSessions() }, 1_650L)
    }

    fun togglePlayPause() {
        val controller = currentController()
        if (controller != null) {
            if (isControllerPlaying(controller)) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun pause() {
        val controller = currentController()
        if (controller != null) {
            controller.transportControls.pause()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
        }
    }

    fun play() {
        val controller = currentController()
        if (controller != null) {
            controller.transportControls.play()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
        }
    }

    fun skipNext() {
        val controller = currentController()
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipPrevious() {
        val controller = currentController()
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekTo(positionMillis: Long) {
        currentController()?.transportControls?.seekTo(positionMillis.coerceAtLeast(0L))
    }

    fun skipToQueueItem(queueId: Long) {
        currentController()?.transportControls?.skipToQueueItem(queueId)
    }

    fun toggleShuffle() {
        val controller = currentController() ?: return
        val session = _state.value.activeSession
        val shuffleCustom = session?.shuffleCustomAction
        if (shuffleCustom != null) {
            triggerCustomAction(shuffleCustom.actionId)
            return
        }
        val compat = compatControllers[controller.sessionToken.hashCode()] ?: return
        val nextMode = if (session?.isShuffleEnabled == true) {
            PlaybackStateCompat.SHUFFLE_MODE_NONE
        } else {
            PlaybackStateCompat.SHUFFLE_MODE_ALL
        }
        runCatching { compat.transportControls.setShuffleMode(nextMode) }
        mainHandler.postDelayed({ emitSnapshot() }, 250L)
    }

    fun cycleRepeatMode() {
        val controller = currentController() ?: return
        val session = _state.value.activeSession
        val repeatCustom = session?.repeatCustomAction
        if (repeatCustom != null) {
            triggerCustomAction(repeatCustom.actionId)
            return
        }
        val compat = compatControllers[controller.sessionToken.hashCode()] ?: return
        val next = (session?.repeatMode ?: MediaRepeatMode.OFF).next()
        val compatMode = when (next) {
            MediaRepeatMode.OFF -> PlaybackStateCompat.REPEAT_MODE_NONE
            MediaRepeatMode.ALL -> PlaybackStateCompat.REPEAT_MODE_ALL
            MediaRepeatMode.ONE -> PlaybackStateCompat.REPEAT_MODE_ONE
        }
        runCatching { compat.transportControls.setRepeatMode(compatMode) }
        mainHandler.postDelayed({ emitSnapshot() }, 250L)
    }

    fun triggerCustomAction(actionId: String) {
        val controller = currentController() ?: return
        val matching = controller.playbackState?.customActions?.firstOrNull { it.action == actionId }
        runCatching {
            if (matching != null) {
                controller.transportControls.sendCustomAction(matching, matching.extras)
            } else {
                controller.transportControls.sendCustomAction(actionId, null)
            }
        }
        mainHandler.postDelayed({ emitSnapshot() }, 250L)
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

    fun openSpotifyUri(spotifyUri: String?): Boolean {
        if (!spotifyUri.isNullOrBlank()) {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(spotifyUri)).apply {
                setPackage(MediaSourceApp.SPOTIFY.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val opened = runCatching {
                context.startActivity(viewIntent)
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return launchSpotify()
    }

    /**
     * Resumes playback IN-PLACE without leaving Smart Hub:
     * 1. If an active MediaController exists, uses transportControls.play().
     * 2. Otherwise sends hardware KEYCODE_MEDIA_PLAY_PAUSE so the last music service
     *    (YouTube Music / Spotify) resumes right in the background and populates Now Playing!
     */
    fun resumeDefaultService(defaultService: DefaultMusicService): Boolean {
        val controller = currentController()
        if (controller != null) {
            controller.transportControls.play()
            return true
        }
        dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
        return true
    }

    /**
     * Attempts to start a specific URI (e.g. YouTube Music `watch?v=...&list=...`) or search query
     * directly on an active MediaController in the background WITHOUT launching the music app's UI.
     */
    fun playInBackgroundViaController(
        targetPackage: String,
        query: String? = null,
        uri: String? = null,
        isPlaylist: Boolean = false,
    ): Boolean {
        val controller = activeControllers.firstOrNull { it.packageName == targetPackage } ?: return false
        val actions = controller.playbackState?.actions ?: 0L
        val extras = Bundle().apply {
            if (isPlaylist && !query.isNullOrBlank()) {
                putString(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/playlist")
                putString("android.intent.extra.playlist", query)
            } else {
                putString(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            }
        }

        if (!uri.isNullOrBlank() && (actions and PlaybackState.ACTION_PLAY_FROM_URI) != 0L) {
            val sent = runCatching {
                controller.transportControls.playFromUri(Uri.parse(uri), extras)
                true
            }.getOrDefault(false)
            if (sent) {
                mainHandler.postDelayed({ refreshAccessAndSessions() }, 700L)
                return true
            }
        }

        if (!query.isNullOrBlank() && (actions and PlaybackState.ACTION_PLAY_FROM_SEARCH) != 0L) {
            val sent = runCatching {
                controller.transportControls.playFromSearch(query, extras)
                true
            }.getOrDefault(false)
            if (sent) {
                mainHandler.postDelayed({ refreshAccessAndSessions() }, 700L)
                return true
            }
        }

        return false
    }

    /**
     * Plays or opens a user-saved playlist (YouTube Music share URL, Spotify URI, or search fallback).
     */
    fun openPlaylist(name: String, uriOrUrl: String?, service: DefaultMusicService): Boolean {
        val cleanUrl = uriOrUrl?.trim().orEmpty()
        if (cleanUrl.isNotEmpty()) {
            val targeted = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                setPackage(service.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedTargeted = runCatching {
                context.startActivity(targeted)
                true
            }.getOrDefault(false)
            if (openedTargeted) return true

            val generic = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedGeneric = runCatching {
                context.startActivity(generic)
                true
            }.getOrDefault(false)
            if (openedGeneric) return true
        }
        return playFromSearch("$name playlist", service.packageName)
    }

    /**
     * Opens a specific YouTube Music song inside its playlist (`https://music.youtube.com/watch?v=...&list=...`).
     */
    fun openYouTubeMusicTrack(watchUrl: String, fallbackTitle: String): Boolean {
        if (watchUrl.isNotBlank()) {
            val targeted = Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)).apply {
                setPackage(MediaSourceApp.YOUTUBE_MUSIC.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(targeted); true }.getOrDefault(false)) {
                return true
            }
            val generic = Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(generic); true }.getOrDefault(false)) {
                return true
            }
        }
        return playFromSearch(fallbackTitle, MediaSourceApp.YOUTUBE_MUSIC.packageName)
    }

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

    /**
     * Brings Smart Hub Launcher back to the foreground straight onto the Music Split Stage
     * after an external music app (such as YouTube Music) receives a PLAY_FROM_SEARCH intent.
     */
    fun returnToSmartHubMusicStage() {
        runCatching {
            val homeIntent = Intent(context, com.smarthub.launcher.MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                putExtra(com.smarthub.launcher.MainActivity.EXTRA_OPEN_MUSIC, true)
            }
            context.startActivity(homeIntent)
        }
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

    /**
     * Jumps directly to Smart Hub's own Notification Access toggle on Android 11+ (API 30+),
     * falling back to the full app list only if the device ROM doesn't resolve the detail screen.
     */
    fun createNotificationAccessIntent(): Intent {
        val component = SmartHubMediaListenerService.componentName(context).flattenToString()
        val detailIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
            putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component)
        }
        return if (detailIntent.resolveActivity(context.packageManager) != null) {
            detailIntent
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
    }

    private fun readLastLocalTrack(): LastPlayedLocalTrack? {
        val title = lastTrackPrefs.getString("title", null)?.takeIf { it.isNotBlank() } ?: return null
        val artist = lastTrackPrefs.getString("artist", "").orEmpty()
        val pkg = lastTrackPrefs.getString("pkg", "").orEmpty()
        val sourceApp = MediaSourceApp.fromPackage(pkg)
        val label = lastTrackPrefs.getString("label", sourceApp.displayName).orEmpty()
        val at = lastTrackPrefs.getLong("played_at", 0L)
        return LastPlayedLocalTrack(
            title = title,
            artist = artist,
            sourceApp = sourceApp,
            sourceLabel = label,
            playedAtMillis = at,
        )
    }

    private fun saveLastLocalTrack(track: LastPlayedLocalTrack) {
        lastTrackPrefs.edit()
            .putString("title", track.title)
            .putString("artist", track.artist)
            .putString("pkg", track.sourceApp.packageName)
            .putString("label", track.sourceLabel)
            .putLong("played_at", track.playedAtMillis)
            .apply()
    }

    private fun readRecentLocalTracks(): List<LastPlayedLocalTrack> {
        val raw = lastTrackPrefs.getString("recent_history_json", null) ?: return listOfNotNull(readLastLocalTrack())
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<LastPlayedLocalTrack>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue
                val pkg = obj.optString("pkg").trim()
                val sourceApp = MediaSourceApp.fromPackage(pkg)
                out.add(
                    LastPlayedLocalTrack(
                        title = title,
                        artist = obj.optString("artist").trim(),
                        sourceApp = sourceApp,
                        sourceLabel = obj.optString("label").ifBlank { sourceApp.displayName },
                        playedAtMillis = obj.optLong("played_at", 0L),
                    ),
                )
            }
            out
        }.getOrDefault(listOfNotNull(readLastLocalTrack()))
    }

    private fun saveRecentLocalTracks(tracks: List<LastPlayedLocalTrack>) {
        val arr = JSONArray()
        tracks.take(10).forEach { t ->
            arr.put(
                JSONObject()
                    .put("title", t.title)
                    .put("artist", t.artist)
                    .put("pkg", t.sourceApp.packageName)
                    .put("label", t.sourceLabel)
                    .put("played_at", t.playedAtMillis),
            )
        }
        lastTrackPrefs.edit().putString("recent_history_json", arr.toString()).apply()
    }

    private fun mergeRecentTrack(
        existing: List<LastPlayedLocalTrack>,
        incoming: LastPlayedLocalTrack,
    ): List<LastPlayedLocalTrack> {
        val key = "${incoming.title.trim().lowercase()}|${incoming.artist.trim().lowercase()}"
        val deduped = existing.filterNot {
            "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" == key
        }
        return (listOf(incoming) + deduped).take(10)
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
