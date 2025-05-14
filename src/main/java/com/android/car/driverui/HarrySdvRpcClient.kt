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

import android.content.Context
import android.util.Log
import com.google.protobuf.ByteString
import io.grpc.ChannelCredentials
import kotlinx.coroutines.CoroutineScope

/**
 * A HarryClient implementation that uses SDV Service Discovery and RPC Agent.
 *
 * Use the create method to get an instance.
 */
class HarrySdvRpcClient private constructor(private val delegate: HarryClient) : HarryClient {

    companion object {
        private const val LOG_TAG: String = "HarrySdvRpcClient"
        private const val SERVICE_PACKAGE = "android.sdv.displaysafety"
        private const val SERVICE_NAME = "driverui-service"
        private const val CLIENT_NAME = "DriverUI"

        /**
         * Creates an SDV RPC Client.
         *
         * Uses SDV Service discovery to find the location of the HAR SDV Service.
         *
         * @param context The context.
         * @param tlsChannelCredentials The RPC credentials if any.
         * @param coroutineScope The scope to be used by the discovered client.
         * @return The client or {@code null} if the service cannot be resolved.
         */
        fun create(
            context: Context,
            tlsChannelCredentials: ChannelCredentials?,
            coroutineScope: CoroutineScope,
        ): HarryClient? {
            val sdvClient =
                HarrySdvServiceDiscovery.createClient(
                    context.packageName,
                    CLIENT_NAME,
                    SERVICE_NAME,
                    SERVICE_PACKAGE,
                )
            // If SDV Service Discovery fails, use fallback gRPC server address
            if (sdvClient == null) {
                val fallbackIpAddr = context.resources.getString(R.string.har_grpc_fallback_ip)
                val fallbackPort = context.resources.getInteger(R.integer.har_grpc_fallback_port)
                Log.w(
                    LOG_TAG,
                    "Service discovery failed. " +
                        "Using fallback gRPC server address ${fallbackIpAddr}:${fallbackPort}",
                )
                return HarryGrpcClient(
                    fallbackIpAddr,
                    fallbackPort,
                    tlsChannelCredentials,
                    coroutineScope,
                )
            }
            return sdvClient?.getDriverUiServiceAddress()?.let {
                Log.d(LOG_TAG, "Service discovery successful")
                // Reusing the Harry Grpc Client, because the transport is still the same.
                val client =
                    HarryGrpcClient(it.host, it.port, tlsChannelCredentials, coroutineScope)
                HarrySdvRpcClient(client)
            }
        }
    }

    override fun heartbeat() {
        delegate.heartbeat()
    }

    override fun documentSwitched(docId: String) {
        delegate.documentSwitched(docId)
    }

    override fun documentUpdated(docId: String, serializedDocument: ByteString) {
        delegate.documentUpdated(docId, serializedDocument)
    }

    override fun designTokenUpdate(theme: String, variableMode: String) {
        delegate.designTokenUpdate(theme, variableMode)
    }

    override fun localeUpdate(languageTag: String) {
        delegate.localeUpdate(languageTag)
    }
}
