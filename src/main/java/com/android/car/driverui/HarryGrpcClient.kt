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
import io.grpc.Grpc
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import io.grpc.StatusException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

// gRPC based implementation of {@link HarryClient}.
class HarryGrpcClient(
    host: String,
    port: Int,
    tlsChannelCredentials: ChannelCredentials?,
    private val coroutineScope: CoroutineScope,
) : HarryClient {

    private var channel: ManagedChannel
    private var stub: DriverUIServiceGrpcKt.DriverUIServiceCoroutineStub

    private var currentTheme: String = "MaterialTheme"
    private var currentMode: String = "Dark"

    override fun getCurrentTheme(): String = currentTheme

    override fun getCurrentMode(): String = currentMode

    override fun heartbeat() {
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub.heartbeat(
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
            }
        }
    }

    override fun documentSwitched(docId: String) {
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub.documentSwitched(
                        DocumentSwitchedRequest.newBuilder().setDocumentId(docId).build()
                    )
                Log.i(TAG, "documentSwitched: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "documentSwitched: error: $e")
            }
        }
    }

    override fun documentUpdated(docId: String, serializedDocument: ByteString) {
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub.documentUpdated(
                        DocumentUpdatedRequest.newBuilder()
                            .setDocumentId(docId)
                            .setSerializedDocument(serializedDocument)
                            .build()
                    )
                Log.i(TAG, "documentUpdated: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "documentUpdated: error: $e")
            }
        }
    }

    override fun designTokenUpdate(theme: String, variableMode: String) {
        currentTheme = theme
        currentMode = variableMode
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub.designTokenUpdate(
                        DesignTokenUpdateRequest.newBuilder()
                            .setTheme(theme)
                            .setVariableMode(variableMode)
                            .build()
                    )
                Log.i(TAG, "designTokenUpdate: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "designTokenUpdate: error: $e")
            }
        }
    }

    override fun localeUpdate(languageTag: String) {
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val response =
                    stub.localeUpdate(
                        LocaleUpdateRequest.newBuilder().setLanguageTag(languageTag).build()
                    )
                Log.i(TAG, "localeUpdate: response $response")
            } catch (e: StatusException) {
                Log.e(TAG, "localeUpdate: error: $e")
            }
        }
    }

    override fun variantSwitch(nodeId: String, variantSpec: String) {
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
            }
        }
    }

    override fun changeContainerConfiguration(width: Int, height: Int, dpi: Int, displayId: Int) {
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
            }
        }
    }

    init {
        channel =
            if (tlsChannelCredentials == null) {
                ManagedChannelBuilder.forAddress(host, port).usePlaintext().build()
            } else {
                Grpc.newChannelBuilderForAddress(host, port, tlsChannelCredentials).build()
            }
        stub = DriverUIServiceGrpcKt.DriverUIServiceCoroutineStub(channel)

        Log.i(TAG, "Created HarryGrpcClient channel")

        // Shutdown the channel after the coroutineScope is cancelled
        coroutineScope.launch {
            try {
                awaitCancellation()
            } finally {
                Log.i(TAG, "Shutting down HarryGrpcClient channel")
                channel.shutdown()
            }
        }
    }

    companion object {
        const val TAG = "HarryGrpcClient"
    }
}
