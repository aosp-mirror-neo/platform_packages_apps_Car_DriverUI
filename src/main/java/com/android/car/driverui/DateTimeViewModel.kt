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
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.time.LocalDateTime
import java.util.Date

/**
 * LiveData that is updated every minute.
 *
 * Used to display date and time.
 */
class DateTimeViewModel(application: Application) : AndroidViewModel(application) {
    var mDateTime = MutableLiveData(LocalDateTime.now())
    var mBroadcastReceiver: BroadcastReceiver? = null

    val dateTime: LiveData<LocalDateTime>
        get() = mDateTime

    init {
        mBroadcastReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent) {
                    val action = intent.action
                    if (action != null && action.equals(Intent.ACTION_TIME_TICK)) {
                        mDateTime.value = LocalDateTime.now()
                        Date()
                    }
                }
            }
        getApplication<Application>()
            .registerReceiver(mBroadcastReceiver, IntentFilter(Intent.ACTION_TIME_TICK))
    }

    override fun onCleared() {
        super.onCleared()
        removeListenerOnClear()
    }

    fun removeListenerOnClear() {
        if (mBroadcastReceiver != null) {
            getApplication<Application>().unregisterReceiver(mBroadcastReceiver)
        }
    }

    companion object {
        private const val TAG: String = "DateTimeViewModel"
    }
}
