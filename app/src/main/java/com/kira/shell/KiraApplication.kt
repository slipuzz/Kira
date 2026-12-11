package com.kira.shell

import android.app.Application

class KiraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Shizuku binder listeners are installed by KiraViewModel when the UI starts.
    }
}
