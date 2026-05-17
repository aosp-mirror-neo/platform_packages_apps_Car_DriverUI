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
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class DriverUIDebugActivity : Activity() {

    private val errorReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val errorMessage = intent.getStringExtra(EXTRA_ERROR_MESSAGE) ?: "Unknown error"
                AlertDialog.Builder(this@DriverUIDebugActivity)
                    .setTitle("Error processing key event")
                    .setMessage(errorMessage)
                    .setPositiveButton("OK", null)
                    .show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        registerReceiverForAllUsers(
            errorReceiver,
            IntentFilter(ACTION_SIMULATE_KEY_ERROR),
            null,
            null,
            Context.RECEIVER_EXPORTED,
        )

        val density = resources.displayMetrics.density
        val outerPadding = (OUTER_PADDING_DP * density).toInt()
        val buttonPaddingV = (BUTTON_PADDING_V_DP * density).toInt()
        val buttonPaddingH = (BUTTON_PADDING_H_DP * density).toInt()
        val buttonMargin = (BUTTON_MARGIN_DP * density).toInt()
        val headerPaddingTop = (HEADER_PADDING_TOP_DP * density).toInt()
        val headerPaddingBottom = (HEADER_PADDING_BOTTOM_DP * density).toInt()

        val scrollView = ScrollView(this)
        val layout =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(outerPadding, outerPadding, outerPadding, outerPadding)
            }

        ViewCompat.setOnApplyWindowInsetsListener(scrollView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        val sections =
            listOf(
                "Theme" to
                    listOf(
                        "MaterialTheme (1)" to KeyEvent.KEYCODE_1,
                        "CustomTheme (2)" to KeyEvent.KEYCODE_2,
                        "LocalMaterialTheme (3)" to KeyEvent.KEYCODE_3,
                        "LocalCustomTheme (4)" to KeyEvent.KEYCODE_4,
                        "MaterialYou (5)" to KeyEvent.KEYCODE_5,
                    ),
                "Variants" to
                    listOf(
                        "Retro/Modern (V)" to KeyEvent.KEYCODE_V,
                        "Compact/Thin (W)" to KeyEvent.KEYCODE_W,
                        "RetroADAS/ModernADAS (Y)" to KeyEvent.KEYCODE_Y,
                        "Maps variant (X)" to KeyEvent.KEYCODE_X,
                    ),
                "Heartbeat" to
                    listOf(
                        "Disable Heartbeats (N)" to KeyEvent.KEYCODE_N,
                        "Enable Heartbeats (H)" to KeyEvent.KEYCODE_H,
                    ),
            )

        for ((index, section) in sections.withIndex()) {
            val (sectionTitle, buttons) = section
            val header =
                TextView(this).apply {
                    text = sectionTitle
                    textSize = HEADER_TEXT_SIZE_SP
                    setTypeface(null, Typeface.BOLD)
                    val topPadding = if (index == 0) 0 else headerPaddingTop
                    setPadding(0, topPadding, 0, headerPaddingBottom)
                }
            layout.addView(header)

            val gridLayout = GridLayout(this).apply { columnCount = GRID_COLUMN_COUNT }

            for ((label, keyCode) in buttons) {
                val button =
                    Button(this).apply {
                        text = label
                        textSize = BUTTON_TEXT_SIZE_SP
                        setPadding(buttonPaddingH, buttonPaddingV, buttonPaddingH, buttonPaddingV)
                        setOnClickListener {
                            try {
                                val intent = Intent(ACTION_SIMULATE_KEY)
                                intent.putExtra(EXTRA_KEY_CODE, keyCode)
                                sendBroadcast(intent)
                            } catch (e: Exception) {
                                AlertDialog.Builder(this@DriverUIDebugActivity)
                                    .setTitle("Error sending broadcast")
                                    .setMessage(e.message ?: "Unknown error occurred")
                                    .setPositiveButton("OK", null)
                                    .show()
                            }
                        }
                    }
                val params =
                    GridLayout.LayoutParams(
                            GridLayout.spec(GridLayout.UNDEFINED, 1f),
                            GridLayout.spec(GridLayout.UNDEFINED, 1f),
                        )
                        .apply {
                            width = 0
                            setMargins(buttonMargin, buttonMargin, buttonMargin, buttonMargin)
                        }
                gridLayout.addView(button, params)
            }
            layout.addView(gridLayout)
        }

        scrollView.addView(layout)
        setContentView(scrollView)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(errorReceiver)
    }

    companion object {
        private const val ACTION_SIMULATE_KEY = "com.android.car.driverui.SIMULATE_KEY"
        private const val ACTION_SIMULATE_KEY_ERROR = "com.android.car.driverui.SIMULATE_KEY_ERROR"
        private const val EXTRA_KEY_CODE = "keyCode"
        private const val EXTRA_ERROR_MESSAGE = "errorMessage"

        private const val GRID_COLUMN_COUNT = 2

        private const val HEADER_TEXT_SIZE_SP = 34f
        private const val BUTTON_TEXT_SIZE_SP = 25f

        private const val OUTER_PADDING_DP = 48
        private const val BUTTON_PADDING_V_DP = 20
        private const val BUTTON_PADDING_H_DP = 16
        private const val BUTTON_MARGIN_DP = 8
        private const val HEADER_PADDING_TOP_DP = 36
        private const val HEADER_PADDING_BOTTOM_DP = 16
    }
}
