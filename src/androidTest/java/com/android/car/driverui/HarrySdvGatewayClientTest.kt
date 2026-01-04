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

package com.android.car.driverui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.displaysafety.harry.DocumentSwitchedResponse
import com.google.displaysafety.harry.DriverUIServiceGrpcKt
import com.google.displaysafety.harry.HeartbeatResponse
import google.sdv.gateway.client.SdvGatewayClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.timeout
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class HarrySdvGatewayClientTest {

    @Mock private lateinit var mockSdvGatewayClient: SdvGatewayClient

    @Mock private lateinit var mockStub: DriverUIServiceGrpcKt.DriverUIServiceCoroutineStub

    private lateinit var harryClient: HarrySdvGatewayClient
    private lateinit var context: Context
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        context = ApplicationProvider.getApplicationContext()
        scope = CoroutineScope(Dispatchers.Unconfined + Job())

        // Reflectively set the static sdvGatewayClient to mock
        try {
            val companionInstance = HarrySdvGatewayClient.Companion
            val field = companionInstance.javaClass.getDeclaredField("sdvGatewayClient")
            field.isAccessible = true
            field.set(companionInstance, mockSdvGatewayClient)
        } catch (e: Exception) {
            // Ignore if fails, init might crash but we try our best
        }

        harryClient = HarrySdvGatewayClient(context, scope)

        // Inject mock stub
        val stubField = HarrySdvGatewayClient::class.java.getDeclaredField("stub")
        stubField.isAccessible = true
        stubField.set(harryClient, mockStub)
    }

    @After
    fun tearDown() {
        if (::scope.isInitialized) {
            scope.cancel()
        }
    }

    @Test
    fun testHeartbeat_callsStub() = runTest {
        val response = HeartbeatResponse.getDefaultInstance()
        // Stubbing suspend function using doReturn().when(...) pattern
        whenever(mockStub.heartbeat(any(), any())).thenReturn(response)

        harryClient.heartbeat()

        verify(mockStub, timeout(1000)).heartbeat(any(), any())
    }

    @Test
    fun testDocumentSwitched_callsStub() = runTest {
        val response = DocumentSwitchedResponse.getDefaultInstance()
        whenever(mockStub.documentSwitched(any(), any())).thenReturn(response)

        harryClient.documentSwitched("doc1")

        verify(mockStub, timeout(1000)).documentSwitched(any(), any())
    }
}
