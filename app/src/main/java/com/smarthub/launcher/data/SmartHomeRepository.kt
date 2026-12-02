package com.smarthub.launcher.data

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultRegistry
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.home.PermissionsState
import com.smarthub.launcher.data.model.SmartDeviceType
import com.smarthub.launcher.data.model.SmartHomeConfig
import com.smarthub.launcher.data.model.SmartHomeDevice
import com.smarthub.launcher.data.model.SmartHomeProvider
import com.smarthub.launcher.data.model.SmartHomeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

private val Context.smartHomeStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_smarthome")

/**
 * Pure parser for Home Assistant `/api/states` JSON payloads.
 */
object HomeAssistantParser {
    private val supportedDomains = setOf("light", "switch", "fan", "climate", "scene", "lock", "cover")

    fun parseStatesJson(rawJson: String, maxDevices: Int = 24): List<SmartHomeDevice> {
        val array = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptyList()
        val parsed = mutableListOf<SmartHomeDevice>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val entityId = obj.optString("entity_id").trim()
            val domain = entityId.substringBefore('.', "")
            if (domain !in supportedDomains) continue

            val rawState = obj.optString("state").trim()
            if (rawState == "unavailable" || rawState == "unknown") continue

            val attrs = obj.optJSONObject("attributes") ?: JSONObject()
            val friendlyName = attrs.optString("friendly_name").trim()
                .ifEmpty { entityId.substringAfter('.').replace('_', ' ') }

            val type = when (domain) {
                "light" -> SmartDeviceType.LIGHT
                "switch" -> SmartDeviceType.SWITCH
                "fan" -> SmartDeviceType.FAN
                "climate" -> SmartDeviceType.CLIMATE
                "scene" -> SmartDeviceType.SCENE
                "lock" -> SmartDeviceType.LOCK
                "cover" -> SmartDeviceType.COVER
                else -> SmartDeviceType.SENSOR
            }

            val isOn = when (type) {
                SmartDeviceType.LOCK -> rawState.equals("locked", ignoreCase = true)
                SmartDeviceType.COVER -> rawState.equals("open", ignoreCase = true)
                SmartDeviceType.CLIMATE -> !rawState.equals("off", ignoreCase = true)
                SmartDeviceType.SCENE -> false
                else -> rawState.equals("on", ignoreCase = true)
            }

            val brightnessRaw = attrs.optInt("brightness", -1)
            val supportedColorModes = attrs.optJSONArray("supported_color_modes")
            val supportsDim = type == SmartDeviceType.LIGHT &&
                (brightnessRaw >= 0 || (supportedColorModes != null && supportedColorModes.toString() != "[\"onoff\"]"))
            val brightnessPct = if (brightnessRaw >= 0) {
                ((brightnessRaw / 255f) * 100f).roundToInt().coerceIn(0, 100)
            } else if (supportsDim) {
                if (isOn) 100 else 0
            } else {
                null
            }

            val curTemp = attrs.optDouble("current_temperature", Double.NaN)
            val targetTemp = attrs.optDouble("temperature", Double.NaN)

            val stateLabel = when (type) {
                SmartDeviceType.LIGHT -> if (isOn && brightnessPct != null) "$brightnessPct%" else if (isOn) "On" else "Off"
                SmartDeviceType.CLIMATE -> {
                    val tStr = if (!targetTemp.isNaN()) "${targetTemp.roundToInt()}°" else rawState.replaceFirstChar { it.uppercase() }
                    "${rawState.replaceFirstChar { it.uppercase() }} · $tStr"
                }
                SmartDeviceType.SCENE -> "Activate"
                SmartDeviceType.LOCK -> if (isOn) "Locked" else "Unlocked"
                SmartDeviceType.COVER -> rawState.replaceFirstChar { it.uppercase() }
                else -> if (isOn) "On" else "Off"
            }

            parsed.add(
                SmartHomeDevice(
                    entityId = entityId,
                    name = friendlyName,
                    type = type,
                    isOn = isOn,
                    stateLabel = stateLabel,
                    brightnessPercent = brightnessPct,
                    temperatureF = if (!curTemp.isNaN()) curTemp.roundToInt() else null,
                    targetTemperatureF = if (!targetTemp.isNaN()) targetTemp.roundToInt() else null,
                    supportsBrightness = supportsDim,
                ),
            )
        }

        // Prioritize lights, climate, switches, scenes cleanly
        val priority = mapOf(
            SmartDeviceType.LIGHT to 1,
            SmartDeviceType.CLIMATE to 2,
            SmartDeviceType.SWITCH to 3,
            SmartDeviceType.SCENE to 4,
            SmartDeviceType.FAN to 5,
            SmartDeviceType.LOCK to 6,
            SmartDeviceType.COVER to 7,
        )
        return parsed
            .sortedWith(compareBy<SmartHomeDevice> { priority[it.type] ?: 9 }.thenBy { it.name.lowercase() })
            .take(maxDevices)
    }

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }
}

/**
 * Pluggable Smart Home repository supporting:
 * 1. Home Assistant Local REST API (full real-time entity discovery + live toggle/dim/climate/scene)
 * 2. Demo Tiles (instant interactive test mode)
 * 3. Google Home (companion launcher + Android Home APIs extension point)
 */
class SmartHomeRepository(private val context: Context) {

    private val googleHomeBridge = GoogleHomeSdkBridge(context)

    private object Keys {
        val PROVIDER = stringPreferencesKey("smart_home_provider")
        val HA_URL = stringPreferencesKey("ha_base_url")
        val HA_TOKEN = stringPreferencesKey("ha_access_token")
    }

    fun attachGoogleHomeRegistry(registry: ActivityResultRegistry) {
        googleHomeBridge.attachActivityResultRegistry(registry)
    }

    fun detachGoogleHomeRegistry(registry: ActivityResultRegistry) {
        googleHomeBridge.detachActivityResultRegistry(registry)
    }

    suspend fun requestGoogleHomePermissions(): Pair<Boolean, String> {
        // Ensure Google Home is selected as the active provider
        context.smartHomeStore.edit { it[Keys.PROVIDER] = SmartHomeProvider.GOOGLE_HOME.name }
        val cfg = configFlow.first()
        _state.update { it.copy(config = cfg, isLoading = true, statusMessage = "Requesting Google Home access...") }
        val (ok, msg) = googleHomeBridge.requestPermissions()
        if (ok) {
            refreshDevices(cfg)
        } else {
            _state.update {
                it.copy(
                    isLoading = false,
                    isConnected = false,
                    needsGoogleHomeConsent = true,
                    statusMessage = msg,
                )
            }
        }
        return ok to msg
    }

    private val _state = MutableStateFlow(
        SmartHomeState(
            devices = createDemoDevices(),
            isConnected = true,
            statusMessage = "Demo mode active",
        ),
    )
    val state: StateFlow<SmartHomeState> = _state.asStateFlow()

    val configFlow = context.smartHomeStore.data.map { prefs ->
        val provider = prefs[Keys.PROVIDER]?.let { name ->
            SmartHomeProvider.entries.firstOrNull { it.name == name }
        } ?: SmartHomeProvider.DEMO
        SmartHomeConfig(
            provider = provider,
            haBaseUrl = prefs[Keys.HA_URL].orEmpty(),
            haAccessToken = prefs[Keys.HA_TOKEN].orEmpty(),
        )
    }

    suspend fun initializeAndRefresh() {
        val cfg = configFlow.first()
        _state.update { it.copy(config = cfg) }
        refreshDevices(cfg)
    }

    suspend fun setProvider(provider: SmartHomeProvider) {
        context.smartHomeStore.edit { it[Keys.PROVIDER] = provider.name }
        val cfg = configFlow.first()
        _state.update { it.copy(config = cfg) }
        refreshDevices(cfg)
    }

    suspend fun saveHomeAssistantCredentials(rawUrl: String, accessToken: String) {
        val normalizedUrl = HomeAssistantParser.normalizeBaseUrl(rawUrl)
        val cleanToken = accessToken.trim()
        context.smartHomeStore.edit {
            it[Keys.PROVIDER] = SmartHomeProvider.HOME_ASSISTANT.name
            it[Keys.HA_URL] = normalizedUrl
            it[Keys.HA_TOKEN] = cleanToken
        }
        val cfg = SmartHomeConfig(
            provider = SmartHomeProvider.HOME_ASSISTANT,
            haBaseUrl = normalizedUrl,
            haAccessToken = cleanToken,
        )
        _state.update { it.copy(config = cfg) }
        refreshDevices(cfg)
    }

    suspend fun refreshDevices(explicitConfig: SmartHomeConfig? = null) {
        val cfg = explicitConfig ?: configFlow.first()
        when (cfg.provider) {
            SmartHomeProvider.DEMO -> {
                _state.update { current ->
                    val existing = current.devices.takeIf { it.isNotEmpty() && current.config.provider == SmartHomeProvider.DEMO }
                    current.copy(
                        config = cfg,
                        devices = existing ?: createDemoDevices(),
                        isLoading = false,
                        isConnected = true,
                        statusMessage = "Demo tiles (switch to Home Assistant or Google Home in Settings)",
                    )
                }
            }

            SmartHomeProvider.GOOGLE_HOME -> {
                _state.update {
                    it.copy(
                        config = cfg,
                        isLoading = true,
                        statusMessage = "Connecting to Google Home...",
                    )
                }
                val permState = googleHomeBridge.getPermissionsState()
                if (permState != PermissionsState.GRANTED) {
                    _state.update {
                        it.copy(
                            config = cfg,
                            devices = emptyList(),
                            isLoading = false,
                            isConnected = false,
                            needsGoogleHomeConsent = true,
                            statusMessage = when (permState) {
                                PermissionsState.NOT_GRANTED -> "Tap Connect Google Home to link your home & devices"
                                PermissionsState.PERMISSIONS_STATE_UNAVAILABLE -> googleHomeBridge.lastSdkError
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { "Tap Connect Google Home ($it)" }
                                    ?: "Tap Connect Google Home to set up Google Play Services Home access"
                                else -> "Tap Connect Google Home to grant device access"
                            },
                        )
                    }
                    return
                }

                val (devices, err) = googleHomeBridge.fetchDevices()
                if (err != null) {
                    _state.update {
                        it.copy(
                            config = cfg,
                            isLoading = false,
                            isConnected = false,
                            needsGoogleHomeConsent = false,
                            statusMessage = "Google Home error: $err",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            config = cfg,
                            devices = devices,
                            isLoading = false,
                            isConnected = true,
                            needsGoogleHomeConsent = false,
                            statusMessage = if (devices.isEmpty()) {
                                "Connected · No controllable devices found in this Google Home"
                            } else {
                                "Connected · ${devices.size} Google Home devices"
                            },
                        )
                    }
                }
            }

            SmartHomeProvider.HOME_ASSISTANT -> {
                if (cfg.haBaseUrl.isBlank() || cfg.haAccessToken.isBlank()) {
                    _state.update {
                        it.copy(
                            config = cfg,
                            devices = emptyList(),
                            isLoading = false,
                            isConnected = false,
                            statusMessage = "Enter your Home Assistant URL and Long-Lived Access Token in Settings.",
                        )
                    }
                    return
                }

                _state.update { it.copy(config = cfg, isLoading = true, statusMessage = "Connecting to Home Assistant...") }
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = haHttpRequest(
                            urlString = "${cfg.haBaseUrl}/api/states",
                            token = cfg.haAccessToken,
                            method = "GET",
                            jsonBody = null,
                        )
                        HomeAssistantParser.parseStatesJson(raw)
                    }
                }
                result.onSuccess { devices ->
                    _state.update {
                        it.copy(
                            devices = devices,
                            isLoading = false,
                            isConnected = true,
                            statusMessage = "Connected · ${devices.size} devices",
                        )
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            isConnected = false,
                            statusMessage = "Home Assistant error: ${err.message ?: "Unable to reach server"}",
                        )
                    }
                }
            }
        }
    }

    suspend fun toggleDevice(device: SmartHomeDevice) {
        val cfg = _state.value.config
        if (cfg.provider == SmartHomeProvider.DEMO) {
            toggleDemoDevice(device)
            return
        }

        if (cfg.provider == SmartHomeProvider.GOOGLE_HOME) {
            // Optimistic responsive UI update
            toggleDemoDevice(device)
            googleHomeBridge.toggleDevice(device)
            kotlinx.coroutines.delay(500L)
            refreshDevices(cfg)
            return
        }

        if (cfg.provider != SmartHomeProvider.HOME_ASSISTANT) return

        val domain = device.entityId.substringBefore('.')
        val service = when (device.type) {
            SmartDeviceType.SCENE -> "turn_on"
            SmartDeviceType.LOCK -> if (device.isOn) "unlock" else "lock"
            SmartDeviceType.COVER -> if (device.isOn) "close_cover" else "open_cover"
            SmartDeviceType.CLIMATE -> if (device.isOn) "turn_off" else "turn_on"
            else -> if (device.isOn) "turn_off" else "turn_on"
        }

        // Optimistic UI update
        toggleDemoDevice(device)

        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().put("entity_id", device.entityId).toString()
                haHttpRequest(
                    urlString = "${cfg.haBaseUrl}/api/services/$domain/$service",
                    token = cfg.haAccessToken,
                    method = "POST",
                    jsonBody = payload,
                )
            }
        }
        refreshDevices(cfg)
    }

    suspend fun setLightBrightness(device: SmartHomeDevice, brightnessPercent: Int) {
        val pct = brightnessPercent.coerceIn(0, 100)
        val cfg = _state.value.config

        // Immediate responsive UI update
        _state.update { current ->
            current.copy(
                devices = current.devices.map { d ->
                    if (d.entityId == device.entityId) {
                        val on = pct > 0
                        d.copy(
                            isOn = on,
                            brightnessPercent = pct,
                            stateLabel = if (on) "$pct%" else "Off",
                        )
                    } else d
                },
            )
        }

        if (cfg.provider == SmartHomeProvider.GOOGLE_HOME) {
            googleHomeBridge.setLightBrightness(device, pct)
            return
        }

        if (cfg.provider != SmartHomeProvider.HOME_ASSISTANT) return

        withContext(Dispatchers.IO) {
            runCatching {
                if (pct == 0) {
                    val payload = JSONObject().put("entity_id", device.entityId).toString()
                    haHttpRequest("${cfg.haBaseUrl}/api/services/light/turn_off", cfg.haAccessToken, "POST", payload)
                } else {
                    val payload = JSONObject()
                        .put("entity_id", device.entityId)
                        .put("brightness_pct", pct)
                        .toString()
                    haHttpRequest("${cfg.haBaseUrl}/api/services/light/turn_on", cfg.haAccessToken, "POST", payload)
                }
            }
        }
    }

    suspend fun adjustClimateTemp(device: SmartHomeDevice, deltaF: Int) {
        val currentTarget = device.targetTemperatureF ?: device.temperatureF ?: 70
        val nextTarget = (currentTarget + deltaF).coerceIn(55, 85)
        val cfg = _state.value.config

        _state.update { current ->
            current.copy(
                devices = current.devices.map { d ->
                    if (d.entityId == device.entityId) {
                        d.copy(
                            isOn = true,
                            targetTemperatureF = nextTarget,
                            stateLabel = "Heat/Cool · ${nextTarget}°",
                        )
                    } else d
                },
            )
        }

        if (cfg.provider == SmartHomeProvider.GOOGLE_HOME) {
            googleHomeBridge.adjustClimateTemp(device, deltaF)
            return
        }

        if (cfg.provider != SmartHomeProvider.HOME_ASSISTANT) return

        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("entity_id", device.entityId)
                    .put("temperature", nextTarget)
                    .toString()
                haHttpRequest("${cfg.haBaseUrl}/api/services/climate/set_temperature", cfg.haAccessToken, "POST", payload)
            }
        }
    }

    fun openGoogleHomeApp(): Boolean {
        val intent = context.packageManager
            .getLaunchIntentForPackage("com.google.android.apps.chromecast.app")
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun toggleDemoDevice(device: SmartHomeDevice) {
        _state.update { current ->
            current.copy(
                devices = current.devices.map { d ->
                    if (d.entityId != device.entityId) return@map d
                    when (d.type) {
                        SmartDeviceType.SCENE -> d.copy(stateLabel = "Activated")
                        SmartDeviceType.LOCK -> {
                            val nextLocked = !d.isOn
                            d.copy(isOn = nextLocked, stateLabel = if (nextLocked) "Locked" else "Unlocked")
                        }
                        SmartDeviceType.LIGHT -> {
                            val nextOn = !d.isOn
                            val nextPct = if (nextOn) (d.brightnessPercent?.takeIf { it > 0 } ?: 80) else 0
                            d.copy(
                                isOn = nextOn,
                                brightnessPercent = if (d.supportsBrightness) nextPct else null,
                                stateLabel = if (nextOn && d.supportsBrightness) "$nextPct%" else if (nextOn) "On" else "Off",
                            )
                        }
                        else -> {
                            val nextOn = !d.isOn
                            d.copy(isOn = nextOn, stateLabel = if (nextOn) "On" else "Off")
                        }
                    }
                },
            )
        }
    }

    private fun haHttpRequest(
        urlString: String,
        token: String,
        method: String,
        jsonBody: String?,
    ): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json")
            if (jsonBody != null) {
                doOutput = true
            }
        }
        return try {
            if (jsonBody != null) {
                conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun createDemoDevices(): List<SmartHomeDevice> = listOf(
        SmartHomeDevice(
            entityId = "light.living_room",
            name = "Living Room Lights",
            type = SmartDeviceType.LIGHT,
            isOn = true,
            stateLabel = "75%",
            brightnessPercent = 75,
            supportsBrightness = true,
        ),
        SmartHomeDevice(
            entityId = "light.desk_lamp",
            name = "Desk Lamp",
            type = SmartDeviceType.LIGHT,
            isOn = true,
            stateLabel = "60%",
            brightnessPercent = 60,
            supportsBrightness = true,
        ),
        SmartHomeDevice(
            entityId = "switch.kitchen_counter",
            name = "Kitchen Strip",
            type = SmartDeviceType.SWITCH,
            isOn = false,
            stateLabel = "Off",
        ),
        SmartHomeDevice(
            entityId = "climate.main_thermostat",
            name = "Thermostat",
            type = SmartDeviceType.CLIMATE,
            isOn = true,
            stateLabel = "Auto · 71°",
            temperatureF = 70,
            targetTemperatureF = 71,
        ),
        SmartHomeDevice(
            entityId = "scene.movie_night",
            name = "Movie Night",
            type = SmartDeviceType.SCENE,
            isOn = false,
            stateLabel = "Activate",
        ),
        SmartHomeDevice(
            entityId = "lock.front_door",
            name = "Front Door",
            type = SmartDeviceType.LOCK,
            isOn = true,
            stateLabel = "Locked",
        ),
    )
}
