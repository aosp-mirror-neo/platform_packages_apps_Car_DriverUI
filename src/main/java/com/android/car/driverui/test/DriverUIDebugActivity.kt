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
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView

class DriverUIDebugActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scrollView = ScrollView(this)
        val layout =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 32, 32, 32)
            }

        val buttons =
            listOf(
                "Change to Maps variant" to KeyEvent.KEYCODE_X,
                "Change Theme to MaterialTheme (1)" to KeyEvent.KEYCODE_1,
                "Change Theme to CustomTheme (2)" to KeyEvent.KEYCODE_2,
                "Change Theme to LocalMaterialTheme (3)" to KeyEvent.KEYCODE_3,
                "Change Theme to LocalCustomTheme (4)" to KeyEvent.KEYCODE_4,
                "Change Theme to MaterialYou (5)" to KeyEvent.KEYCODE_5,
                "Disable Heartbeats (N)" to KeyEvent.KEYCODE_N,
                "Enable Heartbeats (H)" to KeyEvent.KEYCODE_H,
                "Toggle Retro/Modern (V)" to KeyEvent.KEYCODE_V,
                "Toggle Compact/Thin (W)" to KeyEvent.KEYCODE_W,
            )

        for ((label, keyCode) in buttons) {
            val button =
                Button(this).apply {
                    text = label
                    textSize = 20f
                    setOnClickListener {
                        val intent = Intent("com.android.car.driverui.SIMULATE_KEY")
                        intent.putExtra("keyCode", keyCode)
                        sendBroadcast(intent)
                    }
                }
            layout.addView(button)
        }

        scrollView.addView(layout)
        setContentView(scrollView)
    }
}
