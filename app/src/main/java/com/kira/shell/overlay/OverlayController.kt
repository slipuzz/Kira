package com.kira.shell.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.provider.Settings

object OverlayController {
    fun canDraw(context: Context): Boolean = Settings.canDrawOverlays(context.applicationContext)

    fun permissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun requestPermission(context: Context) {
        runCatching { context.startActivity(permissionIntent(context)) }
    }

    fun start(context: Context, accentColor: Long): Boolean {
        if (!canDraw(context)) return false
        val intent = Intent(context, OverlayService::class.java).apply {
            putExtra(OverlayService.EXTRA_ACCENT_COLOR, accentColor.toInt())
        }
        return runCatching {
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        }.getOrDefault(false)
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, OverlayService::class.java))
    }

    fun accentToAndroidColor(accentColor: Long): Int = accentColor.toInt()

    fun transparentBlack(alpha: Int): Int = Color.argb(alpha, 12, 14, 22)
}
