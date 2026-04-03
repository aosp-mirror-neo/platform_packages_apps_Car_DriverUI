/*
 * Copyright 2026 The Android Open Source Project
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

package com.android.car.driverui.test

import android.app.Activity
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class InsetTestActivity : Activity() {
    companion object {
        const val TAG = "InsetTestActivity"
    }

    private lateinit var textView: TextView
    private lateinit var redContainer: FrameLayout

    private val mInsetsListener = OnApplyWindowInsetsListener { v, windowInsets ->
        // Retrieve the bounding rects by unboxing to the platform WindowInsets
        val rects: List<Rect> =
            windowInsets
                .toWindowInsets()
                ?.getBoundingRects(WindowInsetsCompat.Type.systemOverlays()) ?: emptyList()
        val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemOverlays())

        val insetsText =
            "Consumed Insets: left=${insets.left}, top=${insets.top}, right=${insets.right}, bottom=${insets.bottom} Rects: $rects"
        Log.i(TAG, insetsText)

        if (::textView.isInitialized) {
            textView.text = insetsText
        }

        if (::redContainer.isInitialized) {
            val lp = redContainer.layoutParams as FrameLayout.LayoutParams
            lp.setMargins(insets.left, insets.top, insets.right, insets.bottom)
            redContainer.layoutParams = lp
        }

        windowInsets
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Root view with Green background
        val rootView =
            FrameLayout(this).apply {
                setBackgroundColor(Color.GREEN)
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
            }

        // Inner view with Red background
        redContainer =
            FrameLayout(this).apply {
                setBackgroundColor(Color.RED)
                layoutParams =
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                    )
            }

        textView =
            TextView(this).apply {
                textSize = 40f
                setTextColor(Color.WHITE)
                text = "Waiting for insets..."
                layoutParams =
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                    )
            }

        redContainer.addView(textView)
        rootView.addView(redContainer)

        setContentView(rootView)

        ViewCompat.setOnApplyWindowInsetsListener(window.decorView, mInsetsListener)
        window.decorView.requestApplyInsets()
    }
}
