package model.ai.agents

import core.model.matches.ChessTimer
import core.model.matches.Listener
import model.board.Color
import model.game.ReadOnlyChessGame
import model.matches.MatchMaker
import model.movement.Move

abstract class Player2 {
    abstract fun prepareContext(game: ReadOnlyChessGame, team: Color, tc: Long?) // passes the agent some data to process before the start
    abstract suspend fun search(listener: MatchMaker.Listener, game: ReadOnlyChessGame) // blocks the co-routine


    suspend fun beginSearch(listener: MatchMaker.Listener, game: ReadOnlyChessGame) {
        search(listener, game)
        listener.finalizeMove()
    }

}

abstract class Player {
    abstract val color: Color
    abstract val timer: ChessTimer

    abstract suspend fun search(game: ReadOnlyChessGame, moveListener: Listener)

}