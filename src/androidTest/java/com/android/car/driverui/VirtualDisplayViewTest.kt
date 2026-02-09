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

import android.content.Context
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.Display
import android.view.Surface
import android.view.SurfaceHolder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

@RunWith(AndroidJUnit4::class)
class VirtualDisplayViewTest {

    @Mock private lateinit var mockDisplayManager: DisplayManager
    @Mock private lateinit var mockVirtualDisplay: VirtualDisplay
    @Mock private lateinit var mockDisplay: Display
    @Mock private lateinit var mockCallback: VirtualDisplayView.VirtualDisplayViewCallback
    @Mock private lateinit var mockSurfaceHolder: SurfaceHolder
    @Mock private lateinit var mockSurface: Surface

    private lateinit var context: Context

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        // Use a wrapper context or just spy on the application context?
        // Spying on ApplicationProvider.getApplicationContext() is hard because system service
        // lookup.
        // Better to use a ContextWrapper that returns our mock DisplayManager.

        val app = ApplicationProvider.getApplicationContext<Context>()
        context =
            object : android.content.ContextWrapper(app) {
                override fun getSystemService(name: String): Any? {
                    if (Context.DISPLAY_SERVICE == name) {
                        return mockDisplayManager
                    }
                    return super.getSystemService(name)
                }
            }

        `when`(
                mockDisplayManager.createVirtualDisplay(
                    any(),
                    anyInt(),
                    anyInt(),
                    anyInt(),
                    any(),
                    anyInt(),
                    any(),
                    any(),
                )
            )
            .thenReturn(mockVirtualDisplay)

        `when`(mockVirtualDisplay.display).thenReturn(mockDisplay)
        `when`(mockDisplay.displayId).thenReturn(123)
        `when`(mockSurfaceHolder.surface).thenReturn(mockSurface)

        // Mock getDisplay(Display.DEFAULT_DISPLAY) for metrics
        `when`(mockDisplayManager.getDisplay(Display.DEFAULT_DISPLAY)).thenReturn(mockDisplay)
    }

    @Test
    fun testInit_registersDisplayListener() {
        val view = VirtualDisplayView(context, "TestDisplay", mockCallback)

        verify(mockDisplayManager).registerDisplayListener(any(), any())
    }

    @Test
    fun testSurfaceChanged_createsVirtualDisplay() {
        val view = VirtualDisplayView(context, "TestDisplay", mockCallback)

        // We need to access the SurfaceHolder.Callback added in init.
        // VirtualDisplayView calls holder.addCallback(mSurfaceViewCallback).
        // Since we didn't mock SurfaceView infrastructure (it's real), getting the callback via
        // standard methods might be hard if we don't control the Holder returned by getHolder().
        // SurfaceView.getHolder() returns a private implementation.

        // However, we can use reflection to get 'mSurfaceViewCallback' field from the view.
        val callbackField = VirtualDisplayView::class.java.getDeclaredField("mSurfaceViewCallback")
        callbackField.isAccessible = true
        val callback = callbackField.get(view) as SurfaceHolder.Callback

        // Trigger surfaceChanged
        callback.surfaceChanged(mockSurfaceHolder, 0, 100, 100)

        // Verify creation
        verify(mockDisplayManager)
            .createVirtualDisplay(
                any(),
                org.mockito.ArgumentMatchers.eq(100),
                org.mockito.ArgumentMatchers.eq(100),
                anyInt(),
                any(),
                anyInt(),
                any(),
                any(),
            )
    }

    @Test
    fun testDisplayListener_notifiesCallback() {
        val view = VirtualDisplayView(context, "TestDisplay", mockCallback)

        // Get the display listener
        val listenerField = VirtualDisplayView::class.java.getDeclaredField("displayListener")
        listenerField.isAccessible = true
        val listener = listenerField.get(view) as DisplayManager.DisplayListener

        // Simulate display added (id 123)
        // First we need to trigger creation so 'virtualDisplayId' is 123.
        val callbackField = VirtualDisplayView::class.java.getDeclaredField("mSurfaceViewCallback")
        callbackField.isAccessible = true
        val callback = callbackField.get(view) as SurfaceHolder.Callback
        callback.surfaceChanged(mockSurfaceHolder, 0, 100, 100)

        // Now trigger onDisplayAdded matches
        listener.onDisplayAdded(123)
        verify(mockCallback).viewCreated(123)

        // Trigger onDisplayRemoved
        listener.onDisplayRemoved(123)
        verify(mockCallback).viewDestroyed(123)
    }

    @Test
    fun testRelease_releasesVirtualDisplay() {
        val view = VirtualDisplayView(context, "TestDisplay", mockCallback)
        val callbackField = VirtualDisplayView::class.java.getDeclaredField("mSurfaceViewCallback")
        callbackField.isAccessible = true
        val callback = callbackField.get(view) as SurfaceHolder.Callback
        callback.surfaceChanged(mockSurfaceHolder, 0, 100, 100)

        view.release()

        verify(mockVirtualDisplay).release()
    }
}
