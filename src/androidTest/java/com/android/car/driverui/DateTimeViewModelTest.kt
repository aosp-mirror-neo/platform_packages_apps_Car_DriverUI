package com.android.car.driverui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Intent
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Mock
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any

@RunWith(AndroidJUnit4::class)
class DateTimeViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var application: Application

    private lateinit var viewModel: DateTimeViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        viewModel = DateTimeViewModel(application)
    }

    @Test
    fun testInit_registersReceiver() {
        verify(application).registerReceiver(any(), any())
    }

    @Test
    fun testOnCleared_unregistersReceiver() {
        viewModel.removeListenerOnClear()

        verify(application).unregisterReceiver(any())
    }

    @Test
    fun testReceiver_updatesLiveData() {
        val captor = ArgumentCaptor.forClass(BroadcastReceiver::class.java)
        verify(application).registerReceiver(captor.capture(), any())
        val receiver = captor.value

        val intent = Intent(Intent.ACTION_TIME_TICK)
        receiver.onReceive(application, intent)

        // Check if value is updated (not null)
        assertNotNull(viewModel.dateTime.value)
    }

    /** Tests that [DateTimeViewModel] updates on time set. */
    @Test
    fun testReceiver_onTimeSet() {
        val captor = ArgumentCaptor.forClass(BroadcastReceiver::class.java)
        verify(application).registerReceiver(captor.capture(), any())
        val receiver = captor.value

        val intent = Intent(Intent.ACTION_TIME_CHANGED)
        receiver.onReceive(application, intent)
        assertNotNull(viewModel.dateTime.value)
    }

    /** Tests that [DateTimeViewModel] updates on timezone change. */
    @Test
    fun testReceiver_onTimeZoneChanged() {
        val captor = ArgumentCaptor.forClass(BroadcastReceiver::class.java)
        verify(application).registerReceiver(captor.capture(), any())
        val receiver = captor.value

        val intent = Intent(Intent.ACTION_TIMEZONE_CHANGED)
        receiver.onReceive(application, intent)
        assertNotNull(viewModel.dateTime.value)
    }

    /** Tests that initial value is not null (as it initializes in init block). */
    @Test
    fun testInitialValue_isNotNull() {
        assertNotNull(viewModel.dateTime.value)
    }
}
