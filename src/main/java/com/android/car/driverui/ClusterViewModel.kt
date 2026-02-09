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
import android.car.VehicleAreaType
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.car.hardware.property.CarPropertyManager.CarPropertyEventCallback
import android.content.Context
import android.util.Log
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.android.car.driverui.Sensors.Gear

/** [AndroidViewModel] for DriverUI/Cluster information. */
class ClusterViewModel @JvmOverloads constructor(application: Application) :
    AndroidViewModel(application) {
    var mCar: CarWrapper?
    val mNavigationFocus: MutableLiveData<Boolean> = MutableLiveData(false)
    var mCarAppFocusManager: CarAppFocusManager?
    var mCarPropertyManager: CarPropertyManager?
    private val mSensorLiveDataMap: MutableMap<Sensor<*>, MutableLiveData<*>> = HashMap()
    private val mSpeedFactor: Float
    private val mDistanceFactor: Float

    fun registerAppFocusListener() {
        mCarAppFocusManager?.addFocusListener(
            { _: Int, active: Boolean -> setNavigationFocus(active) },
            CarAppFocusManager.APP_FOCUS_TYPE_NAVIGATION,
        )
    }

    fun registerCarPropertiesListener() {
        val sensors: Sensors = Sensors.instance
        for (sensor in sensors.sensors) {
            try {
                mCarPropertyManager?.registerCallback(
                    mCarPropertyEventCallback,
                    sensor.propertyId,
                    sensor.changeMode,
                )
            } catch (ex: SecurityException) {
                Log.e(
                    TAG,
                    ("registerCarPropertiesListener: Unable to listen to car property: " +
                        sensor.propertyId +
                        " sensors: " +
                        sensors.getSensorsForPropertyId(sensor.propertyId)),
                    ex,
                )
            } catch (ex: Exception) {
                Log.e(
                    TAG,
                    ("registerCarPropertiesListener: Unknown car property or error: " +
                        sensor.propertyId +
                        " sensors: " +
                        sensors.getSensorsForPropertyId(sensor.propertyId)),
                    ex,
                )
            }
        }
    }

    val mCarPropertyEventCallback: CarPropertyEventCallback =
        object : CarPropertyEventCallback {
            override fun onChangeEvent(value: CarPropertyValue<*>) {
                for (sensor: Sensor<*> in
                    Sensors.instance.getSensorsForPropertyId(value.propertyId)) {
                    if (
                        (sensor.areaId == Sensors.GLOBAL_AREA_ID ||
                            (sensor.areaId and value.areaId) != 0)
                    ) {
                        setSensorValue(sensor as Sensor<Any?>, value)
                    }
                }
            }

            override fun onErrorEvent(propId: Int, zone: Int) {
                for (sensor: Sensor<*> in Sensors.instance.getSensorsForPropertyId(propId)) {
                    if (
                        (sensor.areaId == VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL ||
                            (sensor.areaId and zone) != 0)
                    ) {
                        setSensorValue(sensor as Sensor<Any?>, null)
                    }
                }
            }

            private fun <T> setSensorValue(sensor: Sensor<T?>, value: CarPropertyValue<*>?) {
                val newValue: T? = if (value != null) sensor.adapter.apply(value) else null
                val mld: MutableLiveData<T?> = getSensorMutableLiveData(sensor)
                mld.value = newValue
            }
        }

    init {
        val factory = carWrapperFactory
        mCar =
            if (factory != null) {
                factory(application)
            } else {
                val car = Car.createCar(application)
                if (car != null) {
                    object : CarWrapper {
                        override fun getCarManager(serviceName: String): Any? {
                            return car.getCarManager(serviceName)
                        }

                        override fun disconnect() {
                            car.disconnect()
                        }
                    }
                } else {
                    null
                }
            }
        if (mCar == null) {
            Log.e(TAG, "Unable to create a Car")
            throw RuntimeException("Error creating a Car")
        }

        mCarAppFocusManager = mCar?.getCarManager(Car.APP_FOCUS_SERVICE) as CarAppFocusManager
        if (mCarAppFocusManager == null) {
            Log.e(TAG, "Unable to create a CarAppFocusManager")
            throw RuntimeException("Error creating a CarAppFocusManager")
        }

        mCarPropertyManager = mCar?.getCarManager(Car.PROPERTY_SERVICE) as CarPropertyManager
        if (mCarPropertyManager == null) {
            Log.e(TAG, "Unable to create a CarPropertyManager")
            throw RuntimeException("Error creating a CarPropertyManager")
        }

        registerAppFocusListener()
        registerCarPropertiesListener()

        val tv = TypedValue()
        getApplication<Application>().resources.getValue(R.dimen.speed_factor, tv, true)
        mSpeedFactor = tv.float
        getApplication<Application>().resources.getValue(R.dimen.distance_factor, tv, true)
        mDistanceFactor = tv.float
    }

    override fun onCleared() {
        super.onCleared()
        clearCarData()
    }

    fun clearCarData() {
        mCar?.disconnect()
        mCar = null
        mCarAppFocusManager = null
        mCarPropertyManager = null
    }

    /**
     * Returns a [LiveData] that tracks the value of a given car sensor. Each sensor has its own
     * data type. The list of all supported sensors can be found at [Sensors]
     *
     * @param sensor sensor to observe
     * @param <T> data type of such sensor </T>
     */
    fun <T> getSensor(sensor: Sensor<T>): LiveData<T> {
        return getSensorMutableLiveData(sensor)
    }

    private fun <T> getSensorMutableLiveData(sensor: Sensor<T>): MutableLiveData<T> {
        return mSensorLiveDataMap.computeIfAbsent(sensor) { MutableLiveData<Any?>() }
            as MutableLiveData<T>
    }

    /** Sets whether navigation focus is currently being granted or not. */
    fun setNavigationFocus(active: Boolean) {
        if (mNavigationFocus.value == null || mNavigationFocus.value != active) {
            Log.i(TAG, "Setting mNavigationFocus.value to $active")
            mNavigationFocus.value = active
        } else {
            Log.i(TAG, "NOT Setting mNavigationFocus.value - value unchanged")
        }
    }

    // Watt-Hours
    val evBatteryCapacity: Float
        get() {
            try {
                return mCarPropertyManager?.getFloatProperty(
                    VehiclePropertyIds.INFO_EV_BATTERY_CAPACITY,
                    VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL,
                ) ?: 0F
            } catch (ex: IllegalArgumentException) {
                Log.w(TAG, "INFO_EV_BATTERY_CAPACITY not supported.  Returning 0.")
                return 0F
            }
        }

    class VehicleState(
        val batteryLevel: State<Float>,
        val distanceUnit: State<Int>,
        val evChargeRate: State<Float>,
        val evChargingState: State<Boolean>,
        val gearSelection: State<Sensors.Gear>,
        val navigationStateEnabled: State<Boolean>,
        val rangeRemainingMeters: State<Float>,
        val outsideTemperature: State<Float>,
        val temperatureUnits: State<Int>,
    )

    @Composable
    fun rememberClusterState(
        batteryLevel: State<Float>,
        distanceUnit: State<Int>,
        evChargeRate: State<Float>,
        evChargingState: State<Boolean>,
        gearSelection: State<Gear>,
        navigationStateEnabled: State<Boolean>,
        rangeRemainingMeters: State<Float>,
        outsideTemperature: State<Float>,
        temperatureUnits: State<Int>,
    ) =
        remember(
            batteryLevel,
            distanceUnit,
            evChargeRate,
            evChargingState,
            gearSelection,
            navigationStateEnabled,
            rangeRemainingMeters,
            outsideTemperature,
            temperatureUnits,
        ) {
            VehicleState(
                batteryLevel,
                distanceUnit,
                evChargeRate,
                evChargingState,
                gearSelection,
                navigationStateEnabled,
                rangeRemainingMeters,
                outsideTemperature,
                temperatureUnits,
            )
        }

    @Composable
    fun vehicleState(): VehicleState {
        return rememberClusterState(
            getSensor(Sensors.SENSOR_EV_BATTERY_LEVEL).observeAsState(0F),
            getSensor(Sensors.SENSOR_DISTANCE_DISPLAY_UNITS).observeAsState(0),
            getSensor(Sensors.SENSOR_EV_BATTERY_INSTANTANEOUS_CHARGE_RATE).observeAsState(0F),
            getSensor(Sensors.SENSOR_EV_CHARGE_PORT_CONNECTED).observeAsState(false),
            getSensor(Sensors.SENSOR_GEAR_SELECTION).observeAsState(Gear.PARK),
            mNavigationFocus.observeAsState(false),
            getSensor(Sensors.SENSOR_RANGE_REMAINING).observeAsState(0F),
            getSensor(Sensors.SENSOR_OUTSIDE_TEMPERATURE).observeAsState(0F),
            getSensor(Sensors.SENSOR_TEMPERATURE_UNITS).observeAsState(0),
        )
    }

    companion object {
        private const val TAG: String = "ClusterViewModel"
        private var carWrapperFactory: ((Context) -> CarWrapper?)? = null

        @androidx.annotation.VisibleForTesting
        fun setCarWrapperFactory(factory: ((Context) -> CarWrapper?)?) {
            carWrapperFactory = factory
        }
    }
}
