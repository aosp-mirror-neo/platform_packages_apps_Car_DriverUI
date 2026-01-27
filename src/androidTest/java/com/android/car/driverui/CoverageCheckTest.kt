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

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CoverageCheckTest {
    @Test
    fun checkJacocoAgent() {
        try {
            val agent = Class.forName("org.jacoco.agent.rt.RT")
            Log.e("CoverageCheck", "JaCoCo Agent found: " + agent.name)
            val getAgent = agent.getMethod("getAgent")
            val instance = getAgent.invoke(null)
            Log.e("CoverageCheck", "JaCoCo Agent instance: " + instance)

            // Manual Dump
            val getExecutionData =
                instance.javaClass.getMethod("getExecutionData", Boolean::class.javaPrimitiveType)
            val data = getExecutionData.invoke(instance, false) as ByteArray
            Log.e("CoverageCheck", "Got execution data size=" + data.size)

            val context = InstrumentationRegistry.getInstrumentation().targetContext
            Log.e("CoverageCheck", "Context filesDir: " + context.filesDir.absolutePath)

            // Write to filesDir
            val file = File(context.filesDir, "manual_coverage.ec")
            file.writeBytes(data)
            Log.e("CoverageCheck", "Dumped coverage to internal: " + file.absolutePath)

            // Write to external storage correctly
            val externalDir = context.getExternalFilesDir(null)
            if (externalDir != null) {
                val sdcardFile = File(externalDir, "manual_coverage.ec")
                sdcardFile.writeBytes(data)
                Log.e("CoverageCheck", "Dumped coverage to external: " + sdcardFile.absolutePath)
            } else {
                Log.e("CoverageCheck", "External storage not available")
            }
        } catch (e: ClassNotFoundException) {
            Log.e("CoverageCheck", "JaCoCo Agent NOT found!")
            throw e
        } catch (e: Exception) {
            Log.e("CoverageCheck", "Error accessing Agent", e)
            throw e
        }
    }
}
