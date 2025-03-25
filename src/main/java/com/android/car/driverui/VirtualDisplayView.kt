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
        mVirtualDisplay?.let {
            Log.i(TAG, "Releasing display id " + it.display.displayId)
            it.release()
        }
        mVirtualDisplay = null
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
