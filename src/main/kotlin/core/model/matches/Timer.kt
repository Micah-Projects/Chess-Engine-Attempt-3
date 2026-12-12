package core.model.matches

import kotlin.math.max


class Timer(val initialTimeNanos: Long, bonusNanos: Long = 0) : ChessTimer {
    @Volatile private var time = initialTimeNanos
    @Volatile private var running: Boolean = false
    @Volatile private var lastUpdate: Long = -1
    private var bonus = bonusNanos

    override fun on() {
        if (!hasTime()) return
        running = true
        lastUpdate = System.nanoTime()
    }

    override fun off() {
        if (!running) return
        val now = System.nanoTime()
        val elapsed = now - lastUpdate
        time -= elapsed
        if (hasTime()) time += bonus else time = 0
        lastUpdate = now

        running = false
    }

    override fun hasTime(): Boolean = time > 0
    override fun outOfTime(): Boolean = time <= 0

    override fun nanosRemaining(): Long {
        val elapsed = System.nanoTime() - lastUpdate
        val remaining = if (running) (time - elapsed) else time
        return max(0L, remaining)
    }

    override fun bonus(): Long = bonus

    override fun reset() {
        off()
        time = initialTimeNanos
    }

}