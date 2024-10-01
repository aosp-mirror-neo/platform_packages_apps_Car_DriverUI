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

import android.car.hardware.CarPropertyValue
import java.util.function.Function

/**
 * Description of a car sensor. It can be used as an identifier in [ClusterViewModel.getSensor] to
 * get a [androidx.lifecycle.LiveData] that tracks changes to this sensor. The sensor description is
 * used to process and decode the information reported by the car.
 *
 * All instances of this class must be obtained from [Sensors].
 *
 * @param <T> data type used by this sensor. </T>
 */
class Sensor<T>(
    /** Name of the sensor (for debugging) */
    val name: String,
    /** VHAL identifier of this sensor */
    val propertyId: Int,
    /** VHAL area associated with this sensor (each area is reported as an independent sensor) */
    val areaId: Int,
    /** VHAL Change mode */
    val changeMode: Float,
    /** Adapter to convert property value */
    val adapter: Function<CarPropertyValue<*>, T>,
) {
    override fun toString(): String {
        return name
    }
}
