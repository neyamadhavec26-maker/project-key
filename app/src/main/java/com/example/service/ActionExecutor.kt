package com.example.service

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.RemapEventBus
import com.example.model.ActionType
import com.example.model.EdgeToastEvent
import com.example.model.MappedAction
import com.example.model.PressPattern
import com.example.model.RemapConfig
import com.example.model.SystemShortcut
import com.example.model.TriggerLogEntry

data class ExecutionResult(
    val succeeded: Boolean,
    val detail: String
)

/**
 * Executes remapped actions against real Android system services, including
 * dual-engine screenshot capture, LaunchActivity, LaunchApp, Torch, Audio,
 * Brightness, Ringer, Voice Assistant, Media, Shortcuts, and App Column.
 */
class ActionExecutor(
    context: Context,
    private val accessibilityServiceProvider: () -> AccessibilityService? = { null }
) {
    private val appContext = context.applicationContext
    private val overlayController = EdgeOverlayController(appContext)
    private val screenshotController = ScreenshotController(appContext)
    @Volatile
    private var torchEnabled = false

    fun executePattern(
        pattern: PressPattern,
        config: RemapConfig,
        scanCode: Int,
        source: String,
        showSystemOverlay: Boolean = true
    ) {
        val action = config.actionFor(pattern)
        if (config.hapticsEnabled) {
            triggerHaptic(pattern.isHold)
        }

        if (action.type == ActionType.TAKE_SCREENSHOT) {
            screenshotController.capture(
                mode = config.screenshotMode,
                delayMs = config.screenshotDelayMs,
                accessibilityService = accessibilityServiceProvider(),
                onHideOverlaysBeforeCapture = { overlayController.dismissImmediately() },
                onComplete = { result ->
                    if (config.hapticsEnabled && result.succeeded) {
                        triggerHaptic(heavy = false)
                    }
                    recordAndNotify(pattern, action, config, scanCode, source, result, showSystemOverlay)
                }
            )
            return
        }

        val result = executeAction(action)
        recordAndNotify(pattern, action, config, scanCode, source, result, showSystemOverlay)
    }

    fun captureScreenshotNow(
        config: RemapConfig,
        source: String = "Quick Capture"
    ) {
        val action = MappedAction(ActionType.TAKE_SCREENSHOT)
        screenshotController.capture(
            mode = config.screenshotMode,
            delayMs = config.screenshotDelayMs,
            accessibilityService = accessibilityServiceProvider(),
            onHideOverlaysBeforeCapture = { overlayController.dismissImmediately() },
            onComplete = { result ->
                if (config.hapticsEnabled && result.succeeded) {
                    triggerHaptic(heavy = false)
                }
                recordAndNotify(
                    pattern = PressPattern.SINGLE,
                    action = action,
                    config = config,
                    scanCode = config.targetScanCode,
                    source = source,
                    result = result,
                    showSystemOverlay = false
                )
            }
        )
    }

    private fun recordAndNotify(
        pattern: PressPattern,
        action: MappedAction,
        config: RemapConfig,
        scanCode: Int,
        source: String,
        result: ExecutionResult,
        showSystemOverlay: Boolean
    ) {
        val entry = TriggerLogEntry(
            id = RemapEventBus.nextId(),
            timestampMs = System.currentTimeMillis(),
            pattern = pattern,
            actionSummary = action.summary(),
            scanCode = scanCode,
            source = source,
            succeeded = result.succeeded,
            detail = result.detail
        )
        RemapEventBus.recordTrigger(entry)

        if (config.overlayEnabled) {
            val toastEvent = EdgeToastEvent(
                id = entry.id,
                pattern = pattern,
                actionLabel = action.summary(),
                statusDetail = result.detail,
                side = config.overlaySide,
                glowColorHex = config.glowColor.hexColor,
                durationMs = config.overlayDurationMs
            )
            RemapEventBus.showEdgeToast(toastEvent)
            if (showSystemOverlay) {
                overlayController.showEdgeToast(toastEvent)
            }
        }
    }

    fun launchPackage(packageName: String): ExecutionResult {
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ExecutionResult(false, "App not found ($packageName)")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching {
            appContext.startActivity(launchIntent)
            ExecutionResult(true, "Launched")
        }.getOrElse {
            ExecutionResult(false, it.message ?: "Unable to launch app")
        }
    }

    private fun launchActivity(packageName: String?, activityName: String?): ExecutionResult {
        if (packageName.isNullOrBlank() || activityName.isNullOrBlank()) {
            return ExecutionResult(false, "Select an activity first")
        }
        val intent = Intent().apply {
            component = ComponentName(packageName, activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            ExecutionResult(true, "Opened ${activityName.substringAfterLast('.')}")
        }.getOrElse {
            ExecutionResult(false, "Activity not exported or requires permission")
        }
    }

    private fun executeAction(action: MappedAction): ExecutionResult = when (action.type) {
        ActionType.NONE -> ExecutionResult(true, "No action assigned")
        ActionType.LAUNCH_APP -> {
            val pkg = action.packageName
            if (pkg.isNullOrBlank()) {
                ExecutionResult(false, "Select an app first")
            } else {
                launchPackage(pkg)
            }
        }
        ActionType.LAUNCH_ACTIVITY -> launchActivity(action.packageName, action.activityName)
        ActionType.APP_COLUMN -> {
            RemapEventBus.setAppColumnVisible(true)
            ExecutionResult(true, "Opened app column")
        }
        ActionType.OPEN_SHORTCUT -> executeShortcut(SystemShortcut.fromId(action.shortcutId))
        ActionType.TOGGLE_TORCH -> toggleTorch()
        ActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE, "Volume +")
        ActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER, "Volume -")
        ActionType.MUTE_TOGGLE -> adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE, "Toggled mute")
        ActionType.BRIGHTNESS_UP -> adjustBrightness(+36)
        ActionType.BRIGHTNESS_DOWN -> adjustBrightness(-36)
        ActionType.CYCLE_RINGER -> cycleRingerMode()
        ActionType.VOICE_ASSISTANT -> launchVoiceAssistant()
        ActionType.MEDIA_PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Play / Pause")
        ActionType.MEDIA_NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Next track")
        ActionType.TAKE_SCREENSHOT -> ExecutionResult(true, "Screenshot triggered")
    }

    private fun toggleTorch(): ExecutionResult {
        return runCatching {
            val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val flashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && facingBack
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (flashCameraId == null) {
                ExecutionResult(false, "No camera flash hardware available")
            } else {
                val nextState = !torchEnabled
                cameraManager.setTorchMode(flashCameraId, nextState)
                torchEnabled = nextState
                ExecutionResult(true, if (nextState) "Torch ON" else "Torch OFF")
            }
        }.getOrElse {
            ExecutionResult(false, "Torch unavailable on this device")
        }
    }

    private fun adjustVolume(direction: Int, label: String): ExecutionResult {
        return runCatching {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val pct = (current * 100) / max
            ExecutionResult(true, "$label ($pct%)")
        }.getOrElse {
            ExecutionResult(false, "Volume change blocked")
        }
    }

    private fun adjustBrightness(delta: Int): ExecutionResult {
        if (!Settings.System.canWrite(appContext)) {
            return ExecutionResult(false, "Enable Modify System Settings first")
        }
        return runCatching {
            val resolver = appContext.contentResolver
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val current = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            val next = (current + delta).coerceIn(10, 255)
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, next)
            val pct = (next * 100) / 255
            ExecutionResult(true, "Brightness $pct%")
        }.getOrElse {
            ExecutionResult(false, "Unable to change brightness")
        }
    }

    private fun cycleRingerMode(): ExecutionResult {
        return runCatching {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val notifManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val canSilent = notifManager.isNotificationPolicyAccessGranted
            val nextMode = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                AudioManager.RINGER_MODE_VIBRATE -> if (canSilent) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
                else -> AudioManager.RINGER_MODE_NORMAL
            }
            audio.ringerMode = nextMode
            val name = when (nextMode) {
                AudioManager.RINGER_MODE_NORMAL -> "Ring"
                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                else -> "Silent"
            }
            ExecutionResult(true, "Ringer: $name")
        }.getOrElse {
            ExecutionResult(false, "Grant Do Not Disturb access for Silent")
        }
    }

    private fun launchVoiceAssistant(): ExecutionResult {
        val candidates = listOf(
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(Intent.ACTION_ASSIST)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(appContext.packageManager) != null) {
                return runCatching {
                    appContext.startActivity(intent)
                    ExecutionResult(true, "Assistant invoked")
                }.getOrElse {
                    ExecutionResult(false, "Assistant failed to open")
                }
            }
        }
        return ExecutionResult(false, "No voice assistant installed")
    }

    private fun dispatchMediaKey(keyCode: Int, label: String): ExecutionResult {
        return runCatching {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val now = SystemClock.uptimeMillis()
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            ExecutionResult(true, label)
        }.getOrElse {
            ExecutionResult(false, "Media dispatch failed")
        }
    }

    private fun executeShortcut(shortcut: SystemShortcut): ExecutionResult {
        val service = accessibilityServiceProvider()
        return when (shortcut) {
            SystemShortcut.NOTIFICATIONS -> {
                if (service != null) {
                    val ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                    ExecutionResult(ok, if (ok) "Notifications expanded" else "Action unavailable")
                } else {
                    ExecutionResult(false, "Enable Accessibility Service")
                }
            }
            SystemShortcut.QUICK_SETTINGS -> {
                if (service != null) {
                    val ok = service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
                    ExecutionResult(ok, if (ok) "Quick Settings expanded" else "Action unavailable")
                } else {
                    ExecutionResult(false, "Enable Accessibility Service")
                }
            }
            else -> {
                val action = when (shortcut) {
                    SystemShortcut.WIFI_SETTINGS -> Settings.ACTION_WIFI_SETTINGS
                    SystemShortcut.BLUETOOTH_SETTINGS -> Settings.ACTION_BLUETOOTH_SETTINGS
                    SystemShortcut.SOUND_SETTINGS -> Settings.ACTION_SOUND_SETTINGS
                    SystemShortcut.DISPLAY_SETTINGS -> Settings.ACTION_DISPLAY_SETTINGS
                    SystemShortcut.CAMERA -> MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
                    SystemShortcut.BATTERY_SETTINGS -> Intent.ACTION_POWER_USAGE_SUMMARY
                    else -> Settings.ACTION_SETTINGS
                }
                val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching {
                    appContext.startActivity(intent)
                    ExecutionResult(true, "Opened ${shortcut.displayName}")
                }.getOrElse {
                    ExecutionResult(false, "Shortcut not supported on device")
                }
            }
        }
    }

    private fun triggerHaptic(heavy: Boolean) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (heavy) {
                    VibrationEffect.createOneShot(38L, VibrationEffect.DEFAULT_AMPLITUDE)
                } else {
                    VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (heavy) 38L else 18L)
            }
        }
    }
}
