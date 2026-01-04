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

import android.car.hardware.CarPropertyValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.function.Function
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SensorTest {

    @Test
    fun testSensorProperties() {
        val adapter = Function<CarPropertyValue<*>, String> { "test" }
        val sensor =
            Sensor(
                name = "TestSensor",
                propertyId = 1,
                areaId = 2,
                changeMode = 1.0f,
                adapter = adapter,
            )

        assertEquals("TestSensor", sensor.name)
        assertEquals(1, sensor.propertyId)
        assertEquals(2, sensor.areaId)
        assertEquals(1.0f, sensor.changeMode)
        assertEquals(adapter, sensor.adapter)
        assertEquals("TestSensor", sensor.toString())
    }
}
