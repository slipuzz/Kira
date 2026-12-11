package com.kira.shell.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import java.io.File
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
            model = Build.MODEL.ifBlank { "POCO F6" },
            manufacturer = Build.MANUFACTURER.ifBlank { "Unknown" },
            androidVersion = Build.VERSION.RELEASE.ifBlank { "Unknown" },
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

    fun formatTemperature(value: Float?): String =
        value?.let { "%.1f°C".format(it) } ?: "Temp N/A"

    fun formatCurrentMa(value: Float?): String =
        value?.let { "%.0f mA".format(it) } ?: "Current N/A"

    fun formatRam(summary: DeviceSummary): String =
        "${summary.availableRamMb} MB free / ${summary.totalRamMb} MB"

    fun roundToStep(value: Float, step: Float): Float =
        (value / step).roundToInt() * step

    private fun readCpuName(): String {
        val fromProc = runCatching {
            File("/proc/cpuinfo").readLines().firstOrNull { line ->
                line.startsWith("Hardware", ignoreCase = true) ||
                    line.startsWith("model name", ignoreCase = true) ||
                    line.startsWith("Processor", ignoreCase = true)
            }?.substringAfter(":")?.trim()
        }.getOrNull()

        if (!fromProc.isNullOrBlank()) return fromProc
        if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL.isNotBlank()) return Build.SOC_MODEL
        return Build.HARDWARE.ifBlank { "Unknown CPU" }
    }
}
