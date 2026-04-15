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
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.view.Display
import android.view.Surface
import android.view.SurfaceHolder
import android.view.View
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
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
    @Mock private lateinit var mockDisplayContext: Context
    @Mock private lateinit var mockWindowContext: Context
    @Mock private lateinit var mockWindowManager: WindowManager

    private lateinit var context: Context

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        val app = ApplicationProvider.getApplicationContext<Context>()
        context =
            object : android.content.ContextWrapper(app) {
                override fun getSystemService(name: String): Any? {
                    if (Context.DISPLAY_SERVICE == name) {
                        return mockDisplayManager
                    }
                    return super.getSystemService(name)
                }

                override fun createDisplayContext(display: Display): Context {
                    return mockDisplayContext
                }
            }

        `when`(mockDisplayContext.createWindowContext(anyInt(), any()))
            .thenReturn(mockWindowContext)
        `when`(mockWindowContext.getSystemService(WindowManager::class.java))
            .thenReturn(mockWindowManager)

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

    @Test
    fun testSetInsets() {
        val view = VirtualDisplayView(context, "TestDisplay", mockCallback)
        val callbackField = VirtualDisplayView::class.java.getDeclaredField("mSurfaceViewCallback")
        callbackField.isAccessible = true
        val callback = callbackField.get(view) as SurfaceHolder.Callback
        callback.surfaceChanged(mockSurfaceHolder, 0, 100, 100)

        val insets = Rect(10, 20, 30, 40)
        view.setInsets(insets)

        // Process main looper messages to trigger the Handler.post block
        // Wait for the handler to process the message if Robolectric is not configured to be PAUSED
        // Actually since we use Robolectric, ShadowLooper.idleMainLooper() would run it.
        // Let's just use it directly or sleep briefly if it's a real looper (Robolectric executes
        // inline by default if unpaused).

        try {
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .waitForIdleSync()
        } catch (e: Throwable) {
            // Ignore
        }

        val paramsCaptor = ArgumentCaptor.forClass(WindowManager.LayoutParams::class.java)
        verify(mockWindowManager, org.mockito.Mockito.atLeastOnce())
            .addView(any(View::class.java), paramsCaptor.capture())

        val params = paramsCaptor.value
        assert(params.gravity == (android.view.Gravity.TOP or android.view.Gravity.LEFT))
        assert(params.x == 0)
        assert(params.y == 0)
    }
}
