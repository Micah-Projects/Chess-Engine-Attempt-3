package model.utils

import model.ai.agents.RandomMover
import model.game.ChessGame
import model.game.Game
import model.game.GameStatus
import model.matches.MatchMaker

object Stubs {
    val emptyGame: ChessGame = Game().apply {
        start()
        end()
    }
    val emptyMatch: MatchMaker.Match = MatchMaker.Match(RandomMover(), RandomMover(), emptyGame, null, null)
}