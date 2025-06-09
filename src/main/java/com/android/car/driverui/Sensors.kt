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

import android.car.VehicleGear
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import java.util.function.Function

/** A collection of all supported sensors. */
class Sensors private constructor() {
    private val mSensorsByPropertyId: MutableMap<Int, MutableList<Sensor<*>>> = HashMap()

    /** Possible values of the [.SENSOR_GEAR] sensor */
    enum class Gear {
        NEUTRAL,
        REVERSE,
        DRIVE,
        PARK,
    }

    init {
        initializeSensorsMap()
    }

    private fun initializeSensorsMap() {
        for (sensor in sensors) {
            mSensorsByPropertyId.computeIfAbsent(sensor.propertyId) { ArrayList() }.add(sensor)
        }
    }

    /** Returns all sensors. */
    val sensors: List<Sensor<*>>
        get() = sSensors

    /** Returns all sensors associated to the given VHAL property id. */
    fun getSensorsForPropertyId(propertyId: Int): List<Sensor<*>> {
        return mSensorsByPropertyId[propertyId] ?: emptyList()
    }

    /** Returns all property ids we care about. */
    val propertyIds: Set<Int>
        get() = mSensorsByPropertyId.keys

    companion object {
        private const val TAG = "Sensors"

        /** Area identifier used for sensors corresponding to global VHAL properties */
        const val GLOBAL_AREA_ID = 0

        // VehiclePropertyGroup
        private val SYSTEM = 0x10000000
        private val VENDOR = 0x20000000
        private val MASK = 0xf0000000

        private var sInstance: Sensors? = null
        private val sSensors: MutableList<Sensor<*>> = ArrayList()

        /** Current gear of the car */
        val SENSOR_GEAR_SELECTION: Sensor<Gear> =
            registerSensor(
                "Gear Selection",
                VehiclePropertyIds.GEAR_SELECTION,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_ONCHANGE,
            ) { value: CarPropertyValue<*> ->
                val gear = value.value as Int
                if (gear and VehicleGear.GEAR_REVERSE != 0) {
                    return@registerSensor Gear.REVERSE
                } else if (gear and VehicleGear.GEAR_NEUTRAL != 0) {
                    return@registerSensor Gear.NEUTRAL
                } else if (gear and VehicleGear.GEAR_DRIVE != 0) {
                    return@registerSensor Gear.DRIVE
                } else if (gear and VehicleGear.GEAR_PARK != 0) {
                    return@registerSensor Gear.PARK
                }
                return@registerSensor Gear.PARK
            }

        // Watt-hours
        val SENSOR_EV_BATTERY_LEVEL =
            registerSensor(
                "EV Battery Level",
                VehiclePropertyIds.EV_BATTERY_LEVEL,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_UI,
            ) { value: CarPropertyValue<*> ->
                value.value as Float
            }
        val SENSOR_EV_CHARGE_PORT_CONNECTED =
            registerSensor(
                "Charge Port Connected",
                VehiclePropertyIds.EV_CHARGE_PORT_CONNECTED,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_ONCHANGE,
            ) { value: CarPropertyValue<*> ->
                value.value as Boolean
            }

        // Milliwatts
        val SENSOR_EV_BATTERY_INSTANTANEOUS_CHARGE_RATE =
            registerSensor(
                "EV Battery Instantaneous Charge Rate",
                VehiclePropertyIds.EV_BATTERY_INSTANTANEOUS_CHARGE_RATE,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_UI,
            ) { value: CarPropertyValue<*> ->
                value.value as Float
            }

        // Meters
        val SENSOR_RANGE_REMAINING =
            registerSensor(
                "Range Remaining",
                VehiclePropertyIds.RANGE_REMAINING,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_UI,
            ) { value: CarPropertyValue<*> ->
                value.value as Float
            }
        val SENSOR_PERF_ODOMETER =
            registerSensor(
                "Perf Odometer",
                VehiclePropertyIds.PERF_ODOMETER,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_UI,
            ) { value: CarPropertyValue<*> ->
                value.value as Float
            }
        val SENSOR_DISTANCE_DISPLAY_UNITS =
            registerSensor(
                "Distance Display Units",
                VehiclePropertyIds.DISTANCE_DISPLAY_UNITS,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_ONCHANGE,
            ) { value: CarPropertyValue<*> ->
                value.value as Int
            }
        val SENSOR_OUTSIDE_TEMPERATURE =
            registerSensor(
                "Outside Temperature",
                VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_ONCHANGE,
            ) { value: CarPropertyValue<*> ->
                value.value as Float
            }
        val SENSOR_TEMPERATURE_UNITS =
            registerSensor(
                "Temperature Units",
                VehiclePropertyIds.HVAC_TEMPERATURE_DISPLAY_UNITS,
                GLOBAL_AREA_ID,
                CarPropertyManager.SENSOR_RATE_ONCHANGE,
            ) { value: CarPropertyValue<*> ->
                value.value as Int
            }

        private fun toVendorId(propertyId: Int): Int {
            return (propertyId and MASK.inv().toInt()) or VENDOR
        }

        private fun <T> registerSensor(
            propertyName: String,
            propertyId: Int,
            areaId: Int,
            changeMode: Float,
            adapter: Function<CarPropertyValue<*>, T>,
        ): Sensor<T> {
            val sensor = Sensor(propertyName, propertyId, areaId, changeMode, adapter)
            sSensors.add(sensor)
            return sensor
        }

        /** Obtains the singleton instance of this class */
        val instance: Sensors
            get() {
                if (sInstance == null) {
                    sInstance = Sensors()
                }
                return sInstance!!
            }
    }
}
