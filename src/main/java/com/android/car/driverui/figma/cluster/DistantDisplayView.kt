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

package com.android.car.driverui.figma.cluster

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.RelativeLayout
import com.android.car.driverui.R
import com.android.car.driverui.figma.common.States

class DistantDisplayView : RelativeLayout {

    private var context: Context? = null
    private lateinit var currentState: States.DistantDisplayState
    private var cachedSurfaceView: SurfaceView? = null
    private lateinit var viewChangeListener: OnViewChangeListener

    /** Listener to notify when the surface state changes */
    interface OnSurfaceChangeListener {

        /** Called when surface view is updated */
        fun onSurfaceViewUpdated(view: SurfaceView?)

        fun onVisibilityUpdated(visible: Boolean)
    }

    /** Listener to notify when the view state changes */
    interface OnViewChangeListener {

        /** Distant display view is created */
        fun onViewCreated(width: Int, height: Int)
    }

    constructor(
        context: Context,
        lis: OnViewChangeListener,
        state: States.DistantDisplayState,
    ) : super(context) {
        viewChangeListener = lis
        currentState = state
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        this.post { viewChangeListener.onViewCreated(this.width, this.height) }
    }

    constructor(context: Context?, attrs: AttributeSet?) : super(context, attrs)

    constructor(
        context: Context?,
        attrs: AttributeSet?,
        defStyleAttr: Int,
    ) : super(context, attrs, defStyleAttr)

    constructor(
        context: Context?,
        attrs: AttributeSet?,
        defStyleAttr: Int,
        defStyleRes: Int,
    ) : super(context, attrs, defStyleAttr, defStyleRes)

    private fun animateVisibility(visible: Boolean) {
        if (!visible) {
            return
        }
        val animation =
            if (visible) AnimationUtils.loadAnimation(context, R.anim.fade_in)
            else AnimationUtils.loadAnimation(context, R.anim.fade_out)
        animation.setAnimationListener(
            object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation?) {}

                override fun onAnimationEnd(animation: Animation?) {
                    visibility = if (visible) View.VISIBLE else View.GONE
                }

                override fun onAnimationRepeat(animation: Animation?) {}
            }
        )
        this.post { startAnimation(animation) }
    }

    fun getOnOnSurfaceChangeListener() =
        object : OnSurfaceChangeListener {
            override fun onSurfaceViewUpdated(view: SurfaceView?) = updateState(view)

            override fun onVisibilityUpdated(visible: Boolean) {
                if (visible) {
                    visibility = VISIBLE
                } else {
                    visibility = INVISIBLE
                }
            }
        }

    fun updateState(view: SurfaceView?) {
        view ?: return
        this.post {
            cachedSurfaceView = view
            this.setBackgroundColor(Color.GREEN)

            view.parent?.let {
                val parent = it as ViewGroup
                parent.removeView(view)
                this.addView(
                    view,
                    LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
                )
            }
                ?: run {
                    this.addView(
                        view,
                        LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
                    )
                }

            if (currentState == States.DistantDisplayState.default) {
                visibility = INVISIBLE
            }
        }
    }
}
