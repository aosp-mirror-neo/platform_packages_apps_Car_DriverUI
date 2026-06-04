/*
 * Copyright (C) 2025 The Android Open Source Project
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

import android.app.Application
import android.car.CarAppFocusManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.driverui.ClusterViewModel
import com.android.car.driverui.DateTimeViewModel
import com.android.car.driverui.MediaData
import com.android.car.driverui.appcard.AppCardPresenter
import com.android.car.driverui.appcard.AppCardViewModel
import com.android.car.driverui.figma.common.States
import com.android.designcompose.DesignComposeCallbacks
import com.android.designcompose.common.DesignDocId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class ClusterLogicTest {

    @Mock private lateinit var application: Application
    @Mock private lateinit var appFocusManager: CarAppFocusManager
    @Mock private lateinit var clusterViewModel: ClusterViewModel
    @Mock private lateinit var dateTimeViewModel: DateTimeViewModel
    @Mock private lateinit var appCardViewModel: AppCardViewModel
    @Mock private lateinit var appCardPresenter: AppCardPresenter
    @Mock private lateinit var context: Context

    // DesignDocId is a class, assume we can instantiate it or mock it if final
    private val designDocId = DesignDocId("test_id")

    // DesignComposeCallbacks is a data class or class
    private val designComposeCallbacks = DesignComposeCallbacks()

    private lateinit var cluster: Cluster

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        // Mock context needed for init?
        // Cluster init calls VirtualDisplay which might need context or nothing?
        // VirtualDisplay() constructor seems empty from previous view_file (no context arg shown in
        // usage)

        cluster =
            Cluster(
                application,
                appFocusManager,
                clusterViewModel,
                dateTimeViewModel,
                appCardViewModel,
                designComposeCallbacks,
                designDocId,
                context,
                appCardPresenter,
                false, // encodeDataInPixels
                androidx.compose.runtime.mutableStateOf(States.HarVariant.Modern),
            )
    }

    @Test
    fun testSetMediaData_updatesState() {
        val mediaData =
            MediaData().apply {
                title = "Test Song"
                artist = "Test Artist"
            }

        cluster.setMediaData(mediaData)

        assertEquals(mediaData, cluster.mediaDataMutableState.value)
        assertEquals(States.MediaPlayerState.on, cluster.mediaPlayerState.value)
    }

    @Test
    fun testSetMediaData_null_updatesState() {
        cluster.setMediaData(null)

        assertNull(cluster.mediaDataMutableState.value)
        // Verify what null does? logic says if(hasValid) set on. Doesn't say set off explicitly in
        // setMediaData,
        // but setupPanelsToDefaultState sets nomedia.
    }

    @Test
    fun testPanelUpdates() {
        cluster.updatePanel1State(States.Panel1.nav)
        assertEquals(States.Panel1.nav, cluster.panel1State.value)

        cluster.updatePanel2State(States.Panel2.phone)
        assertEquals(States.Panel2.phone, cluster.panel2State.value)

        cluster.updatePanel3State(States.Panel3.speedo)
        assertEquals(States.Panel3.speedo, cluster.panel3State.value)

        cluster.updatePanel2ComponentState(States.ComponentType.Media)
        assertEquals(States.ComponentType.Media, cluster.panel2ComponentState.value)
    }

    @Test
    fun testSetupPanelsToDefaultState() {
        // Set some non-defaults
        cluster.updatePanel1State(States.Panel1.nav)
        cluster.panel3ComponentState.value = States.ComponentType.Media

        cluster.setupPanelsToDefaultState()

        assertEquals(States.Panel1.none, cluster.panel1State.value)
        assertEquals(States.Panel2.media, cluster.panel2State.value)
        assertEquals(States.ComponentType.None, cluster.panel3ComponentState.value)
        assertEquals(States.MediaPlayerState.nomedia, cluster.mediaPlayerState.value)
    }

    @Test
    fun testGetTemperatureUnit_Celsius() {
        whenever(context.getString(com.android.car.driverui.R.string.celsius)).thenReturn("C")
        val unit = cluster.getTemperatureUnit(context, android.car.VehicleUnit.CELSIUS)
        assertEquals("C", unit)
    }
}
