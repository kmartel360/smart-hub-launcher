package com.smarthub.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.BatteryManager
import android.text.format.DateFormat
import com.smarthub.launcher.data.model.ChargeSource
import com.smarthub.launcher.data.model.SystemStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class SystemStatusMonitor(
    private val context: Context,
    appScope: CoroutineScope,
) {
    private val _status = MutableStateFlow(SystemStatus())
    val status: StateFlow<SystemStatus> = _status.asStateFlow()

    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val time12Formatter = DateTimeFormatter.ofPattern("h:mm", Locale.getDefault())
    private val amPmFormatter = DateTimeFormatter.ofPattern("a", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            intent?.let { parseBatteryIntent(it) }
        }
    }

    private val connectivityManager: ConnectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _status.update { it.copy(isWifiConnected = true) }
        }

        override fun onLost(network: Network) {
            _status.update { it.copy(isWifiConnected = queryWifiConnected()) }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasWifi = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            _status.update { it.copy(isWifiConnected = hasWifi) }
        }
    }

    init {
        updateClockNow()
        registerBatteryListener()
        registerWifiListener()

        appScope.launch {
            while (isActive) {
                updateClockNow()
                val nowMillis = System.currentTimeMillis()
                val delayToNextSecond = 1000L - (nowMillis % 1000L)
                delay(delayToNextSecond.coerceAtLeast(250L))
            }
        }
    }

    private fun updateClockNow() {
        val now = LocalDateTime.now()
        val is24Hour = DateFormat.is24HourFormat(context)
        val time24 = now.format(time24Formatter)
        val time12 = now.format(time12Formatter)
        val timeText = if (is24Hour) time24 else time12
        val amPmText = now.format(amPmFormatter)
        val dateText = now.format(dateFormatter)
        val greeting = when (now.hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }

        _status.update { current ->
            if (current.timeText == timeText &&
                current.time12Text == time12 &&
                current.time24Text == time24 &&
                current.amPmText == amPmText &&
                current.isSystem24Hour == is24Hour &&
                current.dateText == dateText &&
                current.greeting == greeting
            ) {
                current
            } else {
                current.copy(
                    timeText = timeText,
                    time12Text = time12,
                    time24Text = time24,
                    amPmText = amPmText,
                    isSystem24Hour = is24Hour,
                    dateText = dateText,
                    greeting = greeting,
                )
            }
        }
    }

    private fun registerBatteryListener() {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val stickyIntent = context.registerReceiver(batteryReceiver, filter, Context.RECEIVER_EXPORTED)
        stickyIntent?.let { parseBatteryIntent(it) }
    }

    private fun parseBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else _status.value.batteryPercent

        val batteryStatus = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING ||
            batteryStatus == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0

        val chargeSource = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> ChargeSource.DOCK
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargeSource.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargeSource.USB
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargeSource.WIRELESS
            else -> ChargeSource.NONE
        }

        _status.update {
            it.copy(
                batteryPercent = percent,
                isCharging = isCharging,
                chargeSource = chargeSource,
            )
        }
    }

    private fun registerWifiListener() {
        _status.update { it.copy(isWifiConnected = queryWifiConnected()) }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, wifiCallback)
        }
    }

    private fun queryWifiConnected(): Boolean {
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
