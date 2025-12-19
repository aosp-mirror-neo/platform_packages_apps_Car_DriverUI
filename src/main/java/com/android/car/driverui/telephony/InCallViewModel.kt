/*
 * Copyright 2025 The Android Open Source Project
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

package com.android.car.driverui.telephony

import android.app.Application
import android.os.Build
import android.os.CountDownTimer
import android.telecom.Call
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.android.car.telephony.calling.CallComparator
import com.android.car.telephony.calling.InCallModel
import com.google.protobuf.duration

class ClusterCallDataViewModel @JvmOverloads constructor(application: Application) :
    AndroidViewModel(application) {

    private var inCallModel: InCallModel
    private val _callData = MutableLiveData<CallData?>(null)
    val callData: LiveData<CallData?> = _callData

    private var localCallDurationCounter: CountDownTimer? = null
    private var localCallDuration = 0L

    private val _callDuration = MutableLiveData<Long>()

    init {
        val factory = inCallModelFactory
        this.inCallModel =
            if (factory != null) {
                factory() ?: InCallModel(InCallServiceManagerProvider.get(), CallComparator())
            } else {
                InCallModel(InCallServiceManagerProvider.get(), CallComparator())
            }

        // Observes an active ongoing call
        inCallModel.primaryCallLiveData.observeForever { call ->
            if (call != null) {
                val state = call.details?.state ?: Call.STATE_DISCONNECTED
                val phoneNumber = call.details?.handle?.schemeSpecificPart ?: ""
                val callerName = call.details?.callerDisplayName ?: ""
                val callerAvatarUri = getContactPhoto(call)
                _callData.postValue(
                    CallData(
                        phoneNumber = phoneNumber,
                        state = state,
                        duration = localCallDuration,
                        isRinging = false,
                        isConnected = true,
                        callerName = callerName,
                        callerAvatarUri = callerAvatarUri,
                    )
                )
                startLocalCallTimer()
            } else {
                _callData.postValue(null)
                localCallDurationCounter?.cancel()
                localCallDurationCounter = null
                localCallDuration = 0
                _callDuration.postValue(0)
            }
        }

        // Observes incoming call, On pickup it's passed to primary call data.
        inCallModel.incomingCallLiveData.observeForever { incomingCall ->
            incomingCall?.let {
                val state = incomingCall.details?.state ?: Call.STATE_RINGING
                val phoneNumber = incomingCall.details?.handle?.schemeSpecificPart ?: ""
                val duration = incomingCall.details?.connectTimeMillis ?: 0L
                val callerName = incomingCall.details?.callerDisplayName ?: ""
                val callerAvatarUri = getContactPhoto(incomingCall)
                _callData.postValue(
                    CallData(
                        phoneNumber = phoneNumber,
                        state = state,
                        duration = duration,
                        isRinging = false,
                        isConnected = true,
                        callerName = callerName,
                        callerAvatarUri = callerAvatarUri,
                    )
                )
            }
        }

        _callDuration.observeForever { callDuration ->
            // If there is an active call, update it's duration with local timer.
            _callData.value?.let { callData ->
                if (callData.isConnected) {
                    _callData.postValue(callData.copy(duration = callDuration))
                }
            }
        }
    }

    private fun getContactPhoto(call: Call): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            call.details?.contactPhotoUri?.toString() ?: ""
        } else {
            // If no contact photo available show default Figma image
            ""
        }
    }

    // Start a local call duration counter
    private fun startLocalCallTimer() {
        if (localCallDurationCounter == null) {
            localCallDurationCounter =
                object : CountDownTimer(Long.MAX_VALUE, 1000) {
                    // Tick every 1 second
                    override fun onTick(millisUntilFinished: Long) {
                        localCallDuration += 1000
                        _callDuration.value = localCallDuration
                    }

                    override fun onFinish() {
                        _callDuration.value = 0
                        localCallDuration = 0
                    }
                }
            localCallDurationCounter?.start()
        }
    }

    companion object {
        private var inCallModelFactory: (() -> InCallModel?)? = null

        @androidx.annotation.VisibleForTesting
        fun setInCallModelFactory(factory: (() -> InCallModel?)?) {
            inCallModelFactory = factory
        }
    }
}

data class CallData(
    var phoneNumber: String,
    var state: Int,
    var duration: Long,
    var isRinging: Boolean,
    var isConnected: Boolean,
    var callerAvatarUri: String? = null,
    var callerName: String? = null,
)
