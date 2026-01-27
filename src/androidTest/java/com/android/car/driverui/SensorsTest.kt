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

import android.car.VehicleGear
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.driverui.Sensors.Gear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

@RunWith(AndroidJUnit4::class)
class SensorsTest {

    @Test
    fun testGearSensor() {
        val sensor = Sensors.SENSOR_GEAR_SELECTION
        assertEquals("Gear Selection", sensor.name)
        assertEquals(VehiclePropertyIds.GEAR_SELECTION, sensor.propertyId)
        assertEquals(Sensors.GLOBAL_AREA_ID, sensor.areaId)
        assertEquals(CarPropertyManager.SENSOR_RATE_ONCHANGE, sensor.changeMode, 0f)

        // Test Adapter Logic
        assertEquals(Gear.PARK, sensor.adapter.apply(createIntProperty(VehicleGear.GEAR_PARK)))
        assertEquals(Gear.DRIVE, sensor.adapter.apply(createIntProperty(VehicleGear.GEAR_DRIVE)))
        assertEquals(
            Gear.REVERSE,
            sensor.adapter.apply(createIntProperty(VehicleGear.GEAR_REVERSE)),
        )
        assertEquals(
            Gear.NEUTRAL,
            sensor.adapter.apply(createIntProperty(VehicleGear.GEAR_NEUTRAL)),
        )

        // Test unknown/other gears default to PARK as per logic
        assertEquals(Gear.PARK, sensor.adapter.apply(createIntProperty(0)))
    }

    @Test
    fun testEvBatteryLevelSensor() {
        val sensor = Sensors.SENSOR_EV_BATTERY_LEVEL
        assertEquals("EV Battery Level", sensor.name)
        assertEquals(VehiclePropertyIds.EV_BATTERY_LEVEL, sensor.propertyId)
        assertEquals(CarPropertyManager.SENSOR_RATE_UI, sensor.changeMode, 0f)

        val floatValue = 75.5f
        assertEquals(floatValue, sensor.adapter.apply(createFloatProperty(floatValue)))
    }

    @Test
    fun testEvChargePortConnectedSensor() {
        val sensor = Sensors.SENSOR_EV_CHARGE_PORT_CONNECTED
        assertEquals("Charge Port Connected", sensor.name)
        assertEquals(VehiclePropertyIds.EV_CHARGE_PORT_CONNECTED, sensor.propertyId)

        assertEquals(true, sensor.adapter.apply(createBooleanProperty(true)))
        assertEquals(false, sensor.adapter.apply(createBooleanProperty(false)))
    }

    @Test
    fun testEvBatteryInstantaneousChargeRateSensor() {
        val sensor = Sensors.SENSOR_EV_BATTERY_INSTANTANEOUS_CHARGE_RATE
        assertEquals("EV Battery Instantaneous Charge Rate", sensor.name)
        assertEquals(VehiclePropertyIds.EV_BATTERY_INSTANTANEOUS_CHARGE_RATE, sensor.propertyId)

        val rate = 5000f
        assertEquals(rate, sensor.adapter.apply(createFloatProperty(rate)))
    }

    @Test
    fun testRangeRemainingSensor() {
        val sensor = Sensors.SENSOR_RANGE_REMAINING
        assertEquals("Range Remaining", sensor.name)
        assertEquals(VehiclePropertyIds.RANGE_REMAINING, sensor.propertyId)

        val range = 300000f
        assertEquals(range, sensor.adapter.apply(createFloatProperty(range)))
    }

    @Test
    fun testPerfOdometerSensor() {
        val sensor = Sensors.SENSOR_PERF_ODOMETER
        assertEquals("Perf Odometer", sensor.name)
        assertEquals(VehiclePropertyIds.PERF_ODOMETER, sensor.propertyId)

        val kilometers = 12345.6f
        assertEquals(kilometers, sensor.adapter.apply(createFloatProperty(kilometers)))
    }

    @Test
    fun testDistanceDisplayUnitsSensor() {
        val sensor = Sensors.SENSOR_DISTANCE_DISPLAY_UNITS
        assertEquals("Distance Display Units", sensor.name)
        assertEquals(VehiclePropertyIds.DISTANCE_DISPLAY_UNITS, sensor.propertyId)

        val unit = 1 // MILES?
        assertEquals(unit, sensor.adapter.apply(createIntProperty(unit)))
    }

    @Test
    fun testOutsideTemperatureSensor() {
        val sensor = Sensors.SENSOR_OUTSIDE_TEMPERATURE
        assertEquals("Outside Temperature", sensor.name)
        assertEquals(VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE, sensor.propertyId)

        val temp = 25.0f
        assertEquals(temp, sensor.adapter.apply(createFloatProperty(temp)))
    }

    @Test
    fun testTemperatureUnitsSensor() {
        val sensor = Sensors.SENSOR_TEMPERATURE_UNITS
        assertEquals("Temperature Units", sensor.name)
        assertEquals(VehiclePropertyIds.HVAC_TEMPERATURE_DISPLAY_UNITS, sensor.propertyId)

        val unit = 2 // CELSIUS
        assertEquals(unit, sensor.adapter.apply(createIntProperty(unit)))
    }

    @Test
    fun testSensorsInstanceAndList() {
        val sensors = Sensors.instance.sensors
        assertTrue(sensors.isNotEmpty())
        assertTrue(sensors.contains(Sensors.SENSOR_GEAR_SELECTION))
        assertTrue(sensors.contains(Sensors.SENSOR_EV_BATTERY_LEVEL))
    }

    @Test
    fun testGetSensorsForPropertyId() {
        val sensorsForGear =
            Sensors.instance.getSensorsForPropertyId(VehiclePropertyIds.GEAR_SELECTION)
        assertTrue(sensorsForGear.contains(Sensors.SENSOR_GEAR_SELECTION))

        val emptyList = Sensors.instance.getSensorsForPropertyId(999999)
        assertTrue(emptyList.isEmpty())
    }

    @Test
    fun testPropertyIds() {
        val ids = Sensors.instance.propertyIds
        assertTrue(ids.contains(VehiclePropertyIds.GEAR_SELECTION))
        assertTrue(ids.contains(VehiclePropertyIds.EV_BATTERY_LEVEL))
    }

    // Helpers to create CarPropertyValue (mock or manual if constructor is public)
    // CarPropertyValue constructor is public in recent Android versions but might need generics.

    // Helpers to create CarPropertyValue using Mockito
    private fun createIntProperty(value: Int): CarPropertyValue<Int> {
        val mockProperty = mock(CarPropertyValue::class.java) as CarPropertyValue<Int>
        `when`(mockProperty.value).thenReturn(value)
        return mockProperty
    }

    private fun createFloatProperty(value: Float): CarPropertyValue<Float> {
        val mockProperty = mock(CarPropertyValue::class.java) as CarPropertyValue<Float>
        `when`(mockProperty.value).thenReturn(value)
        return mockProperty
    }

    private fun createBooleanProperty(value: Boolean): CarPropertyValue<Boolean> {
        val mockProperty = mock(CarPropertyValue::class.java) as CarPropertyValue<Boolean>
        `when`(mockProperty.value).thenReturn(value)
        return mockProperty
    }
}
