package com.smarthub.launcher.data.model

enum class SmartHomeProvider(val displayName: String, val description: String) {
    DEMO("Demo Tiles", "Interactive sample devices to test layouts right away"),
    HOME_ASSISTANT("Home Assistant", "Local REST API (URL + Long-Lived Access Token)"),
    GOOGLE_HOME("Google Home", "Google Home companion + Android Home APIs slot"),
}

enum class SmartDeviceType {
    LIGHT,
    SWITCH,
    FAN,
    CLIMATE,
    SCENE,
    LOCK,
    COVER,
    SENSOR,
}

data class SmartHomeDevice(
    val entityId: String,
    val name: String,
    val type: SmartDeviceType,
    val isOn: Boolean,
    val stateLabel: String,
    val brightnessPercent: Int? = null, // 0..100 for dimmable lights
    val temperatureF: Int? = null, // current or target temp for climate
    val targetTemperatureF: Int? = null,
    val supportsBrightness: Boolean = false,
)

data class SmartHomeConfig(
    val provider: SmartHomeProvider = SmartHomeProvider.DEMO,
    val haBaseUrl: String = "",
    val haAccessToken: String = "",
)

data class SmartHomeState(
    val config: SmartHomeConfig = SmartHomeConfig(),
    val devices: List<SmartHomeDevice> = emptyList(),
    val isLoading: Boolean = false,
    val isConnected: Boolean = false,
    val statusMessage: String? = null,
)
