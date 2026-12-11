package com.kira.shell.shizuku

import android.content.Context
import android.content.Intent
import rikka.shizuku.Shizuku

object ShizukuManager {
    const val PERMISSION_REQUEST_CODE = 4107
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun isReady(): Boolean = ShizukuShell.isReady()
    fun isAvailable(): Boolean = ShizukuShell.isAvailable()
    fun isPermissionGranted(): Boolean = ShizukuShell.isPermissionGranted()

    fun requestPermission() {
        if (!isAvailable()) return
        if (isPermissionGranted()) return
        runCatching {
            if (Shizuku.isPreV11()) {
                // Legacy Shizuku versions grant permission in the Shizuku app itself.
            } else {
                Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
            }
        }
    }

    fun openShizukuApp(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    fun connectOrRequest(context: Context): String = when {
        isReady() -> "Shizuku is active. Commands run as ADB shell (UID ${ShizukuShell.shizukuUid()}), not root."
        isAvailable() -> {
            requestPermission()
            "Permission requested. Confirm Kira in Shizuku."
        }
        openShizukuApp(context) -> "Shizuku app opened. Start it and grant Kira permission."
        else -> "Shizuku is not installed. Install/start Shizuku, then return to Kira."
    }
}
