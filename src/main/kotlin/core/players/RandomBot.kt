package core.players

import core.model.matches.ChessTimer
import core.model.matches.Listener
import kotlinx.coroutines.delay
import model.ai.agents.Player
import model.board.Color
import model.game.ReadOnlyChessGame
import kotlin.random.Random
import kotlin.time.Duration.Companion.microseconds


class RandomBot(color: Color, timer: ChessTimer) : Player(color, timer) {
    override suspend fun search(game: ReadOnlyChessGame, moveListener: Listener) {
        delay((Random.nextInt(20_000, 500_000)).microseconds)
        moveListener.put(game.getMoves(color).random())
        moveListener.done()
    }
}