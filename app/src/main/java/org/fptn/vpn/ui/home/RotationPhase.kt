package org.fptn.vpn.ui.home

// Integrate angular velocity, never tween between two angles across the seam.
// The first tick after a pause sets the time origin, without advancing the shape.
internal class RotationPhase {
    var degrees = 0f
        private set
    private var lastFrame: Long? = null
    private var speed = 0f
    private var initialSpeed = 0f
    private var target = 0f
    private var ramp = 0f

    fun pause() {
        lastFrame = null
        speed = 0f
        target = 0f
    }

    fun frame(nanos: Long, periodMillis: Int, systemScale: Float): Float {
        if (periodMillis == 0 || systemScale <= 0f) {
            pause()
            return degrees
        }
        val previous = lastFrame
        lastFrame = nanos
        if (previous == null) return degrees
        val requested = 360_000f / periodMillis
        if (target != requested) {
            target = requested
            initialSpeed = speed
            ramp = 0f
        }
        val elapsed = (nanos - previous).coerceAtLeast(0L) / 1_000_000_000f / systemScale
        val accelerating = minOf(elapsed, 0.2f - ramp)
        ramp += accelerating
        val next = initialSpeed + (target - initialSpeed) * (ramp / 0.2f)
        degrees = (degrees + (speed + next) * 0.5f * accelerating + next * (elapsed - accelerating)) % 360f
        speed = next
        return degrees
    }
}

internal fun rotationAllowed(resumed: Boolean, visible: Boolean, scale: Float, period: Int) =
    resumed && visible && scale > 0f && period > 0
