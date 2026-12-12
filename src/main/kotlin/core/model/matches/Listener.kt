package core.model.matches

import model.movement.Move

class Listener : MoveListener {
    @Volatile private var move: Move? = null
    @Volatile private var done = false


    override fun put(move: Move) {
        if (done) throw IllegalStateException("Cannot put move into listener. Listener is marked done.")
        this.move = move
    }

    override fun done() {
        done = true
    }

    override fun get(): Move? {
        if (!done) return null
        return move
    }


    override fun reset() {
        done = false
        move = null
    }

    override fun isWaiting(): Boolean = !done
    override fun doneWaiting(): Boolean = done

    override fun noMoveSubmitted(): Boolean = done && move == null
}