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

import android.content.Context
import android.content.res.Resources
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.appcard.ImageAppCard
import com.android.car.appcard.host.AppCardContainer
import com.android.car.appcard.host.ApplicationIdentifier
import com.android.car.driverui.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class ImageAppCardContainerStateTest {

    @Mock private lateinit var mockContext: Context
    @Mock private lateinit var mockResources: Resources
    @Mock private lateinit var mockAppCardContainer: AppCardContainer
    @Mock private lateinit var mockImageAppCard: ImageAppCard

    private lateinit var identifier: ApplicationIdentifier

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        whenever(mockContext.resources).thenReturn(mockResources)
        whenever(mockResources.getDimension(R.dimen.app_card_image_corner_radius)).thenReturn(8f)
        whenever(mockResources.getColor(R.color.app_card_image_tint, null)).thenReturn(0)

        identifier = ApplicationIdentifier("com.example", "Activity")
        whenever(mockAppCardContainer.appId).thenReturn(identifier)
        whenever(mockAppCardContainer.appCard).thenReturn(mockImageAppCard)
        whenever(mockImageAppCard.id).thenReturn("cardId")
    }

    @Test
    fun testUpdate_sameId_updatesState() {
        val state = ImageAppCardContainerState(identifier, "cardId", mockContext)

        // Mock new container with same ID
        val newContainer = mock(AppCardContainer::class.java)
        val newCard = mock(ImageAppCard::class.java)
        whenever(newContainer.appId).thenReturn(identifier)
        whenever(newContainer.appCard).thenReturn(newCard)
        whenever(newCard.id).thenReturn("cardId")

        whenever(newCard.primaryText).thenReturn("New Title")

        val result = state.update(newContainer)

        assertTrue("Update should succeed for matching IDs", result)
    }

    @Test
    fun testUpdate_diffId_fails() {
        val state = ImageAppCardContainerState(identifier, "cardId", mockContext)

        val newContainer = mock(AppCardContainer::class.java)
        val newId = ApplicationIdentifier("com.other", "Activity")
        whenever(newContainer.appId).thenReturn(newId)

        val result = state.update(newContainer)

        assertFalse("Update should fail for different IDs", result)
    }
}
