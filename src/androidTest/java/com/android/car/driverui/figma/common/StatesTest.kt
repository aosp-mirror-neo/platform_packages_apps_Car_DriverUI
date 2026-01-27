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

package com.android.car.driverui.figma.common

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatesTest {

    @Test
    fun testWeatherStateEnum() {
        assertEquals(9, States.WeatherState.values().size)
        assertEquals(States.WeatherState.windy, States.WeatherState.valueOf("windy"))
    }

    @Test
    fun testBatteryStateEnum() {
        assertEquals(States.BatteryState.full, States.BatteryState.valueOf("full"))
        assertEquals(States.BatteryState.unselected, States.BatteryState.valueOf("unselected"))
    }

    @Test
    fun testDistantDisplayStateEnum() {
        assertEquals(
            States.DistantDisplayState.default,
            States.DistantDisplayState.valueOf("default"),
        )
    }

    @Test
    fun testAudioStateEnum() {
        assertEquals(States.AudioState.Media, States.AudioState.valueOf("Media"))
    }

    @Test
    fun testThemeEnum() {
        assertEquals("material-theme", States.Theme.MaterialTheme.themeName)
        assertEquals("custom-theme", States.Theme.CustomTheme.themeName)
    }

    @Test
    fun testRegenState() {
        States.RegenState.values()
        assertEquals(States.RegenState.on, States.RegenState.valueOf("on"))
    }

    @Test
    fun testChargingState() {
        States.ChargingState.values()
    }

    @Test
    fun testPanelStates() {
        States.Panel1.values()
        States.Panel2.values()
        States.Panel3.values()
    }

    @Test
    fun testViewMode() {
        States.ViewMode.values()
    }

    @Test
    fun testPhoneCallState() {
        States.PhoneCallState.values()
    }

    @Test
    fun testMediaPlayerState() {
        States.MediaPlayerState.values()
    }

    @Test
    fun testComponentType() {
        States.ComponentType.values()
    }
}
