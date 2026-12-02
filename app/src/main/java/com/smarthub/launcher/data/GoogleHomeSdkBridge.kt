package com.smarthub.launcher.data

import android.content.Context
import androidx.activity.result.ActivityResultCaller
import com.google.home.DeviceType
import com.google.home.FactoryRegistry
import com.google.home.Home
import com.google.home.HomeClient
import com.google.home.HomeConfig
import com.google.home.HomeDevice
import com.google.home.PermissionsResultStatus
import com.google.home.PermissionsState
import com.google.home.matter.standard.ColorTemperatureLightDevice
import com.google.home.matter.standard.DimmableLightDevice
import com.google.home.matter.standard.DimmablePlugInUnitDevice
import com.google.home.matter.standard.DimmerSwitchDevice
import com.google.home.matter.standard.DoorLock
import com.google.home.matter.standard.DoorLockDevice
import com.google.home.matter.standard.DoorLockTrait
import com.google.home.matter.standard.ExtendedColorLightDevice
import com.google.home.matter.standard.FanControl
import com.google.home.matter.standard.FanDevice
import com.google.home.matter.standard.GenericSwitchDevice
import com.google.home.matter.standard.LevelControl
import com.google.home.matter.standard.LevelControlTrait
import com.google.home.matter.standard.OnOff
import com.google.home.matter.standard.OnOffLightDevice
import com.google.home.matter.standard.OnOffLightSwitchDevice
import com.google.home.matter.standard.OnOffPluginUnitDevice
import com.google.home.matter.standard.SpeakerDevice
import com.google.home.matter.standard.Thermostat
import com.google.home.matter.standard.ThermostatDevice
import com.google.home.matter.standard.ThermostatTrait
import com.google.home.matter.standard.WindowCovering
import com.google.home.matter.standard.WindowCoveringDevice
import com.smarthub.launcher.data.model.SmartDeviceType
import com.smarthub.launcher.data.model.SmartHomeDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Pure JVM-testable Matter unit conversion helpers for Google Home APIs.
 */
object GoogleHomeUnits {
    fun matterLevelToPercent(level: Int): Int =
        ((level.coerceIn(0, 254) / 254f) * 100f).roundToInt().coerceIn(0, 100)

    fun percentToMatterLevel(percent: Int): Int =
        ((percent.coerceIn(0, 100) / 100f) * 254f).roundToInt().coerceIn(0, 254)

    fun hundredthsCelsiusToFahrenheit(hundredthsC: Int): Int {
        val celsius = hundredthsC / 100.0
        return (celsius * 9.0 / 5.0 + 32.0).roundToInt()
    }

    fun deltaFahrenheitToTenthsCelsius(deltaF: Int): Int =
        (deltaF * 5.556).roundToInt().coerceIn(-50, 50)
}

/**
 * Wraps Google's native Android Home APIs SDK (`play-services-home:17.12.0`).
 * Handles permission registration, OAuth consent flow, real-time Matter/Google Home device discovery,
 * and live trait execution (OnOff, LevelControl brightness, Thermostat, DoorLock).
 */
class GoogleHomeSdkBridge(private val context: Context) {

    private val factoryRegistry: FactoryRegistry by lazy {
        FactoryRegistry(
            traits = listOf(
                OnOff,
                LevelControl,
                Thermostat,
                DoorLock,
                FanControl,
                WindowCovering,
            ),
            types = listOf(
                OnOffLightDevice,
                DimmableLightDevice,
                ColorTemperatureLightDevice,
                ExtendedColorLightDevice,
                OnOffPluginUnitDevice,
                DimmablePlugInUnitDevice,
                OnOffLightSwitchDevice,
                DimmerSwitchDevice,
                ThermostatDevice,
                DoorLockDevice,
                FanDevice,
                WindowCoveringDevice,
                SpeakerDevice,
                GenericSwitchDevice,
            ),
        )
    }

    private var cachedClient: HomeClient? = null
    private val deviceCache = ConcurrentHashMap<String, HomeDevice>()

    private fun getOrCreateClient(): HomeClient? {
        cachedClient?.let { return it }
        return runCatching {
            val config = HomeConfig(
                coroutineContext = Dispatchers.IO,
                factoryRegistry = factoryRegistry,
            )
            Home.getClient(context.applicationContext, config).also { cachedClient = it }
        }.getOrNull()
    }

    /**
     * MUST be called from [androidx.activity.ComponentActivity.onCreate] before STARTED so
     * Google Home SDK can register its permission consent ActivityResultLauncher.
     */
    fun registerActivityForPermissions(caller: ActivityResultCaller) {
        runCatching {
            getOrCreateClient()?.registerActivityResultCallerForPermissions(caller)
        }
    }

    suspend fun getPermissionsState(): PermissionsState = withContext(Dispatchers.IO) {
        val client = getOrCreateClient() ?: return@withContext PermissionsState.PERMISSIONS_STATE_UNAVAILABLE
        runCatching { client.hasPermissions().first() }
            .getOrDefault(PermissionsState.PERMISSIONS_STATE_UNAVAILABLE)
    }

    suspend fun requestPermissions(): Pair<Boolean, String> = withContext(Dispatchers.Main) {
        val client = getOrCreateClient()
            ?: return@withContext false to "Google Home SDK unavailable on this device"
        val res = runCatching {
            client.requestPermissions()
        }.getOrElse { err ->
            return@withContext false to (err.localizedMessage ?: "Google Home permission error")
        }

        when (res.status) {
            PermissionsResultStatus.SUCCESS -> true to "Connected to Google Home!"
            PermissionsResultStatus.CANCELLED -> false to "Google Home permission cancelled"
            PermissionsResultStatus.ERROR -> false to (res.errorMessage?.takeIf { it.isNotBlank() }
                ?: "Google Home permission failed — make sure the Google Home app is installed & Home API is enabled")
        }
    }

    suspend fun fetchDevices(): Pair<List<SmartHomeDevice>, String?> = withContext(Dispatchers.IO) {
        val client = getOrCreateClient()
            ?: return@withContext emptyList<SmartHomeDevice>() to "Google Home SDK unavailable"

        val permState = runCatching { client.hasPermissions().first() }
            .getOrDefault(PermissionsState.NOT_GRANTED)
        if (permState != PermissionsState.GRANTED) {
            return@withContext emptyList<SmartHomeDevice>() to null
        }

        val rawDevices = runCatching { client.devices().list() }
            .getOrElse { err ->
                return@withContext emptyList<SmartHomeDevice>() to (err.localizedMessage ?: "Failed to read Google Home devices")
            }

        deviceCache.clear()
        val mapped = mutableListOf<SmartHomeDevice>()

        for (device in rawDevices) {
            val id = device.id.id
            val types = runCatching { device.types().first() }.getOrDefault(emptySet())
            val item = mapHomeDevice(id, device.name, types) ?: continue
            deviceCache[id] = device
            mapped.add(item)
        }

        val priority = mapOf(
            SmartDeviceType.LIGHT to 1,
            SmartDeviceType.CLIMATE to 2,
            SmartDeviceType.SWITCH to 3,
            SmartDeviceType.FAN to 4,
            SmartDeviceType.LOCK to 5,
            SmartDeviceType.COVER to 6,
        )
        val sorted = mapped.sortedWith(
            compareBy<SmartHomeDevice> { priority[it.type] ?: 9 }.thenBy { it.name.lowercase() },
        )
        sorted to null
    }

    private fun mapHomeDevice(
        id: String,
        name: String,
        types: Set<DeviceType>,
    ): SmartHomeDevice? {
        val onOff = types.firstNotNullOfOrNull { runCatching { it.trait(OnOff) }.getOrNull() }
        val levelControl = types.firstNotNullOfOrNull { runCatching { it.trait(LevelControl) }.getOrNull() }
        val thermostat = types.firstNotNullOfOrNull { runCatching { it.trait(Thermostat) }.getOrNull() }
        val doorLock = types.firstNotNullOfOrNull { runCatching { it.trait(DoorLock) }.getOrNull() }
        val fanControl = types.firstNotNullOfOrNull { runCatching { it.trait(FanControl) }.getOrNull() }
        val covering = types.firstNotNullOfOrNull { runCatching { it.trait(WindowCovering) }.getOrNull() }

        val isLightType = types.any {
            it is OnOffLightDevice ||
                it is DimmableLightDevice ||
                it is ColorTemperatureLightDevice ||
                it is ExtendedColorLightDevice
        }

        val deviceType = when {
            thermostat != null || types.any { it is ThermostatDevice } -> SmartDeviceType.CLIMATE
            doorLock != null || types.any { it is DoorLockDevice } -> SmartDeviceType.LOCK
            covering != null || types.any { it is WindowCoveringDevice } -> SmartDeviceType.COVER
            fanControl != null || types.any { it is FanDevice } -> SmartDeviceType.FAN
            isLightType || (onOff != null && levelControl != null) -> SmartDeviceType.LIGHT
            onOff != null -> SmartDeviceType.SWITCH
            else -> return null
        }

        return when (deviceType) {
            SmartDeviceType.CLIMATE -> {
                val mode = thermostat?.systemMode
                val isOn = mode != null && mode != ThermostatTrait.SystemModeEnum.Off
                val curTempF = thermostat?.localTemperature?.let { GoogleHomeUnits.hundredthsCelsiusToFahrenheit(it.toInt()) }
                val targetRaw = when (mode) {
                    ThermostatTrait.SystemModeEnum.Cool -> thermostat.occupiedCoolingSetpoint
                    ThermostatTrait.SystemModeEnum.Heat -> thermostat.occupiedHeatingSetpoint
                    else -> thermostat?.occupiedHeatingSetpoint ?: thermostat?.occupiedCoolingSetpoint
                }
                val targetTempF = targetRaw?.let { GoogleHomeUnits.hundredthsCelsiusToFahrenheit(it.toInt()) }
                val modeLabel = when (mode) {
                    ThermostatTrait.SystemModeEnum.Heat -> "Heat"
                    ThermostatTrait.SystemModeEnum.Cool -> "Cool"
                    ThermostatTrait.SystemModeEnum.Auto -> "Auto"
                    ThermostatTrait.SystemModeEnum.Off -> "Off"
                    else -> "Climate"
                }
                val tempDisplay = targetTempF ?: curTempF
                SmartHomeDevice(
                    entityId = id,
                    name = name.ifBlank { "Thermostat" },
                    type = SmartDeviceType.CLIMATE,
                    isOn = isOn,
                    stateLabel = if (tempDisplay != null) "$modeLabel · ${tempDisplay}°" else modeLabel,
                    temperatureF = curTempF,
                    targetTemperatureF = targetTempF,
                )
            }

            SmartDeviceType.LOCK -> {
                val locked = doorLock?.lockState == DoorLockTrait.DlLockState.Locked
                SmartHomeDevice(
                    entityId = id,
                    name = name.ifBlank { "Lock" },
                    type = SmartDeviceType.LOCK,
                    isOn = locked,
                    stateLabel = if (locked) "Locked" else "Unlocked",
                )
            }

            SmartDeviceType.LIGHT -> {
                val isOn = onOff?.onOff == true
                val supportsDim = levelControl != null
                val rawLevel = levelControl?.currentLevel?.toInt()
                val pct = if (supportsDim) {
                    rawLevel?.let { GoogleHomeUnits.matterLevelToPercent(it) } ?: if (isOn) 100 else 0
                } else {
                    null
                }
                SmartHomeDevice(
                    entityId = id,
                    name = name.ifBlank { "Light" },
                    type = SmartDeviceType.LIGHT,
                    isOn = isOn,
                    stateLabel = if (isOn && pct != null) "$pct%" else if (isOn) "On" else "Off",
                    brightnessPercent = pct,
                    supportsBrightness = supportsDim,
                )
            }

            else -> {
                val isOn = onOff?.onOff == true
                SmartHomeDevice(
                    entityId = id,
                    name = name.ifBlank { "Device" },
                    type = deviceType,
                    isOn = isOn,
                    stateLabel = if (isOn) "On" else "Off",
                )
            }
        }
    }

    suspend fun toggleDevice(device: SmartHomeDevice): Boolean = withContext(Dispatchers.IO) {
        val homeDevice = deviceCache[device.entityId] ?: return@withContext false
        val types = runCatching { homeDevice.types().first() }.getOrDefault(emptySet())
        runCatching {
            when (device.type) {
                SmartDeviceType.LOCK -> {
                    val lock = types.firstNotNullOfOrNull { runCatching { it.trait(DoorLock) }.getOrNull() }
                        ?: return@withContext false
                    if (device.isOn) lock.unlockDoor() else lock.lockDoor()
                }
                else -> {
                    val onOff = types.firstNotNullOfOrNull { runCatching { it.trait(OnOff) }.getOrNull() }
                        ?: return@withContext false
                    if (device.isOn) onOff.off() else onOff.on()
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun setLightBrightness(device: SmartHomeDevice, brightnessPercent: Int): Boolean = withContext(Dispatchers.IO) {
        val homeDevice = deviceCache[device.entityId] ?: return@withContext false
        val types = runCatching { homeDevice.types().first() }.getOrDefault(emptySet())
        val onOff = types.firstNotNullOfOrNull { runCatching { it.trait(OnOff) }.getOrNull() }
        val levelControl = types.firstNotNullOfOrNull { runCatching { it.trait(LevelControl) }.getOrNull() }
        val pct = brightnessPercent.coerceIn(0, 100)

        runCatching {
            if (pct == 0) {
                onOff?.off()
            } else if (levelControl != null) {
                val matterLevel = GoogleHomeUnits.percentToMatterLevel(pct).coerceAtLeast(1).toUByte()
                levelControl.moveToLevelWithOnOff(
                    level = matterLevel,
                    transitionTime = null,
                    optionsMask = LevelControlTrait.OptionsBitmap(),
                    optionsOverride = LevelControlTrait.OptionsBitmap(),
                )
            } else {
                onOff?.on()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun adjustClimateTemp(device: SmartHomeDevice, deltaF: Int): Boolean = withContext(Dispatchers.IO) {
        val homeDevice = deviceCache[device.entityId] ?: return@withContext false
        val types = runCatching { homeDevice.types().first() }.getOrDefault(emptySet())
        val thermostat = types.firstNotNullOfOrNull { runCatching { it.trait(Thermostat) }.getOrNull() }
            ?: return@withContext false
        val amount = GoogleHomeUnits.deltaFahrenheitToTenthsCelsius(deltaF).toByte()
        val mode = when (thermostat.systemMode) {
            ThermostatTrait.SystemModeEnum.Heat -> ThermostatTrait.SetpointRaiseLowerModeEnum.Heat
            ThermostatTrait.SystemModeEnum.Cool -> ThermostatTrait.SetpointRaiseLowerModeEnum.Cool
            else -> ThermostatTrait.SetpointRaiseLowerModeEnum.Both
        }
        runCatching {
            thermostat.setpointRaiseLower(mode = mode, amount = amount)
            true
        }.getOrDefault(false)
    }
}
