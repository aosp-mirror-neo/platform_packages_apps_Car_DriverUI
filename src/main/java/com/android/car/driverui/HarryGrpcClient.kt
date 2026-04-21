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

import android.os.SystemClock
import android.util.Log
import com.google.displaysafety.harry.ChangeContainerConfigurationRequest
import com.google.displaysafety.harry.ChangeVariantRequest
import com.google.displaysafety.harry.DesignTokenUpdateRequest
import com.google.displaysafety.harry.DocumentSwitchedRequest
import com.google.displaysafety.harry.DocumentUpdatedRequest
import com.google.displaysafety.harry.DriverUIServiceGrpcKt
import com.google.displaysafety.harry.HeartbeatRequest
import com.google.displaysafety.harry.LocaleUpdateRequest
import com.google.protobuf.ByteString
import io.grpc.ChannelCredentials
import io.grpc.ConnectivityState
import io.grpc.Grpc
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import io.grpc.StatusException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// gRPC based implementation of {@link HarryClient}.
class HarryGrpcClient(
    private val host: String,
    private val port: Int,
    private val tlsChannelCredentials: ChannelCredentials?,
    private val coroutineScope: CoroutineScope,
) : HarryClient {

    private var channel: ManagedChannel? = null
    private var stub: DriverUIServiceGrpcKt.DriverUIServiceCoroutineStub? = null

    private var currentTheme: String = "MaterialTheme"
    private var currentMode: String = "Dark"
    private val currentVariants = mutableMapOf<String, String>()

    override fun getCurrentTheme(): String = currentTheme

    override fun getCurrentMode(): String = currentMode

    override fun heartbeat() {
        if (!checkStub()) {
            Log.e(TAG, "heartbeat: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.heartbeat(
                        HeartbeatRequest.newBuilder()
                            .setUptime(SystemClock.uptimeMillis())
                            .setSource(HeartbeatRequest.Source.SOURCE_INSTRUMENT_CLUSTER)
                            .build()
                    )
                if (Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "heartbeat: response $response")
                }
            } catch (e: StatusException) {
                Log.e(TAG, "heartbeat: error: $e")
                resetChannel()
            }
        }
    }

    override fun documentSwitched(docId: String) {
        if (!checkStub()) {
            Log.e(TAG, "documentSwitched: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.documentSwitched(
                        DocumentSwitchedRequest.newBuilder().setDocumentId(docId).build()
                    )
                Log.i(TAG, "documentSwitched: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "documentSwitched: error: $e")
                resetChannel()
            }
        }
    }

    override fun documentUpdated(docId: String, serializedDocument: ByteString) {
        if (!checkStub()) {
            Log.e(TAG, "documentUpdated: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.documentUpdated(
                        DocumentUpdatedRequest.newBuilder()
                            .setDocumentId(docId)
                            .setSerializedDocument(serializedDocument)
                            .build()
                    )
                Log.i(TAG, "documentUpdated: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "documentUpdated: error: $e")
                resetChannel()
            }
        }
    }

    override fun designTokenUpdate(theme: String, variableMode: String) {
        currentTheme = theme
        currentMode = variableMode
        if (!checkStub()) {
            Log.e(TAG, "designTokenUpdate: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.designTokenUpdate(
                        DesignTokenUpdateRequest.newBuilder()
                            .setTheme(theme)
                            .setVariableMode(variableMode)
                            .build()
                    )
                Log.i(TAG, "designTokenUpdate: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "designTokenUpdate: error: $e")
                resetChannel()
            }
        }
    }

    override fun localeUpdate(languageTag: String) {
        if (!checkStub()) {
            Log.e(TAG, "localeUpdate: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.localeUpdate(
                        LocaleUpdateRequest.newBuilder().setLanguageTag(languageTag).build()
                    )
                Log.i(TAG, "localeUpdate: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "localeUpdate: error: $e")
                resetChannel()
            }
        }
    }

    override fun variantSwitch(nodeId: String, variantSpec: String) {
        currentVariants[nodeId] = variantSpec
        if (!checkStub()) {
            Log.e(TAG, "variantSwitch: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.changeVariant(
                        ChangeVariantRequest.newBuilder()
                            .setNodeId(nodeId)
                            .setVariantSpec(variantSpec)
                            .build()
                    )
                if (Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "variantSwitch: response $response")
                }
            } catch (e: StatusException) {
                Log.e(TAG, "variantSwitch: error: $e")
                resetChannel()
            }
        }
    }

    override fun changeContainerConfiguration(width: Int, height: Int, dpi: Int, displayId: Int) {
        if (!checkStub()) {
            Log.e(TAG, "changeContainerConfiguration: invalid stub")
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub!!.changeContainerConfiguration(
                        ChangeContainerConfigurationRequest.newBuilder()
                            .setWidth(width)
                            .setHeight(height)
                            .setDpi(dpi)
                            .setDisplayId(displayId)
                            .build()
                    )
                if (Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "changeContainerConfigurations: response $response")
                }
            } catch (e: StatusException) {
                Log.e(TAG, "changeContainerConfigurations: error: $e")
                resetChannel()
            }
        }
    }

    private fun checkStub(): Boolean {
        return (stub != null)
    }

    private fun resetChannel() {
        Log.w(TAG, "Resetting channel and stub for reconnection")
        val oldChannel = channel
        channel = null
        stub = null
        coroutineScope.launch(Dispatchers.IO) { oldChannel?.shutdownNow() }
    }

    init {
        coroutineScope.launch(Dispatchers.IO) {
            while (true) {
                if (channel == null) {
                    try {
                        channel =
                            if (tlsChannelCredentials == null) {
                                ManagedChannelBuilder.forAddress(host, port).usePlaintext().build()
                            } else {
                                Grpc.newChannelBuilderForAddress(host, port, tlsChannelCredentials)
                                    .build()
                            }
                        stub = DriverUIServiceGrpcKt.DriverUIServiceCoroutineStub(channel!!)
                        Log.i(TAG, "Created HarryGrpcClient channel")
                        designTokenUpdate(currentTheme, currentMode)
                        currentVariants.forEach { (nodeId, variantSpec) ->
                            variantSwitch(nodeId, variantSpec)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Exception while creating gRPC channel: $e")
                    }
                } else {
                    val state = channel!!.getState(true)
                    if (
                        state == ConnectivityState.TRANSIENT_FAILURE ||
                            state == ConnectivityState.SHUTDOWN
                    ) {
                        Log.w(TAG, "Channel state is $state, resetting channel for reconnection")
                        resetChannel()
                    }
                }
                delay(RECONNECT_DELAY_MS)
            }
        }

        // Shutdown the channel after the coroutineScope is cancelled
        coroutineScope.launch {
            try {
                awaitCancellation()
            } finally {
                Log.i(TAG, "Shutting down HarryGrpcClient channel")
                channel?.shutdown()
            }
        }
    }

    companion object {
        const val TAG = "HarryGrpcClient"
        const val RECONNECT_DELAY_MS = 2000L
    }
}
