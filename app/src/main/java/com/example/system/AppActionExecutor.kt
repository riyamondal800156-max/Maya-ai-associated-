package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import java.util.Locale

data class AppTaskIntent(
    val targetApp: String,
    val requestedAction: String,
    val isHighImpact: Boolean,
    val highImpactReason: String? = null,
    val isInAppSubAction: Boolean = false
)

enum class AppExecutionStatus {
    SUCCEEDED,
    UNAVAILABLE,
    NEEDS_CONFIRMATION,
    FAILED
}

data class AppExecutionResult(
    val status: AppExecutionStatus,
    val message: String,
    val resolvedLabel: String? = null,
    val resolvedPackage: String? = null,
    val canOpenApp: Boolean = false
)

class AppActionExecutor(private val context: Context) {

    fun inspectCapability(task: AppTaskIntent): AppExecutionResult {
        val resolved = resolveTarget(task.targetApp)
        if (resolved == null) {
            return AppExecutionResult(
                status = AppExecutionStatus.UNAVAILABLE,
                message = "Capability check: \"${task.targetApp}\" was not found or isn't launchable on this device. I didn't open anything.",
                canOpenApp = false
            )
        }
        val (label, pkg, _) = resolved
        if (task.isHighImpact) {
            val scopeNote = if (task.isInAppSubAction) {
                " Note: Maya cannot act inside $label automatically, so confirming will only open the app for you to complete it."
            } else {
                ""
            }
            return AppExecutionResult(
                status = AppExecutionStatus.NEEDS_CONFIRMATION,
                message = "Confirmation needed before continuing: ${task.highImpactReason ?: "high-impact action"} in $label.$scopeNote",
                resolvedLabel = label,
                resolvedPackage = pkg,
                canOpenApp = true
            )
        }
        return AppExecutionResult(
            status = AppExecutionStatus.SUCCEEDED,
            message = "$label is available.",
            resolvedLabel = label,
            resolvedPackage = pkg,
            canOpenApp = true
        )
    }

    fun execute(task: AppTaskIntent): AppExecutionResult {
        val resolved = resolveTarget(task.targetApp)
        if (resolved == null) {
            return AppExecutionResult(
                status = AppExecutionStatus.UNAVAILABLE,
                message = "Failed: \"${task.targetApp}\" isn't available on this device.",
                canOpenApp = false
            )
        }
        val (label, pkg, intent) = resolved
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            val msg = if (task.isInAppSubAction) {
                "Status: Opened $label. Because Maya lacks in-app tool access, please finish \"${task.requestedAction}\" inside $label."
            } else {
                "Status: Succeeded — opened $label."
            }
            AppExecutionResult(
                status = AppExecutionStatus.SUCCEEDED,
                message = msg,
                resolvedLabel = label,
                resolvedPackage = pkg,
                canOpenApp = true
            )
        } catch (e: Exception) {
            AppExecutionResult(
                status = AppExecutionStatus.FAILED,
                message = "Status: Failed to launch $label (${e.localizedMessage ?: "launch blocked"}).",
                resolvedLabel = label,
                resolvedPackage = pkg,
                canOpenApp = false
            )
        }
    }

    fun setVolumePercent(percent: Int): AppExecutionResult {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return AppExecutionResult(AppExecutionStatus.FAILED, "AudioManager unavailable on this device.")
        return try {
            val clamped = percent.coerceIn(0, 100)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((clamped / 100f) * max).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            AppExecutionResult(AppExecutionStatus.SUCCEEDED, "Status: Media volume set to $clamped%.")
        } catch (e: Exception) {
            AppExecutionResult(AppExecutionStatus.FAILED, "Status: Could not adjust volume (${e.localizedMessage ?: "blocked"}). ")
        }
    }

    fun adjustVolumeStep(increase: Boolean): AppExecutionResult {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return AppExecutionResult(AppExecutionStatus.FAILED, "AudioManager unavailable on this device.")
        return try {
            val direction = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val currentPct = ((am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100f) / max).toInt()
            AppExecutionResult(AppExecutionStatus.SUCCEEDED, "Status: Media volume ${if (increase) "increased" else "decreased"} to ~$currentPct%.")
        } catch (e: Exception) {
            AppExecutionResult(AppExecutionStatus.FAILED, "Status: Could not adjust volume (${e.localizedMessage ?: "blocked"}).")
        }
    }

    private fun resolveTarget(rawName: String): Triple<String, String?, Intent>? {
        val pm = context.packageManager
        val normalized = rawName.trim().lowercase(Locale.ROOT)

        // 1. Check standard Android system intents first
        val systemShortcut: Triple<String, String?, Intent>? = when {
            normalized in setOf("settings", "android settings", "device settings", "system settings") ->
                Triple("Device Settings", "android.settings", Intent(Settings.ACTION_SETTINGS))
            normalized in setOf("wifi", "wi-fi", "wifi settings", "wi-fi settings") -> {
                val wifiIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
                Triple("Wi-Fi Panel", "android.settings.WIFI", wifiIntent)
            }
            normalized in setOf("bluetooth", "bluetooth settings") ->
                Triple("Bluetooth Settings", "android.settings.BLUETOOTH", Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            normalized in setOf("accessibility", "accessibility settings") ->
                Triple("Accessibility Settings", "android.settings.ACCESSIBILITY", Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            normalized in setOf("camera", "photo camera") ->
                Triple("Camera", "android.media.camera", Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            normalized in setOf("alarm", "alarms", "clock") ->
                Triple("Clock / Alarms", "android.clock", Intent(AlarmClock.ACTION_SHOW_ALARMS))
            else -> null
        }
        if (systemShortcut != null && systemShortcut.third.resolveActivity(pm) != null) {
            return systemShortcut
        }

        // 2. Query visible launcher apps via PackageManager (<queries> compliant, no QUERY_ALL_PACKAGES)
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val exact = activities.firstOrNull { info ->
            info.loadLabel(pm).toString().lowercase(Locale.ROOT) == normalized
        }
        val partial = exact ?: activities.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase(Locale.ROOT)
            label.contains(normalized) || normalized.contains(label)
        }
        if (partial != null) {
            val pkg = partial.activityInfo.packageName
            val label = partial.loadLabel(pm).toString()
            val launch = pm.getLaunchIntentForPackage(pkg) ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(pkg, partial.activityInfo.name)
            }
            return Triple(label, pkg, launch)
        }

        return null
    }
}
