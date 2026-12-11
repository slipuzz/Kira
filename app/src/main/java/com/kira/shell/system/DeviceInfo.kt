package com.kira.shell.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlin.math.roundToInt

data class DeviceSummary(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdkInt: Int,
    val cpu: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val batteryTemperatureC: Float?,
    val batteryCurrentMa: Float?,
    val processorCount: Int,
    val hyperOsHint: Boolean,
) {
    val ramUsedMb: Long
        get() = (totalRamMb - availableRamMb).coerceAtLeast(0)
}

object DeviceInfoReader {
    fun read(context: Context): DeviceSummary {
        val appContext = context.applicationContext
        val memoryInfo = ActivityManager.MemoryInfo()
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        activityManager.getMemoryInfo(memoryInfo)

        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val temperatureRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val batteryTemperatureC = temperatureRaw
            ?.takeIf { it != Int.MIN_VALUE && it >= 0 }
            ?.let { it / 10f }

        val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val currentMicroAmps = runCatching {
            batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrDefault(Long.MIN_VALUE)
        val batteryCurrentMa = currentMicroAmps
            .takeIf { it != Long.MIN_VALUE }
            ?.let { it / 1000f }

        val fingerprint = listOf(
            Build.MANUFACTURER,
            Build.BRAND,
            Build.PRODUCT,
            Build.DEVICE,
            Build.DISPLAY,
            Build.HOST,
        ).joinToString(" ").lowercase()

        return DeviceSummary(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            cpu = readCpuName(),
            totalRamMb = memoryInfo.totalMem / (1024L * 1024L),
            availableRamMb = memoryInfo.availMem / (1024L * 1024L),
            batteryTemperatureC = batteryTemperatureC,
            batteryCurrentMa = batteryCurrentMa,
            processorCount = Runtime.getRuntime().availableProcessors(),
            hyperOsHint = fingerprint.contains("xiaomi") ||
                fingerprint.contains("redmi") ||
                fingerprint.contains("poco") ||
                fingerprint.contains("hyperos") ||
                fingerprint.contains("miui"),
        )
    }

    fun readBatteryTemperatureC(context: Context): Float? {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val raw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: return null
        if (raw == Int.MIN_VALUE || raw < 0) return null
        return raw / 10f
    }

    fun readBatteryCurrentMa(context: Context): Float? {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val value = runCatching { batteryManager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }
            .getOrDefault(Long.MIN_VALUE)
        if (value == Long.MIN_VALUE) return null
        return value / 1000f
    }

    fun roundToStep(value: Float, step: Float): Float =
        (value / step).roundToInt() * step

    private fun readCpuName(): String {
        // Android 12+ exposes the actual SoC model; /proc/cpuinfo can be empty or restricted.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val socModel = Build.SOC_MODEL.trim()
            if (socModel.isNotBlank() && socModel != "0" && !socModel.equals("unknown", ignoreCase = true)) {
                return socModel
            }
        }

        val hardware = Build.HARDWARE.trim()
        if (hardware.isNotBlank() && hardware != "0" && !hardware.equals("unknown", ignoreCase = true)) {
            return hardware
        }
        return ""
    }
}
