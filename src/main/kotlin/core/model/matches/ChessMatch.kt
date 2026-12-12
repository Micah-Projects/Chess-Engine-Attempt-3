package core.model.matches

import model.ai.agents.Player
import model.game.ReadOnlyChessGame

// This is a match object, the highest level chess encapsulation possible. Match ( Game ( Board, MoveGen ) ) )
interface ChessMatch {
    val game: ReadOnlyChessGame
    val p1: Player
    val p2: Player
    val running: Boolean
    suspend fun run()

}