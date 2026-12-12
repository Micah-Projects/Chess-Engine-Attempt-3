package model.ai.agents

import core.model.matches.ChessTimer
import core.model.matches.Listener
import model.board.Color
import model.game.ReadOnlyChessGame

abstract class Player(val color: Color, val timer: ChessTimer) {

    abstract suspend fun search(game: ReadOnlyChessGame, moveListener: Listener)

}