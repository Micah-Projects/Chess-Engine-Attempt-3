package core.players

import core.model.matches.ChessTimer
import core.model.matches.Listener
import kotlinx.coroutines.delay
import model.ai.agents.Player
import model.board.Color
import model.game.ReadOnlyChessGame
import kotlin.time.Duration.Companion.microseconds


class RandomBot(color: Color, timer: ChessTimer) : Player(color, timer) {
    override suspend fun search(game: ReadOnlyChessGame, moveListener: Listener) {
        delay(15000.microseconds)
        moveListener.put(game.getMoves(color).random())
        moveListener.done()
    }
}