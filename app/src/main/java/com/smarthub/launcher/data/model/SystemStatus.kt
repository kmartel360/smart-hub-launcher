package com.smarthub.launcher.data.model

enum class ChargeSource {
    NONE,
    AC,
    USB,
    WIRELESS,
    DOCK,
}

data class SystemStatus(
    val timeText: String = "",
    val time12Text: String = "",
    val time24Text: String = "",
    val amPmText: String = "",
    val isSystem24Hour: Boolean = false,
    val dateText: String = "",
    val greeting: String = "",
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val chargeSource: ChargeSource = ChargeSource.NONE,
    val isWifiConnected: Boolean = false,
) {
    fun displayTime(use24HourOverride: Boolean?): Pair<String, String> {
        val use24 = use24HourOverride ?: isSystem24Hour
        return if (use24) {
            (time24Text.ifEmpty { timeText }) to ""
        } else {
            (time12Text.ifEmpty { timeText }) to amPmText
        }
    }
}
