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
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import com.android.car.telephony.common.TelecomUtils
import com.android.car.telephony.common.TelecomUtils.PhoneNumberInfo
import java.util.concurrent.CompletableFuture

/**
 * LiveData that is triggered after asynchronously fetching [PhoneNumberInfo] for a given phone
 * number.
 */
internal class PhoneNumberInfoLiveData(context: Context, numberLiveData: LiveData<String>) :
    MediatorLiveData<PhoneNumberInfo>() {
    private var mCurrentFuture: CompletableFuture<Void>? = null

    @androidx.annotation.VisibleForTesting
    var dataFetcher: (Context, String) -> CompletableFuture<PhoneNumberInfo> = { ctx, number ->
        TelecomUtils.getPhoneNumberInfo(ctx, number)
    }

    init {
        addSource(numberLiveData) { number: String ->
            if (mCurrentFuture != null) {
                mCurrentFuture!!.cancel(true)
            }
            mCurrentFuture =
                dataFetcher(context, number).thenAccept { value: PhoneNumberInfo ->
                    postValue(value)
                }
        }
    }
}
