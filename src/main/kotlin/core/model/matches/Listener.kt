package core.model.matches

import model.movement.Move

class Listener : MoveListener {
    private var move: Move? = null
    private var done = false


    override fun put(move: Move) {
        this.move = move
    }

    override fun get(): Move? {
        if (!done) return null
        return move
    }

    override fun done() {
        done = true
    }

    override fun reset() {
        done = false
        move = null
    }

    override fun isWaiting(): Boolean = !done
    override fun doneWaiting(): Boolean = done

    override fun noMoveSubmitted(): Boolean = done && move == null
}