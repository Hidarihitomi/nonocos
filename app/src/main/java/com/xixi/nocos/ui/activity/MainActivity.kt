package com.xixi.nocos.ui.activity

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import com.xixi.nocos.R
import com.xixi.nocos.common.GameBrightnessConfig
import com.xixi.nocos.common.GameStartAnimationConfig
import com.xixi.nocos.common.KeyboardConfig
import com.xixi.nocos.common.LauncherMenuConfig
import com.xixi.nocos.common.ModuleId
import com.xixi.nocos.common.MultiAppConfig
import com.xixi.nocos.common.NetworkConfig
import com.xixi.nocos.common.OrderConfig
import com.xixi.nocos.common.PermissionManagerConfig
import com.xixi.nocos.common.ScreenshotFixConfig
import com.xixi.nocos.common.ScreenRecorderConfig
import com.xixi.nocos.common.SpoofConfig
import com.xixi.nocos.common.ThemeVipConfig
import com.xixi.nocos.data.GameBrightnessSettings
import com.xixi.nocos.data.GameStartAnimationSettings
import com.xixi.nocos.data.KeyboardSettings
import com.xixi.nocos.data.LauncherMenuSettings
import com.xixi.nocos.data.MultiAppSettings
import com.xixi.nocos.data.NetworkIconSettings
import com.xixi.nocos.data.PermissionManagerSettings
import com.xixi.nocos.data.ScreenshotFixSettings
import com.xixi.nocos.data.SpoofSettings
import com.xixi.nocos.data.StatusBarOrderSettings
import com.xixi.nocos.data.ThemeVipSettings
import com.xixi.nocos.data.XposedServiceBridge
import com.xixi.nocos.ui.screen.GameStartAnimationScreen
import com.xixi.nocos.ui.screen.GameSpoofScreen
import com.xixi.nocos.ui.screen.HomeScreen
import com.xixi.nocos.ui.screen.AppearanceSettingsScreen
import com.xixi.nocos.ui.screen.KeyboardScreen
import com.xixi.nocos.ui.screen.LauncherMenuScreen
import com.xixi.nocos.ui.screen.MultiAppScreen
import com.xixi.nocos.ui.screen.OrderScreen
import com.xixi.nocos.ui.screen.PermissionManagerScreen
import com.xixi.nocos.ui.screen.ScreenshotFixScreen
import com.xixi.nocos.ui.screen.StatusBarScreen
import com.xixi.nocos.ui.screen.ThemeVipScreen
import com.xixi.nocos.ui.theme.AppTheme
import com.xixi.nocos.ui.theme.LocalAppearance
import com.xixi.nocos.ui.theme.ServiceStatus
import com.xixi.nocos.ui.theme.ThemeMode
import com.xixi.nocos.ui.theme.rememberAppearanceColors
import com.xixi.nocos.ui.theme.rememberAppearanceController
import io.github.libxposed.service.XposedService

class MainActivity : ComponentActivity() {

    private var spoofSettings: SpoofSettings? = null
    private var screenshotFixSettings: ScreenshotFixSettings? = null
    private var launcherMenuSettings: LauncherMenuSettings? = null
    private var themeVipSettings: ThemeVipSettings? = null
    private var gameBrightnessSettings: GameBrightnessSettings? = null
    private var gameStartAnimationSettings: GameStartAnimationSettings? = null
    private var keyboardSettings: KeyboardSettings? = null
    private var permissionManagerSettings: PermissionManagerSettings? = null
    private var multiAppSettings: MultiAppSettings? = null
    private var statusBarOrderSettings: StatusBarOrderSettings? = null
    private var statusBarNetworkSettings: NetworkIconSettings? = null

    private var serviceStatusState by mutableStateOf(ServiceStatus.WAITING)
    private var currentFakeValueState by mutableStateOf(SpoofConfig.defaultFakePrjname)
    private var inputValueState by mutableStateOf(SpoofConfig.defaultFakePrjname)
    private var lastSyncedFakeValueState by mutableStateOf(SpoofConfig.defaultFakePrjname)
    private var spoofEnabledState by mutableStateOf(SpoofConfig.defaultEnabled)
    private var isSavingSpoofState by mutableStateOf(false)

    private var screenshotFixEnabledState by mutableStateOf(ScreenshotFixConfig.defaultEnabled)
    private var isSavingScreenshotFixState by mutableStateOf(false)
    private var recorderEnabledState by mutableStateOf(ScreenRecorderConfig.defaultEnabled)
    private var isSavingRecorderState by mutableStateOf(false)
    private var launcherMenuEnabledState by mutableStateOf(LauncherMenuConfig.defaultEnabled)
    private var launcherHideClearAllState by mutableStateOf(LauncherMenuConfig.defaultHideClearAll)
    private var isSavingLauncherMenuState by mutableStateOf(false)
    private var isSavingLauncherHideClearAllState by mutableStateOf(false)
    private var themeVipEnabledState by mutableStateOf(ThemeVipConfig.defaultEnabled)
    private var isSavingThemeVipState by mutableStateOf(false)
    private var gameBrightnessEnabledState by mutableStateOf(GameBrightnessConfig.defaultEnabled)
    private var isSavingGameBrightnessState by mutableStateOf(false)
    private var gameStartAnimationEnabledState by mutableStateOf(GameStartAnimationConfig.defaultEnabled)
    private var isSavingGameStartAnimationState by mutableStateOf(false)
    private var keyboardBooleansState by mutableStateOf<Map<String, Boolean>>(emptyMap())
    private var isSavingKeyboardState by mutableStateOf(false)
    private var permissionOldStartDialogState by mutableStateOf(PermissionManagerConfig.defaultOldStartDialog)
    private var permissionAlwaysAllowState by mutableStateOf(PermissionManagerConfig.defaultAlwaysAllow)
    private var permissionUnlockRestrictedState by mutableStateOf(PermissionManagerConfig.defaultUnlockRestricted)
    private var permissionDisableMaliciousState by mutableStateOf(PermissionManagerConfig.defaultDisableMalicious)
    private var isSavingPermissionState by mutableStateOf(false)
    private var multiAppUnlockState by mutableStateOf(MultiAppConfig.defaultUnlockApps)
    private var multiAppSlotsState by mutableStateOf(MultiAppConfig.defaultExtendedSlots)
    private var isSavingMultiAppState by mutableStateOf(false)
    private var statusBarOrderEnabledState by mutableStateOf(OrderConfig.defaultEnabled)
    private var statusBarOrderState by mutableStateOf(OrderConfig.defaultOrder)
    private var statusBarNetworkFlagsState by mutableStateOf(NetworkConfig.Flags())
    private var isSavingStatusBarState by mutableStateOf(false)
    private val navigationStack = navBackStackOf(MainRoute())
    private var appliedPredictiveBackEnabled = true

    private fun popRoute() {
        if (navigationStack.size > 1) navigationStack.removeAt(navigationStack.lastIndex)
    }

    private val serviceListener = object : XposedServiceBridge.Listener {
        override fun onServiceChanged(service: XposedService?) {
            runOnUiThread { bindServiceState(service) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply before ComponentActivity attaches its window, just as Eta does at startup.
        appliedPredictiveBackEnabled = getSharedPreferences("appearance", MODE_PRIVATE)
            .getBoolean("predictive_back", true)
        PredictiveBackController.apply(applicationInfo, appliedPredictiveBackEnabled)
        savedInstanceState?.getStringArrayList("main_navigation")?.let { saved ->
            val restored = saved.mapNotNull { encoded ->
                when {
                    encoded == "home" -> MainRoute()
                    encoded == "appearance" -> MainRoute(appearance = true)
                    else -> {
                        val parts = encoded.split(':')
                        val module = ModuleId.entries.firstOrNull { it.name == parts[0] }
                        module?.let {
                            MainRoute(it, subpage = ModuleSubpage.entries.firstOrNull { page ->
                                page.name == parts.getOrNull(1)
                            })
                        }
                    }
                }
            }
            if (restored.firstOrNull() == MainRoute()) {
                navigationStack.clear()
                navigationStack.addAll(restored)
            }
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val appearanceController = rememberAppearanceController()
            val settings = appearanceController.settings
            LaunchedEffect(settings.predictiveBackEnabled) {
                val enabled = settings.predictiveBackEnabled
                if (enabled != appliedPredictiveBackEnabled &&
                    PredictiveBackController.apply(applicationInfo, enabled)
                ) {
                    appliedPredictiveBackEnabled = enabled
                    recreate()
                }
            }
            // Resolve the system mode even when overridden, as in Eta AgentAppTheme.
            val systemDark = isSystemInDarkTheme()
            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val appColors = rememberAppearanceColors(settings, isDark)
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { isDark }
                )
            }
            CompositionLocalProvider(LocalAppearance provides appearanceController) {
                AppTheme(appColors) {
                    MainNavigation(backStack = navigationStack, onBack = ::popRoute) { route ->
                        val module = route.module
                        val appearancePage = route.appearance
                        if (module == null) {
                            if (appearancePage) {
                                AppearanceSettingsScreen(
                                    colors = appColors,
                                    onBack = ::popRoute,
                                )
                            } else {
                                HomeScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    screenshotEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        screenshotFixEnabledState || recorderEnabledState
                                    } else {
                                        null
                                    },
                                    launcherMenuEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        launcherMenuEnabledState || launcherHideClearAllState
                                    } else {
                                        null
                                    },
                                    themeVipEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        themeVipEnabledState
                                    } else {
                                        null
                                    },
                                    gameStartAnimationEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        gameStartAnimationEnabledState || spoofEnabledState || gameBrightnessEnabledState
                                    } else {
                                        null
                                    },
                                    keyboardEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        keyboardBooleansState.values.any { it }
                                    } else {
                                        null
                                    },
                                    permissionEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        permissionOldStartDialogState || permissionAlwaysAllowState ||
                                        permissionUnlockRestrictedState || permissionDisableMaliciousState
                                    } else {
                                        null
                                    },
                                    multiAppEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        multiAppUnlockState || multiAppSlotsState
                                    } else {
                                        null
                                    },
                                    systemUiEnabled = if (serviceStatusState == ServiceStatus.CONNECTED) {
                                        statusBarOrderEnabledState || statusBarNetworkFlagsState.any
                                    } else {
                                        null
                                    },
                                    onOpenModule = { navigationStack.add(MainRoute(module = it)) },
                                    onOpenAppearance = { navigationStack.add(MainRoute(appearance = true)) }
                                )
                            }
                        } else {
                            when (module) {
                                ModuleId.SCREENSHOT_FIX -> ScreenshotFixScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    enabled = screenshotFixEnabledState,
                                    isSaving = isSavingScreenshotFixState,
                                    onToggle = { setScreenshotFixEnabled(it) },
                                    recorderEnabled = recorderEnabledState,
                                    isSavingRecorder = isSavingRecorderState,
                                    onRecorderToggle = ::setRecorderEnabled,
                                    onBack = ::popRoute
                                )

                                ModuleId.LAUNCHER_MENU -> LauncherMenuScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    enabled = launcherMenuEnabledState,
                                    hideClearAll = launcherHideClearAllState,
                                    isSaving = isSavingLauncherMenuState,
                                    isSavingHideClearAll = isSavingLauncherHideClearAllState,
                                    onToggle = { setLauncherMenuEnabled(it) },
                                    onToggleHideClearAll = { setLauncherHideClearAll(it) },
                                    onBack = ::popRoute
                                )

                                ModuleId.THEME_VIP -> ThemeVipScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    enabled = themeVipEnabledState,
                                    isSaving = isSavingThemeVipState,
                                    onToggle = { setThemeVipEnabled(it) },
                                    onBack = ::popRoute
                                )

                                ModuleId.GAME_START_ANIMATION -> {
                                    if (route.subpage == ModuleSubpage.GAME_SPOOF) {
                                        GameSpoofScreen(
                                            colors = appColors,
                                            serviceStatus = serviceStatusState,
                                            currentValue = currentFakeValueState,
                                            inputValue = inputValueState,
                                            onInputValueChange = { inputValueState = it },
                                            onSave = { saveFakePrjname(inputValueState) },
                                            onBack = ::popRoute
                                        )
                                    } else {
                                        GameStartAnimationScreen(
                                            colors = appColors,
                                            serviceStatus = serviceStatusState,
                                            enabled = gameStartAnimationEnabledState,
                                            isSaving = isSavingGameStartAnimationState,
                                            onToggle = { setGameStartAnimationEnabled(it) },
                                            brightnessEnabled = gameBrightnessEnabledState,
                                            isSavingBrightness = isSavingGameBrightnessState,
                                            onToggleBrightness = { setGameBrightnessEnabled(it) },
                                            spoofEnabled = spoofEnabledState,
                                            isSavingSpoof = isSavingSpoofState,
                                            onSpoofToggle = { setSpoofEnabled(it) },
                                            onOpenSpoof = { navigationStack.add(MainRoute(module, subpage = ModuleSubpage.GAME_SPOOF)) },
                                            onBack = ::popRoute
                                        )
                                    }
                                }

                                ModuleId.KEYBOARD -> KeyboardScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    booleans = keyboardBooleansState,
                                    isSaving = isSavingKeyboardState,
                                    onToggle = { key, value -> setKeyboardBoolean(key, value) },
                                    onBack = ::popRoute
                                )

                                ModuleId.PERMISSION_MANAGER -> PermissionManagerScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    oldStartDialog = permissionOldStartDialogState,
                                    alwaysAllow = permissionAlwaysAllowState,
                                    unlockRestricted = permissionUnlockRestrictedState,
                                    disableMalicious = permissionDisableMaliciousState,
                                    isSaving = isSavingPermissionState,
                                    onToggleOldStartDialog = { setPermissionOldStartDialog(it) },
                                    onToggleAlwaysAllow = { setPermissionAlwaysAllow(it) },
                                    onToggleUnlockRestricted = { setPermissionUnlockRestricted(it) },
                                    onToggleDisableMalicious = { setPermissionDisableMalicious(it) },
                                    onBack = ::popRoute
                                )

                                ModuleId.MULTI_APP -> MultiAppScreen(
                                    colors = appColors,
                                    serviceStatus = serviceStatusState,
                                    unlockApps = multiAppUnlockState,
                                    extendedSlots = multiAppSlotsState,
                                    isSaving = isSavingMultiAppState,
                                    onToggleUnlockApps = { setMultiAppUnlock(it) },
                                    onToggleExtendedSlots = { setMultiAppSlots(it) },
                                    onBack = ::popRoute
                                )

                                ModuleId.STATUS_BAR -> {
                                    if (route.subpage == ModuleSubpage.STATUS_BAR_ORDER) {
                                        OrderScreen(
                                            colors = appColors,
                                            serviceStatus = serviceStatusState,
                                            order = statusBarOrderState,
                                            isSaving = isSavingStatusBarState,
                                            onReorder = { reorderStatusBarOrder(it) },
                                            onReset = { resetStatusBarOrder() },
                                            onBack = ::popRoute
                                        )
                                    } else {
                                        StatusBarScreen(
                                            colors = appColors,
                                            serviceStatus = serviceStatusState,
                                            enabled = statusBarOrderEnabledState,
                                            flags = statusBarNetworkFlagsState,
                                            order = statusBarOrderState,
                                            isSaving = isSavingStatusBarState,
                                            onToggleOrder = { setStatusBarOrderEnabled(it) },
                                            onOpenOrder = { navigationStack.add(MainRoute(module, subpage = ModuleSubpage.STATUS_BAR_ORDER)) },
                                            onToggleNetwork = { key, value -> setStatusBarNetworkFlag(key, value) },
                                            onBack = ::popRoute
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        XposedServiceBridge.addListener(serviceListener)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList("main_navigation", ArrayList(navigationStack.map { key ->
            val route = key as MainRoute
            when {
                route.appearance -> "appearance"
                route.module != null -> route.module.name + (route.subpage?.let { ":${it.name}" } ?: "")
                else -> "home"
            }
        }))
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        XposedServiceBridge.removeListener(serviceListener)
        super.onDestroy()
    }

    private fun bindServiceState(service: XposedService?) {
        if (service == null) {
            spoofSettings = null
            screenshotFixSettings = null
            launcherMenuSettings = null
            themeVipSettings = null
            gameBrightnessSettings = null
            isSavingGameBrightnessState = false
            gameStartAnimationSettings = null
            keyboardSettings = null
            permissionManagerSettings = null
            multiAppSettings = null
            statusBarOrderSettings = null
            statusBarNetworkSettings = null
            serviceStatusState = ServiceStatus.WAITING
            currentFakeValueState = SpoofConfig.defaultFakePrjname
            spoofEnabledState = SpoofConfig.defaultEnabled
            screenshotFixEnabledState = ScreenshotFixConfig.defaultEnabled
            recorderEnabledState = ScreenRecorderConfig.defaultEnabled
            isSavingRecorderState = false
            launcherMenuEnabledState = LauncherMenuConfig.defaultEnabled
            launcherHideClearAllState = LauncherMenuConfig.defaultHideClearAll
            themeVipEnabledState = ThemeVipConfig.defaultEnabled
            gameBrightnessEnabledState = GameBrightnessConfig.defaultEnabled
            gameStartAnimationEnabledState = GameStartAnimationConfig.defaultEnabled
            keyboardBooleansState = emptyMap()
            permissionOldStartDialogState = PermissionManagerConfig.defaultOldStartDialog
            permissionAlwaysAllowState = PermissionManagerConfig.defaultAlwaysAllow
            permissionUnlockRestrictedState = PermissionManagerConfig.defaultUnlockRestricted
            permissionDisableMaliciousState = PermissionManagerConfig.defaultDisableMalicious
            multiAppUnlockState = MultiAppConfig.defaultUnlockApps
            multiAppSlotsState = MultiAppConfig.defaultExtendedSlots
            statusBarOrderEnabledState = OrderConfig.defaultEnabled
            statusBarOrderState = OrderConfig.defaultOrder
            statusBarNetworkFlagsState = NetworkConfig.Flags()
            return
        }

        runCatching {
            val settings = SpoofSettings(service.getRemotePreferences(SpoofConfig.remotePrefsGroup))
            val screenshotSettings = ScreenshotFixSettings(
                service.getRemotePreferences(ScreenshotFixConfig.remotePrefsGroup)
            )
            val launcherSettings = LauncherMenuSettings(
                service.getRemotePreferences(LauncherMenuConfig.remotePrefsGroup)
            )
            val themeSettings = ThemeVipSettings(
                service.getRemotePreferences(ThemeVipConfig.remotePrefsGroup)
            )
            val gameBrightnessPrefs = GameBrightnessSettings(
                service.getRemotePreferences(GameBrightnessConfig.remotePrefsGroup)
            )
            val gameStartSettings = GameStartAnimationSettings(
                service.getRemotePreferences(GameStartAnimationConfig.remotePrefsGroup)
            )
            val keyboardPrefs = KeyboardSettings(
                service.getRemotePreferences(KeyboardConfig.remotePrefsGroup)
            )
            val permissionPrefs = PermissionManagerSettings(
                service.getRemotePreferences(PermissionManagerConfig.remotePrefsGroup)
            )
            val multiAppPrefs = MultiAppSettings(
                service.getRemotePreferences(MultiAppConfig.remotePrefsGroup)
            )
            val statusBarPrefs = StatusBarOrderSettings(
                service.getRemotePreferences(OrderConfig.remotePrefsGroup)
            )
            val statusBarNetworkPrefs = NetworkIconSettings(
                service.getRemotePreferences(OrderConfig.remotePrefsGroup)
            )
            spoofSettings = settings
            screenshotFixSettings = screenshotSettings
            launcherMenuSettings = launcherSettings
            themeVipSettings = themeSettings
            gameBrightnessSettings = gameBrightnessPrefs
            gameStartAnimationSettings = gameStartSettings
            keyboardSettings = keyboardPrefs
            permissionManagerSettings = permissionPrefs
            multiAppSettings = multiAppPrefs
            statusBarOrderSettings = statusBarPrefs
            statusBarNetworkSettings = statusBarNetworkPrefs
            serviceStatusState = ServiceStatus.CONNECTED
            val currentValue = settings.getFakePrjname()
            currentFakeValueState = currentValue ?: SpoofConfig.defaultFakePrjname
            spoofEnabledState = settings.isEnabled()
            if (inputValueState.isBlank() || inputValueState == lastSyncedFakeValueState) {
                inputValueState = currentFakeValueState
            }
            lastSyncedFakeValueState = currentFakeValueState
            screenshotFixEnabledState = screenshotSettings.isEnabled()
            recorderEnabledState = screenshotSettings.isRecorderEnabled()
            isSavingRecorderState = false
            launcherMenuEnabledState = launcherSettings.isEnabled()
            launcherHideClearAllState = launcherSettings.isHideClearAllEnabled()
            themeVipEnabledState = themeSettings.isEnabled()
            gameBrightnessEnabledState = gameBrightnessPrefs.isEnabled()
            isSavingGameBrightnessState = false
            gameStartAnimationEnabledState = gameStartSettings.isEnabled()
            keyboardBooleansState = KeyboardConfig.booleanKeys.associateWith {
                keyboardPrefs.getBoolean(it, defaultKeyboardBoolean(it))
            }
            permissionOldStartDialogState = permissionPrefs.isOldStartDialogEnabled()
            permissionAlwaysAllowState = permissionPrefs.isAlwaysAllowEnabled()
            permissionUnlockRestrictedState = permissionPrefs.isUnlockRestrictedEnabled()
            permissionDisableMaliciousState = permissionPrefs.isDisableMaliciousEnabled()
            multiAppUnlockState = multiAppPrefs.isUnlockAppsEnabled()
            multiAppSlotsState = multiAppPrefs.isExtendedSlotsEnabled()
            statusBarOrderEnabledState = statusBarPrefs.isEnabled()
            statusBarOrderState = statusBarPrefs.order()
            statusBarNetworkFlagsState = statusBarNetworkPrefs.flags()
        }.onFailure {
            spoofSettings = null
            screenshotFixSettings = null
            launcherMenuSettings = null
            themeVipSettings = null
            gameBrightnessSettings = null
            isSavingGameBrightnessState = false
            gameStartAnimationSettings = null
            keyboardSettings = null
            permissionManagerSettings = null
            multiAppSettings = null
            statusBarOrderSettings = null
            statusBarNetworkSettings = null
            serviceStatusState = ServiceStatus.ERROR
            currentFakeValueState = SpoofConfig.defaultFakePrjname
            spoofEnabledState = SpoofConfig.defaultEnabled
            screenshotFixEnabledState = ScreenshotFixConfig.defaultEnabled
            recorderEnabledState = ScreenRecorderConfig.defaultEnabled
            isSavingRecorderState = false
            launcherMenuEnabledState = LauncherMenuConfig.defaultEnabled
            launcherHideClearAllState = LauncherMenuConfig.defaultHideClearAll
            themeVipEnabledState = ThemeVipConfig.defaultEnabled
            gameBrightnessEnabledState = GameBrightnessConfig.defaultEnabled
            gameStartAnimationEnabledState = GameStartAnimationConfig.defaultEnabled
            keyboardBooleansState = emptyMap()
            permissionOldStartDialogState = PermissionManagerConfig.defaultOldStartDialog
            permissionAlwaysAllowState = PermissionManagerConfig.defaultAlwaysAllow
            permissionUnlockRestrictedState = PermissionManagerConfig.defaultUnlockRestricted
            permissionDisableMaliciousState = PermissionManagerConfig.defaultDisableMalicious
            multiAppUnlockState = MultiAppConfig.defaultUnlockApps
            multiAppSlotsState = MultiAppConfig.defaultExtendedSlots
            statusBarOrderEnabledState = OrderConfig.defaultEnabled
            statusBarOrderState = OrderConfig.defaultOrder
            statusBarNetworkFlagsState = NetworkConfig.Flags()
        }
    }

    private fun saveFakePrjname(newValue: String) {
        val settings = spoofSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        val success = settings.setFakePrjname(newValue)
        if (!success) {
            Toast.makeText(this, R.string.spoof_prjname_save_failed_tip, Toast.LENGTH_SHORT).show()
            return
        }

        currentFakeValueState = settings.getFakePrjname() ?: SpoofConfig.defaultFakePrjname
        inputValueState = currentFakeValueState
        lastSyncedFakeValueState = currentFakeValueState
        Toast.makeText(this, R.string.spoof_prjname_saved_toast, Toast.LENGTH_SHORT).show()
    }

    private fun setSpoofEnabled(enabled: Boolean) {
        if (isSavingSpoofState) return

        val settings = spoofSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingSpoofState = true
        val success = settings.setEnabled(enabled)
        isSavingSpoofState = false
        if (success) {
            spoofEnabledState = settings.isEnabled()
            Toast.makeText(this, R.string.spoof_enable_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.spoof_enable_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setScreenshotFixEnabled(enabled: Boolean) {
        if (isSavingScreenshotFixState) return

        val settings = screenshotFixSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingScreenshotFixState = true
        val success = settings.setEnabled(enabled)
        isSavingScreenshotFixState = false
        if (success) {
            screenshotFixEnabledState = settings.isEnabled()
            Toast.makeText(this, R.string.screenshot_fix_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.screenshot_fix_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setRecorderEnabled(enabled: Boolean) {
        if (isSavingRecorderState) return
        val settings = screenshotFixSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }
        isSavingRecorderState = true
        val success = runCatching { settings.setRecorderEnabled(enabled) }.getOrDefault(false)
        isSavingRecorderState = false
        if (success) {
            recorderEnabledState = settings.isRecorderEnabled()
            Toast.makeText(this, R.string.recorder_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.screenshot_fix_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setLauncherMenuEnabled(enabled: Boolean) {
        if (isSavingLauncherMenuState) return

        val settings = launcherMenuSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingLauncherMenuState = true
        val success = settings.setEnabled(enabled)
        isSavingLauncherMenuState = false
        if (success) {
            launcherMenuEnabledState = settings.isEnabled()
            Toast.makeText(this, R.string.launcher_menu_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.launcher_menu_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setLauncherHideClearAll(enabled: Boolean) {
        if (isSavingLauncherHideClearAllState) return

        val settings = launcherMenuSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingLauncherHideClearAllState = true
        val success = settings.setHideClearAllEnabled(enabled)
        isSavingLauncherHideClearAllState = false
        if (success) {
            launcherHideClearAllState = settings.isHideClearAllEnabled()
            Toast.makeText(this, R.string.launcher_recents_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.launcher_menu_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setThemeVipEnabled(enabled: Boolean) {
        if (isSavingThemeVipState) return

        val settings = themeVipSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingThemeVipState = true
        val success = settings.setEnabled(enabled)
        isSavingThemeVipState = false
        if (success) {
            themeVipEnabledState = settings.isEnabled()
            Toast.makeText(this, R.string.theme_vip_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.theme_vip_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setGameBrightnessEnabled(enabled: Boolean) {
        if (isSavingGameBrightnessState) return
        val settings = gameBrightnessSettings
        if (settings == null) {
            Toast.makeText(this, R.string.game_brightness_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }
        isSavingGameBrightnessState = true
        val success = try {
            settings.setEnabled(enabled)
        } catch (_: Throwable) {
            false
        } finally {
            isSavingGameBrightnessState = false
        }
        if (success) gameBrightnessEnabledState = enabled
        Toast.makeText(this, if (success) R.string.game_brightness_saved_tip else
            R.string.game_brightness_save_failed_tip, Toast.LENGTH_SHORT).show()
    }

    private fun setGameStartAnimationEnabled(enabled: Boolean) {
        if (isSavingGameStartAnimationState) return

        val settings = gameStartAnimationSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingGameStartAnimationState = true
        val success = settings.setEnabled(enabled)
        isSavingGameStartAnimationState = false
        if (success) {
            gameStartAnimationEnabledState = settings.isEnabled()
            Toast.makeText(this, R.string.game_start_animation_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                R.string.game_start_animation_save_failed_tip,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setKeyboardBoolean(key: String, enabled: Boolean) {
        if (isSavingKeyboardState) return

        val settings = keyboardSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingKeyboardState = true
        val success = settings.setBoolean(key, enabled)
        isSavingKeyboardState = false
        if (success) {
            keyboardBooleansState = keyboardBooleansState + (key to settings.getBoolean(key, enabled))
            Toast.makeText(this, R.string.keyboard_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.keyboard_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun defaultKeyboardBoolean(key: String): Boolean = when (key) {
        KeyboardConfig.prefsKeyMaterialUnlock -> KeyboardConfig.defaultMaterialUnlock
        KeyboardConfig.prefsKeyMonet -> KeyboardConfig.defaultMonet
        else -> false
    }

    private fun setPermissionOldStartDialog(enabled: Boolean) {
        updatePermissionSetting(
            savedRes = R.string.permission_dialog_saved_tip,
            { it.setOldStartDialogEnabled(enabled) },
            { permissionOldStartDialogState = it.isOldStartDialogEnabled() }
        )
    }

    private fun setPermissionAlwaysAllow(enabled: Boolean) {
        updatePermissionSetting(
            savedRes = R.string.permission_dialog_saved_tip,
            { it.setAlwaysAllowEnabled(enabled) },
            { permissionAlwaysAllowState = it.isAlwaysAllowEnabled() }
        )
    }

    private fun setPermissionUnlockRestricted(enabled: Boolean) {
        updatePermissionSetting(
            savedRes = R.string.permission_unlock_restricted_saved_tip,
            { it.setUnlockRestrictedEnabled(enabled) },
            { permissionUnlockRestrictedState = it.isUnlockRestrictedEnabled() }
        )
    }

    private fun setPermissionDisableMalicious(enabled: Boolean) {
        updatePermissionSetting(
            savedRes = R.string.system_restart_saved_tip,
            { it.setDisableMaliciousEnabled(enabled) },
            { permissionDisableMaliciousState = it.isDisableMaliciousEnabled() }
        )
    }

    private fun updatePermissionSetting(
        savedRes: Int,
        write: (PermissionManagerSettings) -> Boolean,
        read: (PermissionManagerSettings) -> Unit
    ) {
        if (isSavingPermissionState) return

        val settings = permissionManagerSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingPermissionState = true
        val success = write(settings)
        isSavingPermissionState = false
        if (success) {
            read(settings)
            Toast.makeText(this, savedRes, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.permission_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setMultiAppUnlock(enabled: Boolean) {
        updateMultiAppSetting(
            savedRes = R.string.multi_app_saved_tip,
            { it.setUnlockAppsEnabled(enabled) },
            { multiAppUnlockState = it.isUnlockAppsEnabled() }
        )
    }

    private fun setMultiAppSlots(enabled: Boolean) {
        updateMultiAppSetting(
            savedRes = R.string.system_restart_saved_tip,
            { it.setExtendedSlotsEnabled(enabled) },
            { multiAppSlotsState = it.isExtendedSlotsEnabled() }
        )
    }

    private fun updateMultiAppSetting(
        savedRes: Int,
        write: (MultiAppSettings) -> Boolean,
        read: (MultiAppSettings) -> Unit
    ) {
        if (isSavingMultiAppState) return

        val settings = multiAppSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingMultiAppState = true
        val success = write(settings)
        isSavingMultiAppState = false
        if (success) {
            read(settings)
            Toast.makeText(this, savedRes, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.multi_app_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setStatusBarOrderEnabled(enabled: Boolean) {
        updateStatusBarOrderSetting(
            { it.setEnabled(enabled) },
            { statusBarOrderEnabledState = it.isEnabled() }
        )
    }

    private fun reorderStatusBarOrder(newOrder: List<String>) {
        if (isSavingStatusBarState) return

        val settings = statusBarOrderSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingStatusBarState = true
        val success = settings.setOrder(newOrder)
        isSavingStatusBarState = false
        if (success) {
            statusBarOrderState = settings.order()
        } else {
            Toast.makeText(this, R.string.statusbar_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetStatusBarOrder() {
        updateStatusBarOrderSetting(
            { it.setOrder(OrderConfig.defaultOrder) },
            { statusBarOrderState = it.order() }
        )
    }

    private fun updateStatusBarOrderSetting(
        write: (StatusBarOrderSettings) -> Boolean,
        read: (StatusBarOrderSettings) -> Unit
    ) {
        if (isSavingStatusBarState) return

        val settings = statusBarOrderSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingStatusBarState = true
        val success = write(settings)
        isSavingStatusBarState = false
        if (success) {
            read(settings)
            Toast.makeText(this, R.string.statusbar_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.statusbar_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setStatusBarNetworkFlag(key: String, value: Boolean) {
        if (isSavingStatusBarState) return

        val settings = statusBarNetworkSettings
        if (settings == null) {
            Toast.makeText(this, R.string.service_unavailable_tip, Toast.LENGTH_SHORT).show()
            return
        }

        isSavingStatusBarState = true
        val success = settings.set(key, value)
        isSavingStatusBarState = false
        if (success) {
            statusBarNetworkFlagsState = settings.flags()
            Toast.makeText(this, R.string.statusbar_saved_tip, Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, R.string.statusbar_save_failed_tip, Toast.LENGTH_SHORT).show()
        }
    }
}
