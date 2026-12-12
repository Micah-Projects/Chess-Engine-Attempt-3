package core.model.matches

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import model.ai.agents.Player
import model.board.Color
import model.game.Game
import model.game.GameStatus
import model.game.ReadOnlyChessGame
import model.utils.FenString
import kotlin.time.Duration.Companion.nanoseconds

class Match(override val p1: Player, override val p2: Player, val fen: FenString = FenString()) : ChessMatch {
    override var running = false; private set
    private val listener = Listener()
    private var chessGame = Game()
    override val game: ReadOnlyChessGame get() = chessGame

    init {
        require(p1.color != p2.color) { "Players cannot have the same color." }
    }

    override suspend fun run() {
        if (running) return
        running = true
        // start the game and get the player
        chessGame.start(fen)

        while (chessGame.isOngoing()) {
            listener.reset() // prepare move listener
            val player = if (p1.color == chessGame.turn) p1 else p2 // set the player

           // println("Match: active timer: ${player.color}")
            player.timer.on() // begin their timer and search for their move
            val move = try {
                withTimeoutOrNull(player.timer.nanosRemaining().nanoseconds) {
                    player.search(chessGame, listener)
                    listener.get()
                }
            } finally {
                player.timer.off()
            }

            if (move == null) {
                // no move submitted, treat it as a timeout
                chessGame.end(GameStatus.timeout(player.color))
                break
            }
            chessGame.playMove(move)
        }
        // println("Match: Game over: ${game.status}")
    }

}