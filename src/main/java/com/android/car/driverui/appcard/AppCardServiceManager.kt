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

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.UserHandle
import android.util.Log
import com.android.car.appcard.AppCardContext

/** Used to communicate with AppCardService */
class AppCardServiceManager(private val context: Context) {
    private val handler = IncomingHandler(Looper.getMainLooper())
    private var messenger = Messenger(handler)
    private var serviceMessenger: Messenger? = null
    private var latestAppCardContext: AppCardContext? = null
    private var latestAppCardOrder: List<String>? = null
    private val serviceConnection: ServiceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                logIfDebuggable("onServiceConnected")
                serviceMessenger = Messenger(service)
                latestAppCardOrder?.let { sendAppCardOrder(it) }
                latestAppCardContext?.let { sendAppCardContext(it) }
                askServiceToSendAppCardOrderUpdates()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                logIfDebuggable("onServiceDisconnected")
                serviceMessenger = null
            }

            override fun onBindingDied(name: ComponentName?) {
                logIfDebuggable("onBindingDied")
                bind()
            }
        }

    fun bind() {
        val launchIntent = Intent()
        launchIntent.action = SERVICE_ACTION
        launchIntent.setPackage(SERVICE_PKG)
        context.startService(launchIntent)?.flattenToString()?.let {
            logIfDebuggable("service started: $it")
        }
        val bound =
            context.bindServiceAsUser(
                launchIntent,
                serviceConnection,
                Context.BIND_AUTO_CREATE,
                UserHandle.SYSTEM,
            )
        logIfDebuggable("bound: $bound")
    }

    fun unbind() {
        context.unbindService(serviceConnection)
    }

    fun registerAppCardOrderListener(listener: AppCardOrderListener) {
        handler.appCardOrderListener = listener
    }

    fun sendAppCardContext(appCardContext: AppCardContext) {
        latestAppCardContext = appCardContext
        serviceMessenger?.let {
            val h = null
            val msg =
                Message.obtain(
                    h,
                    MessageType.MSG_SEND_CONTEXT_UPDATE.type,
                    appCardContext.toBundle(),
                )
            it.send(msg)
        }
    }

    fun sendAppCardOrder(appCardOrder: List<String>) {
        latestAppCardOrder = appCardOrder
        serviceMessenger?.let {
            val bundle = Bundle()
            bundle.putStringArrayList(KEY_APP_CARD_ORDER, ArrayList(appCardOrder))
            val h = null
            val msg = Message.obtain(h, MessageType.MSG_SEND_APP_CARD_UPDATE.type, bundle)
            it.send(msg)
        }
    }

    fun unregisterAppCardOrderListener() {
        serviceMessenger?.send(getMessageWithHostId(MessageType.MSG_UNREGISTER_APP_CARD_LISTENER))
    }

    private fun askServiceToSendAppCardOrderUpdates() {
        serviceMessenger?.send(getMessageWithHostId(MessageType.MSG_REGISTER_APP_CARD_LISTENER))
    }

    private fun getMessageWithHostId(type: MessageType): Message {
        val h = null
        val msg = Message.obtain(h, type.type)
        val bundle = Bundle()
        bundle.putString(KEY_APP_CARD_HOST_ID, context.packageName)
        msg.obj = bundle
        msg.replyTo = messenger
        return msg
    }

    private class IncomingHandler(looper: Looper) : Handler(looper) {
        var appCardOrderListener: AppCardOrderListener? = null

        override fun handleMessage(msg: Message) {
            super.handleMessage(msg)
            val msgType = MessageType.fromInt(msg.what)
            when (msgType) {
                MessageType.MSG_SEND_APP_CARD_UPDATE -> {
                    (msg.obj as Bundle).getStringArrayList(KEY_APP_CARD_ORDER)?.let {
                        appCardOrderListener?.update(it)
                    }
                }
                else -> return
            }
        }
    }

    private fun logIfDebuggable(msg: String) {
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, msg)
        }
    }

    interface AppCardOrderListener {
        fun update(appCardIds: List<String>)
    }

    internal enum class MessageType(val type: Int) {
        MSG_REGISTER_CONTEXT_LISTENER(0),
        MSG_REGISTER_APP_CARD_LISTENER(1),
        MSG_SEND_APP_CARD_UPDATE(2),
        MSG_SEND_CONTEXT_UPDATE(3),
        MSG_UNREGISTER_CONTEXT_LISTENER(4),
        MSG_UNREGISTER_APP_CARD_LISTENER(5);

        companion object {
            fun fromInt(value: Int) = MessageType.entries.first { it.type == value }
        }
    }

    companion object {
        private const val KEY_APP_CARD_ORDER = "appCardOrder"
        private const val KEY_APP_CARD_HOST_ID = "appCardHostId"
        private const val TAG = "AppCardServiceManager"
        private const val SERVICE_ACTION = "com.android.systemui.car.appcard.AppCardService"
        private const val SERVICE_PKG = "com.android.systemui"
    }
}
