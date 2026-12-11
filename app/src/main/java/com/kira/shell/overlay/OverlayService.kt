package com.kira.shell.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.kira.shell.MainActivity
import com.kira.shell.R
import com.kira.shell.system.DeviceInfoReader
import kotlin.math.roundToInt

class OverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var fpsView: TextView? = null
    private var tempView: TextView? = null
    private var currentView: TextView? = null
    private var statusView: TextView? = null

    private val handler = Handler(Looper.getMainLooper())
    private val choreographer = Choreographer.getInstance()

    private var frameCount = 0
    private var lastFpsTimestamp = SystemClock.elapsedRealtime()
    private var currentFps = 0
    private var accentColor: Int = OverlayController.accentToAndroidColor(DEFAULT_ACCENT)

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            frameCount++
            choreographer.postFrameCallback(this)
        }
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val elapsedSeconds = ((now - lastFpsTimestamp).coerceAtLeast(1)) / 1000f
            currentFps = (frameCount / elapsedSeconds).roundToInt()
            frameCount = 0
            lastFpsTimestamp = now
            updateOverlayText()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        accentColor = intent?.getIntExtra(EXTRA_ACCENT_COLOR, accentColor) ?: accentColor
        startForeground(NOTIFICATION_ID, buildNotification())
        if (overlayView == null) createOverlay()
        updateOverlayText()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createOverlay() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            elevation = dp(18).toFloat()
            background = GradientDrawable().apply {
                setColor(OverlayController.transparentBlack(190))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), accentColor)
            }
            runCatching {
                setRenderEffect(
                    RenderEffect.createBlurEffect(
                        dp(8).toFloat(),
                        dp(8).toFloat(),
                        Shader.TileMode.CLAMP,
                    ),
                )
            }
        }

        val title = TextView(this).apply {
            text = getString(R.string.overlay_title)
            setTextColor(accentColor)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }

        fpsView = metricView()
        tempView = metricView()
        currentView = metricView()
        statusView = metricView().apply { textSize = 11f }

        root.addView(title)
        root.addView(fpsView)
        root.addView(tempView)
        root.addView(currentView)
        root.addView(statusView)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(14)
            y = dp(96)
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager?.addView(root, params)
        overlayView = root

        choreographer.postFrameCallback(frameCallback)
        handler.post(updateRunnable)
    }

    private fun metricView(): TextView = TextView(this).apply {
        setTextColor(android.graphics.Color.WHITE)
        textSize = 12f
        setPadding(0, dp(4), 0, 0)
        typeface = Typeface.MONOSPACE
    }

    private fun updateOverlayText() {
        val batteryIntent = runCatching {
            registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val temperatureRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempC = temperatureRaw?.takeIf { it != Int.MIN_VALUE && it >= 0 }?.let { it / 10f }

        val currentMa = DeviceInfoReader.readBatteryCurrentMa(this)

        val temperatureValue = tempC?.let { "%.1f°C".format(it) } ?: getString(R.string.overlay_temp_na)
        val currentValue = currentMa?.let { "%.0f mA".format(it) } ?: getString(R.string.overlay_current_na)
        fpsView?.text = getString(R.string.overlay_fps, currentFps)
        tempView?.text = getString(R.string.overlay_temperature, temperatureValue)
        currentView?.text = getString(R.string.overlay_current, currentValue)
        statusView?.text = getString(R.string.overlay_safe)
    }

    private fun stopOverlay() {
        handler.removeCallbacks(updateRunnable)
        choreographer.removeFrameCallback(frameCallback)
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        overlayView = null
        fpsView = null
        tempView = null
        currentView = null
        statusView = null
        windowManager = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_title),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.overlay_content)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kira_foreground)
            .setContentTitle(getString(R.string.overlay_title))
            .setContentText(getString(R.string.overlay_content))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    companion object {
        const val EXTRA_ACCENT_COLOR = "extra_accent_color"
        private const val CHANNEL_ID = "kira_overlay_monitor"
        private const val NOTIFICATION_ID = 4107
        private const val DEFAULT_ACCENT = 0xFF7C4DFF
    }
}
