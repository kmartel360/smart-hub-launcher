package com.smarthub.launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.smarthub.launcher.data.model.CitySearchResult
import com.smarthub.launcher.data.model.HourlyForecastPoint
import com.smarthub.launcher.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class WeatherRepository(private val context: Context) {

    private val _weather = MutableStateFlow<WeatherSnapshot?>(null)
    val weather: StateFlow<WeatherSnapshot?> = _weather.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val hourFormatter = DateTimeFormatter.ofPattern("h a", Locale.getDefault())

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun readLastKnownCoarseLocation(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }

    suspend fun refreshWeather(
        latitude: Double?,
        longitude: Double?,
        locationLabel: String,
    ) {
        val resolvedCoords = if (latitude != null && longitude != null) {
            Triple(latitude, longitude, locationLabel.ifBlank { "Local Weather" })
        } else {
            val deviceCoords = readLastKnownCoarseLocation()
            if (deviceCoords != null) {
                Triple(deviceCoords.first, deviceCoords.second, locationLabel.ifBlank { "Current Location" })
            } else {
                _errorMessage.value = "Set a city or enable location in Smart Hub Settings"
                return
            }
        }

        _isLoading.value = true
        _errorMessage.value = null

        val result = withContext(Dispatchers.IO) {
            runCatching {
                fetchOpenMeteo(
                    lat = resolvedCoords.first,
                    lon = resolvedCoords.second,
                    locationName = resolvedCoords.third,
                )
            }
        }

        result.onSuccess { snapshot ->
            _weather.value = snapshot
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "Weather unavailable"
        }
        _isLoading.value = false
    }

    suspend fun searchCities(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json"
            val body = httpGet(url)
            val json = JSONObject(body)
            val results = json.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val item = results.getJSONObject(i)
                    add(
                        CitySearchResult(
                            name = item.optString("name"),
                            region = item.optString("admin1"),
                            country = item.optString("country_code"),
                            latitude = item.getDouble("latitude"),
                            longitude = item.getDouble("longitude"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchOpenMeteo(lat: Double, lon: Double, locationName: String): WeatherSnapshot {
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,is_day" +
            "&hourly=temperature_2m,weather_code,is_day" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&temperature_unit=fahrenheit&timezone=auto&forecast_days=2"

        val root = JSONObject(httpGet(url))
        val current = root.getJSONObject("current")
        val tempF = current.getDouble("temperature_2m")
        val currentCode = current.getInt("weather_code")
        val isDay = current.optInt("is_day", 1) == 1
        val (condition, description) = WeatherMapper.mapWmoCode(currentCode, isDay)

        val daily = root.getJSONObject("daily")
        val highF = daily.getJSONArray("temperature_2m_max").optDouble(0, tempF)
        val lowF = daily.getJSONArray("temperature_2m_min").optDouble(0, tempF)

        val hourlyObj = root.getJSONObject("hourly")
        val times = hourlyObj.getJSONArray("time")
        val temps = hourlyObj.getJSONArray("temperature_2m")
        val codes = hourlyObj.getJSONArray("weather_code")
        val isDays = hourlyObj.getJSONArray("is_day")

        val now = LocalDateTime.now()
        val futurePoints = mutableListOf<HourlyForecastPoint>()
        for (i in 0 until times.length()) {
            val parsed = runCatching { LocalDateTime.parse(times.getString(i)) }.getOrNull() ?: continue
            if (parsed.isAfter(now)) {
                val (hrCond, _) = WeatherMapper.mapWmoCode(codes.getInt(i), isDays.optInt(i, 1) == 1)
                futurePoints.add(
                    HourlyForecastPoint(
                        label = parsed.format(hourFormatter),
                        tempF = temps.getDouble(i),
                        condition = hrCond,
                    ),
                )
            }
        }

        // Sample every ~3 hours for a clean 3-slot glance forecast
        val sampled = listOf(1, 4, 7).mapNotNull { idx -> futurePoints.getOrNull(idx) }
            .ifEmpty { futurePoints.take(3) }

        return WeatherSnapshot(
            locationName = locationName,
            tempF = tempF,
            highF = highF,
            lowF = lowF,
            description = description,
            condition = condition,
            isDay = isDay,
            hourly = sampled,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "SmartHubLauncher/0.2")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
