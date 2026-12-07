package com.example.service

import com.example.model.PressPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Classifies hardware key down/up sequences into single, double, triple,
 * quadruple, or long press patterns.
 *
 * Matches bractstudio/buttonoo's short-circuit optimization: when no higher
 * tap pattern is assigned, commits immediately on key-up with zero latency.
 */
class KeyGestureClassifier(
    private val scope: CoroutineScope,
    private val multiPressWindowProvider: () -> Int,
    private val longPressThresholdProvider: () -> Int,
    private val shouldShortCircuitProvider: (currentTapCount: Int) -> Boolean = { false },
    private val onPatternDetected: (PressPattern) -> Unit
) {
    private var tapCount = 0
    private var isKeyDown = false
    private var longPressFired = false
    private var longPressJob: Job? = null
    private var commitJob: Job? = null

    fun onKeyDown() {
        if (isKeyDown) return
        isKeyDown = true
        longPressFired = false
        commitJob?.cancel()
        commitJob = null

        if (tapCount == 0) {
            val holdMs = longPressThresholdProvider().toLong().coerceAtLeast(250L)
            longPressJob?.cancel()
            longPressJob = scope.launch {
                delay(holdMs)
                if (isKeyDown) {
                    longPressFired = true
                    tapCount = 0
                    onPatternDetected(PressPattern.LONG_PRESS)
                }
            }
        }
    }

    fun onKeyUp() {
        if (!isKeyDown) return
        isKeyDown = false
        longPressJob?.cancel()
        longPressJob = null

        if (longPressFired) {
            longPressFired = false
            return
        }

        tapCount = (tapCount + 1).coerceAtMost(4)
        if (tapCount >= 4 || shouldShortCircuitProvider(tapCount)) {
            commitPendingTaps()
        } else {
            val windowMs = multiPressWindowProvider().toLong().coerceAtLeast(150L)
            commitJob?.cancel()
            commitJob = scope.launch {
                delay(windowMs)
                commitPendingTaps()
            }
        }
    }

    private fun commitPendingTaps() {
        commitJob?.cancel()
        commitJob = null
        val count = tapCount
        tapCount = 0
        val pattern = when (count) {
            1 -> PressPattern.SINGLE
            2 -> PressPattern.DOUBLE
            3 -> PressPattern.TRIPLE
            4 -> PressPattern.QUADRUPLE
            else -> return
        }
        onPatternDetected(pattern)
    }

    fun reset() {
        longPressJob?.cancel()
        commitJob?.cancel()
        longPressJob = null
        commitJob = null
        tapCount = 0
        isKeyDown = false
        longPressFired = false
    }
}
