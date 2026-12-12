package model.utils

import core.model.matches.ChessMatch
import core.model.matches.Match
import core.model.matches.Timer
import core.players.RandomBot
import model.board.Color
import model.game.ChessGame
import model.game.Game


object Stubs {
    val emptyGame: ChessGame = Game().apply {
        start()
        end()
    }
    val emptyMatch: ChessMatch = Match(
        RandomBot(Color.WHITE, Timer(0)),
        RandomBot(Color.BLACK, Timer(0))
    )
}