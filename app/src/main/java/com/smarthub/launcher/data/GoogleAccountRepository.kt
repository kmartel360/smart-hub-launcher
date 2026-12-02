package com.smarthub.launcher.data

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.smarthub.launcher.data.model.GmailSummaryItem
import com.smarthub.launcher.data.model.GoogleAccountState
import com.smarthub.launcher.data.model.HubTaskItem
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

private val Context.googleAccountStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_google_account")

sealed interface GoogleAuthBeginResult {
    data class NeedsConsent(val intentSender: IntentSender) : GoogleAuthBeginResult
    data class Connected(val message: String) : GoogleAuthBeginResult
    data class Failed(val message: String) : GoogleAuthBeginResult
}

/**
 * Native Android Google Account Hub powered by Google Play Services `AuthorizationClient`.
 * Unlocks with a single 1-tap tablet sign-in (zero client ID or password typed into the app):
 * - YouTube Music Created Playlists & Track Browsing (YouTube Data API v3)
 * - Two-Way Google Tasks Sync (Google Tasks API)
 * - Voice Calendar Event Creation (Google Calendar API)
 * - Unread Inbox Briefing via Gemini (Gmail API)
 */
class GoogleAccountRepository(private val context: Context) {

    private object Keys {
        val CONNECTED = booleanPreferencesKey("google_connected")
        val ACCOUNT_LABEL = stringPreferencesKey("google_account_label")
    }

    private val _state = MutableStateFlow(GoogleAccountState())
    val state: StateFlow<GoogleAccountState> = _state.asStateFlow()

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedTokenAtMillis: Long = 0L

    private val artworkCache = mutableMapOf<String, Bitmap>()

    private fun buildAuthRequest(): AuthorizationRequest {
        return AuthorizationRequest.builder()
            .setRequestedScopes(GoogleAccountProtocol.ALL_SCOPES.map { Scope(it) })
            .build()
    }

    suspend fun initializeAndSyncIfConnected() {
        val prefs = context.googleAccountStore.data.first()
        val wasConnected = prefs[Keys.CONNECTED] ?: false
        val savedLabel = prefs[Keys.ACCOUNT_LABEL].orEmpty()
        _state.update {
            it.copy(
                isConnected = wasConnected,
                accountLabel = savedLabel,
            )
        }
        if (wasConnected) {
            val token = obtainSilentAccessToken()
            if (token != null) {
                syncAll()
            } else {
                _state.update {
                    it.copy(statusMessage = "Tap Connect Google Account to refresh permissions")
                }
            }
        }
    }

    /**
     * Initiates native 1-tap Google Account authorization via Google Play Services.
     */
    suspend fun beginConnect(): GoogleAuthBeginResult {
        _state.update { it.copy(isAuthorizing = true, errorMessage = null, statusMessage = "Connecting Google Account...") }
        val authRes = runAuthorizeCall()
        if (authRes.isFailure) {
            val ex = authRes.exceptionOrNull()
            val friendly = formatAuthError(ex)
            _state.update { it.copy(isAuthorizing = false, errorMessage = friendly, statusMessage = null) }
            return GoogleAuthBeginResult.Failed(friendly)
        }

        val result = authRes.getOrThrow()
        if (result.hasResolution() && result.pendingIntent != null) {
            return GoogleAuthBeginResult.NeedsConsent(result.pendingIntent!!.intentSender)
        }

        val token = result.accessToken
        if (token.isNullOrBlank()) {
            val msg = "Google authorization did not return an access token"
            _state.update { it.copy(isAuthorizing = false, errorMessage = msg, statusMessage = null) }
            return GoogleAuthBeginResult.Failed(msg)
        }

        onAccessTokenAcquired(token)
        return GoogleAuthBeginResult.Connected("Connected Google Account")
    }

    /**
     * Completes native Google Account authorization when the Play Services consent dialog returns.
     */
    suspend fun handleAuthActivityResult(data: Intent?): Pair<Boolean, String> {
        if (data == null) {
            _state.update { it.copy(isAuthorizing = false, statusMessage = null) }
            return false to "Google sign-in cancelled"
        }

        val result = runCatching {
            Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        }.getOrElse { err ->
            val msg = formatAuthError(err)
            _state.update { it.copy(isAuthorizing = false, errorMessage = msg, statusMessage = null) }
            return false to msg
        }

        val token = result.accessToken
        if (token.isNullOrBlank()) {
            val msg = "Google sign-in cancelled or denied"
            _state.update { it.copy(isAuthorizing = false, errorMessage = msg, statusMessage = null) }
            return false to msg
        }

        onAccessTokenAcquired(token)
        return true to "Connected Google Account!"
    }

    private suspend fun onAccessTokenAcquired(token: String) {
        cachedAccessToken = token
        cachedTokenAtMillis = System.currentTimeMillis()
        context.googleAccountStore.edit { it[Keys.CONNECTED] = true }
        _state.update {
            it.copy(
                isConnected = true,
                isAuthorizing = false,
                errorMessage = null,
                statusMessage = "Syncing YouTube Music, Tasks & Gmail...",
            )
        }
        syncAll()
    }

    suspend fun disconnect() {
        cachedAccessToken = null
        cachedTokenAtMillis = 0L
        context.googleAccountStore.edit {
            it[Keys.CONNECTED] = false
            it.remove(Keys.ACCOUNT_LABEL)
        }
        _state.value = GoogleAccountState(statusMessage = "Disconnected Google Account")
    }

    /**
     * Syncs YouTube Music created playlists, Google Tasks, and unread Gmail summary.
     * Each API is isolated so if one API isn't enabled in Google Cloud Console yet, the others still work.
     */
    suspend fun syncAll() = withContext(Dispatchers.IO) {
        val token = getValidAccessToken()
        if (token == null) {
            _state.update { it.copy(isSyncing = false) }
            return@withContext
        }

        _state.update { it.copy(isSyncing = true, errorMessage = null) }

        // 1. Account / Channel display name + YouTube Music created playlists
        var accountLabel = _state.value.accountLabel
        val (chanCode, chanBody) = apiRequest(
            "GET",
            "${GoogleAccountProtocol.YOUTUBE_API_BASE}/channels?part=snippet&mine=true",
            token,
        )
        if (chanCode == 200) {
            val parsedName = GoogleAccountProtocol.parseChannelDisplayName(chanBody)
            if (parsedName.isNotBlank()) {
                accountLabel = parsedName
                context.googleAccountStore.edit { it[Keys.ACCOUNT_LABEL] = parsedName }
            }
        }

        val (plCode, plBody) = apiRequest(
            "GET",
            "${GoogleAccountProtocol.YOUTUBE_API_BASE}/playlists?part=snippet,contentDetails&mine=true&maxResults=50",
            token,
        )
        val youtubePlaylists = if (plCode == 200) {
            GoogleAccountProtocol.parseYouTubePlaylists(plBody).mapIndexed { idx, pl ->
                val bmp = if (idx < 10) {
                    pl.artworkUrl?.let { loadBitmapCached(it) }
                } else {
                    pl.artworkUrl?.let { artworkCache[it] }
                }
                pl.copy(artworkBitmap = bmp)
            }
        } else {
            _state.value.youtubePlaylists
        }

        // 2. Two-Way Google Tasks
        var taskListId = _state.value.googleTasksListId
        if (taskListId == null) {
            val (listsCode, listsBody) = apiRequest(
                "GET",
                "${GoogleAccountProtocol.TASKS_API_BASE}/users/@me/lists?maxResults=5",
                token,
            )
            if (listsCode == 200) {
                taskListId = GoogleAccountProtocol.parseDefaultTaskListId(listsBody)
            }
        }
        val googleTasks = if (taskListId != null) {
            val encodedList = URLEncoder.encode(taskListId, Charsets.UTF_8.name())
            val (tasksCode, tasksBody) = apiRequest(
                "GET",
                "${GoogleAccountProtocol.TASKS_API_BASE}/lists/$encodedList/tasks?showCompleted=true&showHidden=false&maxResults=30",
                token,
            )
            if (tasksCode == 200) {
                GoogleAccountProtocol.parseGoogleTasks(tasksBody)
            } else {
                _state.value.googleTasks
            }
        } else {
            _state.value.googleTasks
        }

        // 3. Gmail Unread Summary
        val (unreadCount, unreadEmails) = fetchUnreadEmailsInternal(token, maxResults = 5, query = "is:unread in:inbox")

        val ytErr = if (plCode in 400..499) {
            parseGoogleApiError(plBody) ?: "Enable YouTube Data API v3 in Google Cloud Console (HTTP $plCode)"
        } else {
            null
        }

        _state.update {
            it.copy(
                isSyncing = false,
                accountLabel = accountLabel,
                youtubePlaylists = youtubePlaylists,
                googleTasksListId = taskListId,
                googleTasks = googleTasks,
                unreadEmailCount = unreadCount,
                recentUnreadEmails = unreadEmails,
                lastSyncedAtMillis = System.currentTimeMillis(),
                errorMessage = ytErr,
                statusMessage = buildList {
                    add("${youtubePlaylists.size} YT playlists")
                    if (taskListId != null) add("${googleTasks.count { t -> !t.isDone }} tasks")
                    if (unreadCount > 0) add("$unreadCount unread")
                }.joinToString(" · "),
            )
        }
    }

    /**
     * Loads the songs inside a synced YouTube Music playlist so users can browse & pick tracks in Glass Horizon.
     */
    suspend fun loadTracksForPlaylist(playlistId: String): List<YouTubePlaylistTrack> = withContext(Dispatchers.IO) {
        _state.value.playlistTracksCache[playlistId]?.let { cached ->
            if (cached.isNotEmpty()) return@withContext cached
        }
        val token = getValidAccessToken() ?: return@withContext emptyList()
        _state.update { it.copy(loadingPlaylistId = playlistId) }

        val encoded = URLEncoder.encode(playlistId, Charsets.UTF_8.name())
        val (code, body) = apiRequest(
            "GET",
            "${GoogleAccountProtocol.YOUTUBE_API_BASE}/playlistItems?part=snippet,contentDetails&playlistId=$encoded&maxResults=35",
            token,
        )
        val tracks = if (code == 200) {
            GoogleAccountProtocol.parseYouTubePlaylistItems(body, playlistId)
        } else {
            emptyList()
        }

        _state.update { current ->
            current.copy(
                loadingPlaylistId = if (current.loadingPlaylistId == playlistId) null else current.loadingPlaylistId,
                playlistTracksCache = current.playlistTracksCache + (playlistId to tracks),
            )
        }
        tracks
    }

    // ---- Two-Way Google Tasks Mutations ----

    suspend fun addGoogleTask(title: String): Boolean = withContext(Dispatchers.IO) {
        val clean = title.trim()
        if (clean.isEmpty()) return@withContext false
        val token = getValidAccessToken() ?: return@withContext false
        val listId = ensureTaskListId(token) ?: return@withContext false
        val encodedList = URLEncoder.encode(listId, Charsets.UTF_8.name())
        val payload = JSONObject().put("title", clean).toString()
        val (code, _) = apiRequest(
            "POST",
            "${GoogleAccountProtocol.TASKS_API_BASE}/lists/$encodedList/tasks",
            token,
            payload,
        )
        if (code in 200..299) {
            refreshGoogleTasksOnly(token, listId)
            true
        } else {
            false
        }
    }

    suspend fun toggleGoogleTask(taskId: String): Boolean = withContext(Dispatchers.IO) {
        val token = getValidAccessToken() ?: return@withContext false
        val listId = ensureTaskListId(token) ?: return@withContext false
        val current = _state.value.googleTasks.firstOrNull { it.id == taskId } ?: return@withContext false
        val nextDone = !current.isDone

        // Optimistic update for snappy Glass Horizon UI
        _state.update { st ->
            st.copy(
                googleTasks = st.googleTasks
                    .map { if (it.id == taskId) it.copy(isDone = nextDone) else it }
                    .sortedBy { it.isDone },
            )
        }

        val encodedList = URLEncoder.encode(listId, Charsets.UTF_8.name())
        val encodedTask = URLEncoder.encode(taskId, Charsets.UTF_8.name())
        val payload = JSONObject()
            .put("id", taskId)
            .put("title", current.title)
            .put("status", if (nextDone) "completed" else "needsAction")
            .toString()

        val (code, _) = apiRequest(
            "PATCH",
            "${GoogleAccountProtocol.TASKS_API_BASE}/lists/$encodedList/tasks/$encodedTask",
            token,
            payload,
        )
        if (code in 200..299) {
            true
        } else {
            refreshGoogleTasksOnly(token, listId)
            false
        }
    }

    suspend fun deleteGoogleTask(taskId: String): Boolean = withContext(Dispatchers.IO) {
        val token = getValidAccessToken() ?: return@withContext false
        val listId = ensureTaskListId(token) ?: return@withContext false

        _state.update { st ->
            st.copy(googleTasks = st.googleTasks.filterNot { it.id == taskId })
        }

        val encodedList = URLEncoder.encode(listId, Charsets.UTF_8.name())
        val encodedTask = URLEncoder.encode(taskId, Charsets.UTF_8.name())
        val (code, _) = apiRequest(
            "DELETE",
            "${GoogleAccountProtocol.TASKS_API_BASE}/lists/$encodedList/tasks/$encodedTask",
            token,
        )
        code in 200..299
    }

    private suspend fun ensureTaskListId(token: String): String? {
        _state.value.googleTasksListId?.let { return it }
        val (code, body) = apiRequest(
            "GET",
            "${GoogleAccountProtocol.TASKS_API_BASE}/users/@me/lists?maxResults=5",
            token,
        )
        if (code != 200) return null
        val id = GoogleAccountProtocol.parseDefaultTaskListId(body) ?: return null
        _state.update { it.copy(googleTasksListId = id) }
        return id
    }

    private fun refreshGoogleTasksOnly(token: String, listId: String) {
        val encodedList = URLEncoder.encode(listId, Charsets.UTF_8.name())
        val (code, body) = apiRequest(
            "GET",
            "${GoogleAccountProtocol.TASKS_API_BASE}/lists/$encodedList/tasks?showCompleted=true&showHidden=false&maxResults=30",
            token,
        )
        if (code == 200) {
            val tasks = GoogleAccountProtocol.parseGoogleTasks(body)
            _state.update { it.copy(googleTasks = tasks) }
        }
    }

    // ---- Google Calendar Voice Event Creation ----

    suspend fun createCalendarEvent(
        title: String,
        startIso: String,
        durationMinutes: Int = 60,
        description: String? = null,
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val token = getValidAccessToken()
            ?: return@withContext false to "Connect your Google Account in Settings to create calendar events"

        val bodyJson = GoogleAccountProtocol.buildCalendarEventJson(
            title = title,
            startIso = startIso,
            durationMinutes = durationMinutes,
            description = description,
        ) ?: return@withContext false to "Invalid event time format (expected ISO-8601 date/time)"

        val (code, responseBody) = apiRequest(
            "POST",
            "${GoogleAccountProtocol.CALENDAR_API_BASE}/calendars/primary/events",
            token,
            bodyJson,
        )
        if (code in 200..299) {
            true to "Added \"$title\" to Google Calendar"
        } else {
            val detail = parseGoogleApiError(responseBody) ?: "HTTP $code"
            false to "Calendar API error: $detail"
        }
    }

    // ---- Gmail Unread Inbox Briefing ----

    suspend fun fetchUnreadEmails(
        maxResults: Int = 5,
        query: String = "is:unread in:inbox",
    ): Pair<Boolean, List<GmailSummaryItem>> = withContext(Dispatchers.IO) {
        val token = getValidAccessToken() ?: return@withContext false to emptyList()
        val (count, emails) = fetchUnreadEmailsInternal(token, maxResults.coerceIn(1, 8), query)
        _state.update { it.copy(unreadEmailCount = count, recentUnreadEmails = emails) }
        true to emails
    }

    private fun fetchUnreadEmailsInternal(
        token: String,
        maxResults: Int,
        query: String,
    ): Pair<Int, List<GmailSummaryItem>> {
        val encodedQ = URLEncoder.encode(query.ifBlank { "is:unread in:inbox" }, Charsets.UTF_8.name())
        val (listCode, listBody) = apiRequest(
            "GET",
            "${GoogleAccountProtocol.GMAIL_API_BASE}/users/me/messages?q=$encodedQ&maxResults=$maxResults",
            token,
        )
        if (listCode != 200) return _state.value.unreadEmailCount to _state.value.recentUnreadEmails
        val (count, ids) = GoogleAccountProtocol.parseGmailMessageIds(listBody)
        val summaries = mutableListOf<GmailSummaryItem>()
        for (id in ids.take(maxResults)) {
            val encodedId = URLEncoder.encode(id, Charsets.UTF_8.name())
            val (msgCode, msgBody) = apiRequest(
                "GET",
                "${GoogleAccountProtocol.GMAIL_API_BASE}/users/me/messages/$encodedId?format=metadata&metadataHeaders=Subject&metadataHeaders=From",
                token,
            )
            if (msgCode == 200) {
                GoogleAccountProtocol.parseGmailMessageSummary(msgBody)?.let { summaries.add(it) }
            }
        }
        return count to summaries
    }

    // ---- Auth Token & HTTP Helpers ----

    private suspend fun getValidAccessToken(): String? {
        val existing = cachedAccessToken
        val ageMillis = System.currentTimeMillis() - cachedTokenAtMillis
        if (!existing.isNullOrBlank() && ageMillis < 45L * 60L * 1000L) {
            return existing
        }
        return obtainSilentAccessToken()
    }

    private suspend fun obtainSilentAccessToken(): String? {
        val res = runAuthorizeCall().getOrNull() ?: return null
        if (res.hasResolution()) return null
        val token = res.accessToken?.takeIf { it.isNotBlank() } ?: return null
        cachedAccessToken = token
        cachedTokenAtMillis = System.currentTimeMillis()
        return token
    }

    private suspend fun runAuthorizeCall(): Result<AuthorizationResult> =
        suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(context)
                .authorize(buildAuthRequest())
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(Result.success(result))
                }
                .addOnFailureListener { ex ->
                    if (cont.isActive) cont.resume(Result.failure(ex))
                }
        }

    private fun apiRequest(
        method: String,
        urlString: String,
        accessToken: String,
        jsonBody: String? = null,
    ): Pair<Int, String> {
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 9_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
                if (jsonBody != null) {
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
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

    private fun parseGoogleApiError(body: String): String? {
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun formatAuthError(ex: Throwable?): String {
        val apiEx = ex as? ApiException
        if (apiEx != null && (apiEx.statusCode == 10 || apiEx.statusCode == 12500)) {
            return "Add Android OAuth Client ID (${GoogleAccountProtocol.APP_PACKAGE_NAME} + SHA-1) in Google Cloud Console first (code ${apiEx.statusCode})"
        }
        return ex?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to connect Google Account"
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
            if (artworkCache.size > 32) artworkCache.clear()
            artworkCache[urlString] = bmp
        }
        return bmp
    }
}
