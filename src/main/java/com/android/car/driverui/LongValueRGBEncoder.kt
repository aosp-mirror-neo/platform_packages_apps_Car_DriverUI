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

import android.graphics.Bitmap
import android.util.Log
import com.android.car.driverui.figma.cluster.Cluster

// Utility class for encoding a given Long value into pixels in a bitmap.
class LongValueRGBEncoder {

    companion object {
        const val TAG = "LongValueRGBEncoder"

        private const val ENABLE_PIXEL_ENCODING_DEBUG = false

        val ARRAY_SIZE = kotlin.math.ceil(Long.SIZE_BITS.toDouble() / 3).toInt()
        private const val BYTE1_MASK = 0x01
        private const val BYTE1_MASK_INV = BYTE1_MASK.inv()
        private const val BYTE3_MASK = 0x01_01_01
        private const val BYTE3_MASK_INV = BYTE3_MASK.inv()

        /**
         * Encodes a 64bit Long value in an array of 32bit Ints.
         *
         * This is used to encode a value in an array of ARGB pixels without affecting the color in
         * a significant way. The Alpha channel in an ARGB pixel is left untouched.
         */
        fun encode(value: Long, pixels: Array<Int>) {
            if (pixels.size < ARRAY_SIZE) {
                throw IllegalArgumentException("Insufficient storage.  Expected $ARRAY_SIZE.")
            }
            var tmp = value
            val lastIndex = ARRAY_SIZE - 1

            for (i in 0..lastIndex) {
                pixels[i] = (pixels[i] and (if (i == lastIndex) BYTE1_MASK_INV else BYTE3_MASK_INV))
                if (tmp != 0L) {
                    if (i == lastIndex) {
                        pixels[i] = pixels[i] or ((tmp and 0b1)).toInt()
                        tmp = tmp shr 1
                    } else {
                        pixels[i] =
                            pixels[i] or
                                ((tmp and 0b1) or (tmp and 0b10 shl 7) or (tmp and 0b100 shl 14))
                                    .toInt()
                        tmp = tmp shr 3
                    }
                }
            }
        }

        /**
         * Decodes a 64bit Long value from an array of 32bit Ints.
         *
         * See {@link encode}
         */
        fun decode(pixels: Array<Int>): Long {
            if (pixels.size < ARRAY_SIZE) {
                throw IllegalArgumentException("Incorrect array size.  Expected: $ARRAY_SIZE")
            }

            var decodedValue = 0L
            var first = true

            for (i in (ARRAY_SIZE - 1) downTo 0) {
                val encodedBits: Int = pixels[i] and (if (first) BYTE1_MASK else BYTE3_MASK)

                if (encodedBits and 0x01 != 0) {
                    decodedValue = decodedValue or 0b1
                }
                if (!first) {
                    if (encodedBits and 0x01_00 != 0) {
                        decodedValue = decodedValue or 0b10
                    }
                    if (encodedBits and 0x01_00_00 != 0) {
                        decodedValue = decodedValue or 0b100
                    }
                }
                if (i != 0) {
                    decodedValue = decodedValue shl 3
                }
                first = false
            }

            return decodedValue
        }

        /**
         * Updates the bitmap by setting pixels encoded with the given data.
         *
         * @param bitmap the {@link Bitmap} to set pixels in
         * @param data the data to encode
         * @param backgroundColor the Bitmap's background color before encoding {@code data}
         */
        fun updateBitmapForData(bitmap: Bitmap, data: Long, backgroundColor: Int): Boolean {
            if (bitmap.width < ARRAY_SIZE || bitmap.height <= 0) {
                Log.e(TAG, "Invalid bitmap dimensions")
                return false
            }
            val encodedDataPixels: Array<Int> = Array(ARRAY_SIZE) { backgroundColor }
            encode(data, encodedDataPixels)
            var pixpos = 0
            for (i in ARRAY_SIZE - 1 downTo 0) {
                bitmap.setPixel(pixpos, 0, encodedDataPixels[i])
                pixpos++
            }
            if (ENABLE_PIXEL_ENCODING_DEBUG) {
                Log.d(
                    TAG,
                    "Data: $data, BackgroundColor:$backgroundColor, ${intToBinaryString(backgroundColor)}",
                )
                printArray(encodedDataPixels)
                val decodedValue = decode(encodedDataPixels)
                Log.d(
                    Cluster.TAG,
                    "match: ${data == decodedValue}, EncodedValue: $data, DecodedValue: $decodedValue",
                )
            }

            return true
        }

        private fun printArray(pixels: Array<Int>) {
            var counter = 0
            pixels.forEach { p ->
                Log.d(Cluster.TAG, "Pixel[${counter++}]: ${intToBinaryString(p)} value: $p")
            }
        }

        private fun intToBinaryString(value: Int): String {
            return value.toUInt().toString(radix = 2).padStart(32, '0')
        }
    }
}
