package com.smarthub.launcher.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.SpotifyConnectDevice
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.data.model.SpotifyRemoteTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.spotifyConnectStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_spotify_connect")

/**
 * Pure-Kotlin RFC 7636 OAuth 2.0 PKCE helpers and Spotify Web API JSON parsers.
 */
object SpotifyConnectProtocol {
    const val REDIRECT_URI = "smarthub://spotify-callback"
    const val AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
    const val TOKEN_URL = "https://accounts.spotify.com/api/token"
    const val API_BASE = "https://api.spotify.com/v1"
    const val SCOPES =
        "user-read-playback-state user-modify-playback-state user-read-currently-playing user-read-recently-played playlist-read-private playlist-read-collaborative"

    private const val PKCE_CHARSET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

    fun generateCodeVerifier(length: Int = 64, random: SecureRandom = SecureRandom()): String {
        val safeLen = length.coerceIn(43, 128)
        val sb = StringBuilder(safeLen)
        repeat(safeLen) {
            sb.append(PKCE_CHARSET[random.nextInt(PKCE_CHARSET.length)])
        }
        return sb.toString()
    }

    fun generateCodeChallengeS256(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun generateStateToken(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(18)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun buildAuthorizeUrl(
        clientId: String,
        codeChallenge: String,
        state: String,
    ): String {
        fun enc(v: String): String = URLEncoder.encode(v, Charsets.UTF_8.name())
        return buildString {
            append(AUTHORIZE_URL)
            append("?response_type=code")
            append("&client_id=").append(enc(clientId.trim()))
            append("&scope=").append(enc(SCOPES))
            append("&redirect_uri=").append(enc(REDIRECT_URI))
            append("&code_challenge_method=S256")
            append("&code_challenge=").append(enc(codeChallenge))
            append("&state=").append(enc(state))
        }
    }

    fun parsePlayerState(jsonString: String): SpotifyRemoteTrack? {
        if (jsonString.isBlank()) return null
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return null
        val item = root.optJSONObject("item") ?: return null
        val trackUri = item.optString("uri").trim()
        val title = item.optString("name").trim()
        if (trackUri.isEmpty() || title.isEmpty()) return null

        val artists = parseArtists(item.optJSONArray("artists"))
        val albumObj = item.optJSONObject("album")
        val albumName = albumObj?.optString("name")?.trim().orEmpty()
        val artworkUrl = pickArtworkUrl(albumObj?.optJSONArray("images"))
        val contextUri = root.optJSONObject("context")?.optString("uri")?.takeIf { it.isNotBlank() }
        val deviceObj = root.optJSONObject("device")
        val deviceName = deviceObj?.optString("name")?.takeIf { it.isNotBlank() }
        val deviceType = deviceObj?.optString("type")?.takeIf { it.isNotBlank() }

        return SpotifyRemoteTrack(
            trackUri = trackUri,
            contextUri = contextUri,
            title = title,
            artist = artists,
            album = albumName,
            artworkUrl = artworkUrl,
            deviceName = deviceName,
            deviceType = deviceType,
            isCurrentlyPlaying = root.optBoolean("is_playing", false),
            isRemoteSessionActive = true,
            progressMillis = root.optLong("progress_ms", 0L).coerceAtLeast(0L),
            durationMillis = item.optLong("duration_ms", 0L).coerceAtLeast(0L),
        )
    }

    fun parseRecentlyPlayed(jsonString: String): List<SpotifyRemoteTrack> {
        if (jsonString.isBlank()) return emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<SpotifyRemoteTrack>()
        val seenUris = mutableSetOf<String>()

        for (i in 0 until items.length()) {
            val entry = items.optJSONObject(i) ?: continue
            val track = entry.optJSONObject("track") ?: continue
            val trackUri = track.optString("uri").trim()
            val title = track.optString("name").trim()
            if (trackUri.isEmpty() || title.isEmpty() || !seenUris.add(trackUri)) continue

            val albumObj = track.optJSONObject("album")
            val contextUri = entry.optJSONObject("context")?.optString("uri")?.takeIf { it.isNotBlank() }
            result.add(
                SpotifyRemoteTrack(
                    trackUri = trackUri,
                    contextUri = contextUri,
                    title = title,
                    artist = parseArtists(track.optJSONArray("artists")),
                    album = albumObj?.optString("name")?.trim().orEmpty(),
                    artworkUrl = pickArtworkUrl(albumObj?.optJSONArray("images")),
                    deviceName = null,
                    deviceType = null,
                    isCurrentlyPlaying = false,
                    isRemoteSessionActive = false,
                    progressMillis = 0L,
                    durationMillis = track.optLong("duration_ms", 0L).coerceAtLeast(0L),
                    playedAtIso = entry.optString("played_at").takeIf { it.isNotBlank() },
                ),
            )
        }
        return result
    }

    fun parseDevices(jsonString: String): List<SpotifyConnectDevice> {
        if (jsonString.isBlank()) return emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("devices") ?: return emptyList()
        val out = mutableListOf<SpotifyConnectDevice>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            out.add(
                SpotifyConnectDevice(
                    id = id,
                    name = name,
                    type = obj.optString("type").trim(),
                    isActive = obj.optBoolean("is_active", false),
                    volumePercent = if (obj.isNull("volume_percent")) null else obj.optInt("volume_percent"),
                ),
            )
        }
        return out
    }

    fun parseUserPlaylists(jsonString: String): List<HubPlaylistItem> {
        if (jsonString.isBlank()) return emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<HubPlaylistItem>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            val uri = obj.optString("uri").trim()
            if (id.isEmpty() || name.isEmpty() || uri.isEmpty()) continue
            val tracksTotal = obj.optJSONObject("tracks")?.optInt("total", 0)?.coerceAtLeast(0) ?: 0
            val ownerName = obj.optJSONObject("owner")?.optString("display_name")?.trim().orEmpty()
            val subtitle = buildList {
                if (tracksTotal > 0) add("$tracksTotal tracks")
                if (ownerName.isNotEmpty()) add("By $ownerName")
            }.joinToString(" · ").ifEmpty { "Spotify Playlist" }
            out.add(
                HubPlaylistItem(
                    id = "sp_$id",
                    name = name,
                    subtitle = subtitle,
                    service = DefaultMusicService.SPOTIFY,
                    uriOrUrl = uri,
                    artworkUrl = pickArtworkUrl(obj.optJSONArray("images")),
                    trackCount = tracksTotal,
                    isSyncedFromSpotify = true,
                ),
            )
        }
        return out
    }

    /**
     * Picks the best Spotify Connect device representing this tablet (e.g. Lenovo Tab Plus).
     */
    fun findTabletDevice(
        devices: List<SpotifyConnectDevice>,
        deviceModel: String = Build.MODEL.orEmpty(),
        deviceBrand: String = Build.BRAND.orEmpty(),
    ): SpotifyConnectDevice? {
        if (devices.isEmpty()) return null
        val modelTokens = listOf(deviceModel, deviceBrand)
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }

        // 1. Exact/substring match against hardware model or brand (e.g. "TB351FU", "Lenovo")
        devices.firstOrNull { dev ->
            val lowerName = dev.name.lowercase()
            modelTokens.any { token -> lowerName.contains(token) }
        }?.let { return it }

        // 2. Any Spotify Connect device reported as Tablet
        devices.firstOrNull { it.type.equals("Tablet", ignoreCase = true) }?.let { return it }

        // 3. Name explicitly contains "tab" or "tablet"
        devices.firstOrNull {
            val lower = it.name.lowercase()
            lower.contains("tab") || lower.contains("tablet")
        }?.let { return it }

        return null
    }

    private fun parseArtists(arr: JSONArray?): String {
        if (arr == null || arr.length() == 0) return ""
        val names = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
            if (name.isNotEmpty()) names.add(name)
        }
        return names.joinToString(", ")
    }

    private fun pickArtworkUrl(images: JSONArray?): String? {
        if (images == null || images.length() == 0) return null
        // Prefer medium-size image (~300px) if present, else first available
        for (i in 0 until images.length()) {
            val obj = images.optJSONObject(i) ?: continue
            val width = obj.optInt("width", 0)
            val url = obj.optString("url").trim()
            if (url.isNotEmpty() && width in 200..400) return url
        }
        return images.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }
    }
}

/**
 * Handles Spotify Connect OAuth 2.0 PKCE sign-in, cross-device playback discovery
 * (seeing what was playing in the car / on phone), and 1-tap transfer to this tablet.
 */
class SpotifyConnectRepository(private val context: Context) {

    private object Keys {
        val CLIENT_ID = stringPreferencesKey("spotify_client_id")
        val ACCESS_TOKEN = stringPreferencesKey("spotify_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("spotify_refresh_token")
        val EXPIRES_AT_MILLIS = longPreferencesKey("spotify_expires_at_millis")
        val USER_DISPLAY_NAME = stringPreferencesKey("spotify_user_display_name")
        val PENDING_VERIFIER = stringPreferencesKey("spotify_pending_verifier")
        val PENDING_STATE = stringPreferencesKey("spotify_pending_state")
    }

    private val _state = MutableStateFlow(SpotifyConnectState())
    val state: StateFlow<SpotifyConnectState> = _state.asStateFlow()

    private val artworkCache = mutableMapOf<String, Bitmap>()

    suspend fun initializeAndRefresh() {
        val prefs = context.spotifyConnectStore.data.first()
        val clientId = prefs[Keys.CLIENT_ID].orEmpty()
        val refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty()
        val accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val userName = prefs[Keys.USER_DISPLAY_NAME].orEmpty()
        val connected = clientId.isNotBlank() && (refreshToken.isNotBlank() || accessToken.isNotBlank())

        _state.update {
            it.copy(
                clientId = clientId,
                isConnected = connected,
                userDisplayName = userName,
            )
        }

        if (connected) {
            refreshRemoteState()
        }
    }

    suspend fun saveClientId(rawClientId: String) {
        val clean = rawClientId.trim()
        context.spotifyConnectStore.edit { it[Keys.CLIENT_ID] = clean }
        _state.update { it.copy(clientId = clean, errorMessage = null) }
    }

    /**
     * Generates a PKCE challenge, persists verifier + state, and opens the browser for Spotify login.
     */
    suspend fun beginPkceSignIn(rawClientId: String): Pair<Boolean, String> {
        val clientId = rawClientId.trim().ifBlank { _state.value.clientId.trim() }
        if (clientId.isEmpty()) {
            return false to "Enter your Spotify Developer Client ID first"
        }

        val verifier = SpotifyConnectProtocol.generateCodeVerifier()
        val challenge = SpotifyConnectProtocol.generateCodeChallengeS256(verifier)
        val stateToken = SpotifyConnectProtocol.generateStateToken()

        context.spotifyConnectStore.edit { prefs ->
            prefs[Keys.CLIENT_ID] = clientId
            prefs[Keys.PENDING_VERIFIER] = verifier
            prefs[Keys.PENDING_STATE] = stateToken
        }
        _state.update { it.copy(clientId = clientId, errorMessage = null, statusMessage = "Waiting for Spotify sign-in...") }

        val authUrl = SpotifyConnectProtocol.buildAuthorizeUrl(
            clientId = clientId,
            codeChallenge = challenge,
            state = stateToken,
        )
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        return if (launched) {
            true to "Opened Spotify sign-in in browser"
        } else {
            false to "No browser available to complete Spotify sign-in"
        }
    }

    /**
     * Completes PKCE token exchange when Android routes `smarthub://spotify-callback?code=...&state=...`
     * back into MainActivity.
     */
    suspend fun handleAuthCallback(callbackUri: Uri): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val error = callbackUri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            val msg = "Spotify sign-in cancelled ($error)"
            _state.update { it.copy(errorMessage = msg, statusMessage = null) }
            return@withContext false to msg
        }

        val code = callbackUri.getQueryParameter("code").orEmpty()
        val returnedState = callbackUri.getQueryParameter("state").orEmpty()
        val prefs = context.spotifyConnectStore.data.first()
        val expectedState = prefs[Keys.PENDING_STATE].orEmpty()
        val verifier = prefs[Keys.PENDING_VERIFIER].orEmpty()
        val clientId = prefs[Keys.CLIENT_ID].orEmpty()

        if (code.isBlank() || verifier.isBlank() || clientId.isBlank()) {
            val msg = "Spotify callback missing code or verifier — try signing in again"
            _state.update { it.copy(errorMessage = msg, statusMessage = null) }
            return@withContext false to msg
        }
        if (expectedState.isNotBlank() && returnedState != expectedState) {
            val msg = "Spotify auth state mismatch — try signing in again"
            _state.update { it.copy(errorMessage = msg, statusMessage = null) }
            return@withContext false to msg
        }

        _state.update { it.copy(isLoading = true, errorMessage = null, statusMessage = "Connecting Spotify...") }

        val form = mapOf(
            "grant_type" to "authorization_code",
            "code" to code,
            "redirect_uri" to SpotifyConnectProtocol.REDIRECT_URI,
            "client_id" to clientId,
            "code_verifier" to verifier,
        )
        val (httpCode, body) = postForm(SpotifyConnectProtocol.TOKEN_URL, form)
        if (httpCode !in 200..299) {
            val errDetail = runCatching {
                JSONObject(body).optString("error_description").ifBlank { JSONObject(body).optString("error") }
            }.getOrDefault("HTTP $httpCode")
            val msg = "Spotify token error: $errDetail"
            _state.update { it.copy(isLoading = false, errorMessage = msg, statusMessage = null) }
            return@withContext false to msg
        }

        val json = runCatching { JSONObject(body) }.getOrNull()
        val accessToken = json?.optString("access_token").orEmpty()
        val refreshToken = json?.optString("refresh_token").orEmpty()
        val expiresInSec = json?.optLong("expires_in", 3600L) ?: 3600L

        if (accessToken.isBlank()) {
            val msg = "Spotify returned an empty access token"
            _state.update { it.copy(isLoading = false, errorMessage = msg, statusMessage = null) }
            return@withContext false to msg
        }

        val expiresAt = System.currentTimeMillis() + (expiresInSec - 60L).coerceAtLeast(60L) * 1000L
        val profileName = fetchUserDisplayName(accessToken).ifBlank { "Spotify Account" }

        context.spotifyConnectStore.edit { p ->
            p[Keys.ACCESS_TOKEN] = accessToken
            if (refreshToken.isNotBlank()) p[Keys.REFRESH_TOKEN] = refreshToken
            p[Keys.EXPIRES_AT_MILLIS] = expiresAt
            p[Keys.USER_DISPLAY_NAME] = profileName
            p.remove(Keys.PENDING_VERIFIER)
            p.remove(Keys.PENDING_STATE)
        }

        _state.update {
            it.copy(
                isConnected = true,
                userDisplayName = profileName,
                isLoading = false,
                errorMessage = null,
                statusMessage = "Connected as $profileName",
            )
        }

        refreshRemoteState()
        true to "Connected Spotify ($profileName)"
    }

    suspend fun disconnect() {
        context.spotifyConnectStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.EXPIRES_AT_MILLIS)
            prefs.remove(Keys.USER_DISPLAY_NAME)
            prefs.remove(Keys.PENDING_VERIFIER)
            prefs.remove(Keys.PENDING_STATE)
        }
        _state.update { current ->
            SpotifyConnectState(
                clientId = current.clientId,
                isConnected = false,
                statusMessage = "Disconnected Spotify",
            )
        }
    }

    /**
     * Fetches active Spotify playback across all devices (car/phone/desktop) and recently played tracks.
     */
    suspend fun refreshRemoteState() = withContext(Dispatchers.IO) {
        val token = getValidAccessToken() ?: return@withContext
        _state.update { it.copy(isLoading = true, errorMessage = null) }

        val (playerCode, playerBody) = apiRequest("GET", "/me/player", token)
        val activeTrack = if (playerCode == 200) {
            SpotifyConnectProtocol.parsePlayerState(playerBody)
        } else {
            null
        }

        val (recentCode, recentBody) = apiRequest("GET", "/me/player/recently-played?limit=5", token)
        val recentRaw = if (recentCode == 200) {
            SpotifyConnectProtocol.parseRecentlyPlayed(recentBody)
        } else {
            emptyList()
        }

        val (devicesCode, devicesBody) = apiRequest("GET", "/me/player/devices", token)
        val devices = if (devicesCode == 200) {
            SpotifyConnectProtocol.parseDevices(devicesBody)
        } else {
            emptyList()
        }

        val (playlistsCode, playlistsBody) = apiRequest("GET", "/me/playlists?limit=25", token)
        val playlistsRaw = if (playlistsCode == 200) {
            SpotifyConnectProtocol.parseUserPlaylists(playlistsBody)
        } else {
            _state.value.playlists
        }

        if (playerCode == 401 || recentCode == 401) {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Spotify session expired — tap Sign in with Spotify to reconnect",
                )
            }
            return@withContext
        }

        val heroRaw = activeTrack ?: recentRaw.firstOrNull()
        val heroWithArt = heroRaw?.let { track ->
            val bmp = track.artworkUrl?.let { loadBitmapCached(it) }
            track.copy(artworkBitmap = bmp)
        }

        val recentWithArt = recentRaw.map { track ->
            val bmp = track.artworkUrl?.let { artworkCache[it] }
            track.copy(artworkBitmap = bmp)
        }

        val playlistsWithArt = playlistsRaw.mapIndexed { idx, pl ->
            val bmp = if (idx < 8) {
                pl.artworkUrl?.let { loadBitmapCached(it) }
            } else {
                pl.artworkUrl?.let { artworkCache[it] }
            }
            pl.copy(artworkBitmap = bmp)
        }

        _state.update {
            it.copy(
                isLoading = false,
                currentOrRecentTrack = heroWithArt,
                recentTracks = recentWithArt,
                playlists = playlistsWithArt,
                availableDevices = devices,
                lastSyncedAtMillis = System.currentTimeMillis(),
                statusMessage = when {
                    heroWithArt?.isCurrentlyPlaying == true && !heroWithArt.deviceName.isNullOrBlank() ->
                        "Playing on ${heroWithArt.deviceName}"
                    heroWithArt?.isRemoteSessionActive == true && !heroWithArt.deviceName.isNullOrBlank() ->
                        "Paused on ${heroWithArt.deviceName}"
                    heroWithArt != null ->
                        "Ready to continue your last track"
                    else ->
                        "Connected · No recent Spotify history yet"
                },
            )
        }
    }

    /**
     * Transfers active playback (from car/phone) or starts a recently-played track on this tablet.
     * If Spotify on the tablet isn't awake as a Spotify Connect device yet, wakes it cleanly and retries transfer.
     */
    suspend fun continueOnTablet(
        specificTrack: SpotifyRemoteTrack? = null,
        onWakeLocalSpotify: (String?) -> Boolean,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val token = getValidAccessToken()
            ?: return@withContext false to "Connect Spotify in Settings first"

        _state.update { it.copy(isTransferring = true, errorMessage = null) }

        val targetTrack = specificTrack ?: _state.value.currentOrRecentTrack
        val devices = fetchDevicesNow(token)
        var tabletDevice = SpotifyConnectProtocol.findTabletDevice(devices)

        // If the tablet isn't registered in Spotify Connect yet, wake Spotify locally first
        if (tabletDevice == null) {
            val wakeUri = if (specificTrack != null || targetTrack?.isRemoteSessionActive != true) {
                targetTrack?.trackUri
            } else {
                null
            }
            val woke = withContext(Dispatchers.Main) { onWakeLocalSpotify(wakeUri) }
            if (!woke) {
                _state.update { it.copy(isTransferring = false) }
                return@withContext false to "Spotify app is not installed on this tablet"
            }

            // Wait briefly for Spotify on tablet to register as a Spotify Connect target
            repeat(3) {
                delay(1_100L)
                val refreshed = fetchDevicesNow(token)
                tabletDevice = SpotifyConnectProtocol.findTabletDevice(refreshed)
                if (tabletDevice != null) return@repeat
            }
        }

        val resolvedTablet = tabletDevice
        if (resolvedTablet == null) {
            _state.update { it.copy(isTransferring = false) }
            // We already opened Spotify directly to the track if wakeUri was provided
            return@withContext true to "Opened Spotify on tablet to continue playback"
        }

        val transferResult: Pair<Int, String> = if (specificTrack == null && targetTrack?.isRemoteSessionActive == true) {
            // Live transfer from car/phone to tablet via Spotify Connect!
            val body = JSONObject()
                .put("device_ids", JSONArray().put(resolvedTablet.id))
                .put("play", true)
                .toString()
            apiRequest("PUT", "/me/player", token, body)
        } else if (targetTrack != null) {
            // Start recently played track (preserving playlist/album context when available)
            val payload = JSONObject()
            if (!targetTrack.contextUri.isNullOrBlank() && !targetTrack.contextUri.startsWith("spotify:artist:")) {
                payload.put("context_uri", targetTrack.contextUri)
                payload.put("offset", JSONObject().put("uri", targetTrack.trackUri))
            } else {
                payload.put("uris", JSONArray().put(targetTrack.trackUri))
            }
            val encodedId = URLEncoder.encode(resolvedTablet.id, Charsets.UTF_8.name())
            apiRequest("PUT", "/me/player/play?device_id=$encodedId", token, payload.toString())
        } else {
            val body = JSONObject()
                .put("device_ids", JSONArray().put(resolvedTablet.id))
                .put("play", true)
                .toString()
            apiRequest("PUT", "/me/player", token, body)
        }

        _state.update { it.copy(isTransferring = false) }

        if (transferResult.first in 200..299) {
            delay(600L)
            refreshRemoteState()
            true to "Continuing on ${resolvedTablet.name}"
        } else if (transferResult.first == 403) {
            // Spotify Connect transfer requires Spotify Premium — gracefully fall back to opening track in app
            withContext(Dispatchers.Main) { onWakeLocalSpotify(targetTrack?.trackUri) }
            true to "Spotify Connect transfer requires Premium — opened track in Spotify"
        } else {
            val msg = "Transfer returned HTTP ${transferResult.first} — opening Spotify"
            withContext(Dispatchers.Main) { onWakeLocalSpotify(targetTrack?.trackUri) }
            false to msg
        }
    }

    /**
     * Searches Spotify Web API (`GET /v1/search`) and starts playback directly on this tablet via
     * Spotify Connect WITHOUT ever leaving Smart Hub's front end!
     */
    suspend fun searchAndPlayOnTablet(
        query: String,
        onWakeLocalSpotify: (String?) -> Boolean,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext false to "Empty music query"
        val token = getValidAccessToken()
            ?: return@withContext false to "Spotify Connect not signed in"

        val encoded = URLEncoder.encode(cleanQuery, Charsets.UTF_8.name())
        val (searchCode, searchBody) = apiRequest("GET", "/search?q=$encoded&type=track,artist,playlist&limit=1", token)
        if (searchCode !in 200..299) {
            return@withContext false to "Spotify search failed (HTTP $searchCode)"
        }

        val root = runCatching { JSONObject(searchBody) }.getOrNull()
            ?: return@withContext false to "Invalid Spotify search response"

        val firstTrack = root.optJSONObject("tracks")?.optJSONArray("items")?.optJSONObject(0)
        val firstArtist = root.optJSONObject("artists")?.optJSONArray("items")?.optJSONObject(0)
        val firstPlaylist = root.optJSONObject("playlists")?.optJSONArray("items")?.optJSONObject(0)

        val chosenTrackUri = firstTrack?.optString("uri")?.takeIf { it.isNotBlank() }
        val chosenContextUri = firstPlaylist?.optString("uri")?.takeIf { it.isNotBlank() }
            ?: firstArtist?.optString("uri")?.takeIf { it.isNotBlank() }
        val chosenLabel = firstTrack?.optString("name")?.takeIf { it.isNotBlank() }
            ?: firstArtist?.optString("name")?.takeIf { it.isNotBlank() }
            ?: cleanQuery

        if (chosenTrackUri == null && chosenContextUri == null) {
            return@withContext false to "No Spotify match for \"$cleanQuery\""
        }

        val devices = fetchDevicesNow(token)
        var tabletDevice = SpotifyConnectProtocol.findTabletDevice(devices)
        if (tabletDevice == null) {
            // Wake Spotify briefly if this tablet hasn't registered as a Connect target yet
            val woke = withContext(Dispatchers.Main) { onWakeLocalSpotify(chosenTrackUri ?: chosenContextUri) }
            if (!woke) return@withContext false to "Spotify app is not installed"
            repeat(2) {
                delay(1_100L)
                tabletDevice = SpotifyConnectProtocol.findTabletDevice(fetchDevicesNow(token))
                if (tabletDevice != null) return@repeat
            }
        }

        val resolved = tabletDevice
        if (resolved == null) {
            return@withContext true to "Playing \"$chosenLabel\" on Spotify"
        }

        val payload = JSONObject()
        if (chosenTrackUri != null) {
            payload.put("uris", JSONArray().put(chosenTrackUri))
        } else if (chosenContextUri != null) {
            payload.put("context_uri", chosenContextUri)
        }
        val encodedId = URLEncoder.encode(resolved.id, Charsets.UTF_8.name())
        val (playCode, _) = apiRequest("PUT", "/me/player/play?device_id=$encodedId", token, payload.toString())
        if (playCode in 200..299) {
            delay(400L)
            refreshRemoteState()
            true to "Playing \"$chosenLabel\" on ${resolved.name}"
        } else {
            false to "Spotify playback returned HTTP $playCode"
        }
    }

    /**
     * Starts a Spotify playlist (`spotify:playlist:...`) directly on this tablet via Spotify Connect
     * without kicking the user out of Smart Hub's Glass Horizon UI.
     */
    suspend fun playPlaylistOnTablet(
        playlistName: String,
        playlistUri: String,
        onWakeLocalSpotify: (String?) -> Boolean,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val token = getValidAccessToken()
            ?: return@withContext false to "Spotify Connect not signed in"

        _state.update { it.copy(isTransferring = true, errorMessage = null) }

        val devices = fetchDevicesNow(token)
        var tabletDevice = SpotifyConnectProtocol.findTabletDevice(devices)
        if (tabletDevice == null) {
            val woke = withContext(Dispatchers.Main) { onWakeLocalSpotify(playlistUri) }
            if (!woke) {
                _state.update { it.copy(isTransferring = false) }
                return@withContext false to "Spotify app is not installed on this tablet"
            }
            repeat(2) {
                delay(1_100L)
                tabletDevice = SpotifyConnectProtocol.findTabletDevice(fetchDevicesNow(token))
                if (tabletDevice != null) return@repeat
            }
        }

        val resolved = tabletDevice
        if (resolved == null) {
            _state.update { it.copy(isTransferring = false) }
            return@withContext true to "Opened \"$playlistName\" in Spotify"
        }

        val payload = JSONObject().put("context_uri", playlistUri).toString()
        val encodedId = URLEncoder.encode(resolved.id, Charsets.UTF_8.name())
        val (playCode, _) = apiRequest("PUT", "/me/player/play?device_id=$encodedId", token, payload)
        _state.update { it.copy(isTransferring = false) }

        if (playCode in 200..299) {
            delay(450L)
            refreshRemoteState()
            true to "Playing \"$playlistName\" on ${resolved.name}"
        } else if (playCode == 403) {
            withContext(Dispatchers.Main) { onWakeLocalSpotify(playlistUri) }
            true to "Opened \"$playlistName\" in Spotify (Premium required for remote control)"
        } else {
            withContext(Dispatchers.Main) { onWakeLocalSpotify(playlistUri) }
            false to "Opened \"$playlistName\" in Spotify"
        }
    }

    private suspend fun fetchDevicesNow(token: String): List<SpotifyConnectDevice> {
        val (code, body) = apiRequest("GET", "/me/player/devices", token)
        return if (code == 200) SpotifyConnectProtocol.parseDevices(body) else emptyList()
    }

    private suspend fun getValidAccessToken(): String? {
        val prefs = context.spotifyConnectStore.data.first()
        val clientId = prefs[Keys.CLIENT_ID].orEmpty()
        val accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty()
        val refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty()
        val expiresAt = prefs[Keys.EXPIRES_AT_MILLIS] ?: 0L

        if (clientId.isBlank()) return null
        if (accessToken.isNotBlank() && System.currentTimeMillis() < expiresAt) {
            return accessToken
        }
        if (refreshToken.isBlank()) return accessToken.ifBlank { null }

        val form = mapOf(
            "grant_type" to "refresh_token",
            "refresh_token" to refreshToken,
            "client_id" to clientId,
        )
        val (httpCode, body) = postForm(SpotifyConnectProtocol.TOKEN_URL, form)
        if (httpCode !in 200..299) {
            return accessToken.ifBlank { null }
        }
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val newAccess = json.optString("access_token").orEmpty()
        val newRefresh = json.optString("refresh_token").orEmpty()
        val expiresIn = json.optLong("expires_in", 3600L)
        if (newAccess.isBlank()) return null

        val newExpiresAt = System.currentTimeMillis() + (expiresIn - 60L).coerceAtLeast(60L) * 1000L
        context.spotifyConnectStore.edit { p ->
            p[Keys.ACCESS_TOKEN] = newAccess
            if (newRefresh.isNotBlank()) p[Keys.REFRESH_TOKEN] = newRefresh
            p[Keys.EXPIRES_AT_MILLIS] = newExpiresAt
        }
        return newAccess
    }

    private fun fetchUserDisplayName(accessToken: String): String {
        val (code, body) = apiRequest("GET", "/me", accessToken)
        if (code !in 200..299) return ""
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("display_name").ifBlank { obj.optString("id") }
        }.getOrDefault("")
    }

    private fun apiRequest(
        method: String,
        path: String,
        accessToken: String,
        jsonBody: String? = null,
    ): Pair<Int, String> {
        return runCatching {
            val conn = (URL(SpotifyConnectProtocol.API_BASE + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 9_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
                if (jsonBody != null) {
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                }
            }
            if (jsonBody != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            conn.disconnect()
            code to body
        }.getOrDefault(0 to "")
    }

    private fun postForm(url: String, params: Map<String, String>): Pair<Int, String> {
        return runCatching {
            val encoded = params.entries.joinToString("&") { (k, v) ->
                "${URLEncoder.encode(k, Charsets.UTF_8.name())}=${URLEncoder.encode(v, Charsets.UTF_8.name())}"
            }
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9_000
                readTimeout = 10_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                doOutput = true
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(encoded) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            conn.disconnect()
            code to body
        }.getOrDefault(0 to "")
    }

    private fun loadBitmapCached(urlString: String): Bitmap? {
        artworkCache[urlString]?.let { return it }
        val bmp = runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
            }
            val decoded = conn.inputStream.use { BitmapFactory.decodeStream(it) }
            conn.disconnect()
            decoded
        }.getOrNull()
        if (bmp != null) {
            if (artworkCache.size > 16) artworkCache.clear()
            artworkCache[urlString] = bmp
        }
        return bmp
    }
}
