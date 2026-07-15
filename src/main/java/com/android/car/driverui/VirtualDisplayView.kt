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

import android.content.Context
import android.content.Intent
import android.graphics.Insets
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.util.AttributeSet
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager

/** Custom view that hosts a virtual display. */
class VirtualDisplayView
@JvmOverloads
constructor(
    context: Context,
    private val mName: String,
    private val mVirtualDisplayViewCallback: VirtualDisplayViewCallback?,
    attrs: AttributeSet? = null,
) : SurfaceView(context, attrs) {
    private val mDisplayManager: DisplayManager
    private var mRegisteredDisplayId = Display.INVALID_DISPLAY
    private var mVirtualDisplay: VirtualDisplay? = null
    private var mInsetsOverlayView: View? = null
    private var displayCallback: VirtualDisplay.Callback =
        object : VirtualDisplay.Callback() {
            override fun onPaused() {
                super.onPaused()
                Log.d(TAG, "VirtualDisplay onPaused")
            }

            override fun onResumed() {
                super.onResumed()
                Log.d(TAG, "VirtualDisplay onResumed")
            }

            override fun onStopped() {
                super.onStopped()
                Log.d(TAG, "VirtualDisplay onStopped")
            }
        }

    /*
    VirtualDisplayView callbacks
     */
    interface VirtualDisplayViewCallback {
        // The VirtualDisplay has been created. The displayId can now be used.
        fun viewCreated(displayId: Int) {}

        // The VirtualDisplay has been destroyed. This instance of the VirtualDisplayView
        // should not be used any more.
        fun viewDestroyed(displayId: Int) {}
    }

    /*
    DisplayListener
     */
    private val displayListener: DisplayManager.DisplayListener =
        object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
                Log.i(TAG, "onDisplayAdded($displayId)")
                val virtualDisplayId = virtualDisplayId
                if (virtualDisplayId == displayId) {
                    Log.i(TAG, "onDisplayAdded: matches VirtualDisplay ID: $displayId")
                    mRegisteredDisplayId = displayId
                    mVirtualDisplayViewCallback?.viewCreated(displayId)
                } else {
                    Log.i(
                        TAG,
                        "onDisplayAdded: displayID: " +
                            displayId +
                            " does not match VirtualDisplay ID: " +
                            virtualDisplayId,
                    )
                }
            }

            override fun onDisplayRemoved(displayId: Int) {
                Log.i(TAG, "onDisplayRemoved($displayId)")
                if (mRegisteredDisplayId == displayId) {
                    Log.i(TAG, "onDisplayRemoved: matches VirtualDisplay ID: $displayId")
                    mRegisteredDisplayId = Display.INVALID_DISPLAY
                    mVirtualDisplayViewCallback?.viewDestroyed(displayId)
                } else {
                    Log.i(
                        TAG,
                        "onDisplayRemoved: displayID: " +
                            displayId +
                            " does not match registered VirtualDisplay ID: " +
                            mRegisteredDisplayId,
                    )
                }
            }

            override fun onDisplayChanged(displayId: Int) {
                Log.i(TAG, "onDisplayChanged($displayId)")
                if (mRegisteredDisplayId == displayId) {
                    if (mVirtualDisplay != null && mVirtualDisplay!!.surface == null) {
                        release()
                        Log.i(TAG, "Releasing display since surface is null")
                    }
                }
            }
        }

    /*
    SurfaceHolder Callback
     */
    private val mSurfaceViewCallback: SurfaceHolder.Callback =
        object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                Log.i(TAG, "surfaceCreated: holder=$holder")
            }

            override fun surfaceChanged(
                holder: SurfaceHolder,
                format: Int,
                width: Int,
                height: Int,
            ) {
                Log.i(
                    TAG,
                    "surfaceChanged(): holder=" +
                        holder +
                        ", format=:" +
                        format +
                        ", width=" +
                        width +
                        ", height=" +
                        height,
                )
                if (mVirtualDisplay == null) {
                    Log.i(TAG, "surfaceChanged(): creating new VirtualDisplay ")
                    mVirtualDisplay = createVirtualDisplay(holder.surface, width, height)
                    if (isDebugAndroid()) {
                        // TODO(b/319879239): implement an IPC b/w driverUI and systemUI and remove
                        // the broadcast
                        broadcastIntent(virtualDisplayId)
                    }
                } else {
                    Log.i(TAG, "surfaceChanged(): setSurface in VirtualDisplay")
                    mVirtualDisplay?.surface = holder.surface
                }
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                Log.i(
                    TAG,
                    "surfaceDestroyed, holder: " +
                        holder +
                        ", detaching surface from" +
                        " display, surface: " +
                        holder.surface,
                )
                mVirtualDisplay?.surface = null
                // detaching surface is similar to turning off the display
            }
        }

    init {
        holder.addCallback(mSurfaceViewCallback)
        mDisplayManager = context.getSystemService(DisplayManager::class.java)
        mDisplayManager.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
    }

    /** Releases the internal resources. */
    fun release() {
        mInsetsOverlayView?.let { view ->
            try {
                view.context.getSystemService(WindowManager::class.java)?.removeView(view)
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to remove insets view on release", e)
            }
        }
        mInsetsOverlayView = null

        mVirtualDisplay?.let {
            Log.i(TAG, "Releasing display id " + it.display.displayId)
            it.release()
        }
        mVirtualDisplay = null
    }

    /** Sets insets on the virtual display. */
    fun setInsets(insets: Rect) {
        val virtualDisplay = mVirtualDisplay
        if (virtualDisplay == null) {
            Log.w(TAG, "Cannot set insets: virtual display is not created yet.")
            return
        }

        val displayContext = context.createDisplayContext(virtualDisplay.display)
        val windowContext =
            displayContext.createWindowContext(WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY, null)

        val view = View(windowContext)
        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            )
        params.gravity = android.view.Gravity.TOP or android.view.Gravity.LEFT
        params.x = 0
        params.y = 0
        params.setInsetsParams(
            listOf(
                WindowManager.InsetsParams(WindowInsets.Type.systemOverlays())
                    .setInsetsSize(Insets.of(insets.left, 0, 0, 0)),
                WindowManager.InsetsParams(WindowInsets.Type.systemOverlays())
                    .setInsetsSize(Insets.of(0, insets.top, 0, 0)),
                WindowManager.InsetsParams(WindowInsets.Type.systemOverlays())
                    .setInsetsSize(Insets.of(0, 0, insets.right, 0)),
                WindowManager.InsetsParams(WindowInsets.Type.systemOverlays())
                    .setInsetsSize(Insets.of(0, 0, 0, insets.bottom)),
            )
        )

        val wm = windowContext.getSystemService(WindowManager::class.java)

        Handler(Looper.getMainLooper()).post {
            try {
                mInsetsOverlayView?.let { wm?.removeView(it) }
                wm?.addView(view, params)
                mInsetsOverlayView = view
            } catch (e: Throwable) {
                Log.e(TAG, "exception while adding insets view: $mInsetsOverlayView", e)
            }
        }
    }

    private fun createVirtualDisplay(surface: Surface, width: Int, height: Int): VirtualDisplay {
        val metrics = DisplayMetrics()
        mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(metrics)
        return mDisplayManager.createVirtualDisplay(
            mName,
            width,
            height,
            metrics.densityDpi,
            surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                DisplayManager.VIRTUAL_DISPLAY_FLAG_SECURE,
            displayCallback,
            null,
        )
    }

    private val virtualDisplayId: Int
        get() = mVirtualDisplay?.display?.displayId ?: Display.INVALID_DISPLAY

    companion object {
        private const val TAG = "VirtualDisplayView"
    }

    private fun broadcastIntent(displayId: Int) {
        val intent = Intent("com.android.systemui.car.intent.action.DISTANT_DISPLAY")
        intent.putExtra("displayId", displayId)
        val context = getContext()
        context.sendBroadcastAsUser(intent, UserHandle.of(0))
    }

    fun isDebugAndroid(): Boolean {
        return "eng" == Build.TYPE || "userdebug" == Build.TYPE
    }
}
