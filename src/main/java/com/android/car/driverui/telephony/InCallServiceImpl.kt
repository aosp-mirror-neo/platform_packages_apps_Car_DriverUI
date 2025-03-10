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

import android.telecom.Call
import android.telecom.InCallService
import android.util.Log
import com.android.car.telephony.calling.SimpleInCallServiceImpl

/**
 * Implementation of [InCallService], an [android.telecom] service which must be
 * implemented by an app that wishes to provide functionality for managing phone calls. This service
 * is bound by Android telecom and [com.android.car.carlauncher.homescreen.audio.InCallViewModel].
 * [SimpleInCallServiceImpl] provides an interface for call state callbacks which can be used
 * together with [com.android.car.telephony.calling.InCallModel] to ensure call model consistency
 * between all apps that use these classes.
 */
class InCallServiceImpl : SimpleInCallServiceImpl() {

    override fun onCreate() {
        super.onCreate()
        InCallServiceManagerProvider.get().setInCallService(this)
    }

    override fun onDestroy() {
        InCallServiceManagerProvider.get().setInCallService(null)
        super.onDestroy()
    }
}