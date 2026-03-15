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

import com.google.protobuf.ByteString

// Interface for DriverUI HAR communication
interface HarryClient {
    /** Sends a heartbeat to the HAR */
    fun heartbeat()

    /**
     * Notifies the HAR that the current document has been switched to the given docId.
     *
     * @param docId The ID of the document.
     */
    fun documentSwitched(docId: String)

    /**
     * Notifies the HAR that the current document has been updated.
     *
     * @param docId The ID of the document.
     * @param serializedDocument The serialized document.
     */
    fun documentUpdated(docId: String, serializedDocument: ByteString)

    /**
     * Notifies HAR to change what design tokens are used for display.
     *
     * @param theme The theme to use for display.
     * @param variableMode The variable mode to use for display.
     */
    fun designTokenUpdate(theme: String, variableMode: String)

    /**
     * Notifies HAR to change what locale is used.
     *
     * @param languageTag RFC 4647 style language tag with new locale.
     */
    fun localeUpdate(languageTag: String)

    /**
     * Notifies HAR to change variant at a Figma node.
     *
     * @param nodeId The Figma node which should be updated with variant.
     * @param variantSpec The Variant spec that should be applied to the Figma node.
     */
    fun variantSwitch(nodeId: String, variantSpec: String)

    /**
     * Notifies HAR when device configurations are changed.
     *
     * @param width The width of the drawable area.
     * @param height The height of the drawable area.
     * @param dpi The DPI of the device.
     * @param displayId The displayId of the device where DriverUI is running.
     */
    fun changeContainerConfiguration(width: Int, height: Int, dpi: Int, displayId: Int)

    /** Gets the current theme name. */
    fun getCurrentTheme(): String

    /** Gets the current variable mode. */
    fun getCurrentMode(): String
}
