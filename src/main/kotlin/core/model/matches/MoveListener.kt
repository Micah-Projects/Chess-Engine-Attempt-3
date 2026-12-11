package core.model.matches

import model.movement.Move

interface MoveListener {
    fun put(move: Move)
    fun get(): Move?
    fun done()
    fun reset()

    fun isWaiting(): Boolean
    fun doneWaiting(): Boolean
    fun noMoveSubmitted(): Boolean

}