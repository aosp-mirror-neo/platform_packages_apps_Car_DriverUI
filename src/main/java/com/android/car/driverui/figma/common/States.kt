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
        NavigationSmall,
        NavigationThin,
        Call,
        InCall,
        CallThin,
        InCallThin,
        Media,
        NoMedia,
        MediaThin,
        NoMediaThin,
        Bootup,
        Alert,
        Gauge,
        ADAS,
        None,
        Weather,
        MediaNavigation,
    }

    enum class HarVariant {
        Retro,
        Modern,
        Maps,
        Compact,
        Thin,
        ModernADAS,
        RetroADAS,
    }

    enum class OverlayState {
        On,
        Off,
    }

    enum class MapsLargeState {
        Small,
        Large,
        None,
    }

    enum class Theme(val themeName: String) {
        // Remote Default theme from Figma
        MaterialTheme("material-theme"),
        // Remote Custom theme from Figma
        CustomTheme("custom-theme"),
        // Local Material theme defined in Themes.kt
        LocalMaterialTheme("local-material-theme"),
        // Local Custom theme defined in Themes.kt
        LocalCustomTheme("local-custom-theme"),
        // IVI System theme using Material You.
        MaterialYou("material-you"),
    }
}
