package com.example.urcast

import android.app.Application
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.remote.TokenStore

class UrcastApp : Application() {
    override fun onCreate() {
        super.onCreate()

        TokenStore.init(this)
        TokenManager.restore()

        // Channels must exist before any notification is posted (Android 8+).
        NotificationHelper.createChannels(this)

        // Re-register the device token on every launch if it has rotated since
        // the last successful registration. No-op when there is no session.
        FcmTokenRegistrar.syncCurrentToken(this)
    }
}
