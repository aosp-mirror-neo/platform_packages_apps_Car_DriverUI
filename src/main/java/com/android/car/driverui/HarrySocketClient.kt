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
import com.google.displaysafety.harry.DesignTokenUpdateRequest
import com.google.displaysafety.harry.DocumentSwitchedRequest
import com.google.displaysafety.harry.DocumentUpdatedRequest
import com.google.displaysafety.harry.HarryRequest
import com.google.displaysafety.harry.HeartbeatRequest
import com.google.displaysafety.harry.LocaleUpdateRequest
import com.google.protobuf.ByteString
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

// TCP socket based implementation of {@link HarryClient}.
class HarrySocketClient(
    private val host: String,
    private val port: Int,
    private val coroutineScope: CoroutineScope,
) : HarryClient {

    private var socket: Socket? = null
    private var dataOutputStream: DataOutputStream? = null

    override fun heartbeat() {
        coroutineScope.launch(Dispatchers.IO) { sendRequest(createHeartbeatRequest()) }
    }

    override fun documentSwitched(docId: String) {
        coroutineScope.launch(Dispatchers.IO) { sendRequest(createDocumentSwitchedRequest(docId)) }
    }

    override fun documentUpdated(docId: String, serializedDocument: ByteString) {
        coroutineScope.launch(Dispatchers.IO) {
            sendRequest(createDocumentUpdatedRequest(docId, serializedDocument))
        }
    }

    override fun designTokenUpdate(theme: String, variableMode: String) {
        coroutineScope.launch(Dispatchers.IO) {
            sendRequest(createDesignTokenUpdateRequest(theme, variableMode))
        }
    }

    override fun localeUpdate(languageTag: String) {
        coroutineScope.launch(Dispatchers.IO) {
            sendRequest(createLocaleUpdateRequest(languageTag))
        }
    }

    @Synchronized
    private fun sendRequest(request: HarryRequest) {
        if (!connectIfNecessary()) {
            Log.w(TAG, "Error connecting to HarryService.  sendRequest failed.")
            return
        }

        try {
            dataOutputStream?.let { writePayload(it, request) }
            if (ALWAYS_CLOSE_SOCKET) {
                cleanup()
            }
        } catch (e: IOException) {
            Log.e(TAG, "IOException while sending request.  $e")
            cleanup()
        }
    }

    @Synchronized
    private fun cleanup() {
        dataOutputStream?.close()
        dataOutputStream = null
        socket?.close()
        socket = null
    }

    private fun connectIfNecessary(): Boolean {
        if (socket == null) {
            try {
                socket = Socket(host, port)
            } catch (e: Exception) {
                Log.e(TAG, "Error creating Socket.  $e")
                return false
            }
            dataOutputStream = DataOutputStream(socket?.getOutputStream())
        }
        return true
    }

    private fun writePayload(dos: DataOutputStream, request: HarryRequest) {
        val baos = ByteArrayOutputStream()
        val requestBytes: ByteArray = request.toByteArray()
        baos.write(intToBytes(requestBytes.size))
        baos.write(requestBytes)
        dos.write(baos.toByteArray())
        dos.flush()
    }

    private fun createHeartbeatRequest(): HarryRequest {
        return HarryRequest.newBuilder()
            .setHeartbeatRequest(
                HeartbeatRequest.newBuilder()
                    .setUptime(SystemClock.uptimeMillis())
                    .setSource(HeartbeatRequest.Source.SOURCE_INSTRUMENT_CLUSTER)
            )
            .build()
    }

    private fun createDocumentSwitchedRequest(docId: String): HarryRequest {
        return HarryRequest.newBuilder()
            .setDocumentSwitchedRequest(DocumentSwitchedRequest.newBuilder().setDocumentId(docId))
            .build()
    }

    private fun createDocumentUpdatedRequest(
        docId: String,
        serializedDocument: ByteString,
    ): HarryRequest {
        return HarryRequest.newBuilder()
            .setDocumentUpdatedRequest(
                DocumentUpdatedRequest.newBuilder()
                    .setDocumentId(docId)
                    .setSerializedDocument(serializedDocument)
            )
            .build()
    }

    private fun createDesignTokenUpdateRequest(
        theme: String,
        variableMode: String,
    ): HarryRequest {
        return HarryRequest.newBuilder()
            .setDesignTokenUpdateRequest(
                DesignTokenUpdateRequest.newBuilder().setTheme(theme).setVariableMode(variableMode)
            )
            .build()
    }

    private fun createLocaleUpdateRequest(
        languageTag: String,
    ): HarryRequest {
        return HarryRequest.newBuilder()
            .setLocaleUpdateRequest(LocaleUpdateRequest.newBuilder().setLanguageTag(languageTag))
            .build()
    }

    private fun intToBytes(i: Int): ByteArray =
        // ByteBuffer is BIG_ENDIAN by default == Network order
        ByteBuffer.allocate(Int.SIZE_BYTES).order(ByteOrder.BIG_ENDIAN).putInt(i).array()

    init {
        // Cleanup after the coroutineScope is cancelled
        coroutineScope.launch {
            try {
                awaitCancellation()
            } finally {
                Log.i(TAG, "Cleaning up HarrySocketClient")
                cleanup()
            }
        }
    }

    companion object {
        const val TAG = "HarrySocketClient"

        // The Harry server connection doesn't work properly on a persistent
        // connection due to lack of proper framing of requests.  This will be
        // addressed by the use of gRPC.  Till then, close the socket connect after
        // sending a request.
        const val ALWAYS_CLOSE_SOCKET = true
    }
}
