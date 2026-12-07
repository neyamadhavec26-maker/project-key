package com.example.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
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
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.model.EdgeToastEvent
import com.example.model.OverlaySide

/**
 * Native Nothing-style vertical edge glow (NothingGlowView) matching
 * bractstudio/buttonoo's hardware-side feedback aesthetic.
 */
class NothingGlowView(
    context: Context,
    private val glowColor: Int,
    private val side: OverlaySide
) : View(context) {

    private var pulseProgress = 1f
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = glowColor
    }
    private val animator = ValueAnimator.ofFloat(0.25f, 1f).apply {
        duration = 280L
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            pulseProgress = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val edgeX = if (side == OverlaySide.RIGHT) w else 0f
        val centerY = h / 2f
        val radius = (h * 0.55f * pulseProgress).coerceAtLeast(16f)

        val alphaPrimary = (180 * pulseProgress).toInt().coerceIn(0, 255)
        val alphaMid = (75 * pulseProgress).toInt().coerceIn(0, 255)
        val cPrimary = Color.argb(alphaPrimary, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))
        val cMid = Color.argb(alphaMid, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))

        glowPaint.shader = RadialGradient(
            edgeX,
            centerY,
            radius,
            intArrayOf(cPrimary, cMid, Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, glowPaint)

        // Crisp vertical light bar along the physical key edge
        val barWidth = w * 0.14f
        val barLeft = if (side == OverlaySide.RIGHT) w - barWidth else 0f
        val barTop = h * (0.5f - 0.36f * pulseProgress)
        val barBottom = h * (0.5f + 0.36f * pulseProgress)
        corePaint.shader = LinearGradient(
            0f,
            barTop,
            0f,
            barBottom,
            intArrayOf(Color.TRANSPARENT, glowColor, Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(barLeft, barTop, barLeft + barWidth, barBottom, barWidth, barWidth, corePaint)
    }
}

/**
 * Displays NothingGlowView + edge confirmation pill via WindowManager whenever
 * SYSTEM_ALERT_WINDOW permission is granted.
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
                x = 0
                y = -dp(40)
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

    fun dismissImmediately() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            removeCurrentOverlay()
        } else {
            mainHandler.post { removeCurrentOverlay() }
        }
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
        val accentInt = event.glowColorHex.toInt()
        val root = FrameLayout(appContext)

        val glowView = NothingGlowView(appContext, accentInt, event.side).apply {
            layoutParams = FrameLayout.LayoutParams(dp(44), dp(156)).apply {
                gravity = if (event.side == OverlaySide.RIGHT) {
                    Gravity.END or Gravity.CENTER_VERTICAL
                } else {
                    Gravity.START or Gravity.CENTER_VERTICAL
                }
            }
        }

        val pill = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(16), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F20D0D0F"))
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), accentInt)
            }
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_VERTICAL
                if (event.side == OverlaySide.RIGHT) {
                    marginEnd = dp(18)
                } else {
                    marginStart = dp(18)
                }
            }
        }

        val dot = View(appContext).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(10)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentInt)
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
        pill.addView(dot)
        pill.addView(textColumn)

        root.addView(glowView)
        root.addView(pill)
        return root
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            appContext.resources.displayMetrics
        ).toInt()
}
