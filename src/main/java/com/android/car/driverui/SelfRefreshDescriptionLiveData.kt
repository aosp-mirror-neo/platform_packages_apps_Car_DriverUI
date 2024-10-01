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
import android.telephony.TelephonyManager
import android.text.TextUtils
import android.text.format.DateUtils
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import com.android.car.telephony.common.TelecomUtils.PhoneNumberInfo

/**
 * Emits the description for the body in [PhoneViewModel].
 *
 * This description may be the current duration of the call, call state, call type, or a combination
 * of them.
 *
 * Possible strings: "Ringing" "1:05" "Mobile · Dialing" "Mobile · 1:05"
 */
class SelfRefreshDescriptionLiveData(
    private val mContext: Context,
    private val mStateLiveData: LiveData<Int>,
    private val mNumberLiveData: LiveData<PhoneNumberInfo>,
    private val mConnectTimeLiveData: LiveData<Long>,
) : MediatorLiveData<String>() {
    init {
        val heartBeatLiveData = HeartbeatLiveData(DateUtils.SECOND_IN_MILLIS)
        addSource(heartBeatLiveData) { updateDescription() }
        // TelephonyManager call state
        addSource(mStateLiveData) { updateDescription() }
        // call number
        addSource(mNumberLiveData) { updateDescription() }
        // starting timestamp of the call
        addSource(mConnectTimeLiveData) { updateDescription() }
    }

    private fun updateDescription() {
        val number = mNumberLiveData.value
        val callState = mStateLiveData.value
        val connectTime = mConnectTimeLiveData.value
        if (callState != null) {
            val newDescription = getCallInfoText(mContext, callState, number, connectTime ?: 0)
            val oldDescription = value
            if (newDescription != oldDescription) {
                value = newDescription
            }
        } else {
            value = ""
        }
    }

    /**
     * @return A formatted string that has information about the phone call Possible strings:
     *   "Mobile · Dialing" "Mobile · 1:05"
     */
    private fun getCallInfoText(
        context: Context,
        callState: Int,
        number: PhoneNumberInfo?,
        connectTime: Long,
    ): String {
        val label = number?.typeLabel
        var text = ""
        if (callState == TelephonyManager.CALL_STATE_OFFHOOK) {
            val duration = if (connectTime > 0) (System.currentTimeMillis() - connectTime) else 0
            val durationString = DateUtils.formatElapsedTime(duration / 1000)
            if (!TextUtils.isEmpty(durationString) && !TextUtils.isEmpty(label)) {
                text = context.getString(R.string.phone_label_with_info, label, durationString)
            } else if (!TextUtils.isEmpty(durationString)) {
                text = durationString
            } else if (!TextUtils.isEmpty(label)) {
                text = label!!
            }
        } else {
            val state = callStateToUiString(context, callState)
            text =
                if (!TextUtils.isEmpty(label)) {
                    context.getString(R.string.phone_label_with_info, label, state)
                } else {
                    state
                }
        }
        return text
    }

    /** @return A string representation of the call state that can be presented to a user. */
    private fun callStateToUiString(context: Context, state: Int): String {
        return when (state) {
            TelephonyManager.CALL_STATE_IDLE -> context.getString(R.string.call_state_call_ended)
            TelephonyManager.CALL_STATE_RINGING ->
                context.getString(R.string.call_state_call_ringing)
            TelephonyManager.CALL_STATE_OFFHOOK ->
                context.getString(R.string.call_state_call_active)
            else -> ""
        }
    }

    companion object {
        fun formatCallDuration(connectTime: Long): String {
            val duration = if (connectTime > 0) (System.currentTimeMillis() - connectTime) else 0
            return DateUtils.formatElapsedTime(duration / 1000)
        }
    }
}
