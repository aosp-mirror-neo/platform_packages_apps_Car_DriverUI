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
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import com.android.car.appcard.host.AppCardHost
import com.android.car.driverui.R
import com.android.designcompose.ReplacementContent
import com.android.designcompose.common.DesignDocId

/** Sets up [AppCardHost] and [AppCardViewModel] to show app cards */
class AppCardPresenter(
    private val viewModel: AppCardViewModel,
    service: AppCardServiceManager,
    context: Context,
    private val designDocId: DesignDocId,
    appCardHostFactory: (Context) -> AppCardHost = {
        AppCardHost(
            it,
            it.resources.getInteger(R.integer.app_card_update_rate_ms),
            it.resources.getInteger(R.integer.app_card_fast_update_rate_ms),
            ContextCompat.getMainExecutor(it),
        )
    },
) {
    private val stateFactory: AppCardContainerStateFactory
    private val appCardHost: AppCardHost

    init {
        stateFactory = AppCardContainerStateFactory(context)
        viewModel.setStateFactory(stateFactory)
        appCardHost = appCardHostFactory(context)
        viewModel.setService(service)
        viewModel.setAppCardHost(appCardHost)
        service.registerAppCardOrderListener(viewModel)
    }

    @Composable
    fun showAppCards(): ReplacementContent {
        val appCards = remember { viewModel.appCards }
        return ReplacementContent(
            count = appCards.size,
            content = { { appCards[it].AppCard(designDocId) } },
        )
    }

    fun updateUserContext(userContext: Context) {
        viewModel.appCards.forEach { it.updateUserContext(userContext) }
    }

    companion object {
        private const val TAG = "AppCardPresenter"
    }
}
