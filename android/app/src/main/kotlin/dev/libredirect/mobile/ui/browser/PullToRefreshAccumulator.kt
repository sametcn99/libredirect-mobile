package dev.libredirect.mobile.ui.browser

import kotlin.math.abs

/** Track displacement from touch-down so reversing a pull can disarm it. */
class PullToRefreshAccumulator(
    private val thresholdPx: Float,
    private val touchSlopPx: Float,
) {
    var progress: Float = 0f
        private set

    private var tracking = false
    private var startX = 0f
    private var startY = 0f

    fun start(
        x: Float,
        y: Float,
    ) {
        startX = x
        startY = y
        tracking = true
        progress = 0f
    }

    fun move(
        x: Float,
        y: Float,
    ) {
        if (!tracking) return
        val dx = abs(x - startX)
        val dy = y - startY
        when {
            maxOf(dx, abs(dy)) <= touchSlopPx -> progress = 0f
            dy <= dx -> cancel()
            else -> progress = ((dy - touchSlopPx) / thresholdPx).coerceAtMost(1f)
        }
    }

    fun release(): Boolean {
        val refresh = progress >= 1f
        cancel()
        return refresh
    }

    fun cancel() {
        tracking = false
        progress = 0f
    }
}
