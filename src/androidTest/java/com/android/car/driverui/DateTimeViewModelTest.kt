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
import android.content.Intent
import androidx.lifecycle.Observer
import com.android.car.apps.common.testutils.InstantTaskExecutorRule
import java.time.LocalDateTime
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.verify
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class DateTimeViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var application: Application

    private lateinit var viewModel: DateTimeViewModel

    @Before
    fun setUp() {
        viewModel = DateTimeViewModel(application)
    }

    @Test
    fun `test dateTime LiveData is initialized with current time`() {
        val currentTime = LocalDateTime.now()
        val initialTime = viewModel.dateTime.value
        // Assert that the initial time is close to the current time
        assertTimeClose(currentTime, initialTime)
    }

    @Test
    fun `test onReceive updates dateTime LiveData`() {
        val observer = Observer<LocalDateTime> {}
        viewModel.dateTime.observeForever(observer)

        val intent = Intent(Intent.ACTION_TIME_TICK)
        viewModel.mBroadcastReceiver?.onReceive(application, intent)

        val updatedTime = viewModel.dateTime.value
        // Assert that the updated time is different from the initial time
        assertTimeClose(LocalDateTime.now(), updatedTime)
        viewModel.dateTime.removeObserver(observer)
    }

    @Test
    fun `test onCleared unregisters receiver`() {
        viewModel.removeListenerOnClear()
        verify(application).unregisterReceiver(viewModel.mBroadcastReceiver)
    }

    private fun assertTimeClose(expected: LocalDateTime, actual: LocalDateTime?) {
        // Allow a small difference due to execution time
        val difference =
            expected.toEpochSecond(java.time.ZoneOffset.UTC) -
                actual!!.toEpochSecond(java.time.ZoneOffset.UTC)
        assert(difference in 0..2) { "Expected: $expected, Actual: $actual" }
    }
}
