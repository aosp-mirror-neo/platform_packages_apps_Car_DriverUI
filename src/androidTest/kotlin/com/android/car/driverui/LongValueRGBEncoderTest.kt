/*
 * Copyright 2025 The Android Open Source Project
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

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LongValueRGBEncoderTest {

    private val longValues =
        longArrayOf(
            0,
            1,
            255,
            100,
            123456,
            123456789,
            786,
            9999999,
            -1,
            -192093,
            1721346665443,
            1029384756,
        )

    @Test
    fun testEncodeDecode() {
        val initialBackgroundColors = intArrayOf(0, -1, 1, 100, 0x04040404, 0xffffff)

        initialBackgroundColors.forEach { ibc ->
            longValues.forEach { v ->
                val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { ibc }
                LongValueRGBEncoder.encode(v, pixels)
                assertEquals(v, LongValueRGBEncoder.decode(pixels))
            }
        }
    }

    @Test
    fun testStorageForEncode() {
        var pixels = Array(LongValueRGBEncoder.ARRAY_SIZE - 1) { 0 }
        Assert.assertThrows(IllegalArgumentException::class.java) {
            LongValueRGBEncoder.encode(10L, pixels)
        }

        // Okay to have exact or extra storage
        pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        LongValueRGBEncoder.encode(10L, pixels)

        pixels = Array(LongValueRGBEncoder.ARRAY_SIZE + 1) { 0 }
        LongValueRGBEncoder.encode(10L, pixels)

        pixels = Array(LongValueRGBEncoder.ARRAY_SIZE + 100) { 0 }
        LongValueRGBEncoder.encode(10L, pixels)
    }

    @Test
    fun testStorageForDecode() {
        var pixels = Array(LongValueRGBEncoder.ARRAY_SIZE - 1) { 0 }
        Assert.assertThrows(IllegalArgumentException::class.java) {
            LongValueRGBEncoder.decode(pixels)
        }

        // Okay to have exact or extra storage
        pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        LongValueRGBEncoder.encode(10L, pixels)

        pixels = Array(LongValueRGBEncoder.ARRAY_SIZE + 1) { 0 }
        LongValueRGBEncoder.encode(10L, pixels)

        pixels = Array(LongValueRGBEncoder.ARRAY_SIZE + 100) { 0 }
        LongValueRGBEncoder.encode(10L, pixels)
    }

    @Test
    fun testUpdateBitmapForData_hasInvalidWidth() {
        val bitmap =
            Bitmap.createBitmap(LongValueRGBEncoder.ARRAY_SIZE - 1, 1, Bitmap.Config.ARGB_8888)
        assertFalse(LongValueRGBEncoder.updateBitmapForData(bitmap, 1, 0))
    }

    @Test
    fun testUpdateBitmapForData() {
        longValues.forEach { v -> setAndVerifyBitmapData(v) }
    }

    private fun setAndVerifyBitmapData(data: Long) {
        val backgroundColor = Color.BLACK
        val encodedDataPixels: Array<Int> =
            Array(LongValueRGBEncoder.ARRAY_SIZE) { backgroundColor }
        LongValueRGBEncoder.encode(data, encodedDataPixels)

        val bitmap = Bitmap.createBitmap(LongValueRGBEncoder.ARRAY_SIZE, 1, Bitmap.Config.ARGB_8888)
        assert(LongValueRGBEncoder.updateBitmapForData(bitmap, data, backgroundColor))
        var pixpos = 0
        for (i in LongValueRGBEncoder.ARRAY_SIZE - 1 downTo 0) {
            assertEquals(encodedDataPixels[i], bitmap.getPixel(pixpos, 0))
            pixpos++
        }
    }
}
