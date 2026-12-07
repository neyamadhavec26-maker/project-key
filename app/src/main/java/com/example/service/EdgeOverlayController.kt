package com.example.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.model.EdgeToastEvent
import com.example.model.OverlaySide

/**
 * Displays a compact Nothing-inspired edge confirmation pill via WindowManager
 * whenever the user has granted SYSTEM_ALERT_WINDOW permission.
 */
class EdgeOverlayController(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentView: View? = null
    private var dismissRunnable: Runnable? = null

    fun showEdgeToast(event: EdgeToastEvent) {
        if (!Settings.canDrawOverlays(appContext)) return

        mainHandler.post {
            removeCurrentOverlay()
            val view = buildOverlayView(event)
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val gravity = when (event.side) {
                OverlaySide.RIGHT -> Gravity.END or Gravity.CENTER_VERTICAL
                OverlaySide.LEFT -> Gravity.START or Gravity.CENTER_VERTICAL
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                this.gravity = gravity
                x = dp(12)
                y = -dp(48)
            }

            runCatching {
                windowManager.addView(view, params)
                currentView = view
                val runnable = Runnable { removeCurrentOverlay() }
                dismissRunnable = runnable
                mainHandler.postDelayed(runnable, event.durationMs.toLong())
            }
        }
    }

    fun dismiss() {
        mainHandler.post { removeCurrentOverlay() }
    }

    private fun removeCurrentOverlay() {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null
        currentView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        currentView = null
    }

    private fun buildOverlayView(event: EdgeToastEvent): View {
        val container = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F00D0D0F"))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.parseColor("#3A3A44"))
            }
        }

        val dot = View(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(10)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#D71921"))
            }
        }

        val textColumn = LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
        }

        val header = TextView(appContext).apply {
            text = "${event.pattern.shortBadge} · ${event.actionLabel}"
            setTextColor(Color.parseColor("#F5F5F7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.MONOSPACE
        }

        val detail = TextView(appContext).apply {
            text = event.statusDetail
            setTextColor(Color.parseColor("#A1A1AA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
        }

        textColumn.addView(header)
        if (event.statusDetail.isNotBlank()) {
            textColumn.addView(detail)
        }
        container.addView(dot)
        container.addView(textColumn)
        return container
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            appContext.resources.displayMetrics
        ).toInt()
}
