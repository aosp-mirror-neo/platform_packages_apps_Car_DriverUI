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
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.telephony.common.TelecomUtils.PhoneNumberInfo
import java.util.concurrent.CompletableFuture
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class PhoneNumberInfoLiveDataTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var mockPhoneNumberInfo: PhoneNumberInfo

    @Mock private lateinit var mockObserver: Observer<PhoneNumberInfo>

    private lateinit var context: Context
    private lateinit var numberLiveData: MutableLiveData<String>
    private lateinit var validPhoneNumberInfoLiveData: PhoneNumberInfoLiveData

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        context = ApplicationProvider.getApplicationContext()
        numberLiveData = MutableLiveData()

        validPhoneNumberInfoLiveData = PhoneNumberInfoLiveData(context, numberLiveData)

        // Inject mock fetcher
        validPhoneNumberInfoLiveData.dataFetcher = { _, _ ->
            CompletableFuture.completedFuture(mockPhoneNumberInfo)
        }

        validPhoneNumberInfoLiveData.observeForever(mockObserver)
    }

    @After
    fun tearDown() {
        if (::validPhoneNumberInfoLiveData.isInitialized) {
            validPhoneNumberInfoLiveData.removeObserver(mockObserver)
        }
    }

    @Test
    fun testPhoneNumberInfo_updatesWhenNumberChanges() {
        numberLiveData.postValue("1234567890")

        verify(mockObserver, Mockito.timeout(1000)).onChanged(mockPhoneNumberInfo)
    }
}
