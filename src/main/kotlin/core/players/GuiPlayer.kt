package core.players

import core.controller.Controller
import core.model.matches.ChessTimer
import core.model.matches.Listener
import model.ai.agents.Player
import model.board.Color
import model.game.ReadOnlyChessGame

class GuiPlayer(color: Color, timer: ChessTimer) : Player(color, timer) {

    override suspend fun search(game: ReadOnlyChessGame, moveListener: Listener) {
        val move = Controller.awaitGuiMove(this)
        moveListener.put(move!!)
        moveListener.done()
    }
}