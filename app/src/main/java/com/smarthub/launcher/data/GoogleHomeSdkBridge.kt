package com.smarthub.launcher.data

import android.content.Context
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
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
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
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
 * Wraps [ActivityResultRegistry] as an [ActivityResultCaller] using the non-lifecycle
 * `register(key, contract, callback)` overload so Google Home SDK permission launchers
 * can be registered lazily on-demand (after RESUMED) without ever touching [Home.getClient]
 * during `MainActivity.onCreate()`.
 */
private class LazyRegistryActivityResultCaller(
    private val registry: ActivityResultRegistry,
) : ActivityResultCaller {
    private val nextKey = AtomicInteger(0)
    private val registeredLaunchers = mutableListOf<ActivityResultLauncher<*>>()

    override fun <I : Any?, O : Any?> registerForActivityResult(
        contract: ActivityResultContract<I, O>,
        callback: ActivityResultCallback<O>,
    ): ActivityResultLauncher<I> = registerForActivityResult(contract, registry, callback)

    override fun <I : Any?, O : Any?> registerForActivityResult(
        contract: ActivityResultContract<I, O>,
        registry: ActivityResultRegistry,
        callback: ActivityResultCallback<O>,
    ): ActivityResultLauncher<I> {
        val key = "smarthub_ghp_${nextKey.getAndIncrement()}"
        val launcher = registry.register(key, contract, callback)
        synchronized(registeredLaunchers) {
            registeredLaunchers.add(launcher)
        }
        return launcher
    }

    fun unregisterAll() {
        val snapshot = synchronized(registeredLaunchers) {
            val copy = registeredLaunchers.toList()
            registeredLaunchers.clear()
            copy
        }
        snapshot.forEach { launcher ->
            runCatching { launcher.unregister() }
        }
    }
}

/**
 * Wraps Google's native Android Home APIs SDK (`play-services-home:17.12.0`).
 *
 * Crash-hardening design:
 * 1. **Zero eager init on app launch**: `attachActivityResultRegistry()` only stores a weak
 *    reference to the Activity's [ActivityResultRegistry] — `Home.getClient()` is never called
 *    until Google Home is actually used or the user taps Connect Google Home.
 * 2. **Uncaught coroutine shield**: Passes `SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler`
 *    into [HomeConfig] so internal SDK background coroutines (`initializationJob`, `connectionEventJob`,
 *    GMS module errors) can NEVER crash the launcher process.
 * 3. **Optional module pre-check**: Checks `ModuleInstall.getClient(context).areModulesAvailable(Home)`
 *    (and requests download if needed) before calling `Home.getClient()`.
 */
class GoogleHomeSdkBridge(private val context: Context) {

    private val clientLock = Any()

    private val sdkExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        lastSdkError = throwable.localizedMessage ?: throwable.javaClass.simpleName
        CrashLogStore.recordNonFatal(context, "GoogleHomeSDK", throwable)
    }

    @Volatile
    var lastSdkError: String? = null
        private set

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

    @Volatile
    private var cachedClient: HomeClient? = null

    @Volatile
    private var registryRef: WeakReference<ActivityResultRegistry>? = null

    @Volatile
    private var activeCaller: LazyRegistryActivityResultCaller? = null

    @Volatile
    private var registeredForRegistryIdentity: Int = 0

    private val deviceCache = ConcurrentHashMap<String, HomeDevice>()

    /**
     * Lightweight hook called from `MainActivity.onCreate()`.
     * Stores only a [WeakReference] to the Activity's [ActivityResultRegistry] — does NOT
     * initialize `Home.getClient()` on startup.
     */
    fun attachActivityResultRegistry(registry: ActivityResultRegistry) {
        synchronized(clientLock) {
            val id = System.identityHashCode(registry)
            if (registeredForRegistryIdentity != id) {
                activeCaller?.unregisterAll()
                activeCaller = null
                registeredForRegistryIdentity = 0
            }
            registryRef = WeakReference(registry)
        }
    }

    fun detachActivityResultRegistry(registry: ActivityResultRegistry) {
        synchronized(clientLock) {
            if (registryRef?.get() === registry) {
                activeCaller?.unregisterAll()
                activeCaller = null
                registeredForRegistryIdentity = 0
                registryRef = null
            }
        }
    }

    private suspend fun isHomeModuleAvailable(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val moduleInstall = ModuleInstall.getClient(context.applicationContext)
            suspendCancellableCoroutine<Boolean> { cont ->
                moduleInstall.areModulesAvailable(Home)
                    .addOnSuccessListener { resp ->
                        if (cont.isActive) cont.resume(resp.areModulesAvailable())
                    }
                    .addOnFailureListener { err ->
                        lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
                        if (cont.isActive) cont.resume(false)
                    }
            }
        }.getOrElse { err ->
            lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
            false
        }
    }

    private suspend fun requestHomeModuleInstall(): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        runCatching {
            val moduleInstall = ModuleInstall.getClient(context.applicationContext)
            val request = ModuleInstallRequest.newBuilder()
                .addApi(Home)
                .build()
            suspendCancellableCoroutine<Pair<Boolean, String?>> { cont ->
                moduleInstall.installModules(request)
                    .addOnSuccessListener { resp ->
                        if (!cont.isActive) return@addOnSuccessListener
                        if (resp.areModulesAlreadyInstalled()) {
                            cont.resume(true to null)
                        } else {
                            cont.resume(
                                false to "Downloading Google Home Play Services module in the background — try again in a few seconds",
                            )
                        }
                    }
                    .addOnFailureListener { err ->
                        val msg = err.localizedMessage ?: err.javaClass.simpleName
                        lastSdkError = msg
                        if (cont.isActive) {
                            cont.resume(false to "Google Home Play Services module unavailable ($msg)")
                        }
                    }
            }
        }.getOrElse { err ->
            val msg = err.localizedMessage ?: err.javaClass.simpleName
            lastSdkError = msg
            false to "Google Home Play Services module error ($msg)"
        }
    }

    private fun getOrCreateClient(): HomeClient? {
        cachedClient?.let { return it }
        synchronized(clientLock) {
            cachedClient?.let { return it }
            return runCatching {
                val safeContext = SupervisorJob() + Dispatchers.IO + sdkExceptionHandler
                val config = HomeConfig(
                    coroutineContext = safeContext,
                    factoryRegistry = factoryRegistry,
                )
                Home.getClient(context.applicationContext, config).also {
                    cachedClient = it
                    lastSdkError = null
                }
            }.onFailure { err ->
                lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
                CrashLogStore.recordNonFatal(context, "GoogleHomeInit", err)
            }.getOrNull()
        }
    }

    private fun ensurePermissionCallerRegistered(client: HomeClient): Boolean {
        synchronized(clientLock) {
            val registry = registryRef?.get() ?: return false
            val id = System.identityHashCode(registry)
            if (registeredForRegistryIdentity == id && activeCaller != null) {
                return true
            }
            activeCaller?.unregisterAll()
            val caller = LazyRegistryActivityResultCaller(registry)
            return runCatching {
                client.registerActivityResultCallerForPermissions(caller)
                activeCaller = caller
                registeredForRegistryIdentity = id
                true
            }.onFailure { err ->
                caller.unregisterAll()
                lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
                CrashLogStore.recordNonFatal(context, "GoogleHomePermReg", err)
            }.getOrDefault(false)
        }
    }

    suspend fun getPermissionsState(): PermissionsState = withContext(Dispatchers.IO) {
        if (!isHomeModuleAvailable()) {
            return@withContext PermissionsState.PERMISSIONS_STATE_UNAVAILABLE
        }
        val client = getOrCreateClient() ?: return@withContext PermissionsState.PERMISSIONS_STATE_UNAVAILABLE
        runCatching { client.hasPermissions().first() }
            .onFailure { err ->
                lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
            }
            .getOrDefault(PermissionsState.PERMISSIONS_STATE_UNAVAILABLE)
    }

    suspend fun requestPermissions(): Pair<Boolean, String> = withContext(Dispatchers.Main) {
        if (!isHomeModuleAvailable()) {
            val (ready, installMsg) = requestHomeModuleInstall()
            if (!ready) {
                return@withContext false to (installMsg ?: "Google Home Play Services module is installing — try again shortly")
            }
        }

        val client = getOrCreateClient()
            ?: return@withContext false to (lastSdkError?.let { "Google Home SDK unavailable: $it" }
                ?: "Google Home SDK unavailable on this device")

        if (!ensurePermissionCallerRegistered(client)) {
            return@withContext false to "Google Home permission launcher not ready — try reopening Smart Hub"
        }

        val res = runCatching {
            client.requestPermissions()
        }.getOrElse { err ->
            lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
            CrashLogStore.recordNonFatal(context, "GoogleHomeRequestPerm", err)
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
        if (!isHomeModuleAvailable()) {
            return@withContext emptyList<SmartHomeDevice>() to "Google Home Play Services module not installed yet — tap Connect Google Home"
        }
        val client = getOrCreateClient()
            ?: return@withContext emptyList<SmartHomeDevice>() to (lastSdkError ?: "Google Home SDK unavailable")

        val permState = runCatching { client.hasPermissions().first() }
            .getOrDefault(PermissionsState.NOT_GRANTED)
        if (permState != PermissionsState.GRANTED) {
            return@withContext emptyList<SmartHomeDevice>() to null
        }

        val rawDevices = runCatching { client.devices().list() }
            .getOrElse { err ->
                lastSdkError = err.localizedMessage ?: err.javaClass.simpleName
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
