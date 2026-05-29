/*
 * Copyright 2024 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.driverui

import android.app.ActivityManager
import android.car.Car
import android.car.CarAppFocusManager
import android.car.CarOccupantZoneManager.DISPLAY_TYPE_INSTRUMENT_CLUSTER
import android.car.cluster.ClusterHomeManager
import android.car.cluster.navigation.NavigationState.NavigationStateProto
import android.car.input.CarInputManager
import android.car.input.CarInputManager.CarInputCaptureCallback
import android.car.user.CarUserManager
import android.car.user.CarUserManager.USER_LIFECYCLE_EVENT_TYPE_STARTING
import android.car.user.CarUserManager.USER_LIFECYCLE_EVENT_TYPE_UNLOCKED
import android.car.user.UserLifecycleEventFilter
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.hardware.input.InputManager
import android.os.Bundle
import android.os.IBinder
import android.os.UserHandle
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import com.android.car.driverui.appcard.AppCardPresenter
import com.android.car.driverui.appcard.AppCardServiceManager
import com.android.car.driverui.appcard.AppCardViewModel
import com.android.car.driverui.figma.cluster.Cluster
import com.android.car.driverui.figma.common.States
import com.android.car.driverui.telephony.ClusterCallDataViewModel
import com.android.car.driverui.ui.theme.CustomTheme
import com.android.car.driverui.ui.theme.MainTheme
import com.android.designcompose.DesignComposeCallbacks
import com.android.designcompose.DesignDocSettings
import com.android.designcompose.DesignMaterialThemeProvider
import com.android.designcompose.DesignSettings
import com.android.designcompose.DesignVariableCollection
import com.android.designcompose.DesignVariableModeValues
import com.android.designcompose.LocalDesignDocSettings
import com.android.designcompose.common.DesignDocId
import com.android.designcompose.squoosh.SmartAnimateTransition
import com.google.protobuf.ByteString
import com.google.protobuf.InvalidProtocolBufferException
import io.grpc.ChannelCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var clusterViewModel: ClusterViewModel
    private lateinit var dateTimeViewModel: DateTimeViewModel
    private lateinit var appCardViewModel: AppCardViewModel
    private lateinit var clusterCallDataViewModel: ClusterCallDataViewModel

    private var heartbeatLiveData: HeartbeatLiveData? = null
    private var harryClient: HarryClient? = null
    private var inputMethodManager: InputMethodManager? = null
    private var doc: Cluster? = null
    private var currentProxyServerUserId: Int = -1
    private var userLifeCycleEvent = USER_LIFECYCLE_EVENT_TYPE_STARTING
    private val userReceiver: UserReceiver = UserReceiver()
    private val harVariantReceiver = HarVariantReceiver()
    private var navigationState: MutableState<NavigationStateProto?> = mutableStateOf(null)
    private var encodeDataInPixels = false

    // Enable/disable heartbeats for testing purposes.
    //
    // THIS IS USED ONLY FOR TESTING AND SHOULD NOT BE USED IN PRODUCTION.
    private var disableHearbeatsForTesting = false

    private lateinit var clusterHomeManager: ClusterHomeManager
    private lateinit var userManager: CarUserManager
    private lateinit var carInputManager: CarInputManager
    private lateinit var appFocusManager: CarAppFocusManager
    private lateinit var inputManager: InputManager
    private lateinit var appCardPresenter: AppCardPresenter
    private lateinit var appCardServiceManager: AppCardServiceManager

    private val themeMutableState = mutableStateOf<States.Theme>(States.Theme.MaterialTheme)
    private val modeMutableState = mutableStateOf<States.VariableMode>(States.VariableMode.Dark)

    // For testing only: This is used to switch HAR UI Variants with KeyEvents.
    private val harVariantMutableState = mutableStateOf<States.HarVariant>(States.HarVariant.Retro)
    private val harVariantNodeId = "#HAR-UI"

    private val userConnectionMap: HashMap<Int, UserProxyServiceConnection> = HashMap()

    private val userProxyServiceCallback: IUserProxyServiceCallback =
        object : IUserProxyServiceCallback.Stub() {
            override fun onMediaDataUpdated(data: MediaData?) {
                doc!!.setMediaData(data)
            }
        }

    inner class UserProxyServiceConnection(private val userId: Int) : ServiceConnection {
        var userProxyService: IUserProxyService? = null
            private set

        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            Log.i(TAG, "UserProxyServiceConnection: onServiceConnected")
            userProxyService = IUserProxyService.Stub.asInterface(binder)
            userProxyService?.registerCallback(userProxyServiceCallback)
            currentProxyServerUserId = userId
        }

        override fun onServiceDisconnected(name: ComponentName) {
            Log.i(TAG, "UserProxyServiceConnection: onServiceDisconnected")
            userProxyService = null
            userConnectionMap.remove(userId)
            if (userId == currentProxyServerUserId) {
                currentProxyServerUserId = -1
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        Log.d("testx", "started")
        // Verify LiveSync classes are available
        try {
            val liveSyncClass = Class.forName("com.android.designcompose.LiveSyncClient")
            val hotReloadClass = Class.forName("com.android.designcompose.HotReloadManager")
            Log.d("VersionCheck", "✅ Using designcompose with LiveSync support!")
            Log.d("VersionCheck", "LiveSyncClient: ${liveSyncClass.name}")
            Log.d("VersionCheck", "HotReloadManager: ${hotReloadClass.name}")
        } catch (e: ClassNotFoundException) {
            Log.e("VersionCheck", "❌ Old version - LiveSync not available: ${e.message}")
        }

        // Show the activity even when the lockscreen is displayed.
        setShowWhenLocked(true)

        encodeDataInPixels = resources.getBoolean(R.bool.encode_data_in_pixels)

        carConnector.createCar(
            applicationContext,
            /* handler= */ null,
            Car.CAR_WAIT_TIMEOUT_WAIT_FOREVER,
        ) { car: Car, ready: Boolean ->
            if (!ready) return@createCar
            try {
                clusterHomeManager = car.getCarManager(ClusterHomeManager::class.java)!!
                userManager = car.getCarManager(CarUserManager::class.java)!!
                carInputManager = car.getCarManager(CarInputManager::class.java)!!
                appFocusManager = car.getCarManager(CarAppFocusManager::class.java)!!
                inputManager = applicationContext.getSystemService(InputManager::class.java)
                val designDocId = DesignDocId(application.getString(R.string.figma_doc))
                appCardViewModel = ViewModelProvider(this)[AppCardViewModel::class.java]
                appCardServiceManager =
                    appCardServiceManagerFactoryForTesting?.invoke(application)
                        ?: AppCardServiceManager(application).also { it.bind() }
                appCardServiceManager.sendAppCardContext(appCardViewModel.appCardContext)
                appCardPresenter =
                    appCardPresenterFactoryForTesting?.invoke(
                        appCardViewModel,
                        appCardServiceManager,
                        application,
                        designDocId,
                    )
                        ?: AppCardPresenter(
                            appCardViewModel,
                            appCardServiceManager,
                            application,
                            designDocId,
                        )

                // Setup user specific services etc.
                val currentUser = ActivityManager.getCurrentUser()

                if (!disableUserProxyForTesting) {
                    setupUser(currentUser)
                }

                clusterHomeManager.registerClusterNavigationStateListener(
                    mainExecutor,
                    mClusterNavigationStateListener,
                )

                userReceiver.register(this)
                simulateKeyReceiver.register(this)
                harVariantReceiver.register(this)

                Log.i(TAG, "UserHandle.CURRENT = ${UserHandle.CURRENT}")
                Log.i(TAG, "UserHandle.getCurrentUser = ${UserHandle.of(currentUser)}")
                val filter =
                    UserLifecycleEventFilter.Builder()
                        .addUser(UserHandle.of(currentUser))
                        .addEventType(USER_LIFECYCLE_EVENT_TYPE_STARTING)
                        .addEventType(USER_LIFECYCLE_EVENT_TYPE_UNLOCKED)
                        .build()
                userManager.addListener(mainExecutor, filter, mUserLifecycleListener)

                val r =
                    carInputManager.requestInputEventCapture(
                        DISPLAY_TYPE_INSTRUMENT_CLUSTER,
                        intArrayOf(CarInputManager.INPUT_TYPE_ALL_INPUTS),
                        CarInputManager.CAPTURE_REQ_FLAGS_TAKE_ALL_EVENTS_FOR_DISPLAY,
                        mInputCaptureCallback,
                    )
                if (r != CarInputManager.INPUT_CAPTURE_RESPONSE_SUCCEEDED) {
                    Log.e(TAG, "Failed to capture InputEvent on Cluster: r=$r")
                }

                inputMethodManager = getSystemService(InputMethodManager::class.java)
                clusterViewModel =
                    clusterViewModelFactoryForTesting?.invoke(this)
                        ?: ViewModelProvider(this)[ClusterViewModel::class.java]
                dateTimeViewModel = ViewModelProvider(this)[DateTimeViewModel::class.java]
                clusterCallDataViewModel =
                    clusterCallDataViewModelFactoryForTesting?.invoke(this)
                        ?: ViewModelProvider(this)[ClusterCallDataViewModel::class.java]
                heartbeatLiveData = HeartbeatLiveData(HEARTBEAT_INTERVAL_MILLIS)
                val designComposeCallbacks =
                    DesignComposeCallbacks(
                        docReadyCallback = { docId ->
                            Log.i(TAG, "DriverUI MainActivity Ready!")
                            heartbeatLiveData?.observe(this) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    sendHeartbeat()
                                    if (encodeDataInPixels) {
                                        setPixelEncodedData()
                                    }
                                }
                            }
                            lifecycleScope.launch(Dispatchers.IO) {
                                Log.i(TAG, "Switched to doc $docId")
                                sendDocumentSwitched("cluster_main.dcf")
                            }
                        },
                        newDocDataCallback = { docId, content ->
                            content?.let {
                                Log.i(TAG, "$docId updated. size: ${content.size}")
                                lifecycleScope.launch(Dispatchers.IO) {
                                    sendDocumentUpdated(
                                        "cluster_main.dcf",
                                        ByteString.copyFrom(content),
                                    )
                                }
                            }
                        },
                    )

                doc =
                    createCluster(
                        application,
                        appFocusManager,
                        clusterViewModel,
                        dateTimeViewModel,
                        appCardViewModel,
                        designComposeCallbacks,
                        designDocId,
                        createContextAsUser(UserHandle.CURRENT, 0),
                        appCardPresenter,
                        encodeDataInPixels,
                        harVariantMutableState,
                    )

                DesignSettings.disableToasts()
                DesignSettings.enableLiveUpdates(this)

                // This requires Design Compose Update, so should be included this
                // after the update to 0.31 bug: b/372656313
                // DesignSettings.setRawResourceId(R.raw.design_dcf)

                setContent { MainContent(clusterDoc = doc!!) }

                val harClientType = resources.getInteger(R.integer.har_client_type)
                Log.d(TAG, "Connecting to HAR. ClientType=$harClientType")

                harryClient =
                    harryClientFactoryForTesting?.invoke(this, lifecycleScope)
                        ?: when (harClientType) {
                            0 ->
                                HarryGrpcClient(
                                    getString(R.string.har_ip),
                                    resources.getInteger(R.integer.har_port),
                                    getTlsChannelCredentials(),
                                    lifecycleScope,
                                )
                            1 -> HarrySdvGatewayClient(this, lifecycleScope)
                            else -> {
                                Log.w(TAG, "Unexpected har_client_type=$harClientType.")
                                null
                            }
                        }
                Log.d(TAG, "Harry client is: $harryClient")
                DriverUIApplication.harryClient = harryClient
            } catch (e: Throwable) {
                Log.e(TAG, "Error initializing DriverUI", e)
            }
        }
    }

    @Composable
    fun MainContent(clusterDoc: Cluster) {
        // Current app configuration
        val localConfigs = LocalConfiguration.current
        val contentWidth = remember { mutableIntStateOf(0) }
        val contentHeight = remember { mutableIntStateOf(0) }
        val screenDpi = localConfigs.densityDpi

        // This updates HAR UI Variants to Retro or Modern.
        val harVariant = remember { harVariantMutableState }
        // The variable theme (collection) override to use from Figma
        val theme = remember { themeMutableState }
        // The Light/Dark mode overridecd
        val mode = remember { modeMutableState }
        // Currently selected locale.
        val locale =
            remember(ConfigurationCompat.getLocales(localConfigs)) {
                mutableStateOf(ConfigurationCompat.getLocales(localConfigs)[0])
            }

        val animationEasingCurve = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)
        // Animation duration in milliseconds
        val animationDuration = 400
        // Animation delay in milliseconds
        val animationDelay = 0

        if (harVariant.value == States.HarVariant.Maps) {
            mode.value = States.VariableMode.Dark
        } else {
            mode.value =
                if (localConfigs.isNightModeActive) States.VariableMode.Dark
                else States.VariableMode.Light
        }

        val themeModeMap =
            remember(theme.value.themeName, mode.value.name) {
                hashMapOf(theme.value.themeName to mode.value.name)
            }

        CompositionLocalProvider(
            LocalDesignDocSettings provides
                DesignDocSettings(
                    customVariantTransition = { context ->
                        if (
                            context.hasVariantProperty("#overlay") ||
                                context.hasVariantProperty("#maps-large")
                        ) {
                            SmartAnimateTransition(
                                tween(
                                    // Disabling Animation for overlay and maps
                                    durationMillis = 0,
                                    easing = animationEasingCurve,
                                ),
                                delayMillis = 0,
                            )
                        } else {
                            SmartAnimateTransition(
                                tween(
                                    durationMillis = animationDuration,
                                    easing = animationEasingCurve,
                                ),
                                delayMillis = animationDelay,
                            )
                        }
                    }
                )
        ) {
            DesignVariableCollection(theme.value.themeName) {
                DesignVariableModeValues(themeModeMap) {
                    ThemeResolvedMainFrame(clusterDoc, locale, contentWidth, contentHeight, theme)
                }
            }
        }

        LaunchedEffect(mode.value.name, theme.value.themeName) {
            Log.i(
                TAG,
                "Sending Design token update to harry " +
                    "Theme: ${theme.value.themeName} Mode: ${mode.value.name} ",
            )
            harryClient?.designTokenUpdate(theme.value.themeName, mode.value.name)
        }

        LaunchedEffect(locale.value!!.toLanguageTag()) {
            Log.i(TAG, "Sending Locale update to harry ${locale.value!!.toLanguageTag()}")
            harryClient?.localeUpdate(locale.value!!.toLanguageTag())
        }

        LaunchedEffect(harVariant.value.name) {
            Log.i(TAG, "Sending Variant update to harry ${harVariant.value.name}")
            harryClient?.variantSwitch(harVariantNodeId, harVariant.value.name)
        }

        LaunchedEffect(contentWidth.value, contentHeight.value, screenDpi) {
            Log.i(
                TAG,
                "Sending Configurations update to harry ${contentWidth.value} ${contentHeight.value} $screenDpi",
            )
            harryClient?.changeContainerConfiguration(
                width = contentWidth.value,
                height = contentHeight.value,
                dpi = screenDpi,
                displayId = CLUSTER_DISPLAY_ID,
            )
        }
    }

    @Composable
    fun ThemeResolvedMainFrame(
        clusterDoc: Cluster,
        locale: MutableState<java.util.Locale?>,
        contentWidth: MutableState<Int>,
        contentHeight: MutableState<Int>,
        theme: MutableState<States.Theme>,
    ) {
        val localConfigs = LocalConfiguration.current
        Log.d(TAG, "MainContent recomposing with theme: $theme")

        key(theme) {
            when (theme.value) {
                States.Theme.LocalMaterialTheme -> {
                    DesignMaterialThemeProvider(useMaterialTheme = true) {
                        MainTheme(darkTheme = localConfigs.isNightModeActive) {
                            Log.d(
                                TAG,
                                "Rendering LOCAL_MAIN theme." +
                                    " Primary: ${MaterialTheme.colorScheme.primary}",
                            )
                            MainFrameContent(clusterDoc, locale, contentWidth, contentHeight)
                        }
                    }
                }
                States.Theme.LocalCustomTheme -> {
                    DesignMaterialThemeProvider(useMaterialTheme = true) {
                        CustomTheme(darkTheme = localConfigs.isNightModeActive) {
                            Log.d(
                                TAG,
                                "Rendering LOCAL_CUSTOM theme." +
                                    " Primary: ${MaterialTheme.colorScheme.primary}",
                            )
                            MainFrameContent(clusterDoc, locale, contentWidth, contentHeight)
                        }
                    }
                }
                States.Theme.MaterialYou -> {
                    DesignMaterialThemeProvider(useMaterialTheme = true) {
                        val materialYouColorScheme =
                            if (localConfigs.isNightModeActive) dynamicDarkColorScheme(this)
                            else dynamicLightColorScheme(this)
                        MaterialTheme(colorScheme = materialYouColorScheme) {
                            Log.d(
                                TAG,
                                "Rendering MATERIAL_YOU theme." +
                                    " Primary: ${MaterialTheme.colorScheme.primary}",
                            )
                            MainFrameContent(clusterDoc, locale, contentWidth, contentHeight)
                        }
                    }
                }
                else -> {
                    // Use themes coming from Figma
                    DesignMaterialThemeProvider(useMaterialTheme = false) {
                        Log.d(TAG, "Rendering REMOTE theme")
                        MainFrameContent(clusterDoc, locale, contentWidth, contentHeight)
                    }
                }
            }
        }
    }

    @Composable
    fun MainFrameContent(
        clusterDoc: Cluster,
        locale: MutableState<java.util.Locale?>,
        contentWidth: MutableState<Int>,
        contentHeight: MutableState<Int>,
    ) {
        val localDensity = LocalDensity.current
        // Key re-render the UI on locale config changes
        key(locale.value) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().safeContentPadding()) {
                // Cluster UI
                val maxWidth = this.maxWidth
                val maxHeight = this.maxHeight
                Log.d(TAG, "Display: ${maxWidth} ${maxHeight}")
                with(localDensity) {
                    contentWidth.value = maxWidth.toPx().toInt()
                    contentHeight.value = maxHeight.toPx().toInt()
                }

                clusterDoc.MainFrame()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
        if (::appCardServiceManager.isInitialized) {
            appCardServiceManager.unregisterAppCardOrderListener()
            appCardServiceManager.unbind()
        }
        doc?.onDestroy()
        userReceiver.unregister(this)
        simulateKeyReceiver.unregister(this)
        harVariantReceiver.unregister(this)
        clusterHomeManager.unregisterClusterNavigationStateListener(mClusterNavigationStateListener)
        userManager.removeListener(mUserLifecycleListener)
        // mAppFocusManager?.removeFocusListener(mAppFocusChangedListener)
        carInputManager.releaseInputEventCapture(DISPLAY_TYPE_INSTRUMENT_CLUSTER)
        for (key in userConnectionMap.keys) {
            cleanupUserProxyService(key)
        }
    }

    override fun onResume() {
        super.onResume()
        observeCallData()
        window.setDecorFitsSystemWindows(false)
        val controller = window.insetsController
        if (controller != null) {
            controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            controller.systemBarsBehavior =
                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun observeCallData() {
        if (::clusterCallDataViewModel.isInitialized) {
            clusterCallDataViewModel.callData.observe(this) { callData ->
                doc?.setPhoneData(callData)
            }
        }
    }

    private inner class SimulateKeyReceiver : BroadcastReceiver() {
        fun register(context: Context) {
            context.registerReceiverForAllUsers(
                this,
                IntentFilter("com.android.car.driverui.SIMULATE_KEY"),
                null,
                null,
                Context.RECEIVER_EXPORTED,
            )
        }

        fun unregister(context: Context) {
            context.unregisterReceiver(this)
        }

        override fun onReceive(context: Context, intent: Intent) {
            val keyCode = intent.getIntExtra("keyCode", -1)
            if (keyCode != -1) {
                handleDebugKeyEvent(keyCode)
            }
        }
    }

    private val simulateKeyReceiver = SimulateKeyReceiver()

    private inner class HarVariantReceiver : BroadcastReceiver() {
        fun register(context: Context) {
            val intentFilter = IntentFilter("com.android.car.driverui.SET_VARIANT")
            context.registerReceiverForAllUsers(
                this,
                intentFilter,
                null,
                null,
                Context.RECEIVER_EXPORTED,
            )
        }

        fun unregister(context: Context) {
            context.unregisterReceiver(this)
        }

        override fun onReceive(context: Context, intent: Intent) {
            val variant = intent.getStringExtra("variant")
            when (variant) {
                "Retro" -> updateHarVariant(States.HarVariant.Retro)
                "Modern" -> updateHarVariant(States.HarVariant.Modern)
                "Maps" -> updateHarVariant(States.HarVariant.Maps)
                "Compact" -> updateHarVariant(States.HarVariant.Compact)
                "Thin" -> updateHarVariant(States.HarVariant.Thin)
                "ModernADAS" -> updateHarVariant(States.HarVariant.ModernADAS)
                "RetroADAS" -> updateHarVariant(States.HarVariant.RetroADAS)
            }
        }
    }

    private inner class UserReceiver : BroadcastReceiver() {
        fun register(context: Context) {
            val intentFilter = IntentFilter(Intent.ACTION_USER_UNLOCKED)
            context.registerReceiverForAllUsers(this, intentFilter, null, null)
        }

        fun unregister(context: Context) {
            context.unregisterReceiver(this)
        }

        override fun onReceive(context: Context, intent: Intent) {
            if (Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "UserReceiver Broadcast received: $intent")
            }
            // UserHandle.USER_NULL is hidden and is set to -10000
            val userId = intent.getIntExtra("android.intent.extra.user_handle", -10000)
            setupUser(userId)
        }
    }

    /*
    override fun onKeyEvent(keyEvent: KeyEvent) {
        Log.i(TAG, "onKeyEvent: $keyEvent")
        // This is a hack. We use SOURCE_CLASS_POINTER here because this type of input is
        // associated
        // with the display. otherwise this event will be ignored in ViewRootImpl because
        // injecting
        // KeyEvent w/o activity being focused is useless.
        keyEvent.source = keyEvent.source or InputDevice.SOURCE_CLASS_POINTER
        inputMethodManager?.dispatchKeyEventFromInputMethod(currentFocus, keyEvent)
    }

    override fun onNavigationStateChange(navState: NavigationStateProto) {
        Log.i(TAG, "onNavigationStateChange")
        if (navState.destinationsCount > 0) {
            Log.i(TAG, "onNavigationStateChange.  ${navState.getDestinations(0).address}")
        }
    }

    override fun onUserChange(userId: Int) {
        Log.i(TAG, "onUserChange id: $userId")
        setupUser(userId)
    }
    */

    private fun setupUser(userId: Int) {
        if (userId != -1 && userId != currentProxyServerUserId) {
            doc?.setPhoneData(null)
            doc?.setMediaData(null)
            cleanupUserProxyService(currentProxyServerUserId)
            setupUserProxyService(userId)
            appCardPresenter.updateUserContext(createContextForUser(userId))
        }
    }

    private fun setupUserProxyService(userId: Int) {
        if (userId == -1) {
            Log.e(TAG, "setupUserProxyService: invalid userId: $userId")
            return
        }
        val userContext: Context = createContextForUser(userId)
        val proxyServiceIntent = getUserProxyServiceIntent(userContext)
        val userProxyServiceConnection = UserProxyServiceConnection(userId)
        if (
            applicationContext.bindServiceAsUser(
                proxyServiceIntent,
                userProxyServiceConnection,
                Context.BIND_AUTO_CREATE,
                UserHandle.of(userId),
            )
        ) {
            userConnectionMap[userId] = userProxyServiceConnection
            // currentProxyServerUserId is updated once the service is connected.
        } else {
            Log.e(TAG, "Error binding to UserProxyService as user $userId")
        }
    }

    private fun cleanupUserProxyService(userId: Int) {
        if (userId == -1) {
            Log.e(TAG, "cleanupUserProxyService: invalid userId: $userId")
            return
        }
        doc?.setPhoneData(null)
        doc?.setMediaData(null)
        val connection: UserProxyServiceConnection? = userConnectionMap[currentProxyServerUserId]
        if (connection != null) {
            connection.userProxyService?.unregisterCallback(userProxyServiceCallback)
            try {
                createContextForUser(userId).unbindService(connection)
            } catch (e: IllegalArgumentException) {
                // Ignore - since the service may have not been bound to.
            }
        } else {
            Log.e(TAG, "userConnectionMap has no connection for userId: $userId")
        }
    }

    private fun createContextForUser(userId: Int): Context {
        return createContextAsUser(UserHandle.of(userId), 0)
    }

    private fun getUserProxyServiceIntent(context: Context): Intent {
        return Intent(context, UserProxyService::class.java)
    }

    private fun setPixelEncodedData() {
        doc?.setPixelEncodedData(System.currentTimeMillis())
    }

    private fun sendHeartbeat() {
        if (disableHearbeatsForTesting) {
            Log.w(TAG, "Hearbeat not sent since it is disabled for testing purposes")
        } else {
            harryClient?.heartbeat()
        }
    }

    private fun sendDocumentSwitched(docId: String) {
        harryClient?.documentSwitched(docId)
    }

    private fun sendDocumentUpdated(docId: String, serializedDocument: ByteString) {
        harryClient?.documentUpdated(docId, serializedDocument)
    }

    private val mClusterNavigationStateListener =
        ClusterHomeManager.ClusterNavigationStateListener {
            it?.apply {
                try {
                    navigationState.value = NavigationStateProto.parseFrom(this)
                } catch (e: InvalidProtocolBufferException) {
                    Log.e(TAG, "Error parsing navigation state proto", e)
                }
            }
        }

    private val mUserLifecycleListener =
        CarUserManager.UserLifecycleListener { event: CarUserManager.UserLifecycleEvent ->
            Log.d(TAG, "UserLifecycleListener.onEvent: event=$event")
            userLifeCycleEvent = event.eventType
            if (userLifeCycleEvent == USER_LIFECYCLE_EVENT_TYPE_STARTING) {
                Log.i(TAG, "mUserLifeCycleEvent == USER_LIFECYCLE_EVENT_TYPE_STARTING")
            } else if (userLifeCycleEvent == USER_LIFECYCLE_EVENT_TYPE_UNLOCKED) {
                Log.i(TAG, "mUserLifeCycleEvent == USER_LIFECYCLE_EVENT_TYPE_UNLOCKED")
            }
        }

    private val mInputCaptureCallback: CarInputCaptureCallback =
        object : CarInputCaptureCallback {
            override fun onKeyEvents(targetDisplayType: Int, keyEvents: List<KeyEvent>) {
                Log.d(TAG, "CarInputCaptureCallback.onKeyEvents")
                keyEvents.forEach { keyEvent: KeyEvent -> onKeyEvent(keyEvent) }
            }
        }

    private fun onKeyEvent(keyEvent: KeyEvent) {
        if (keyEvent.action != KeyEvent.ACTION_DOWN) return
        Log.d(TAG, "onKeyEvent: $keyEvent")

        when (keyEvent.keyCode) {
            KeyEvent.KEYCODE_MENU -> {
                keyEvent.source = keyEvent.source or InputDevice.SOURCE_CLASS_POINTER
                inputMethodManager?.dispatchKeyEventFromInputMethod(currentFocus, keyEvent)
            }
            else -> {
                handleDebugKeyEvent(keyEvent.keyCode)
            }
        }
    }

    private fun handleDebugKeyEvent(keyCode: Int) {
        try {
            // Test these changes with following adb command.
            // adb -s shell cmd car_service inject-key -d 1 KEY_CODE
            when (keyCode) {
                KeyEvent.KEYCODE_1 -> themeMutableState.value = States.Theme.MaterialTheme
                KeyEvent.KEYCODE_2 -> themeMutableState.value = States.Theme.CustomTheme
                KeyEvent.KEYCODE_3 -> themeMutableState.value = States.Theme.LocalMaterialTheme
                KeyEvent.KEYCODE_4 -> themeMutableState.value = States.Theme.LocalCustomTheme
                KeyEvent.KEYCODE_5 -> themeMutableState.value = States.Theme.MaterialYou
                KeyEvent.KEYCODE_N -> {
                    disableHearbeatsForTesting = true
                    Log.d(TAG, "Disabling heartbeats")
                }
                KeyEvent.KEYCODE_H -> {
                    disableHearbeatsForTesting = false
                    Log.d(TAG, "Enabling heartbeats")
                }
                KeyEvent.KEYCODE_V -> {
                    val nextVariant =
                        when (harVariantMutableState.value) {
                            States.HarVariant.Retro -> States.HarVariant.Modern
                            else -> States.HarVariant.Retro
                        }
                    updateHarVariant(nextVariant)
                }
                KeyEvent.KEYCODE_W -> {
                    val nextVariant =
                        when (harVariantMutableState.value) {
                            States.HarVariant.Compact -> States.HarVariant.Thin
                            else -> States.HarVariant.Compact
                        }
                    updateHarVariant(nextVariant)
                }
                KeyEvent.KEYCODE_Y -> {
                    val nextVariant =
                        when (harVariantMutableState.value) {
                            States.HarVariant.RetroADAS -> States.HarVariant.ModernADAS
                            else -> States.HarVariant.RetroADAS
                        }
                    updateHarVariant(nextVariant)
                }
                KeyEvent.KEYCODE_X -> updateHarVariant(States.HarVariant.Maps)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling debug key event", e)
            val errorIntent = Intent("com.android.car.driverui.SIMULATE_KEY_ERROR")
            errorIntent.putExtra("errorMessage", e.message ?: "Unknown error")
            sendBroadcast(errorIntent)
        }
    }

    private fun updateHarVariant(variant: States.HarVariant) {
        harVariantMutableState.value = variant
    }

    private fun getTlsChannelCredentials(): ChannelCredentials? {
        return null

        // Sample code for creating TLS Channel Credentials from files in assets
        /*
        return TlsChannelCredentials.newBuilder()
            .trustManager(assets.open("ca.cert"))
            .keyManager(assets.open("client.fullchain"), assets?.open("client.key"))
            .build()
         */
    }

    companion object {
        const val TAG = "MainActivity"
        const val HEARTBEAT_INTERVAL_MILLIS = 1000L
        const val CLUSTER_DISPLAY_ID = 1

        var instance: MainActivity? = null

        private var carConnectorForTesting: CarConnector? = null

        private var appCardServiceManagerFactoryForTesting: ((Context) -> AppCardServiceManager)? =
            null
        private var appCardPresenterFactoryForTesting:
            ((AppCardViewModel, AppCardServiceManager, Context, DesignDocId) -> AppCardPresenter)? =
            null

        /**
         * Sets a factory for [AppCardServiceManager] to standardise dependency injection for
         * testing.
         */
        @androidx.annotation.VisibleForTesting
        fun setAppCardServiceManagerFactoryForTesting(
            factory: ((Context) -> AppCardServiceManager)?
        ) {
            appCardServiceManagerFactoryForTesting = factory
        }

        /** Sets a factory for [AppCardPresenter] to allow mocking in tests. */
        @androidx.annotation.VisibleForTesting
        fun setAppCardPresenterFactoryForTesting(
            factory:
                ((
                    AppCardViewModel, AppCardServiceManager, Context, DesignDocId,
                ) -> AppCardPresenter)?
        ) {
            appCardPresenterFactoryForTesting = factory
        }

        private var harryClientFactoryForTesting:
            ((Context, androidx.lifecycle.LifecycleCoroutineScope) -> HarryClient?)? =
            null

        @androidx.annotation.VisibleForTesting
        fun setHarryClientFactoryForTesting(
            factory: ((Context, androidx.lifecycle.LifecycleCoroutineScope) -> HarryClient?)?
        ) {
            harryClientFactoryForTesting = factory
        }

        private var clusterCallDataViewModelFactoryForTesting:
            ((ViewModelStoreOwner) -> ClusterCallDataViewModel)? =
            null

        /**
         * Sets a factory for [ClusterCallDataViewModel].
         *
         * This enables injecting a mock ViewModel during tests, preventing real ViewModel access
         * which might fail or require extensive mocking of Android components.
         */
        @androidx.annotation.VisibleForTesting
        fun setClusterCallDataViewModelFactoryForTesting(
            factory: ((ViewModelStoreOwner) -> ClusterCallDataViewModel)?
        ) {
            clusterCallDataViewModelFactoryForTesting = factory
        }

        private var clusterViewModelFactoryForTesting:
            ((ViewModelStoreOwner) -> ClusterViewModel)? =
            null

        @androidx.annotation.VisibleForTesting
        fun setClusterViewModelFactoryForTesting(
            factory: ((ViewModelStoreOwner) -> ClusterViewModel)?
        ) {
            clusterViewModelFactoryForTesting = factory
        }

        @androidx.annotation.VisibleForTesting
        fun setCarConnectorForTesting(connector: CarConnector?) {
            carConnectorForTesting = connector
        }

        private var disableUserProxyForTesting = false

        @androidx.annotation.VisibleForTesting
        fun setDisableUserProxyForTesting(disable: Boolean) {
            disableUserProxyForTesting = disable
        }

        private var clusterFactoryForTesting:
            ((
                application: android.app.Application,
                appFocusManager: CarAppFocusManager,
                clusterViewModel: ClusterViewModel,
                dateTimeViewModel: DateTimeViewModel,
                appCardViewModel: AppCardViewModel,
                designComposeCallbacks: DesignComposeCallbacks,
                designDocId: DesignDocId,
                context: Context,
                appCardPresenter: AppCardPresenter,
                encodeDataInPixels: Boolean,
                harVariant: State<States.HarVariant>,
            ) -> Cluster)? =
            null

        @androidx.annotation.VisibleForTesting
        fun setClusterFactoryForTesting(
            factory:
                ((
                    application: android.app.Application,
                    appFocusManager: CarAppFocusManager,
                    clusterViewModel: ClusterViewModel,
                    dateTimeViewModel: DateTimeViewModel,
                    appCardViewModel: AppCardViewModel,
                    designComposeCallbacks: DesignComposeCallbacks,
                    designDocId: DesignDocId,
                    context: Context,
                    appCardPresenter: AppCardPresenter,
                    encodeDataInPixels: Boolean,
                    harVariant: State<States.HarVariant>,
                ) -> Cluster)?
        ) {
            clusterFactoryForTesting = factory
        }
    }

    private val carConnector: CarConnector
        get() = carConnectorForTesting ?: CarConnector()

    private fun createCluster(
        application: android.app.Application,
        appFocusManager: CarAppFocusManager,
        clusterViewModel: ClusterViewModel,
        dateTimeViewModel: DateTimeViewModel,
        appCardViewModel: AppCardViewModel,
        designComposeCallbacks: DesignComposeCallbacks,
        designDocId: DesignDocId,
        context: Context,
        appCardPresenter: AppCardPresenter,
        encodeDataInPixels: Boolean,
        harVariant: State<States.HarVariant>,
    ): Cluster {
        return clusterFactoryForTesting?.invoke(
            application,
            appFocusManager,
            clusterViewModel,
            dateTimeViewModel,
            appCardViewModel,
            designComposeCallbacks,
            designDocId,
            context,
            appCardPresenter,
            encodeDataInPixels,
            harVariant,
        )
            ?: Cluster(
                application,
                appFocusManager,
                clusterViewModel,
                dateTimeViewModel,
                appCardViewModel,
                designComposeCallbacks,
                designDocId,
                context,
                appCardPresenter,
                encodeDataInPixels,
                harVariant,
            )
    }

    fun setClusterMode(modeName: String) {
        try {
            modeMutableState.value = States.VariableMode.valueOf(modeName)
            Log.d(TAG, "Updated mode to $modeName")
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Unknown mode: $modeName")
        }
    }

    fun setClusterTheme(themeName: String) {
        try {
            themeMutableState.value = States.Theme.valueOf(themeName)
            Log.d(TAG, "Updated theme to $themeName")
        } catch (e: IllegalArgumentException) {
            try {
                harVariantMutableState.value = States.HarVariant.valueOf(themeName)
                Log.d(TAG, "Updated harVariant to $themeName")
            } catch (e2: IllegalArgumentException) {
                Log.e(TAG, "Unknown theme/variant: $themeName")
            }
        }
    }
}
