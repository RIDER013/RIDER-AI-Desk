package com.rider.aidesk.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs

data class DeviceCompatibility(
    val androidVersion: String,
    val apiLevel: Int,
    val totalRamGb: Double,
    val availableRamGb: Double,
    val appMemoryClassMb: Int,
    val availableStorageGb: Double,
    val recommendation: String,
    val explanation: String
)

fun readDeviceCompatibility(context: Context): DeviceCompatibility {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memoryInfo = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
    val stat = StatFs(Environment.getDataDirectory().absolutePath)
    val totalRam = memoryInfo.totalMem.toDouble() / 1_073_741_824.0
    val availableRam = memoryInfo.availMem.toDouble() / 1_073_741_824.0
    val availableStorage = stat.availableBytes.toDouble() / 1_073_741_824.0

    val recommendation = when {
        totalRam >= 8.0 && availableRam >= 3.0 && availableStorage >= 5.0 -> "Suggested starting point: compact 1B–2B parameter, 4-bit quantized models"
        totalRam >= 6.0 && availableRam >= 2.0 && availableStorage >= 3.0 -> "Suggested starting point: 0.5B–1B parameter, 4-bit quantized models"
        totalRam >= 4.0 && availableRam >= 1.0 && availableStorage >= 2.0 -> "Limited: only try very small sub-1B, 4-bit quantized models"
        else -> "Local model inference is not recommended with the current RAM/storage headroom"
    }
    val explanation = "This is a rough starting-point estimate, not a guarantee. Model architecture, context length, quantization, runtime overhead and other apps can change memory needs substantially. Always test the selected model."

    return DeviceCompatibility(
        androidVersion = Build.VERSION.RELEASE ?: "Unknown",
        apiLevel = Build.VERSION.SDK_INT,
        totalRamGb = totalRam,
        availableRamGb = availableRam,
        appMemoryClassMb = activityManager.memoryClass,
        availableStorageGb = availableStorage,
        recommendation = recommendation,
        explanation = explanation
    )
}
