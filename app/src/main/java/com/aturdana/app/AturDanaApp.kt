package com.aturdana.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.aturdana.app.notification.NotificationHelper

class AturDanaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AppCompatDelegate.setDefaultNightMode(
            if (container.session.darkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        NotificationHelper.createChannel(this)
    }
}
