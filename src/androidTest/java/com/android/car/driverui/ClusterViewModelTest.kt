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
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.android.car.apps.common.testutils.InstantTaskExecutorRule
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class ClusterViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var application: Application

    @Mock private lateinit var car: Car

    @Mock private lateinit var carAppFocusManager: CarAppFocusManager

    @Mock private lateinit var carPropertyManager: CarPropertyManager

    private lateinit var viewModel: ClusterViewModel

    @Before
    fun setUp() {
        `when`(Car.createCar(application)).thenReturn(car)
        `when`(car.getCarManager(Car.APP_FOCUS_SERVICE)).thenReturn(carAppFocusManager)
        `when`(car.getCarManager(Car.PROPERTY_SERVICE)).thenReturn(carPropertyManager)
        viewModel = ClusterViewModel(application)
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
            verify(carPropertyManager)
                .registerCallback(any(), eq(sensor.propertyId), eq(sensor.changeMode))
        }
    }

    @Test
    fun `test onChangeEvent updates sensor value`() {
        val sensor = Sensors.SENSOR_EV_BATTERY_LEVEL
        val carPropertyValue = mock(CarPropertyValue::class.java) as CarPropertyValue<*>
        `when`(carPropertyValue.propertyId).thenReturn(sensor.propertyId)
        `when`(carPropertyValue.areaId).thenReturn(sensor.areaId)

        // Set up an observer to capture the updated sensor value
        val observer = Observer<Any?> {}
        val liveData = viewModel.getSensor(sensor) as MutableLiveData<Any?>
        liveData.observeForever(observer)

        viewModel.mCarPropertyEventCallback.onChangeEvent(carPropertyValue)

        verify(observer).onChanged(any())
        liveData.removeObserver(observer)
    }

    @Test
    fun `test onErrorEvent updates sensor value to null`() {
        val sensor = Sensors.SENSOR_EV_BATTERY_LEVEL

        // Set up an observer to capture the updated sensor value
        val observer = Observer<Any?> {}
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
        val observer = Observer<Boolean> {}
        viewModel.mNavigationFocus.observeForever(observer)

        viewModel.setNavigationFocus(true)

        verify(observer).onChanged(true)
        viewModel.mNavigationFocus.removeObserver(observer)
    }

    @Test
    fun `test evBatteryCapacity returns value from CarPropertyManager`() {
        val expectedCapacity = 100f
        `when`(carPropertyManager.getFloatProperty(anyInt(), anyInt())).thenReturn(expectedCapacity)

        val capacity = viewModel.evBatteryCapacity

        assertEquals(expectedCapacity, capacity)
    }

    @Test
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
}
