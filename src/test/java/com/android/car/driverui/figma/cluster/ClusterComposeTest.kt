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
import android.car.Car
import android.car.CarAppFocusManager
import android.car.hardware.property.CarPropertyManager
import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.MutableLiveData
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.driverui.CarWrapper
import com.android.car.driverui.ClusterViewModel
import com.android.car.driverui.DateTimeViewModel
import com.android.car.driverui.appcard.AppCardPresenter
import com.android.car.driverui.appcard.AppCardViewModel
import com.android.designcompose.DesignComposeCallbacks
import com.android.designcompose.common.DesignDocId
import java.time.LocalDateTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.anyInt
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class ClusterComposeTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Mock private lateinit var appFocusManager: CarAppFocusManager
    @Mock private lateinit var dateTimeViewModel: DateTimeViewModel
    @Mock private lateinit var appCardViewModel: AppCardViewModel
    @Mock
    private lateinit var appCardServiceManager:
        com.android.car.driverui.appcard.AppCardServiceManager
    @Mock private lateinit var mockAppCardHost: com.android.car.appcard.host.AppCardHost
    private lateinit var appCardPresenter: AppCardPresenter
    @Mock private lateinit var carWrapper: CarWrapper
    @Mock private lateinit var carPropertyManager: CarPropertyManager
    @Mock private lateinit var carAppFocusManager: CarAppFocusManager

    private lateinit var clusterViewModel: ClusterViewModel
    private val designDocId = DesignDocId("test_id")
    private val designComposeCallbacks = DesignComposeCallbacks()

    private lateinit var cluster: Cluster
    private lateinit var application: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        application = androidx.test.core.app.ApplicationProvider.getApplicationContext()
        context = application

        // Mock CarWrapper
        `when`(carWrapper.getCarManager(Car.PROPERTY_SERVICE)).thenReturn(carPropertyManager)
        `when`(carWrapper.getCarManager(Car.APP_FOCUS_SERVICE)).thenReturn(carAppFocusManager)

        // Instantiate Real ClusterViewModel and AppCardPresenter
        ClusterViewModel.setCarWrapperFactory { carWrapper }
        clusterViewModel = ClusterViewModel(application)
        appCardPresenter =
            AppCardPresenter(appCardViewModel, appCardServiceManager, context, designDocId) {
                mockAppCardHost
            }

        // Stub AppCardViewModel
        `when`(appCardViewModel.appCards)
            .thenReturn(
                androidx.compose.runtime.mutableStateListOf<
                    com.android.car.driverui.appcard.AppCardContainerState
                >()
            )

        // Mock DateTime
        `when`(dateTimeViewModel.dateTime).thenReturn(MutableLiveData(LocalDateTime.now()))

        val realCluster =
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
                androidx.compose.runtime.mutableStateOf(
                    com.android.car.driverui.figma.common.States.HarVariant.Modern
                ),
            )
        cluster = org.mockito.Mockito.spy(realCluster)
        // Stub getTemperatureUnit to avoid Context/Resource issues
        org.mockito.Mockito.doReturn("F")
            .`when`(cluster)
            .getTemperatureUnit(org.mockito.Mockito.any(Context::class.java) ?: context, anyInt())
    }

    @org.junit.After
    fun tearDown() {
        ClusterViewModel.setCarWrapperFactory(null)
    }

    @Test
    fun testMainFrame_rendersWithoutCrash() {
        composeTestRule.setContent { cluster.MainFrame() }

        composeTestRule.waitForIdle()
    }
}
