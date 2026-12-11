package com.kira.shell

import android.app.Application
import com.kira.shell.shizuku.ShizukuShell

class KiraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ShizukuShell.initialize(this)
        // Shizuku binder listeners are installed by KiraViewModel when the UI starts.
    }
}
