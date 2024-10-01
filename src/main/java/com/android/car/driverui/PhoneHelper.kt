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

import android.app.Application
import android.content.Context
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.android.car.telephony.common.Contact
import com.android.car.telephony.common.InMemoryPhoneBook
import com.android.car.telephony.common.TelecomUtils.PhoneNumberInfo

/** Wraps the TelephonyManager and provides LiveData for phone call related information. */
class PhoneHelper(lifecycleOwner: LifecycleOwner, application: Application) {
    private val phoneData = newPhoneData()
    private val phoneStateListener: ClusterPhoneStateListener = ClusterPhoneStateListener()
    private val phoneNumberMLD = MutableLiveData("")
    private var phoneNumberInfoLD: LiveData<PhoneNumberInfo>
    private val phoneNumberInfoObserver: Observer<PhoneNumberInfo>
    private var telephonyManager: TelephonyManager

    private val phoneDataMutableLiveData = MutableLiveData(phoneData)
    val phoneDataLiveData: LiveData<PhoneData>
        get() = phoneDataMutableLiveData

    private fun phoneDataUpdated() {
        phoneDataMutableLiveData.value = phoneData
        Log.i(TAG, "phoneDataUpdated: ${phoneData.phoneNumber}, $phoneData")
    }

    init {
        telephonyManager =
            application.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        // We have to keep a reference to the PhoneStateListener around to prevent it from being
        // garbage-collected.
        telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE)

        lifecycleOwner.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    Log.i(TAG, "DefaultLifecycleObserver onDestroy")
                    if (InMemoryPhoneBook.isInitialized()) {
                        InMemoryPhoneBook.tearDown()
                    }
                    telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_NONE)
                }
            }
        )

        if (InMemoryPhoneBook.isInitialized()) {
            InMemoryPhoneBook.tearDown()
        }
        InMemoryPhoneBook.init(application)

        phoneNumberInfoObserver = Observer { info: PhoneNumberInfo ->
            val contact: Contact? = InMemoryPhoneBook.get().lookupContactEntry(info.phoneNumber)
            phoneData.callerName =
                info.displayName ?: application.getString(R.string.phone_caller_name_unknown)
            phoneData.callerAvatarUri = contact?.avatarUri.toString()
            phoneDataUpdated()
        }

        phoneNumberInfoLD = PhoneNumberInfoLiveData(application, phoneNumberMLD)
        phoneNumberInfoLD.observe(lifecycleOwner, phoneNumberInfoObserver)
    }

    private inner class ClusterPhoneStateListener : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, incomingNumber: String) {
            super.onCallStateChanged(state, incomingNumber)
            phoneData.callState = state
            phoneData.phoneNumber = incomingNumber
            phoneNumberMLD.value = incomingNumber
            if (state == TelephonyManager.CALL_STATE_OFFHOOK) {
                phoneData.connectTimeMillis = System.currentTimeMillis()
            }
            phoneDataUpdated()
        }
    }

    companion object {
        private const val TAG = "PhoneHelper"

        fun newPhoneData(): PhoneData {
            val phoneData = PhoneData()
            phoneData.callState = TelephonyManager.CALL_STATE_IDLE
            phoneData.connectTimeMillis = 0
            phoneData.phoneNumber = ""
            phoneData.callerName = ""
            phoneData.callerAvatarUri = null
            phoneData.connectTimeMillis = 0
            return phoneData
        }
    }
}
