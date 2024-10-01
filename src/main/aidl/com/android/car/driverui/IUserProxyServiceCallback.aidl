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

package com.android.car.driverui;

import com.android.car.driverui.MediaData;
import com.android.car.driverui.PhoneData;
import android.os.Bundle;
import android.view.KeyEvent;

// Callback from the UserProxyService to the DriverUI.
oneway interface IUserProxyServiceCallback {
    // Media data update callback
    void onMediaDataUpdated(in MediaData data);

    // Phone data update callback
    void onPhoneDataUpdated(in PhoneData data);
}
