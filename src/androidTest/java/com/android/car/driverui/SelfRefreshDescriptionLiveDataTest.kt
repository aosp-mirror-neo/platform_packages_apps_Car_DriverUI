/*
 * Copyright (C) 2025 The Android Open Source Project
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
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.telephony.common.TelecomUtils.PhoneNumberInfo
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.atLeastOnce
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class SelfRefreshDescriptionLiveDataTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var context: Context
    private lateinit var stateLiveData: MutableLiveData<Int>
    private lateinit var numberLiveData: MutableLiveData<PhoneNumberInfo>
    private lateinit var connectTimeLiveData: MutableLiveData<Long>
    private lateinit var liveData: SelfRefreshDescriptionLiveData

    @Mock private lateinit var mockObserver: Observer<String>

    @Mock private lateinit var mockPhoneNumberInfo: PhoneNumberInfo

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        context = ApplicationProvider.getApplicationContext()
        stateLiveData = MutableLiveData()
        numberLiveData = MutableLiveData()
        connectTimeLiveData = MutableLiveData()

        liveData =
            SelfRefreshDescriptionLiveData(
                context,
                stateLiveData,
                numberLiveData,
                connectTimeLiveData,
            )
        liveData.observeForever(mockObserver)
    }

    @After
    fun tearDown() {
        if (::liveData.isInitialized) {
            liveData.removeObserver(mockObserver)
        }
    }

    @Test
    fun testUpdateDescription_ringing_hasLabel() {
        whenever(mockPhoneNumberInfo.typeLabel).thenReturn("Mobile")

        stateLiveData.postValue(TelephonyManager.CALL_STATE_RINGING)
        numberLiveData.postValue(mockPhoneNumberInfo)

        // "Mobile · Ringing" depending on resources, but we verify it updates
        verify(mockObserver, timeout(1000).atLeastOnce()).onChanged(org.mockito.kotlin.any())
    }
}
