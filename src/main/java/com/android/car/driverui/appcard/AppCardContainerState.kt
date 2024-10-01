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

package com.android.car.driverui.appcard

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import com.android.car.appcard.component.Component
import com.android.car.appcard.host.AppCardComponentContainer
import com.android.car.appcard.host.AppCardContainer
import com.android.car.appcard.host.ApplicationIdentifier
import com.android.designcompose.common.DesignDocId

/**
 * An interface that represents a jetpack compose specific stateful representation of an
 * [AppCardContainer]
 */
interface AppCardContainerState {
    var identifier: MutableState<ApplicationIdentifier>

    val appCardId: String

    fun update(other: AppCardContainer): Boolean

    fun update(other: AppCardComponentContainer): Boolean

    fun update(component: Component): Boolean

    @Composable fun AppCard(designDocId: DesignDocId)

    fun updateUserContext(userContext: Context)
}
