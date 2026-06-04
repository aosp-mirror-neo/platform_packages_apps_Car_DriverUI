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

package com.android.car.driverui.figma.common

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.UserHandle
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.android.car.driverui.VirtualDisplayView

class VirtualDisplay() {
    private var virtualDisplayView: VirtualDisplayView? = null

    @Composable
    fun NestedVirtualDisplayView(
        modifier: Modifier,
        activityInfo: ActivityInfo,
        name: String,
        startNestedActivity: Boolean,
        zOrderMediaOverlay: Boolean = false,
    ) {
        val context =
            LocalContext.current.createContextAsUser(
                UserHandle.of(ActivityManager.getCurrentUser()),
                0,
            )

        Column(modifier = modifier.fillMaxSize()) {
            AndroidView(
                factory = {
                    if (virtualDisplayView == null) {
                        val virtualDisplayCallback: VirtualDisplayView.VirtualDisplayViewCallback =
                            object : VirtualDisplayView.VirtualDisplayViewCallback {
                                override fun viewCreated(displayId: Int) {
                                    if (startNestedActivity) {
                                        startNestedActivity(context, displayId, activityInfo)
                                    }
                                }

                                override fun viewDestroyed(displayId: Int) {
                                    // Do NOT release here. Handled by VirtualDisplay.onDestroy()
                                }
                            }
                        virtualDisplayView =
                            VirtualDisplayView(context, name, virtualDisplayCallback).apply {
                                if (zOrderMediaOverlay) {
                                    setZOrderMediaOverlay(true)
                                }
                            }
                    } else {
                        val parent = virtualDisplayView!!.parent as? android.view.ViewGroup
                        parent?.removeView(virtualDisplayView)
                    }
                    virtualDisplayView!!
                },
                update = {},
                onRelease = {
                    // Do not release the view here to survive recompositions.
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    private fun startNestedActivity(context: Context, displayId: Int, activityInfo: ActivityInfo) {
        Log.i(
            TAG,
            "startNestedActivity: displayId: $displayId ${activityInfo.packageName} ${activityInfo.name}",
        )
        val nestedActivity = ComponentName(activityInfo.packageName, activityInfo.name)
        try {
            val intent =
                Intent(Intent.ACTION_MAIN)
                    .setComponent(nestedActivity)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            val activityOptions: ActivityOptions =
                ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
            context.startActivityAsUser(
                intent,
                activityOptions.toBundle(),
                UserHandle.of(ActivityManager.getCurrentUser()),
            ) ?: Log.i(TAG, "Invalid service. Cannot start activity in fixed activity mode.")
        } catch (ex: ActivityNotFoundException) {
            Log.e(TAG, "Unable to start nested activity: $nestedActivity", ex)
        } catch (ex: SecurityException) {
            Log.e(TAG, "SecurityException starting nested activity: $nestedActivity", ex)
        }
    }

    fun onDestroy() {
        virtualDisplayView?.release()
        virtualDisplayView = null
    }

    /*
     * Example on how to set insets on the virtual display:
     *
     * private fun exampleSetInsets(context: Context, displayId: Int, virtualDisplayView: VirtualDisplayView?) {
     *     val bottomInsetPx = (300 * context.resources.displayMetrics.density).toInt()
     *     Log.i(TAG, "DriverUI applying insets of bottom $bottomInsetPx to VirtualDisplay $displayId")
     *
     *     val vHeight = virtualDisplayView?.height ?: 0
     *     val vWidth = virtualDisplayView?.width ?: 0
     *     virtualDisplayView?.setInsets(
     *         android.graphics.Rect(0, vHeight - bottomInsetPx, vWidth, vHeight)
     *     )
     * }
     */

    companion object {
        const val TAG = "VirtualDisplay"
    }
}
