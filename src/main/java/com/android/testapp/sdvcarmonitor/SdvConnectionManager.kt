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

package com.android.testapp.sdvcarmonitor

import android.util.Log

/** Class hosting the native functions to access SDV SD JNI. */
class SdvConnectionManager private constructor() {
    companion object {
        private const val LOG_TAG = "SdvConnectionManager"

        val instance: SdvConnectionManager by lazy {
            System.loadLibrary("sdvgateway_jni")
            Log.v(LOG_TAG, "SDV gateway loaded.")
            SdvConnectionManager()
        }
    }

    /**
     * Called when an SDV topic was updated. Yet unsupported by this implementation, but the method
     * must be declared to use JNI.
     */
    fun onEvent(content: ByteArray, topicName: String) {
        Log.i(LOG_TAG, "SDV event received.")
    }

    /** @return The native library version. */
    external fun nativeGetVersion(): String?

    /**
     * Initializes the connection to the SDV system.
     *
     * @param identityKey A unique key to identify this client.
     * @param packageName The name of the application package.
     * @param appName The name of the client application.
     * @return SdvGatewayStatus
     */
    external fun nativeInitSdvComms(
        identityKey: ByteArray,
        packageName: String,
        appName: String,
    ): ByteArray

    /**
     * Experimental way to connect to a server.
     *
     * @param servicePackageName The package name of the registered SDV service.
     * @param serviceName The name of the registered SDV service.
     * @param clientName The name of the client connecting to the service.
     * @return SdvGatewayStatus that contains an experimental connection string in a "host:port"
     *   format.
     */
    external fun nativeConnectToServer(
        servicePackageName: String,
        serviceName: String,
        clientName: String,
    ): ByteArray

    /** Unused for now. */
    external fun nativeCreateServer(servername: String, port: Int): ByteArray

    /** Unused for now. */
    external fun nativeSubscribeToTopic(topicname: String): ByteArray

    /** Unused for now. */
    external fun nativeRegisterTopic(topicName: String, len: Long, count: Long): ByteArray

    /** Unused for now. */
    external fun nativePublishToTopic(topicName: String, message: ByteArray): ByteArray
}
