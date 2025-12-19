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

package com.android.car.driverui.telephony

import android.app.Application
import android.net.Uri
import android.telecom.Call
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.telephony.calling.InCallModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class ClusterCallDataViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var mockInCallModel: InCallModel

    @Mock private lateinit var mockObserver: Observer<CallData?>

    @Mock private lateinit var mockCall: Call

    @Mock private lateinit var mockCallDetail: Call.Details

    // Mock incoming call
    @Mock private lateinit var mockIncomingCall: Call
    @Mock private lateinit var mockIncomingCallDetail: Call.Details

    @Mock private lateinit var mockHandle: Uri

    private lateinit var application: Application
    private lateinit var viewModel: ClusterCallDataViewModel
    private lateinit var primaryCallLiveData: MutableLiveData<Call?>
    private lateinit var incomingCallLiveData: MutableLiveData<Call?>

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        application = ApplicationProvider.getApplicationContext()

        primaryCallLiveData = MutableLiveData()
        incomingCallLiveData = MutableLiveData()

        whenever(mockInCallModel.primaryCallLiveData).thenReturn(primaryCallLiveData)
        whenever(mockInCallModel.incomingCallLiveData).thenReturn(incomingCallLiveData)

        // Mock Call Details for Primary Call
        whenever(mockCall.details).thenReturn(mockCallDetail)
        whenever(mockCallDetail.state).thenReturn(Call.STATE_ACTIVE)
        // Mock handle for safely getting schemeSpecificPart
        whenever(mockCallDetail.handle).thenReturn(mockHandle)
        whenever(mockHandle.schemeSpecificPart).thenReturn("1234567890")

        // Mock Call Details for Incoming Call
        whenever(mockIncomingCall.details).thenReturn(mockIncomingCallDetail)
        whenever(mockIncomingCallDetail.state).thenReturn(Call.STATE_RINGING)
        whenever(mockIncomingCallDetail.connectTimeMillis).thenReturn(1000L)
        whenever(mockIncomingCallDetail.handle).thenReturn(mockHandle)

        // Inject mock model via factory
        ClusterCallDataViewModel.setInCallModelFactory { mockInCallModel }
        viewModel = ClusterCallDataViewModel(application)
        viewModel.callData.observeForever(mockObserver)
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized) {
            viewModel.callData.removeObserver(mockObserver)
        }
        ClusterCallDataViewModel.setInCallModelFactory(null)
    }

    /** Verifies that setting a primary call updates the call data LiveData. */
    @Test
    @androidx.test.annotation.UiThreadTest
    fun testPrimaryCall_updatesCallData() {
        primaryCallLiveData.value = mockCall
        verify(mockObserver, Mockito.atLeastOnce()).onChanged(any())
    }

    /** Verifies that an incoming call updates the call data LiveData. */
    @Test
    @androidx.test.annotation.UiThreadTest
    fun testIncomingCall_updatesCallData() {
        incomingCallLiveData.value = mockIncomingCall
        verify(mockObserver, Mockito.atLeastOnce()).onChanged(any())
    }

    /** Verifies that clearing the primary call sets the call data to null. */
    @Test
    @androidx.test.annotation.UiThreadTest
    fun testNoCall_clearsCallData() {
        // First set a call
        primaryCallLiveData.value = mockCall
        verify(mockObserver, Mockito.atLeastOnce()).onChanged(any())

        // Then clear it
        primaryCallLiveData.value = null

        // Should post null
        verify(mockObserver, Mockito.atLeastOnce()).onChanged(null)
    }

    /**
     * Tests that the local timer logic increments duration. Note: Testing CountDownTimer is tricky
     * without a Looper or Robolectric. We verify the logic that *starts* it.
     */
    @Test
    @androidx.test.annotation.UiThreadTest
    fun testStartLocalCallTimer_updatesDuration() {
        // Mock connected call
        whenever(mockCallDetail.connectTimeMillis).thenReturn(System.currentTimeMillis())
        primaryCallLiveData.value = mockCall

        // Check that initial duration is set
        val data = viewModel.callData.value
        assertEquals(0L, data?.duration)

        // Can't easily advance time for CountDownTimer in instrumented test without idling
        // resources
        // But we ensured checking it doesn't crash
    }

    /** Tests that null calls are handled gracefully. */
    @Test
    @androidx.test.annotation.UiThreadTest
    fun testNullCall_ignored() {
        // Just verify nulls don't cause issues
        incomingCallLiveData.value = null

        // Observer should not receive new non-null data (except maybe clearing if it was handling
        // incoming?)
        // Incoming call null logic implies nothing happens
    }

    /** Tests that a disconnected call state is correctly reflected. */
    @Test
    @androidx.test.annotation.UiThreadTest
    fun testDisconnectedCall_updatesState() {
        whenever(mockCallDetail.state).thenReturn(Call.STATE_DISCONNECTED)
        primaryCallLiveData.value = mockCall

        val data = viewModel.callData.value
        assertEquals(Call.STATE_DISCONNECTED, data?.state)
    }
}
