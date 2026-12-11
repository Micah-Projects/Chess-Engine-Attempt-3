package model.ai.agents

import core.controller.Controller
import model.board.Color
import model.game.ReadOnlyChessGame
import model.matches.MatchMaker

class HumanPlayerGui : Player() {
    override fun prepareContext(game: ReadOnlyChessGame, team: Color, tc: Long?) {
    }

    override suspend fun search(listener: MatchMaker.Listener, game: ReadOnlyChessGame) {
        val move = Controller.awaitGuiMove(listener)
       listener.take(move ?: return)
    }

}