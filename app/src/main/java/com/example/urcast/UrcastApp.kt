package com.example.urcast

import android.app.Application
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.remote.TokenStore

class UrcastApp : Application() {
    override fun onCreate() {
        super.onCreate()

        TokenStore.init(this)
        TokenManager.restore()
    }
}
