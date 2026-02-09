/*
 * Copyright (C) 2025 The Android Open Source Project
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
import android.content.res.Resources
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.appcard.host.AppCardHost
import com.android.car.driverui.R
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class AppCardViewModelTest {

    @get:Rule val instantTaskExecutorRule = InstantTaskExecutorRule()

    @Mock private lateinit var mockAppCardHost: AppCardHost

    @Mock private lateinit var mockServiceManager: AppCardServiceManager

    @Mock private lateinit var mockStateFactory: AppCardContainerStateFactory

    @Mock private lateinit var mockEmptyState: AppCardContainerState

    @Mock private lateinit var mockApplication: Application

    @Mock private lateinit var mockResources: Resources

    private lateinit var viewModel: AppCardViewModel

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        // Mock Resources
        whenever(mockApplication.resources).thenReturn(mockResources)
        whenever(mockResources.getInteger(R.integer.app_card_api_level)).thenReturn(1)
        whenever(mockResources.getInteger(R.integer.app_card_update_rate_ms)).thenReturn(1000)
        whenever(mockResources.getInteger(R.integer.app_card_fast_update_rate_ms)).thenReturn(500)
        whenever(mockResources.getBoolean(R.bool.app_card_is_interactable)).thenReturn(false)
        whenever(mockResources.getInteger(R.integer.app_card_image_size_px)).thenReturn(100)
        whenever(mockResources.getInteger(R.integer.app_card_button_image_size_px)).thenReturn(50)
        whenever(mockResources.getInteger(R.integer.app_card_header_image_size_px)).thenReturn(50)
        whenever(mockResources.getInteger(R.integer.app_card_min_buttons)).thenReturn(2)

        // Mock initial cards array with VALID strings
        whenever(mockResources.getStringArray(R.array.initial_app_cards))
            .thenReturn(arrayOf("com.example : Card1 : Comp1", "com.example : Card2 : Comp2"))

        whenever(mockStateFactory.getEmptyImageAppCard(any(), any())).thenReturn(mockEmptyState)

        viewModel = AppCardViewModel(mockApplication)
        viewModel.setService(mockServiceManager)
        viewModel.setStateFactory(mockStateFactory)
    }

    /** Verifies that setting the host registers the listener and requests initial cards. */
    @Test
    fun testSetAppCardHost_registersListenerAndRequestsInitialCards() {
        viewModel.setAppCardHost(mockAppCardHost)

        verify(mockAppCardHost).registerListener(viewModel)

        // Check if initial cards are requested
        // We provided 2 valid strings, so requestAppCard should be called 2 times
        verify(mockAppCardHost, Mockito.times(2)).requestAppCard(any(), any(), any())
        verify(mockServiceManager).sendAppCardOrder(any())
    }

    /** Verifies that updating the card list requests new cards and updates the service. */
    @Test
    fun testUpdate_updatesAppCards() {
        // Setup initial state
        viewModel.setAppCardHost(mockAppCardHost)
        Mockito.reset(mockAppCardHost)

        // Update with new list (reusing valid format)
        val newOrder = listOf("com.example : Card3 : Comp3")
        viewModel.update(newOrder)

        // updateAppCards logic:
        // for each id in newOrder: getIdentifier -> if not in keysIndex, add empty card ->
        // requestAppCard
        // We expect interaction
        verify(mockAppCardHost, Mockito.atLeastOnce()).requestAppCard(any(), any(), any())
    }

    /** Tests that [AppCardViewModel.onComponentReceived] updates the corresponding app card. */
    @Test
    fun testOnComponentReceived_updatesCard() {
        viewModel.setAppCardHost(mockAppCardHost)

        val component =
            Mockito.mock(com.android.car.appcard.host.AppCardComponentContainer::class.java)
        val identifier =
            Mockito.mock(com.android.car.appcard.host.ApplicationIdentifier::class.java)
        whenever(component.appId).thenReturn(identifier)
        // Key format: "part1 : part2 : part3".
        // Logic splits by " : ".
        // If part1 and part2 form the AppId string representation, and part3 is CardId.
        // We need identifier.toString() to return "com.example : Card1" if we want to match
        // "com.example : Card1 : Comp1".
        whenever(identifier.toString()).thenReturn("com.example : Card1")
        whenever(component.appCardId).thenReturn("Comp1")

        // We need to ensure the card exists first. "com.example : Card1 : Comp1" was in initial
        // list.

        viewModel.onComponentReceived(component)

        // Verify update was called on the card state?
        // AppCardViewModel calls appCards[it].update(component)
        // appCards elements are stateFactory.getEmptyImageAppCard... which returns mocks in our
        // case?
        // In setUp: whenever(mockStateFactory.getEmptyImageAppCard(any(),
        // any())).thenReturn(mockEmptyState)

        verify(mockEmptyState, Mockito.atLeastOnce()).update(component)
    }

    /** Tests that [AppCardViewModel.onProviderRemoved] removes the associated cards. */
    @Test
    fun testOnProviderRemoved_removesCard() {
        viewModel.setAppCardHost(mockAppCardHost)

        // We have "com.example" in the list.

        // Mock identifier for the existing card
        val mockIdentifier =
            Mockito.mock(com.android.car.appcard.host.ApplicationIdentifier::class.java)
        whenever(mockEmptyState.identifier)
            .thenReturn(androidx.compose.runtime.mutableStateOf(mockIdentifier))
        whenever(mockIdentifier.containsPackage("com.example")).thenReturn(true)

        // Assume authority is null to remove all from package
        viewModel.onProviderRemoved("com.example", null)

        // Verify list size decreased?
        // Initial list had 2 items.
        // We can't easily check appCards size because it's a SnapshotStateList and might be tricky
        // in unit test without composition?
        // But basic list operations work.
        // We can verify that we tried to remove usage of the key?

        // Or simply check that appCards is empty if both cards matched?
        // Let's assume matches.

        // The viewModel.appCards list should be modified.
        // Asserting on size might be flaky if update logic is complex, but let's try.
        assertEquals(0, viewModel.appCards.size)
    }

    /**
     * Tests that [AppCardViewModel.onPackageCommunicationError] logs the error (does not crash).
     */
    @Test
    fun testOnPackageCommunicationError_logsError() {
        val identifier =
            Mockito.mock(com.android.car.appcard.host.ApplicationIdentifier::class.java)
        val exception = RuntimeException("Test Error")

        viewModel.onPackageCommunicationError(identifier, exception)

        // Just verify no crash
    }

    /** Tests shifting app cards logic. */
    @Test
    fun testShiftAppCards_updatesOrder() {
        viewModel.setAppCardHost(mockAppCardHost)
        // Populate availableCardIds
        viewModel.update(listOf("com.example : Card1 : Comp1", "com.example : Card2 : Comp2"))
        Mockito.reset(mockAppCardHost)

        viewModel.shiftAppCards()

        // Shift logic triggers updateAppCards, which requests cards again
        verify(mockAppCardHost, Mockito.atLeastOnce()).requestAppCard(any(), any(), any())
    }
}
