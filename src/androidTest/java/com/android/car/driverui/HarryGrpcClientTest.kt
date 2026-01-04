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

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.displaysafety.harry.DriverUIServiceGrpcKt
import com.google.protobuf.ByteString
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
class HarryGrpcClientTest {

    @Mock private lateinit var mockStub: DriverUIServiceGrpcKt.DriverUIServiceCoroutineStub

    private lateinit var harryGrpcClient: HarryGrpcClient
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        scope = CoroutineScope(Dispatchers.Unconfined + Job())

        // Initialize HarryGrpcClient with dummy host/port/creds
        // The actual channel creation might fail if we don't handle it, but we are hacking the stub
        // anyway.
        // Wait, HarryGrpcClient init creates a channel. We might want to pass null params if
        // allowed or standard ones.
        // It uses ManagedChannelBuilder.forAddress(host, port).
        // relying on the fact that we swap the stub immediately after construction.
        harryGrpcClient = HarryGrpcClient("localhost", 8080, null, scope)

        // Inject mock stub using reflection
        val stubField = HarryGrpcClient::class.java.getDeclaredField("stub")
        stubField.isAccessible = true
        stubField.set(harryGrpcClient, mockStub)
    }

    @After
    fun tearDown() {
        if (::scope.isInitialized) {
            scope.cancel()
        }
    }

    @Test
    fun testHeartbeat_callsStub() = runTest {
        whenever(mockStub.heartbeat(any(), any()))
            .thenReturn(com.google.displaysafety.harry.HeartbeatResponse.getDefaultInstance())

        harryGrpcClient.heartbeat()

        verify(mockStub, timeout(1000)).heartbeat(any(), any())
    }

    @Test
    fun testDocumentSwitched_callsStub() = runTest {
        whenever(mockStub.documentSwitched(any(), any()))
            .thenReturn(
                com.google.displaysafety.harry.DocumentSwitchedResponse.getDefaultInstance()
            )

        harryGrpcClient.documentSwitched("doc1")

        verify(mockStub, timeout(1000)).documentSwitched(any(), any())
    }

    @Test
    fun testDocumentUpdated_callsStub() = runTest {
        whenever(mockStub.documentUpdated(any(), any()))
            .thenReturn(com.google.displaysafety.harry.DocumentUpdatedResponse.getDefaultInstance())

        harryGrpcClient.documentUpdated("doc1", ByteString.copyFromUtf8("data"))

        verify(mockStub, timeout(1000)).documentUpdated(any(), any())
    }

    @Test
    fun testDesignTokenUpdate_callsStub() = runTest {
        whenever(mockStub.designTokenUpdate(any(), any()))
            .thenReturn(
                com.google.displaysafety.harry.DesignTokenUpdateResponse.getDefaultInstance()
            )

        harryGrpcClient.designTokenUpdate("dark", "standard")

        verify(mockStub, timeout(1000)).designTokenUpdate(any(), any())
    }

    @Test
    fun testLocaleUpdate_callsStub() = runTest {
        whenever(mockStub.localeUpdate(any(), any()))
            .thenReturn(com.google.displaysafety.harry.LocaleUpdateResponse.getDefaultInstance())

        harryGrpcClient.localeUpdate("en-US")

        verify(mockStub, timeout(1000)).localeUpdate(any(), any())
    }

    @Test
    fun testVariantSwitch_callsStub() = runTest {
        whenever(mockStub.changeVariant(any(), any()))
            .thenReturn(com.google.displaysafety.harry.ChangeVariantResponse.getDefaultInstance())

        harryGrpcClient.variantSwitch("node1", "variantA")

        verify(mockStub, timeout(1000)).changeVariant(any(), any())
    }

    @Test
    fun testChangeContainerConfiguration_callsStub() = runTest {
        whenever(mockStub.changeContainerConfiguration(any(), any()))
            .thenReturn(
                com.google.displaysafety.harry.ChangeContainerConfigurationResponse
                    .getDefaultInstance()
            )

        harryGrpcClient.changeContainerConfiguration(100, 200, 160, 0)

        verify(mockStub, timeout(1000)).changeContainerConfiguration(any(), any())
    }
}
