/*
 * Copyright 2026 The Android Open Source Project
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

package com.android.car.driverui.appfunctions

import androidx.appfunctions.AppFunctionContext
import androidx.appfunctions.service.AppFunction
import com.android.car.driverui.HarryClient
import com.android.car.driverui.MainActivity

/** AppFunctions for controlling the instrument cluster. */
class ClusterAppFunctions(private val harryClient: HarryClient?) {

    /**
     * Sets the cluster theme.
     *
     * @param context The app function context.
     * @param themeName The name of the theme to set (e.g., "Sport", "Eco", "Retro").
     */
    @AppFunction
    fun setClusterTheme(context: AppFunctionContext, themeName: String) {
        val formattedThemeName = themeName.replaceFirstChar { it.uppercase() }
        MainActivity.instance?.setClusterTheme(formattedThemeName)
    }

    /**
     * Sets the cluster variant.
     *
     * @param context The app function context.
     * @param variantName The name of the variant to set.
     */
    @AppFunction
    fun setClusterVariant(context: AppFunctionContext, variantName: String) {
        val formattedVariantName = variantName.replaceFirstChar { it.uppercase() }
        harryClient?.variantSwitch("#HAR-UI", formattedVariantName)
    }

    /**
     * Sets the cluster display mode.
     *
     * @param context The app function context.
     * @param mode The display mode (e.g., "Light", "Dark").
     */
    @AppFunction
    fun setClusterMode(context: AppFunctionContext, mode: String) {
        val currentTheme = harryClient?.getCurrentTheme() ?: return
        val formattedMode = mode.replaceFirstChar { it.uppercase() }
        harryClient.designTokenUpdate(currentTheme, formattedMode)
        MainActivity.instance?.setClusterMode(formattedMode)
    }
}
