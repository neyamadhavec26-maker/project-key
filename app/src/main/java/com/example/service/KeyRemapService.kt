package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.data.RemapEventBus
import com.example.data.RemapRepository
import com.example.model.RemapConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Privacy-first AccessibilityService matching bractstudio/buttonoo:
 * filters only the configured Essential Key hardware scan code (default 766),
 * never requests window content, and leaves onAccessibilityEvent empty.
 */
class KeyRemapService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: RemapRepository
    private lateinit var executor: ActionExecutor
    private lateinit var classifier: KeyGestureClassifier

    @Volatile
    private var currentConfig: RemapConfig = RemapConfig()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        repository = RemapRepository(this)
        executor = ActionExecutor(this) { this }
        classifier = KeyGestureClassifier(
            scope = serviceScope,
            multiPressWindowProvider = { currentConfig.multiPressWindowMs },
            longPressThresholdProvider = { currentConfig.longPressThresholdMs },
            shouldShortCircuitProvider = { tapCount ->
                currentConfig.shortCircuitEnabled && !currentConfig.hasHigherTapMapping(tapCount)
            },
            onPatternDetected = { pattern ->
                executor.executePattern(
                    pattern = pattern,
                    config = currentConfig,
                    scanCode = currentConfig.targetScanCode,
                    source = "Hardware Key",
                    showSystemOverlay = true
                )
            }
        )

        RemapEventBus.setServiceConnected(true)
        serviceScope.launch {
            repository.configFlow.collect { config ->
                currentConfig = config
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Deliberately empty: buttonoo never inspects screen content or text fields.
    }

    override fun onInterrupt() {
        if (::classifier.isInitialized) {
            classifier.reset()
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val scanCode = event.scanCode
        if (scanCode <= 0) return false

        if (RemapEventBus.isCapturingScanCode.value) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                RemapEventBus.reportCapturedScanCode(scanCode)
            }
            return true
        }

        if (scanCode != currentConfig.targetScanCode) {
            return false
        }

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) {
                    classifier.onKeyDown()
                }
            }
            KeyEvent.ACTION_UP -> {
                classifier.onKeyUp()
            }
        }
        return true
    }

    override fun onDestroy() {
        RemapEventBus.setServiceConnected(false)
        if (::classifier.isInitialized) {
            classifier.reset()
        }
        if (instance === this) {
            instance = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: KeyRemapService? = null
            private set
    }
}
