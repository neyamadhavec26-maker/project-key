package com.example.service

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Display
import android.view.PixelCopy
import com.example.data.RemapEventBus
import com.example.model.CapturedScreenshot
import com.example.model.ScreenshotMode
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

object ActiveWindowHolder {
    @Volatile
    private var activityRef: WeakReference<Activity>? = null

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) {
            activityRef = null
        }
    }

    fun currentActivity(): Activity? = activityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
}

/**
 * Dual-engine Android screenshot capturer:
 * 1. Global System Native (AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT, API 28+)
 * 2. Global Direct Save (AccessibilityService.takeScreenshot API 30+ -> MediaStore Pictures/buttonoo)
 * 3. In-app Window PixelCopy fallback so simulator testing captures real PNG screenshots immediately.
 */
class ScreenshotController(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    fun capture(
        mode: ScreenshotMode,
        delayMs: Int,
        accessibilityService: AccessibilityService?,
        onHideOverlaysBeforeCapture: () -> Unit,
        onComplete: (ExecutionResult) -> Unit
    ) {
        // Always clear overlays before grabbing the frame so edge glow never photobombs the capture
        onHideOverlaysBeforeCapture()
        RemapEventBus.hideAllEdgeToastsImmediately()

        val effectiveDelay = delayMs.toLong().coerceAtLeast(if (delayMs > 0) delayMs.toLong() else 60L)
        mainHandler.postDelayed({
            when {
                mode == ScreenshotMode.DIRECT_SAVE &&
                    accessibilityService != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    captureViaAccessibilityApi30(accessibilityService, onComplete)
                }

                mode == ScreenshotMode.SYSTEM_NATIVE &&
                    accessibilityService != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                    val ok = accessibilityService.performGlobalAction(
                        AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                    )
                    onComplete(
                        ExecutionResult(
                            succeeded = ok,
                            detail = if (ok) "System screenshot captured" else "System screenshot declined"
                        )
                    )
                }

                accessibilityService != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                    val ok = accessibilityService.performGlobalAction(
                        AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                    )
                    onComplete(
                        ExecutionResult(
                            succeeded = ok,
                            detail = if (ok) "System screenshot captured" else "System screenshot declined"
                        )
                    )
                }

                else -> {
                    captureCurrentActivityWindow(onComplete)
                }
            }
        }, effectiveDelay)
    }

    private fun captureViaAccessibilityApi30(
        service: AccessibilityService,
        onComplete: (ExecutionResult) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            onComplete(ExecutionResult(false, "Requires Android 11+ for direct capture"))
            return
        }
        service.takeScreenshot(
            Display.DEFAULT_DISPLAY,
            ioExecutor,
            object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                    val hardwareBuffer = screenshot.hardwareBuffer
                    val colorSpace = screenshot.colorSpace
                    val result = try {
                        val hwBitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, colorSpace)
                        if (hwBitmap == null) {
                            ExecutionResult(false, "Unable to decode screenshot buffer")
                        } else {
                            val softwareBitmap = hwBitmap.copy(Bitmap.Config.ARGB_8888, false)
                            hwBitmap.recycle()
                            val saved = saveBitmapToGallery(softwareBitmap, "Direct Save")
                            softwareBitmap.recycle()
                            saved
                        }
                    } catch (e: Exception) {
                        ExecutionResult(false, e.message ?: "Screenshot save failed")
                    } finally {
                        hardwareBuffer.close()
                    }
                    mainHandler.post { onComplete(result) }
                }

                override fun onFailure(errorCode: Int) {
                    mainHandler.post {
                        val fallbackOk = service.performGlobalAction(
                            AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                        )
                        onComplete(
                            ExecutionResult(
                                succeeded = fallbackOk,
                                detail = if (fallbackOk) {
                                    "Captured via system fallback"
                                } else {
                                    "Capture failed (code $errorCode)"
                                }
                            )
                        )
                    }
                }
            }
        )
    }

    private fun captureCurrentActivityWindow(onComplete: (ExecutionResult) -> Unit) {
        val activity = ActiveWindowHolder.currentActivity()
        if (activity == null) {
            onComplete(
                ExecutionResult(
                    succeeded = false,
                    detail = "Enable Accessibility Service for global screenshots"
                )
            )
            return
        }
        val window = activity.window
        val decorView = window.decorView
        val width = decorView.width
        val height = decorView.height
        if (width <= 0 || height <= 0) {
            onComplete(ExecutionResult(false, "Window not ready for capture"))
            return
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                PixelCopy.request(
                    window,
                    bitmap,
                    { copyResult ->
                        if (copyResult == PixelCopy.SUCCESS) {
                            ioExecutor.execute {
                                val res = saveBitmapToGallery(bitmap, "In-App Capture")
                                bitmap.recycle()
                                mainHandler.post { onComplete(res) }
                            }
                        } else {
                            bitmap.recycle()
                            onComplete(ExecutionResult(false, "Window capture failed ($copyResult)"))
                        }
                    },
                    mainHandler
                )
            }.onFailure {
                bitmap.recycle()
                onComplete(ExecutionResult(false, "Enable Accessibility Service for global screenshots"))
            }
        } else {
            val canvas = Canvas(bitmap)
            decorView.draw(canvas)
            ioExecutor.execute {
                val res = saveBitmapToGallery(bitmap, "In-App Capture")
                bitmap.recycle()
                mainHandler.post { onComplete(res) }
            }
        }
    }

    private fun saveBitmapToGallery(bitmap: Bitmap, modeLabel: String): ExecutionResult {
        val timestamp = System.currentTimeMillis()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        val fileName = "buttonoo_$stamp.png"

        return runCatching {
            val savedUriString = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/buttonoo"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = appContext.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore insert failed")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw IllegalStateException("Unable to open MediaStore stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri.toString()
            } else {
                val dir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "buttonoo")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                file.toURI().toString()
            }

            RemapEventBus.recordScreenshot(
                CapturedScreenshot(
                    id = RemapEventBus.nextId(),
                    uriString = savedUriString,
                    displayName = fileName,
                    timestampMs = timestamp,
                    width = bitmap.width,
                    height = bitmap.height,
                    modeLabel = modeLabel
                )
            )
            ExecutionResult(true, "Saved $fileName")
        }.getOrElse { error ->
            ExecutionResult(false, error.message ?: "Failed to save screenshot")
        }
    }
}
