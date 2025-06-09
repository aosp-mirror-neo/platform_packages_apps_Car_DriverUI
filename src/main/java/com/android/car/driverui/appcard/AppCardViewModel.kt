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

import android.app.Application
import android.util.Log
import android.util.Size
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import com.android.car.appcard.AppCardContext
import com.android.car.appcard.host.AppCardComponentContainer
import com.android.car.appcard.host.AppCardContainer
import com.android.car.appcard.host.AppCardHost
import com.android.car.appcard.host.AppCardListener
import com.android.car.appcard.host.ApplicationIdentifier
import com.android.car.driverui.R
import kotlin.math.min

/**
 * Registers as an [AppCardListener] so that all views interacting with app cards get a single
 * source of truth
 */
class AppCardViewModel(application: Application) :
    AndroidViewModel(application), AppCardListener, AppCardServiceManager.AppCardOrderListener {
    private lateinit var appCardHost: AppCardHost
    private lateinit var stateFactory: AppCardContainerStateFactory
    private lateinit var service: AppCardServiceManager
    private val imageSize = application.resources.getInteger(R.integer.app_card_image_size_px)
    private val buttonImageSize =
        application.resources.getInteger(R.integer.app_card_button_image_size_px)
    private val headerImageSize =
        application.resources.getInteger(R.integer.app_card_header_image_size_px)
    private var offset = 0

    val appCardContext =
        AppCardContext(
            application.resources.getInteger(R.integer.app_card_api_level),
            application.resources.getInteger(R.integer.app_card_update_rate_ms),
            application.resources.getInteger(R.integer.app_card_fast_update_rate_ms),
            application.resources.getBoolean(R.bool.app_card_is_interactable),
            Size(imageSize, imageSize),
            Size(buttonImageSize, buttonImageSize),
            Size(headerImageSize, headerImageSize),
            application.resources.getInteger(R.integer.app_card_min_buttons),
        )
    private val keysIndex = mutableStateMapOf<String, Int>()
    private val availableCardIds = mutableListOf<String>()

    val appCards = mutableStateListOf<AppCardContainerState>()

    fun setService(appCardServiceManager: AppCardServiceManager) {
        service = appCardServiceManager
    }

    fun setAppCardHost(host: AppCardHost) {
        appCardHost = host
        appCardHost.registerListener(listener = this)

        val order = mutableListOf<String>()

        getApplication<Application>()
            .resources
            .getStringArray(R.array.initial_app_cards)
            .forEachIndexed { index, key ->
                getAppcardIdentifier(key)?.let {
                    val appId = it.first
                    val appCardId = it.second
                    keysIndex[key] = index
                    appCards.add(stateFactory.getEmptyImageAppCard(appId, appCardId))
                    appCardHost.requestAppCard(appCardContext, appId, appCardId)
                    order.add(key)
                }
            }
        service.sendAppCardOrder(order)
    }

    fun setStateFactory(factory: AppCardContainerStateFactory) {
        stateFactory = factory
    }

    override fun onAppCardReceived(appCard: AppCardContainer) {
        logIfDebuggable(msg = "onAppCardReceived: $appCard")

        synchronized(lock = keysIndex) {
            keysIndex.forEach { logIfDebuggable(msg = "${it.key}: ${it.value}") }
            // Get key to identify  app card
            val key = getKey(appCard)
            logIfDebuggable(msg = "key: $key")

            keysIndex[key]?.let {
                // Key must already exist
                val curAppCard = appCards[it]
                if (curAppCard.update(appCard)) {
                    appCards[it] = curAppCard
                }
            }
        }
    }

    override fun onComponentReceived(component: AppCardComponentContainer) {
        logIfDebuggable(msg = "onComponentReceived: $component")

        synchronized(lock = keysIndex) {
            keysIndex[getKey(component)]?.let { appCards[it].update(component) }
        }
    }

    /** A package has been removed from the system, remove all associated views */
    override fun onProviderRemoved(packageName: String, authority: String?) {
        logIfDebuggable(msg = "onProviderRemoved")
        synchronized(lock = keysIndex) {
            var index: Int? = null
            appCards.forEach {
                val identifier = it.identifier.value
                val isSamePackage = identifier.containsPackage(packageName)

                // if an entire package is removed authority will be null and we should remove every
                // app
                // card originating from that package regardless of its authority
                var isSameAuthority = true
                authority?.let { isSameAuthority = identifier.containsAuthority(authority) }
                val key = getKey(it)

                if (isSamePackage && isSameAuthority) {
                    logIfDebuggable(msg = "App card removed: ${it.appCardId}")
                    index = keysIndex.remove(key)
                    return@forEach
                }
            }
            index?.let {
                appCards.removeAt(it)
                keysIndex.clear()
                appCards.forEachIndexed { index, state ->
                    keysIndex[getKey(state as ImageAppCardContainerState)] = index
                }
            }
        }
    }

    /** A package has been added tp the system, refresh [AppCard]s if needed */
    override fun onProviderAdded(packageName: String, authority: String?) {
        logIfDebuggable(msg = "onProviderAdded")
        // no-op
    }

    /** An error has occurred when communicating with an [AppCardContentProvider] Handle error */
    override fun onPackageCommunicationError(
        identifier: ApplicationIdentifier,
        throwable: Throwable,
    ) = logIfDebuggable(msg = "onPackageCommunicationError: $identifier $throwable")

    private fun getKey(applicationIdentifier: ApplicationIdentifier, appCardId: String) =
        "$applicationIdentifier : $appCardId"

    private fun getKey(appCard: AppCardContainer) = "${appCard.appId} : ${appCard.appCard.id}"

    private fun getKey(component: AppCardComponentContainer) =
        "${component.appId} : ${component.appCardId}"

    private fun getKey(state: AppCardContainerState) =
        "${state.identifier.value} : ${state.appCardId}"

    private fun getAppcardIdentifier(key: String): Pair<ApplicationIdentifier, String>? {
        val split = key.split(KEY_DELIMITER)
        if (split.size != 3) {
            return null
        }
        return Pair(ApplicationIdentifier(split[1], split[0]), split[2])
    }

    private fun logIfDebuggable(msg: String) {
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, msg)
        }
    }

    override fun update(appCardIds: List<String>) {
        updateAvailableAppCardIds(appCardIds)
        updateAppCards(getAppCardList())
    }

    private fun updateAvailableAppCardIds(appCardIds: List<String>) {
        synchronized(lock = availableCardIds) {
            offset = 0
            availableCardIds.clear()
            availableCardIds.addAll(appCardIds)
        }
    }

    private fun updateAppCards(appCardIds: List<String>) {
        synchronized(lock = keysIndex) {
            logIfDebuggable("updateAppCards, visible cards: ${appCardIds.joinToString()}")
            logIfDebuggable("updateAppCards, available cards: ${availableCardIds.joinToString()}")
            logIfDebuggable("updateAppCards, offset: $offset")

            val newAppCards = mutableListOf<AppCardContainerState>()
            appCardIds.forEach { id ->
                getAppcardIdentifier(id)?.let {
                    keysIndex[id]?.let { index -> newAppCards.add(appCards[index]) }
                        ?: run {
                            newAppCards.add(stateFactory.getEmptyImageAppCard(it.first, it.second))
                        }
                    appCardHost.requestAppCard(appCardContext, it.first, it.second)
                }
            }

            keysIndex.clear()
            appCardIds.forEachIndexed { index, key -> keysIndex[key] = index }
            appCards.clear()
            appCards.addAll(newAppCards)
        }
    }

    fun shiftAppCards() {
        updateOffset()
        updateAppCards(getAppCardList())
    }

    private fun updateOffset() {
        offset++
        offset %= availableCardIds.size
    }

    private fun getAppCardList(): List<String> {
        synchronized(lock = availableCardIds) {
            val visibleCardCount = min(MAX_DISPLAYED_CARDS, availableCardIds.size)
            val shiftedCardList =
                availableCardIds.subList(offset, availableCardIds.size) +
                    availableCardIds.subList(0, offset)
            val visibleCardList = shiftedCardList.subList(0, visibleCardCount)
            return visibleCardList
        }
    }

    companion object {
        private const val MAX_DISPLAYED_CARDS = 3
        private const val TAG = "AppCardViewModel"
        private const val KEY_DELIMITER = " : "
    }
}
