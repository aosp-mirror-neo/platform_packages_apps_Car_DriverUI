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
import android.car.Car
import android.car.CarAppFocusManager
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.Mockito.doThrow
import org.mockito.MockitoAnnotations

@RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class ClusterViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var application: Application

    @Mock private lateinit var car: CarWrapper

    @Mock private lateinit var carAppFocusManager: CarAppFocusManager

    @Mock private lateinit var carPropertyManager: CarPropertyManager

    @Mock private lateinit var resources: android.content.res.Resources

    private lateinit var viewModel: ClusterViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(application.resources).thenReturn(resources)
        `when`(car.getCarManager(Car.APP_FOCUS_SERVICE)).thenReturn(carAppFocusManager)
        `when`(car.getCarManager(Car.PROPERTY_SERVICE)).thenReturn(carPropertyManager)
        ClusterViewModel.setCarWrapperFactory { car }
        viewModel = ClusterViewModel(application)
        clearInvocations(carAppFocusManager, carPropertyManager)
    }

    @After
    fun tearDown() {
        ClusterViewModel.setCarWrapperFactory(null)
    }

    @Test
    fun `test registerAppFocusListener`() {
        viewModel.registerAppFocusListener()
        verify(carAppFocusManager)
            .addFocusListener(any(), eq(CarAppFocusManager.APP_FOCUS_TYPE_NAVIGATION))
    }

    @Test
    fun `test registerCarPropertiesListener`() {
        val sensors = Sensors.instance
        viewModel.registerCarPropertiesListener()
        for (sensor in sensors.sensors) {
            verify(carPropertyManager, atLeastOnce())
                .registerCallback(any(), eq(sensor.propertyId), eq(sensor.changeMode))
        }
    }

    @Test
    fun `test onChangeEvent updates sensor value`() {
        val sensor = Sensors.SENSOR_EV_BATTERY_LEVEL
        val carPropertyValue = mock(CarPropertyValue::class.java) as CarPropertyValue<*>
        lenient().`when`(carPropertyValue.propertyId).thenReturn(sensor.propertyId)
        lenient().`when`(carPropertyValue.areaId).thenReturn(sensor.areaId)
        lenient().`when`(carPropertyValue.value).thenReturn(80.0f)

        // Set up an observer to capture the updated sensor value
        val observer = mock(Observer::class.java) as Observer<Any?>
        val liveData = viewModel.getSensor(sensor) as MutableLiveData<Any?>
        liveData.observeForever(observer)

        viewModel.mCarPropertyEventCallback.onChangeEvent(carPropertyValue)

        verify(observer).onChanged(80.0f)
        liveData.removeObserver(observer)
    }

    @Test
    fun `test onErrorEvent updates sensor value to null`() {
        val sensor = Sensors.SENSOR_EV_BATTERY_LEVEL

        // Set up an observer to capture the updated sensor value
        val observer = mock(Observer::class.java) as Observer<Any?>
        val liveData = viewModel.getSensor(sensor) as MutableLiveData<Any?>
        liveData.observeForever(observer)

        viewModel.mCarPropertyEventCallback.onErrorEvent(sensor.propertyId, sensor.areaId)

        verify(observer).onChanged(null)
        liveData.removeObserver(observer)
    }

    @Test
    fun `test getSensor returns MutableLiveData`() {
        val sensor = Sensors.SENSOR_EV_BATTERY_LEVEL
        val liveData = viewModel.getSensor(sensor)
        assertEquals(MutableLiveData::class.java, liveData::class.java)
    }

    @Test
    fun `test setNavigationFocus updates LiveData`() {
        val observer = mock(Observer::class.java) as Observer<Boolean>
        viewModel.mNavigationFocus.observeForever(observer)

        viewModel.setNavigationFocus(true)

        verify(observer).onChanged(true)
        viewModel.mNavigationFocus.removeObserver(observer)
    }

    @Test
    @org.junit.Ignore("Mockito internal NPE on this device image")
    fun `test evBatteryCapacity returns value from CarPropertyManager`() {
        val expectedCapacity = 100f
        `when`(carPropertyManager.getFloatProperty(anyInt(), anyInt())).thenReturn(expectedCapacity)

        val capacity = viewModel.evBatteryCapacity

        assertEquals(expectedCapacity, capacity)
    }

    @Test
    @org.junit.Ignore("Mockito internal NPE on this device image")
    fun `test evBatteryCapacity returns 0 on IllegalArgumentException`() {
        `when`(carPropertyManager.getFloatProperty(anyInt(), anyInt()))
            .thenThrow(IllegalArgumentException())

        val capacity = viewModel.evBatteryCapacity

        assertEquals(0f, capacity)
    }

    @Test
    fun `test onCleared disconnects car and clears managers`() {
        viewModel.clearCarData()

        verify(car).disconnect()
        assertEquals(null, viewModel.mCar)
        assertEquals(null, viewModel.mCarAppFocusManager)
        assertEquals(null, viewModel.mCarPropertyManager)
    }

    @Test
    @org.junit.Ignore("Mockito internal NPE on this device image")
    fun `test registerCarPropertiesListener handles SecurityException`() {
        val sensors = Sensors.instance
        // Throw SecurityException for the property registration
        doThrow(SecurityException("Testing exception"))
            .`when`(carPropertyManager)
            .registerCallback(any(), anyInt(), anyFloat())

        // Should not crash
        viewModel.registerCarPropertiesListener()

        // Verify we attempted to register (at least once)
        verify(carPropertyManager, atLeastOnce()).registerCallback(any(), anyInt(), anyFloat())
    }

    @Test
    @org.junit.Ignore("Mockito internal NPE on this device image")
    fun `test registerCarPropertiesListener handles generic Exception`() {
        // Throw generic Exception
        doThrow(RuntimeException("Testing generic exception"))
            .`when`(carPropertyManager)
            .registerCallback(any(), anyInt(), anyFloat())

        // Should not crash
        viewModel.registerCarPropertiesListener()

        verify(carPropertyManager, atLeastOnce()).registerCallback(any(), anyInt(), anyFloat())
    }
}
