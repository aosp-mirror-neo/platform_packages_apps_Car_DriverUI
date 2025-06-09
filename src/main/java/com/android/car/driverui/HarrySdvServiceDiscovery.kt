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

import android.util.Log
import com.android.sdv.gateway.SdvGatewayStatus
import com.android.testapp.sdvcarmonitor.SdvConnectionManager

data class HostAndPort(val host: String, val port: Int)

/** An SDV Service Discovery and RPC client. */
class HarrySdvServiceDiscovery(
    private val appName: String,
    private val sdvJni: SdvConnectionManager,
    private val servicePackage: String,
    private val serviceName: String,
) {

    companion object {
        private const val LOG_TAG = "HarrySdvClient"

        /** Creates an SDV Service Discovery client. */
        fun createClient(
            appPackage: String,
            appName: String,
            serviceName: String,
            servicePackage: String,
        ): HarrySdvServiceDiscovery? {
            Log.i(LOG_TAG, "Creating SDV RPC client.")
            val sdvJni: SdvConnectionManager
            try {
                sdvJni = SdvConnectionManager.instance
            } catch (t: Throwable) {
                Log.e(LOG_TAG, "Error loading SDV JNI", t)
                return null
            }
            Log.i(LOG_TAG, "Sdv connection manager ready. Version=" + sdvJni.nativeGetVersion())

            // TODO: Temporarily we're using a mock identity key to initialize SDV communication.
            //       This will be required to be replaced with a valid identity key later.
            var statusBytes: ByteArray =
                sdvJni.nativeInitSdvComms(
                    "DRIVERUI-7890123456".toByteArray(Charsets.UTF_8),
                    appPackage,
                    appName,
                )
            val status = SdvGatewayStatus.parseFrom(statusBytes)
            if (!status.success) {
                Log.e(LOG_TAG, "Failed to initialize SDV comm.")
                return null
            }
            Log.i(LOG_TAG, "SDV Comms stack initialized.")
            return HarrySdvServiceDiscovery(appName, sdvJni, servicePackage, serviceName)
        }
    }

    /** Returns the DriverUi server address or null if it wasn't found. */
    fun getDriverUiServiceAddress(): HostAndPort? {
        val statusBytes: ByteArray =
            sdvJni.nativeConnectToServer(servicePackage, serviceName, appName)

        val status = SdvGatewayStatus.parseFrom(statusBytes)
        if (!status.success) {
            Log.i(LOG_TAG, "SDV service not found.")
            return null
        }

        val connectionString = status.stringReturnValue
        Log.i(LOG_TAG, "Obtained connection string for cluster server: $connectionString")
        val connectionStringTokens: Array<String> = connectionString.split(":").toTypedArray()
        if (connectionStringTokens.size < 2) {
            Log.e(LOG_TAG, "Error parsing connection string '$connectionString'.")
            return null
        }
        val host = connectionStringTokens[0]
        val port: Int =
            try {
                connectionStringTokens[1].toInt()
            } catch (e: Throwable) {
                Log.e(LOG_TAG, "Error parsing SDV connection port: " + connectionStringTokens[1])
                return null
            }
        if (host.isEmpty()) {
            Log.e(LOG_TAG, "Error parsing SDV connection host: empty host.")
            return null
        }
        return HostAndPort(host, port)
    }
}
