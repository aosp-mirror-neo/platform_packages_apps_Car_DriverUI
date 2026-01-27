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

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.atLeast
import org.mockito.Mockito.timeout
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class HeartbeatLiveDataTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var observer: Observer<Boolean?>

    private lateinit var heartbeatLiveData: HeartbeatLiveData
    private val PULSE_RATE = 100L

    private lateinit var mocks: AutoCloseable

    @Before
    fun setUp() {
        mocks = MockitoAnnotations.openMocks(this)
        heartbeatLiveData = HeartbeatLiveData(PULSE_RATE)
    }

    @After
    fun tearDown() {
        if (::mocks.isInitialized) {
            mocks.close()
        }
    }

    @Test
    fun testHeartbeatEmitsValues() {
        // Must run on main thread equivalent or ensure Handler works.
        // InstantTaskExecutorRule handles LiveData, but HeartbeatLiveData uses
        // Handler(Looper.getMainLooper()).
        // In AndroidJUnit4, usually Looper.getMainLooper() works.

        val instrumentation =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync { heartbeatLiveData.observeForever(observer) }

        // Wait for at least 2 pulses
        verify(observer, timeout(PULSE_RATE * 3).atLeast(2)).onChanged(true)

        instrumentation.runOnMainSync { heartbeatLiveData.removeObserver(observer) }
    }

    /** Tests that the heartbeat stops when there are no active observers. */
    @Test
    fun testHeartbeatStops_whenNoObservers() {
        val instrumentation =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            heartbeatLiveData.observeForever(observer)
            heartbeatLiveData.removeObserver(observer)
        }

        // Wait longer than pulse rate
        Mockito.verify(observer, Mockito.after(PULSE_RATE * 2).atMost(1)).onChanged(true)
        // It should have fired at least once on observeForever? Maybe?
        // Actually observeForever triggers onActive -> startPulse.
        // removeObserver -> onInactive -> stopPulse.

        // We expect it NOT to continue firing.
    }

    /** Tests behavior with a longer pulse rate. */
    @Test
    fun testLongPulseRate() {
        val slowHeartbeat = HeartbeatLiveData(1000L) // 1 second
        val instrumentation =
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync { slowHeartbeat.observeForever(observer) }

        // Verify it fires eventually
        verify(observer, timeout(2000).atLeast(1)).onChanged(true)
    }
}
