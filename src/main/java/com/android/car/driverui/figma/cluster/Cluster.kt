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

package com.android.car.driverui.figma.cluster

import android.app.ActivityManager
import android.app.Application
import android.car.CarAppFocusManager
import android.car.VehicleUnit
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.UserHandle
import android.telecom.Call
import android.util.Log
import android.view.SurfaceView
import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.android.car.driverui.ClusterViewModel
import com.android.car.driverui.DateTimeViewModel
import com.android.car.driverui.LongValueRGBEncoder
import com.android.car.driverui.MainActivity
import com.android.car.driverui.MediaData
import com.android.car.driverui.R
import com.android.car.driverui.SelfRefreshDescriptionLiveData
import com.android.car.driverui.appcard.AppCardPresenter
import com.android.car.driverui.appcard.AppCardViewModel
import com.android.car.driverui.appcard.ImageAppCardContainerState
import com.android.car.driverui.figma.common.States
import com.android.car.driverui.figma.common.States.ClusterComponent
import com.android.car.driverui.figma.common.States.ComponentSize
import com.android.car.driverui.figma.common.States.ComponentType
import com.android.car.driverui.figma.common.States.HeartbeatState
import com.android.car.driverui.figma.common.States.MediaPlayerState
import com.android.car.driverui.figma.common.States.Panel1
import com.android.car.driverui.figma.common.States.Panel2
import com.android.car.driverui.figma.common.States.Panel3
import com.android.car.driverui.figma.common.States.PhoneCallState
import com.android.car.driverui.figma.common.States.ViewMode
import com.android.car.driverui.figma.common.States.WeatherState
import com.android.car.driverui.figma.common.VirtualDisplay
import com.android.car.driverui.telephony.CallData
import com.android.designcompose.ComponentReplacementContext
import com.android.designcompose.DesignComposeCallbacks
import com.android.designcompose.DesignDocOverride
import com.android.designcompose.ImageReplacementContext
import com.android.designcompose.Meter
import com.android.designcompose.MeterState
import com.android.designcompose.ReplacementContent
import com.android.designcompose.annotation.Design
import com.android.designcompose.annotation.DesignComponent
import com.android.designcompose.annotation.DesignDoc
import com.android.designcompose.annotation.DesignVariant
import com.android.designcompose.common.DesignDocId
import com.google.android.car.displaycompat.service.CarDistantDisplayManager
import com.google.android.car.displaycompat.service.CarDistantDisplayManager.DisplayData
import com.google.android.car.displaycompat.service.DisplayContext
import com.google.android.car.displaycompat.service.DisplayContext.TYPE
import com.google.android.car.displaycompat.service.DisplayManagerFactory
import java.net.URISyntaxException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.function.Consumer
import kotlin.math.ceil
import kotlin.math.roundToInt

class Cluster(
    private val application: Application,
    private val appFocusManager: CarAppFocusManager,
    private val clusterViewModel: ClusterViewModel,
    private val dateTimeViewModel: DateTimeViewModel,
    private val appCardViewModel: AppCardViewModel,
    private val designComposeCallbacks: DesignComposeCallbacks,
    private val designDocId: DesignDocId,
    private val appContext: Context,
    private val appCardPresenter: AppCardPresenter,
    private val encodeDataInPixels: Boolean,
) {
    private var maps: VirtualDisplay? = null
    val mediaDataMutableState: MutableState<MediaData?> = mutableStateOf(null)
    val phoneDataMutableState: MutableState<CallData?> = mutableStateOf(null)
    private lateinit var currentStateFun: ((States.DistantDisplayState) -> Unit)
    private var distantDisplayView: DistantDisplayView? = null
    private var receiver: BroadcastReceiver? = null
    private var distantDisplayManager: CarDistantDisplayManager? = null
    private var surfaceView: SurfaceView? = null
    private var loadDistantDisplayView = false
    val panel1State: MutableState<Panel1> = mutableStateOf(Panel1.none)
    val panel2State: MutableState<Panel2> = mutableStateOf(Panel2.media)
    val panel3State: MutableState<Panel3> = mutableStateOf(Panel3.none)
    val panel2_1_state: MutableState<ClusterComponent> =
        mutableStateOf(ClusterComponent(ComponentType.NoMedia, ComponentSize.Medium))
    val panel3_1_state: MutableState<ClusterComponent> =
        mutableStateOf(ClusterComponent(ComponentType.None, ComponentSize.Large))
    val panel3_2_state: MutableState<ClusterComponent> =
        mutableStateOf(ClusterComponent(ComponentType.None, ComponentSize.Large))
    val panel3_3_state: MutableState<ClusterComponent> =
        mutableStateOf(ClusterComponent(ComponentType.None, ComponentSize.Large))
    val mediaPlayerState: MutableState<MediaPlayerState> = mutableStateOf(MediaPlayerState.nomedia)
    private val pixelEncodedData: MutableState<Long> = mutableStateOf(0L)
    private var pixelEncodedBitmap: Bitmap? = null

    init {
        maps = VirtualDisplay()
        loadDistantDisplayView = isDisplayManagerPresent()
    }

    private fun initDistantDisplay(width: Int, height: Int) {
        if (!loadDistantDisplayView) {
            return
        }
        distantDisplayManager =
            DisplayManagerFactory.getInstance(CarDistantDisplayManager::class.java)

        val displayData = DisplayData()

        displayData.apply {
            mDisplayContext = createDisplayContext(appContext, width, height)
            mSurfaceViewConsumer =
                Consumer<SurfaceView> {
                    Log.w(TAG, "surface view changed: $it")

                    distantDisplayView?.let { view ->
                        view.getOnOnSurfaceChangeListener().onSurfaceViewUpdated(it)
                    }
                    surfaceView = it
                }
            mStateChangeListener =
                Consumer<Int> {
                    logIfDebuggable("change display state to: $it")
                    when (it) {
                        States.DistantDisplayState.default.ordinal ->
                            currentStateFun(States.DistantDisplayState.default)
                        States.DistantDisplayState.dd_center.ordinal ->
                            currentStateFun(States.DistantDisplayState.dd_center)
                        States.DistantDisplayState.dd_right.ordinal ->
                            currentStateFun(States.DistantDisplayState.dd_right)
                    }
                }
        }

        val dataList = ArrayList<DisplayData>()
        dataList.add(displayData)

        distantDisplayManager?.let { manager ->
            manager.init(appContext, dataList)
            manager.updateWindowBounds(dataList)
        }
    }

    private fun createDisplayContext(context: Context, width: Int, height: Int): DisplayContext {
        val displayContext: DisplayContext = DisplayContext()
        displayContext.apply {
            val start = 0
            setWindowBound(Rect(start, start, width, height))
            val metrics = context.resources.displayMetrics
            setDensity(metrics.densityDpi)
            setType(TYPE.DRIVER)
        }
        return displayContext
    }

    private fun registerCustomKeyEventBroadcastReceiver(
        context: Context,
        receiver: BroadcastReceiver,
    ) {
        val customKeyEventFilter =
            IntentFilter("com.android.car.custominput.sample.driverui.action")
        context.registerReceiverForAllUsers(
            receiver,
            customKeyEventFilter,
            null,
            null,
            Context.RECEIVER_EXPORTED,
        )
    }

    @DesignDoc(id = "CuF1b1eAIukB6YszX6B5OZ")
    interface Cluster {
        // Node to just fetch the #Harry frame and pass to Harry over the communications channel.
        // The generated HarryMain method is not invoked.
        @DesignComponent(node = "#HAR-stage") fun HarryMain()

        @DesignComponent(node = "#android-stage")
        fun AndroidMain(
            // The current view mode
            @DesignVariant(property = "#view-mode") viewMode: ViewMode,
            // Future V2 Panels

            @DesignVariant(property = "#panel-1") panel1: Panel1,
            @DesignVariant(property = "#panel-2") panel2: Panel2,
            @DesignVariant(property = "#panel-3") panel3: Panel3,

            // Redesigned Panels: These are the Components of Panel3 which is right most
            // panel in Cluster. Panel1 and Panel2 are rendered by HAR.
            // Panel3_1, Panel3_2 and Panel3_3 can be used to render any component like
            // media, telephony, maps etc in small, medium or large sizes depending upon
            // available size.
            // TDODO b/422727756: Create all size Variants for #Android-Stage Components.
            @Design(node = "#panel2-1") panel2_1: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#panel3-1") panel3_1: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#panel3-2") panel3_2: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#panel3-3") panel3_3: @Composable (ComponentReplacementContext) -> Unit,

            // Distant Display
            @Design(node = "#distantdisplay/rootdisplay")
            distantDisplay: @Composable (ComponentReplacementContext) -> Unit,
            @DesignVariant(property = "#distantdisplay/rootdisplaystate")
            distantDisplayState: States.DistantDisplayState,

            // App Cards
            @Design(node = "#distantdisplay/appcards") appCardHolder: ReplacementContent,

            // Data encoded in pixels
            @Design(node = "#android/encoded-data")
            encodedData: (ImageReplacementContext) -> Bitmap?,

            // heartbeat
            @DesignVariant(property = "#heartbeat") heartbeatState: HeartbeatState,

            // Media details
            @DesignVariant(property = "#media") mediaPlayerState: MediaPlayerState,
            @Design(node = "#media/title") mediaTitle: String,
            @Design(node = "#media/artist") mediaArtist: String,
            @Design(node = "#media/source-icon") mediaSourceIcon: Bitmap?,
            @Design(node = "#media/album-art") mediaAlbumArt: Bitmap?,
            @Design(node = "#media/elapsed-time") mediaElapsedTime: String,
            @Design(node = "#media/progress") mediaProgress: MeterState,

            // Phone call details
            @Design(node = "#phone/caller") phoneCallerName: String,
            @Design(node = "#phone/number") phoneCallerNumber: String,
            @Design(node = "#phone/callerimage")
            phoneCallerImage: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#phone/duration") phoneCallConnectTime: String,
            @DesignVariant(property = "#phone/state") phoneState: PhoneCallState,

            // Weather
            @Design(node = "#weather/temp") temp: String,
            @Design(node = "#weather/temp-unit") tempUnit: String,
            @DesignVariant(property = "#weather") weatherState: WeatherState,

            // Date time
            @Design(node = "#date-time/date") date: String,
            @Design(node = "#date-time/time") time: String,
            @Design(node = "#date-time/time-ampm") ampm: String,
            @Design(node = "#ambient/time") ambientTime: String,

            // Maps
            @Design(node = "#driving/map-view")
            maps: @Composable (ComponentReplacementContext) -> Unit,
        )

        // Cluster Component which can be Media, Telephony, Navigation depending on the type.
        @DesignComponent(node = "Component")
        fun ClusterComponent(
            @DesignVariant(property = "Type") componentType: ComponentType,
            @DesignVariant(property = "Size") componentSize: ComponentSize,
            // We are repeating media/telephony nodes here because Design Compose doesn't update
            // node values passed outside the Customization scope.
            // Bug: https://github.com/google/automotive-design-compose/issues/2181
            // Media details
            @DesignVariant(property = "#media") mediaPlayerState: MediaPlayerState,
            @Design(node = "#media/title") mediaTitle: String,
            @Design(node = "#media/artist") mediaArtist: String,
            @Design(node = "#media/source-icon") mediaSourceIcon: Bitmap?,
            @Design(node = "#media/album-art") mediaAlbumArt: Bitmap?,
            @Design(node = "#media/elapsed-time") mediaElapsedTime: String,
            @Design(node = "#media/progress") mediaProgress: MeterState,

            // Phone call details
            @Design(node = "#phone/caller") phoneCallerName: String,
            @Design(node = "#phone/number") phoneCallerNumber: String,
            @Design(node = "#phone/callerimage")
            phoneCallerImage: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#phone/duration") phoneCallConnectTime: String,
            @DesignVariant(property = "#phone/state") phoneState: PhoneCallState,

            // Weather
            @Design(node = "#weather/temp") temp: String,
            @Design(node = "#weather/temp-unit") tempUnit: String,
            @DesignVariant(property = "#weather") weatherState: WeatherState,

            // Date time
            @Design(node = "#date-time/date") date: String,
            @Design(node = "#date-time/time") time: String,
            @Design(node = "#date-time/time-ampm") ampm: String,
            @Design(node = "#ambient/time") ambientTime: String,

            // Maps
            @Design(node = "#driving/map-view")
            maps: @Composable (ComponentReplacementContext) -> Unit,
        )

        @DesignComponent(node = "#app-cards")
        fun AppCards(
            @DesignVariant(property = "#app-cards")
            imageAppCardState: ImageAppCardContainerState.Companion.ImageAppCardState,
            @Design(node = "#app-cards/header/title") headerTitle: String,
            @Design(node = "#app-cards/text/primary") primaryText: String,
            @Design(node = "#app-cards/text/secondary") secondaryText: String,
            @Design(node = "#app-cards/header/icon")
            headerIcon: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#app-cards/image")
            image: @Composable (ComponentReplacementContext) -> Unit,
            @Design(node = "#app-cards/progress/indicator") progress: Meter,
        )
    }

    fun onDestroy() {
        maps?.onDestroy()
    }

    fun setMediaData(data: MediaData?) {
        mediaDataMutableState.value = data
        if (hasValidMediaData(data)) {
            mediaPlayerState.value = MediaPlayerState.on
        }
    }

    fun setPhoneData(data: CallData?) {
        phoneDataMutableState.value = data
    }

    fun updatePanel1State(newState: Panel1) {
        panel1State.value = newState
    }

    fun updatePanel2State(newState: Panel2) {
        panel2State.value = newState
    }

    fun updatePanel2_1_state(newstate: ClusterComponent) {
        panel2_1_state.value = newstate
    }

    fun updatePanel3State(newState: Panel3) {
        panel3State.value = newState
    }

    fun setupPanelsToDefaultState() {
        panel1State.value = Panel1.none
        panel2State.value = Panel2.media
        panel3State.value = Panel3.none
        panel2_1_state.value = ClusterComponent(ComponentType.NoMedia, ComponentSize.Medium)
        mediaPlayerState.value = MediaPlayerState.nomedia
    }

    fun setPixelEncodedData(data: Long) {
        pixelEncodedData.value = data
    }

    @Composable
    fun MainFrame() {
        Log.i(TAG, "MainFrame")

        val vehicleState = clusterViewModel.vehicleState()
        val dateTimeState = dateTimeViewModel.dateTime.observeAsState(LocalDateTime.now())
        val gearSelection = vehicleState.gearSelection.value
        Log.i(TAG, "Gear selection: $gearSelection")

        val navEnabled = vehicleState.navigationStateEnabled.value

        val rangeUnits = vehicleState.distanceUnit.getDistanceDisplayUnitString()
        val rangeRemaining =
            when (vehicleState.distanceUnit.value) {
                VehicleUnit.METER -> vehicleState.rangeRemainingMeters.value
                VehicleUnit.KILOMETER -> vehicleState.rangeRemainingMeters.value / 1000.0F
                VehicleUnit.MILE -> vehicleState.rangeRemainingMeters.value / 1600.0F
                else -> 0
            }
        val evBatteryLevelKWH = vehicleState.batteryLevel.value / 1000.0F
        val evBatteryCapacityKWH = clusterViewModel.evBatteryCapacity / 1000.0F
        val batteryPercent =
            if (evBatteryCapacityKWH > 0F) (evBatteryLevelKWH / evBatteryCapacityKWH) * 100.0F
            else 0.0F
        val batteryState =
            when {
                batteryPercent < 0F -> States.BatteryState.unselected
                batteryPercent <= 15F -> States.BatteryState.verylow
                batteryPercent <= 30F -> States.BatteryState.low
                else ->
                    States.BatteryState
                        .full // Mmm.  Is this appropriate?  Should be something like high
            }

        val (date, time, ampm) = dateTimeState.value.parseCalendar()
        val ambientTimeFormatter = DateTimeFormatter.ofPattern(AMBIENT_TIME_FORMAT)
        val ambientTime = dateTimeState.value.toLocalTime().format(ambientTimeFormatter)

        val mediaData: MediaData? = mediaDataMutableState.value
        var audioState = mediaData?.let { States.AudioState.Media } ?: States.AudioState.NoAudio

        val callData: CallData? = phoneDataMutableState.value
        val callState = callData?.state ?: Call.STATE_DISCONNECTED
        var phoneCallState: PhoneCallState

        when (callState) {
            Call.STATE_RINGING -> {
                audioState = States.AudioState.IncomingCall
                phoneCallState = PhoneCallState.incoming
            }
            Call.STATE_ACTIVE -> {
                audioState = States.AudioState.EstablishedCall
                phoneCallState = PhoneCallState.incall
            }
            else -> {
                audioState = States.AudioState.NoAudio
                phoneCallState = PhoneCallState.nocall
            }
        }
        Log.d(TAG, "Call state in cluster: $callState")
        val hasActivePhoneCall = callState != Call.STATE_DISCONNECTED

        // Initial panel states logic.
        // DriverUI mostly will use Panel2(right most panel), other two panels will be
        // available for HAR.
        // Priority for Panel2 -> Phone, Nav, Media.
        when {
            hasActivePhoneCall -> {
                if (phoneCallState == PhoneCallState.incall) {
                    updatePanel2_1_state(
                        ClusterComponent(ComponentType.InCall, ComponentSize.Medium)
                    )
                } else {
                    updatePanel2_1_state(ClusterComponent(ComponentType.Call, ComponentSize.Medium))
                }
                // To support alternate designs
                updatePanel2State(Panel2.phone)
            }
            navEnabled -> {
                updatePanel2_1_state(
                    ClusterComponent(ComponentType.Navigation, ComponentSize.Medium)
                )
                // To support alternate designs
                updatePanel2State(Panel2.nav)
            }
            hasValidMediaData(mediaData) -> {
                updatePanel2_1_state(ClusterComponent(ComponentType.Media, ComponentSize.Medium))
                // To support alternate designs
                updatePanel2State(Panel2.media)
            }
            else -> setupPanelsToDefaultState()
        }

        var powerLevel = 0.0F
        var powerGaugeState = States.PowerGaugeState.DrivingNeutral

        // TODO: Set powerLevel and powerGaugeState based on gear selection, consumption or
        //  regen modes etc.
        if (vehicleState.evChargingState.value) {
            powerGaugeState = States.PowerGaugeState.Charging
            powerLevel = batteryPercent
        }

        // This variant is always True for the DriverUI.
        val heartbeatState = States.HeartbeatState.True

        val (ddState, setDDState) = remember { mutableStateOf(States.DistantDisplayState.default) }

        currentStateFun = setDDState

        LaunchedEffect(Unit) {
            receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(p0: Context?, intent: Intent?) {
                        val moveData: String = intent?.getStringExtra("move").toString()
                        when (moveData) {
                            "default" -> {
                                currentStateFun(States.DistantDisplayState.default)
                                Log.d(TAG, " changing state to default :")
                            }
                            "right" -> {
                                currentStateFun(States.DistantDisplayState.dd_right)
                                Log.d(TAG, " changing state to dd_right :")
                            }
                            "center" -> {
                                currentStateFun(States.DistantDisplayState.dd_center)
                                Log.d(TAG, " changing state to dd_center :")
                            }
                            "nav" -> {
                                currentStateFun(States.DistantDisplayState.dd_nav)
                                Log.d(TAG, " changing state to dd_nav :")
                            }
                        }
                        val keyEvent: String =
                            intent?.getStringExtra("NOTIFY_DRIVER_UI_EXTRA_KEY").toString()
                        when (keyEvent) {
                            "WIDGET_MODE" -> {
                                appCardViewModel.shiftAppCards()
                            }
                            "MOVE_NAV_VIEW" -> {
                                currentStateFun(States.DistantDisplayState.dd_nav)
                            }
                        }
                    }
                }
            if (loadDistantDisplayView) {
                registerCustomKeyEventBroadcastReceiver(appContext, receiver as BroadcastReceiver)
            }
        }

        val viewChangeListener = remember {
            object : DistantDisplayView.OnViewChangeListener {
                override fun onViewCreated(width: Int, height: Int) {
                    logIfDebuggable("onViewCreated surfaceView: $surfaceView")
                    surfaceView?.let { view ->
                        val displayData =
                            DisplayData().apply {
                                mDisplayContext = createDisplayContext(appContext, width, height)
                            }

                        val dataList = ArrayList<DisplayData>()
                        dataList.add(displayData)

                        distantDisplayManager?.let { manager ->
                            manager.updateWindowBounds(dataList)
                        }
                        distantDisplayView?.let {
                            it.getOnOnSurfaceChangeListener().onSurfaceViewUpdated(view)
                        }
                        return
                    }
                    initDistantDisplay(width, height)
                }
            }
        }

        val mediaProgressState =
            remember(mediaData?.progressMillis) {
                mutableFloatStateOf(
                    if (hasValidMediaData(mediaData) && mediaData!!.durationMillis > 0) {
                        // Calculate percentage of progress to fill bar from 0 to 100
                        (ceil((mediaData.progressMillis * 100f / mediaData.durationMillis)))
                    } else 0f
                )
            }

        @Composable
        fun DynamicClusterComponent(componentType: ComponentType, componentSize: ComponentSize) {
            ClusterDoc.ClusterComponent(
                componentType = componentType,
                componentSize = componentSize,
                date = date,
                time = time,
                ampm = ampm,
                mediaPlayerState = mediaPlayerState.value,
                ambientTime = ambientTime,
                mediaTitle = mediaData?.title ?: "",
                mediaArtist = mediaData?.artist ?: "",
                mediaAlbumArt = mediaData?.albumArt,
                mediaSourceIcon = mediaData?.sourceIcon,
                mediaElapsedTime = mediaData?.elapsedTime ?: "",
                mediaProgress = mediaProgressState,
                phoneCallerName = callData?.callerName ?: "",
                phoneCallerNumber = callData?.phoneNumber ?: "",
                phoneState = phoneCallState,
                phoneCallerImage = { ctx ->
                    AsyncImage(
                        model = callData?.callerAvatarUri ?: "",
                        placeholder =
                            painterResource(
                                id = R.drawable.product_logo_avatar_anonymous_color_120
                            ),
                        error =
                            painterResource(
                                id = R.drawable.product_logo_avatar_anonymous_color_120
                            ),
                        contentDescription = "Phone caller image",
                        modifier = ctx.layoutModifier.fillMaxSize().clip(CircleShape),
                    )
                },
                phoneCallConnectTime =
                    SelfRefreshDescriptionLiveData.formatCallDuration(callData?.duration ?: 0),
                temp = "${vehicleState.outsideTemperature.value.roundToInt()}",
                tempUnit = getTemperatureUnit(application, vehicleState.temperatureUnits.value),
                weatherState = WeatherState.clear_sky_day,
                maps = { ctx ->
                    if (navEnabled) {
                        Log.i(TAG, "navigation enabled")
                        var navigationActivity: ComponentName? = navigationClusterActivity
                        if (navigationActivity != null) {
                            Log.i(
                                TAG,
                                "Showing NavigationActivity ${navigationActivity.flattenToString()}",
                            )
                            maps?.NestedVirtualDisplayView(
                                modifier = ctx.layoutModifier,
                                getActivityInfo(LocalContext.current, navigationActivity),
                                "Cluster Navigation display",
                                true,
                            )
                        } else {
                            Log.e(TAG, "Cluster activity not set in service. No nav.")
                        }
                    }
                },
            )
        }

        DesignDocOverride(designDocId) {
            ClusterDoc.AndroidMain(
                viewMode = ViewMode.normal,
                panel2_1 = {
                    DynamicClusterComponent(
                        componentType = panel2_1_state.value.type,
                        componentSize = panel2_1_state.value.size,
                    )
                },
                panel3_1 = {
                    DynamicClusterComponent(
                        componentType = panel3_1_state.value.type,
                        componentSize = panel3_1_state.value.size,
                    )
                },
                panel3_2 = {
                    DynamicClusterComponent(
                        componentType = panel3_2_state.value.type,
                        componentSize = panel3_2_state.value.size,
                    )
                },
                panel3_3 = {
                    DynamicClusterComponent(
                        componentType = panel3_3_state.value.type,
                        componentSize = panel3_3_state.value.size,
                    )
                },
                panel1 = panel1State.value,
                panel2 = panel2State.value,
                panel3 = panel3State.value,
                date = date,
                time = time,
                ampm = ampm,
                mediaPlayerState = mediaPlayerState.value,
                ambientTime = ambientTime,
                mediaTitle = mediaData?.title ?: "",
                mediaArtist = mediaData?.artist ?: "",
                mediaAlbumArt = mediaData?.albumArt,
                mediaSourceIcon = mediaData?.sourceIcon,
                mediaElapsedTime = mediaData?.elapsedTime ?: "",
                mediaProgress = mediaProgressState,
                phoneCallerName = callData?.callerName ?: "",
                phoneCallerNumber = callData?.phoneNumber ?: "",
                phoneState = phoneCallState,
                maps = { ctx ->
                    if (navEnabled) {
                        Log.i(TAG, "navigation enabled")
                        var navigationActivity: ComponentName? = navigationClusterActivity
                        if (navigationActivity != null) {
                            Log.i(
                                TAG,
                                "Showing NavigationActivity ${navigationActivity.flattenToString()}",
                            )
                            maps?.NestedVirtualDisplayView(
                                modifier = ctx.layoutModifier,
                                getActivityInfo(LocalContext.current, navigationActivity),
                                "Cluster Navigation display",
                                true,
                            )
                        } else {
                            Log.e(TAG, "Cluster activity not set in service. No nav.")
                        }
                    }
                },
                phoneCallerImage = { ctx ->
                    AsyncImage(
                        model = callData?.callerAvatarUri ?: "",
                        placeholder =
                            painterResource(
                                id = R.drawable.product_logo_avatar_anonymous_color_120
                            ),
                        error =
                            painterResource(
                                id = R.drawable.product_logo_avatar_anonymous_color_120
                            ),
                        contentDescription = "Phone caller image",
                        modifier = ctx.layoutModifier.fillMaxSize().clip(CircleShape),
                    )
                },
                phoneCallConnectTime =
                    SelfRefreshDescriptionLiveData.formatCallDuration(callData?.duration ?: 0),
                temp = "${vehicleState.outsideTemperature.value.roundToInt()}",
                tempUnit = getTemperatureUnit(application, vehicleState.temperatureUnits.value),
                weatherState = WeatherState.clear_sky_day,
                distantDisplayState = ddState,
                encodedData = { ctx ->
                    var bitmap: Bitmap? = null
                    if (encodeDataInPixels) {
                        bitmap = encodeDataInPixels(ctx, pixelEncodedData.value)
                    }
                    bitmap
                },
                distantDisplay = { ctx ->
                    var distantDisplayView: DistantDisplayView = remember {
                        DistantDisplayView(appContext, viewChangeListener, ddState)
                    }
                    this.distantDisplayView = distantDisplayView

                    Column(modifier = ctx.layoutModifier) {
                        if (loadDistantDisplayView) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { distantDisplayView },
                                update = { view -> distantDisplayView = view },
                            )
                        } else {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { View(it) },
                                update = {},
                            )
                        }
                    }
                },
                appCardHolder = appCardPresenter.showAppCards(),
                heartbeatState = heartbeatState,
                designComposeCallbacks = designComposeCallbacks,
            )
        }
    }

    /**
     * Encodes the {@code data} into pixels in a Bitmap.
     *
     * The returned Bitmap is then rendered in the designated area of the cluster UI.
     */
    private fun encodeDataInPixels(ctx: ImageReplacementContext, data: Long): Bitmap? {
        val width = ctx.imageContext.getPixelWidth()
        val height = ctx.imageContext.getPixelHeight()
        val bgColor = ctx.imageContext.getBackgroundColor()

        if (bgColor != null && width != null && height != null) {
            val bitmap: Bitmap = getBitmap(width, height)
            if (LongValueRGBEncoder.updateBitmapForData(bitmap, data, bgColor)) {
                return bitmap
            }
        } else {
            Log.e(TAG, "Incorrect configura]tion of pixel encoded data node in design document.")
        }
        return null
    }

    private fun getBitmap(bitmapWidth: Int, bitmapHeight: Int): Bitmap {
        // Return the current bitmap if matches the given dimensions.
        if (
            pixelEncodedBitmap != null &&
                pixelEncodedBitmap?.width == bitmapWidth &&
                pixelEncodedBitmap?.height == bitmapHeight
        ) {
            return pixelEncodedBitmap!!
        }
        pixelEncodedBitmap?.recycle()
        pixelEncodedBitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
        return pixelEncodedBitmap!!
    }

    private fun isDisplayManagerPresent() =
        try {
            Cluster::class
                .java
                .classLoader
                ?.loadClass("com.google.android.car.displaycompat.service.DisplayManagerFactory")
            Log.d(TAG, "DisplayCompatManagerFactory found")
            true
        } catch (e: ClassNotFoundException) {
            Log.e(TAG, "DisplayCompatManagerFactory class not found")
            false
        }

    fun getTemperatureUnit(context: Context, unit: Int): String {
        return when (unit) {
            VehicleUnit.CELSIUS -> context.getString(R.string.celsius)
            VehicleUnit.FAHRENHEIT -> context.getString(R.string.fahrenheit)
            else -> context.getString(R.string.fahrenheit)
        }
    }

    private fun hasValidMediaData(mediaData: MediaData?) =
        (mediaData != null && mediaData!!.title.isNullOrBlank().not())

    // If currently focused app has no cluster activity, we indicate so.
    // Otherwise, we use the activity of the currently focused app
    // No application has focus. We use the default navigation app.
    // This feature requires SDK 35 or above.
    private val navigationClusterActivity: ComponentName?
        get() {
            val focusOwnerPackageNames =
                appFocusManager.getAppTypeOwner(CarAppFocusManager.APP_FOCUS_TYPE_NAVIGATION)
            return if (focusOwnerPackageNames.isNullOrEmpty()) {
                // No application has focus.  Cannot determine navigation cluster activity.
                Log.i(
                    MainActivity.TAG,
                    "getNavigationClusterActivity(): no focus owner.  Activity not available.",
                )
                return null
            } else {
                val clusterActivity = getComponentFromPackages(focusOwnerPackageNames)
                if (clusterActivity == null) {
                    // If currently focused app has no cluster activity, we indicate so.
                    Log.i(
                        MainActivity.TAG,
                        "getNavigationClusterActivity(): focus owned by $focusOwnerPackageNames " +
                            "but it has no cluster activity.  Activity not found.",
                    )
                    return null
                }
                Log.i(MainActivity.TAG, "clusterActivity: $clusterActivity")
                // Otherwise, we use the activity of the currently focused app
                Log.i(
                    MainActivity.TAG,
                    "getNavigationClusterActivity(): focus owned and it has a cluster activity " +
                        "-> using $focusOwnerPackageNames app",
                )
                clusterActivity
            }
        }

    private fun getComponentFromPackages(packageNames: List<String>): ComponentName? {
        for (packageName in packageNames) {
            val result = getComponentFromPackage(packageName)
            if (result != null) {
                return result
            }
        }
        return null
    }

    private fun getComponentFromPackage(packageName: String): ComponentName? {
        return if (
            application.packageManager.checkPermission(
                "android.car.permission.CAR_DISPLAY_IN_CLUSTER",
                packageName,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.i(
                MainActivity.TAG,
                String.format(
                    "Package '%s' doesn't have permission %s",
                    packageName,
                    "android.car.permission.CAR_DISPLAY_IN_CLUSTER",
                ),
            )
            null
        } else {
            // Get Turn by turn Activity Intent for current doc.
            val intent =
                if (designDocId.id == "CuF1b1eAIukB6YszX6B5OZ") {
                    getTurnCardNavigationActivityIntent()
                } else {
                    getNavigationActivityIntent()
                }
            val resolveList: List<ResolveInfo> =
                application.packageManager.queryIntentActivitiesAsUser(
                    intent,
                    64,
                    UserHandle.of(ActivityManager.getCurrentUser()),
                )
            if (resolveList.isNotEmpty() && resolveList[0].activityInfo != null) {
                val info = resolveList[0].activityInfo
                ComponentName(info.packageName, info.name)
            } else {
                Log.i(MainActivity.TAG, String.format("Failed to resolve an intent: %s", intent))
                null
            }
        }
    }

    private fun getNavigationActivityIntent() =
        Intent()
            .setComponent(
                ComponentName("com.google.android.apps.maps", "com.google.android.maps.NAVIGATION")
            )

    private fun getTurnCardNavigationActivityIntent() =
        Intent()
            .setComponent(
                ComponentName(
                    "com.google.android.apps.maps",
                    "com.google.android.maps.TurnCardClusterActivity",
                )
            )

    private fun logIfDebuggable(msg: String) {
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, msg)
        }
    }

    companion object {
        const val TAG = "Cluster"
        const val AMBIENT_TIME_FORMAT = "h:mm a"
    }
}

@Composable
private fun getActivityInfo(context: Context, componentName: ComponentName?): ActivityInfo {
    val pm: PackageManager =
        context.packageManager ?: throw ActivityNotFoundException("No navigation activity defined")
    return try {
        val intent =
            Intent(Intent.ACTION_MAIN)
                .setComponent(componentName)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val app: ResolveInfo =
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                ?: throw ActivityNotFoundException("Can't resolve activity for $componentName")
        app.activityInfo
    } catch (ex: URISyntaxException) {
        throw ActivityNotFoundException("Unable to parse freeNavigationIntent")
    }
}

@Composable
private fun LocalDateTime.parseCalendar(): Triple<String, String, String> {
    return Triple(
        this.format(DateTimeFormatter.ofPattern("LLL d")),
        this.format(DateTimeFormatter.ofPattern("hh:mm")),
        this.format(DateTimeFormatter.ofPattern("a")),
    )
}

private fun <T> State<T>.getDistanceDisplayUnitString(): String {
    return when (this.value) {
        VehicleUnit.METER -> "m"
        VehicleUnit.KILOMETER -> "km"
        VehicleUnit.MILE -> "mi"
        else -> ""
    }
}
