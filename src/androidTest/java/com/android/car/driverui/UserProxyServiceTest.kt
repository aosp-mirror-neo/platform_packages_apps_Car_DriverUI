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

package com.android.car.driverui

import android.os.IBinder
import android.os.RemoteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/**
 * Unit tests for [UserProxyService].
 *
 * Tests the service lifecycle, binding, and the internal Stub implementation for handling callbacks
 * and media data updates.
 */
@RunWith(AndroidJUnit4::class)
class UserProxyServiceTest {

    @Mock private lateinit var mockCallback: IUserProxyServiceCallback

    @Mock private lateinit var mockBinder: IBinder

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        whenever(mockCallback.asBinder()).thenReturn(mockBinder)
    }

    @Test
    @androidx.test.annotation.UiThreadTest
    fun testUserProxyServiceImpl_registerCallback() {
        val service = UserProxyService()
        val binder = service.UserProxyServiceImpl()

        binder.registerCallback(mockCallback)

        val mediaData = MediaData().apply { title = "Test" }
        binder.onMediaDataUpdated(mediaData)

        verify(mockCallback).onMediaDataUpdated(mediaData)
    }

    @Test
    @androidx.test.annotation.UiThreadTest
    fun testUserProxyServiceImpl_unregisterCallback() {
        val service = UserProxyService()
        val binder = service.UserProxyServiceImpl()

        binder.registerCallback(mockCallback)
        binder.unregisterCallback(mockCallback)

        val mediaData = MediaData().apply { title = "Test" }
        binder.onMediaDataUpdated(mediaData)

        // Should NOT be called
        org.mockito.Mockito.verify(mockCallback, org.mockito.Mockito.never())
            .onMediaDataUpdated(any())
    }

    @Test
    @androidx.test.annotation.UiThreadTest
    fun testUserProxyServiceImpl_broadcastsToMultipleCallbacks() {
        val service = UserProxyService()
        val binder = service.UserProxyServiceImpl()

        val cb1 = mock<IUserProxyServiceCallback>()
        val cb2 = mock<IUserProxyServiceCallback>()
        val binder1 = mock<IBinder>()
        val binder2 = mock<IBinder>()

        whenever(cb1.asBinder()).thenReturn(binder1)
        whenever(cb2.asBinder()).thenReturn(binder2)

        binder.registerCallback(cb1)
        binder.registerCallback(cb2)

        val mediaData = MediaData().apply { artist = "Artist" }
        binder.onMediaDataUpdated(mediaData)

        verify(cb1).onMediaDataUpdated(mediaData)
        verify(cb2).onMediaDataUpdated(mediaData)
    }

    @Test
    @androidx.test.annotation.UiThreadTest
    fun testUserProxyServiceImpl_handlesRemoteException() {
        val service = UserProxyService()
        val binder = service.UserProxyServiceImpl()

        val cb1 = mock<IUserProxyServiceCallback>()
        whenever(cb1.asBinder()).thenReturn(mockBinder)
        // Mock throwing exception
        whenever(cb1.onMediaDataUpdated(any())).thenThrow(RemoteException("Dead"))

        binder.registerCallback(cb1)

        val mediaData = MediaData()
        // Should catch exception and log, not crash
        binder.onMediaDataUpdated(mediaData)
    }
}
