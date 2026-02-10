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

import android.app.Application
import android.car.CarAppFocusManager
import android.content.Context
import android.telecom.Call
import com.android.car.driverui.appcard.AppCardPresenter
import com.android.car.driverui.appcard.AppCardViewModel
import com.android.car.driverui.figma.cluster.Cluster
import com.android.car.driverui.figma.common.States
import com.android.car.driverui.telephony.CallData
import com.android.designcompose.DesignComposeCallbacks
import com.android.designcompose.common.DesignDocId
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class ClusterTest {

    @Mock private lateinit var application: Application

    @Mock private lateinit var appFocusManager: CarAppFocusManager

    @Mock private lateinit var clusterViewModel: ClusterViewModel

    @Mock private lateinit var dateTimeViewModel: DateTimeViewModel

    @Mock private lateinit var appCardViewModel: AppCardViewModel

    @Mock private lateinit var designComposeCallbacks: DesignComposeCallbacks

    @Mock private lateinit var designDocId: DesignDocId

    @Mock private lateinit var appContext: Context

    @Mock private lateinit var appCardPresenter: AppCardPresenter

    private lateinit var cluster: Cluster

    @Before
    fun setUp() {
        cluster =
            Cluster(
                application,
                appFocusManager,
                clusterViewModel,
                dateTimeViewModel,
                appCardViewModel,
                designComposeCallbacks,
                designDocId,
                appContext,
                appCardPresenter,
                encodeDataInPixels = false,
                androidx.compose.runtime.mutableStateOf(States.HarVariant.Modern),
            )
    }

    @Test
    fun `setMediaData updates mediaDataMutableState and mediaPlayerState`() {
        val mediaData = mockMediaData()

        cluster.setMediaData(mediaData)

        assert(cluster.mediaDataMutableState.value == mediaData)
        assert(cluster.mediaPlayerState.value == States.MediaPlayerState.on)
    }

    @Test
    fun `setPhoneData updates phoneDataMutableState`() {
        val phoneData = mockPhoneData()

        cluster.setPhoneData(phoneData)

        assert(cluster.phoneDataMutableState.value == phoneData)
    }

    @Test
    fun `updatePanel1State updates panel1State`() {
        cluster.updatePanel1State(States.Panel1.welcome)

        assert(cluster.panel1State.value == States.Panel1.welcome)
    }

    @Test
    fun `updatePanel2State updates panel2State`() {
        cluster.updatePanel2State(States.Panel2.nav)

        assert(cluster.panel2State.value == States.Panel2.nav)
    }

    @Test
    fun `updatePanel3State updates panel3State`() {
        cluster.updatePanel3State(States.Panel3.compass)

        assert(cluster.panel3State.value == States.Panel3.compass)
    }

    @Test
    fun `setupPanelsToDefaultState sets panels to default states`() {
        cluster.setupPanelsToDefaultState()

        assert(cluster.panel1State.value == States.Panel1.none)
        assert(cluster.panel2State.value == States.Panel2.media)
        assert(cluster.panel3State.value == States.Panel3.none)
        assert(cluster.mediaPlayerState.value == States.MediaPlayerState.nomedia)
    }

    fun mockPhoneData(): CallData {
        return CallData(
            phoneNumber = "1234",
            state = Call.STATE_ACTIVE,
            duration = 1L,
            isRinging = false,
            isConnected = true,
            callerName = "Caller",
            callerAvatarUri = "",
        )
    }

    fun mockMediaData(): MediaData {
        val mediaData = MediaData()
        mediaData.artist = "Mock Artist"
        mediaData.title = "Song Title"
        mediaData.elapsedTime = "0.25"
        mediaData.durationMillis = 5L
        mediaData.progressMillis = 2L
        return mediaData
    }
}
