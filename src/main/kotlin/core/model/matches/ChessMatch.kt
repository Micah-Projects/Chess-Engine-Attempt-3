package core.model.matches

import model.game.ReadOnlyChessGame

// This is a match object, the highest level chess encapsulation possible. Match ( Game ( Board, MoveGen ) ) )
interface ChessMatch {
    val game: ReadOnlyChessGame
    fun run()

}