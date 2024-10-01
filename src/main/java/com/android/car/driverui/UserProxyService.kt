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

package com.android.car.driverui

import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.RemoteCallbackList
import android.os.RemoteException
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.Observer

/**
 * A proxy for accessing data across user boundaries.
 *
 * DriverUI runs as user 0. In order to access data for the current user - i.e. user 10, 11 etc.,
 * the UserProxyService is started as that user and the service then accesses Media and Phone
 * related data and events.
 *
 * The service is restarted when the user is changed.
 */
class UserProxyService : LifecycleService() {
    private lateinit var binder: Binder
    private lateinit var proxyServiceImpl: UserProxyServiceImpl
    private lateinit var mediaProxy: MediaHelper
    private lateinit var mediaDataObserver: Observer<MediaData>
    private lateinit var phoneProxy: PhoneHelper
    private lateinit var phoneDataObserver: Observer<PhoneData>

    // Implementation of IUserProxyService
    inner class UserProxyServiceImpl : IUserProxyService.Stub() {
        // Callbacks registered by clients of the UserProxyService
        private val callbacks: RemoteCallbackList<IUserProxyServiceCallback> =
            RemoteCallbackList<IUserProxyServiceCallback>()

        override fun registerCallback(cbk: IUserProxyServiceCallback?) {
            callbacks.register(cbk)
        }

        override fun unregisterCallback(cbk: IUserProxyServiceCallback?) {
            callbacks.unregister(cbk)
        }

        fun onMediaDataUpdated(data: MediaData) {
            val bb = callbacks.beginBroadcast()
            for (i in 0 until bb) {
                try {
                    callbacks.getBroadcastItem(i).onMediaDataUpdated(data)
                } catch (e: RemoteException) {
                    Log.e(TAG, "onMediaDataUpdated error: $e")
                    // The RemoteCallbackList will take care of removing
                    // the dead object for us.
                }
            }
            callbacks.finishBroadcast()
        }

        fun onPhoneDataUpdated(data: PhoneData) {
            val bb = callbacks.beginBroadcast()
            for (i in 0 until bb) {
                try {
                    callbacks.getBroadcastItem(i).onPhoneDataUpdated(data)
                } catch (e: RemoteException) {
                    Log.e(TAG, "onPhoneDataUpdated error: $e")
                    // The RemoteCallbackList will take care of removing
                    // the dead object for us.
                }
            }
            callbacks.finishBroadcast()
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "onCreate")

        proxyServiceImpl = UserProxyServiceImpl()
        binder = proxyServiceImpl
        mediaProxy = MediaHelper(this, application)
        mediaDataObserver = Observer { data -> mediaDataUpdated(data) }
        mediaProxy.mediaDataLiveData.observe(this, mediaDataObserver)

        phoneProxy = PhoneHelper(this, application)
        phoneDataObserver = Observer { data -> phoneDataUpdated(data) }
        phoneProxy.phoneDataLiveData.observe(this, phoneDataObserver)
    }

    private fun mediaDataUpdated(mediaData: MediaData) {
        Log.i(TAG, "mediaDataUpdated")
        proxyServiceImpl.onMediaDataUpdated(mediaData)
    }

    private fun phoneDataUpdated(phoneData: PhoneData) {
        Log.i(TAG, "phoneDataUpdated")
        proxyServiceImpl.onPhoneDataUpdated(phoneData)
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    companion object {
        private const val TAG = "UserProxyService"
    }
}
