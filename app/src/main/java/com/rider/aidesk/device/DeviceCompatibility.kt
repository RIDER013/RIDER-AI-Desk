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
        totalRam >= 8.0 && availableRam >= 3.0 && availableStorage >= 5.0 -> "Good starting point for evaluating a compact local model"
        totalRam >= 6.0 && availableRam >= 2.0 && availableStorage >= 3.0 -> "Prefer a very small, quantized model after engine testing"
        totalRam >= 4.0 && availableRam >= 1.0 && availableStorage >= 2.0 -> "Limited: test only lightweight models; performance may be slow"
        else -> "Not recommended for local model inference right now"
    }
    val explanation = "This is a preliminary hardware estimate, not a guarantee. Actual compatibility depends on the model, quantization, inference engine and other apps running."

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
