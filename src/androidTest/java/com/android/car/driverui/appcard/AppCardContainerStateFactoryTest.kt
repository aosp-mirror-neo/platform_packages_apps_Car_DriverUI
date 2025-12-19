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
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.appcard.ImageAppCard
import com.android.car.appcard.host.AppCardContainer
import com.android.car.appcard.host.ApplicationIdentifier
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@RunWith(AndroidJUnit4::class)
class AppCardContainerStateFactoryTest {

    @Mock private lateinit var mockContext: Context

    private lateinit var factory: AppCardContainerStateFactory

    @Mock private lateinit var mockResources: android.content.res.Resources

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        whenever(mockContext.resources).thenReturn(mockResources)
        whenever(mockResources.getDimension(org.mockito.kotlin.any())).thenReturn(10f)
        factory = AppCardContainerStateFactory(mockContext)
    }

    @Test
    fun testGetState_withImageAppCard_returnsImageState() {
        val container = mock<AppCardContainer>()
        val imageAppCard = mock<ImageAppCard>()
        val identifier = mock<ApplicationIdentifier>()

        whenever(container.appCard).thenReturn(imageAppCard)
        whenever(container.appId).thenReturn(identifier)
        whenever(imageAppCard.id).thenReturn("card_id")

        val state = factory.getState(container)

        assertNotNull(state)
        assertTrue(state is ImageAppCardContainerState)
    }

    @Test
    fun testGetState_withUnknownAppCard_returnsNull() {
        val container = mock<AppCardContainer>()
        // returns null or unknown type by default mock

        val state = factory.getState(container)

        assertNull(state)
    }

    @Test
    fun testGetEmptyImageAppCard_returnsValidState() {
        val identifier = mock<ApplicationIdentifier>()
        val state = factory.getEmptyImageAppCard(identifier, "id")

        assertNotNull(state)
        assertTrue(state is ImageAppCardContainerState)
        // could check if id matches
    }
}
