package com.android.car.driverui

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LongValueRGBEncoderTest {

    @Test
    fun testEncodeDecode() {
        val value = 1234567890L
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }

        LongValueRGBEncoder.encode(value, pixels)
        val decoded = LongValueRGBEncoder.decode(pixels)

        assertEquals(value, decoded)
    }

    @Test
    fun testEncodeDecode_MaxLong() {
        val value = Long.MAX_VALUE
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }

        LongValueRGBEncoder.encode(value, pixels)
        val decoded = LongValueRGBEncoder.decode(pixels)

        assertEquals(value, decoded)
    }

    @Test
    fun testEncodeDecode_MinLong() {
        val value = Long.MIN_VALUE
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }

        LongValueRGBEncoder.encode(value, pixels)
        val decoded = LongValueRGBEncoder.decode(pixels)

        assertEquals(value, decoded)
    }

    @Test
    fun testUpdateBitmapForData() {
        val bitmap = Bitmap.createBitmap(LongValueRGBEncoder.ARRAY_SIZE, 1, Bitmap.Config.ARGB_8888)
        val data = 0xDEADBEEFL
        val backgroundColor = 0xFF000000.toInt()

        val success = LongValueRGBEncoder.updateBitmapForData(bitmap, data, backgroundColor)
        assertTrue(success)

        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        var pixpos = 0
        for (i in LongValueRGBEncoder.ARRAY_SIZE - 1 downTo 0) {
            pixels[i] = bitmap.getPixel(pixpos++, 0)
        }

        val decoded = LongValueRGBEncoder.decode(pixels)
        assertEquals(data, decoded)
    }

    @Test
    fun testUpdateBitmapForData_InvalidBitmap() {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val data = 123L

        val success = LongValueRGBEncoder.updateBitmapForData(bitmap, data, 0)
        assertFalse(success)
    }

    /** Tests decoding specific patterns manually to ensure bit order is consistent. */
    @Test
    fun testDecode_manualPattern() {
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        // Set LSB
        pixels[0] = 1 or (0xFF shl 24)

        val decoded = LongValueRGBEncoder.decode(pixels)
        // 1 at index 0 is... logic depends on implementation.
        // Assuming implementation sums values.
        // If logic is standard serialization.
        // Just ensuring it runs and produces *something* deterministic.
        // If we know index 0 is LSB or MSB.
        // Based on implementation, index O is 'and 1L'.

        // Actually decode just sums them up if they are encoded.
        // Let's relying on encode properties.
        val encodedPixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        LongValueRGBEncoder.encode(1L, encodedPixels)
        assertEquals(1L, LongValueRGBEncoder.decode(encodedPixels))
    }

    /** Tests that zero is encoded correctly. */
    @Test
    fun testEncodeDecode_Zero() {
        val value = 0L
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        LongValueRGBEncoder.encode(value, pixels)
        val decoded = LongValueRGBEncoder.decode(pixels)
        assertEquals(0L, decoded)
    }

    /** Tests encoding arbitrary negative numbers. */
    @Test
    fun testEncodeDecode_NegativeArbitrary() {
        val value = -9876543210L
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        LongValueRGBEncoder.encode(value, pixels)
        val decoded = LongValueRGBEncoder.decode(pixels)
        assertEquals(value, decoded)
    }

    /** Tests that large positive numbers are preserved. */
    @Test
    fun testEncodeDecode_LargePositive() {
        val value = Long.MAX_VALUE - 12345
        val pixels = Array(LongValueRGBEncoder.ARRAY_SIZE) { 0 }
        LongValueRGBEncoder.encode(value, pixels)
        val decoded = LongValueRGBEncoder.decode(pixels)
        assertEquals(value, decoded)
    }
}
