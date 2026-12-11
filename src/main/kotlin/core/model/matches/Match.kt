package core.model.matches

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import model.ai.agents.Player
import model.game.Game
import model.game.GameStatus
import model.game.ReadOnlyChessGame
import model.utils.FenString

class Match(private val p1: Player, private val p2: Player, val fen: FenString) : ChessMatch {
    private var running = false
    private val listener = Listener()
    private var chessGame = Game()
    override val game: ReadOnlyChessGame = chessGame

    init {
        if (p1.color == p2.color) throw IllegalArgumentException("Players cannot have the same color.")
    }

    override fun run() {
        // start the game and get the player
        chessGame = Game()
        chessGame.start(fen)


        while (chessGame.isOngoing()) {
            listener.reset() // prepare move listener
            val player = if (p1.color == chessGame.turn) p1 else p2 // set the player

            player.timer.on() // begin their timer and search for their move
            val job = CoroutineScope(Dispatchers.Default).launch {
                player.search(chessGame, listener)
            }

            // while we wait for the player's move, tick the timer
            while (listener.isWaiting() && player.timer.hasTime()) {
                player.timer.update()
            }
            player.timer.off()

            // in the event that the player told us they were done
            if (listener.doneWaiting()) {
                val move = listener.get()
                if (move == null) {
                    // no move submitted, treat it as a timeout
                    chessGame.end(GameStatus.timeout(player.color))
                    return
                }
                chessGame.playMove(move) // play the move and repeat
                continue
            }

            if (player.timer.outOfTime()) {
                job.cancel()
                chessGame.end(GameStatus.timeout(player.color))
            }

        }

    }



    fun update() {}
    fun reset() {}







    // P1 color, timer, listener
    // P2 color, timer, listener





}