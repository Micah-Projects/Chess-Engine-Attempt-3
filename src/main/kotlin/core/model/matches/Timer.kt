package core.model.matches



class Timer(val initialTimeNanos: Long, bonusNanos: Long = 0) : ChessTimer {
    private var time = initialTimeNanos
    private var running: Boolean = false
    private var lastUpdate: Long = -1
    private var bonus = bonusNanos

    override fun on() {
        if (!hasTime()) return
        running = true
        lastUpdate = System.nanoTime()
    }

    override fun off() {
        running = false
    }

    // calculate the elapsed time, reduce it from our timer, and shut off if done
    override fun update() {
        if (!running) return
        val now = System.nanoTime()
        val elapsed = now - lastUpdate

        time -= elapsed
        if (hasTime()) {
           time += bonus
        }  else {
            off()
        }
        lastUpdate = now
    }

    override fun hasTime(): Boolean = time > 0
    override fun outOfTime(): Boolean = time <= 0

    override fun nanosRemaining(): Long {
        return time
    }

    override fun bonus(): Long = bonus

    override fun reset() {
        off()
        time = initialTimeNanos
    }

}