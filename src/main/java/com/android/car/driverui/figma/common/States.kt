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

package com.android.car.driverui.figma.common

class States {
    enum class WeatherState {
        windy,
        snow,
        clear_sky_night,
        partly_cloudy_night,
        thunder,
        cloudy,
        rainy,
        clear_sky_day,
        partly_cloudy_day,
    }

    enum class BatteryState {
        full,
        low,
        verylow,
        unselected,
    }

    enum class DistantDisplayState {
        default,
        dd_center,
        dd_right,
        dd_nav,
    }

    enum class RegenState {
        on,
        off,
    }

    enum class ChargingState {
        on,
        off,
    }

    enum class AudioState {
        Media,
        EstablishedCall,
        IncomingCall,
        NoAudio,
    }

    enum class NavState {
        NoNav,
        Navigation,
    }

    enum class PowerGaugeState {
        Charging,
        DrivingNeutral,
        DrivingCharging,
        Consumption,
    }

    enum class HeartbeatState {
        True,
        False,
    }

    enum class Panel1 {
        welcome,
        speedo,
        nav,
        none,
    }

    enum class Panel2 {
        startroute,
        phone,
        media,
        power,
        nav,
    }

    enum class Panel3 {
        compass,
        speedo,
        nav,
        none,
    }

    enum class ViewMode {
        normal,
        sport,
        charging,
        reverse,
    }

    enum class PhoneCallState {
        incall,
        incoming,
        nocall,
    }

    enum class MediaPlayerState {
        on,
        loading,
        nomedia,
    }

    // Names will be stringified and require exact match with design
    enum class VariableMode {
        Default,
        Light,
        Dark,
    }

    enum class ComponentType {
        Navigation,
        Call,
        InCall,
        Media,
        NoMedia,
        Bootup,
        Alert,
        Gauge,
        ADAS,
        None,
        Weather,
    }

    enum class ComponentSize {
        Small,
        Medium,
        Large,
        All,
        None,
    }

    enum class HarVariant {
        Retro,
        Modern,
    }

    data class ClusterComponent(val type: ComponentType, val size: ComponentSize)

    enum class Theme(val themeName: String) {
        MainTheme("main-theme"),
        CustomTheme("custom-theme"),
    }
}
