package core.model.game

import model.board.ChessBoard
import model.board.Color
import model.game.GameStatus
import model.movement.Move

data class GameSnapshot(
    val board: ChessBoard,
    val started: Boolean,
    val turn: Color,
    val plies: Int,
    val repCount: Int,
    val hmClock: Int,
    val status: GameStatus,
    val winner: Color?,
    val moves: List<Move>,
    val movePlayed: Move
)