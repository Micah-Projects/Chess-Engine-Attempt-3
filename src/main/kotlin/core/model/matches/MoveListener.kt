package core.model.matches

import model.movement.Move

interface MoveListener {
    fun put(move: Move)
    fun done()
    fun get(): Move?
    fun reset()

    fun isWaiting(): Boolean
    fun doneWaiting(): Boolean
    fun noMoveSubmitted(): Boolean

}