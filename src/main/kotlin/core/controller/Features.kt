package core.controller

import model.matches.MatchMaker
import model.movement.Move
import model.utils.square

interface Features {
    fun tryMove(from: square, to: square)
    fun startNewGame()
    fun printBoard()
    fun pollEvents()
    fun awaitGuiMove(listener: MatchMaker.Listener? = null): Move?

}