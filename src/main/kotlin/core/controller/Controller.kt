package core.controller

import command.Command
import command.PrintBoard
import core.Config
import javafx.application.Application
import kotlinx.coroutines.*
import kotlinx.coroutines.coroutineScope
import model.ai.agents.HumanPlayerGui
import model.board.Color
import model.board.Piece
import model.game.ChessGame
import model.game.Game
import model.game.ReadOnlyChessGame
import model.matches.MatchMaker
import model.movement.Moves
import model.utils.FenString
import model.utils.Squares
import model.movement.from
import model.movement.literal
import model.utils.square
import model.movement.to
import model.movement.BitBoardMoveGenerator
import model.movement.Move
import model.movement.MoveGenerator
import model.utils.Stubs
import core.view.GuiGame
import core.view.GuiMenu
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.system.exitProcess

fun main() = Controller.go(gui = true)

object Controller {
    var match: MatchMaker.Match = Stubs.emptyMatch
    val game: ReadOnlyChessGame  get() = match.getGame()

    var promotion: Piece.Type? = null
    var guiMove: Move? = null
    private var tempFrom: Int = -1
    private var tempTo: Int = -1
    private var events = ConcurrentLinkedQueue<(Controller.() -> Unit)>()
    private var commandQueue = ConcurrentLinkedQueue<Command>()

    // - - - - - - - - - - - - - - - functions to be called from other threads

    //** called from the gui thread
    fun callBack(callBack: (Controller.() -> Unit)) {
        events.add(callBack)
    }

    fun printBoard() {
        commandQueue.add(PrintBoard(game.getBoard()))
    }

    fun resetMetadata() {
        MatchMaker.stopMatches()
        GuiGame.viewMatch(Stubs.emptyMatch)
        //GuiGame.orientation = core.Config.player1data.color
    }

    private fun getMatch(fenString: FenString? = null): MatchMaker.Match {
        val game: ChessGame = Game()
        game.start(fenString ?: Config.defaultFen)
        val white = if (Config.player1data.color == Color.WHITE) Config.player1data.player else Config.player2data.player
        val black = if (Config.player1data.color == Color.BLACK) Config.player1data.player else Config.player2data.player

        val newMatch = MatchMaker.Match(
            white,
            black,
            game,
            Config.player1data.time,
            Config.player2data.time
        )
        return newMatch
    }

    fun startNewGame(fenString: FenString? = null) {
        events.add {
            resetMetadata()
            Config.remakeDual()
            guiMove = null
            match = getMatch(fenString)
            GuiGame.viewMatch(match)
            GuiGame.currentState = GuiGame.States.BOARD_STATE
            match.start()
        }
    }

    fun shutDown() {
        exitProcess(0)
    }

    fun tryMove(from: square, to: square) {
        events.add {
            if (validMoveCriteria(from, to)) {
                makeMove(from, to)
            } else {
                GuiGame.clickedSquare = -1
            }
          //  GuiGame.clickedSquare = -1
        // was originally here when the controller dealt with the game and not matches, to prevent rubber banding
            // it is pasted everywhere, it will be good to improve this in the future
        }
    }

    // gui stuff - - - -
    fun updateHighlights(square: square) {
        events.add {
            GuiGame.moveHighlights = game.getMoves(game.turn).filter { it.from() == square }.map { it.to()}.toSet()
        }
    }

    fun clearHighlights() {
        events.add {
            GuiGame.moveHighlights = setOf()
        }
    }

    // for move calls coming from gui / user

    // this method is currently doing 3 things.. [bad...]
    // It checks if the move is from a gui player and their turn,
    // gets prompts for a promotion if one isnt available
    // makes the move
    private fun makeMove(from: square, to: square) {
        val game = GuiGame.viewMatch.getGame()
        val p = game.getBoard().fetchPiece(from)
        val p2 = game.getBoard().fetchPiece(to)
        var moveAllowed = true

        // maybe abstract this spaghetti
        val playerColor: Color
        val isGuiPlayer: Boolean
        if (Config.player1data.player is HumanPlayerGui) {
            playerColor = Config.player1data.color
            isGuiPlayer = true
        } else {
            playerColor = Config.player2data.color
            isGuiPlayer = Config.player2data.player is HumanPlayerGui
        }

        println(isGuiPlayer)
        println(playerColor)

        if (!game.getMoves(p.color).any { it.from() == from && it.to() == to }) { /// maybe move this somewhere else...
            GuiGame.clickedSquare = -1
            return
        }

        // is the user playing and is it their turn? No? then the move attempt will fail
        moveAllowed = game.turn == playerColor && isGuiPlayer

        println(game.getMoves(Color.WHITE).count())
        println(game.getMoves(Color.BLACK).count())

        if (p.isPawn() && Squares.rankOf(to) == p.color.promotionRank) {
            if (promotion == null) {
                GuiGame.promptForPromotion(p.color)
                tempFrom = from
                tempTo = to
                moveAllowed = false
            }
        }

        if (moveAllowed) {
            val pro = promotion ?: Piece.Type.PAWN
            guiMove = Moves.encode(p, from, to, pro, game.getBoard().fetchPiece(to).isNotEmpty())
           // commandQueue.add(MakeMove(Moves.encode(p, from, to, pro, game.getBoard().fetchPiece(to).isNotEmpty()), game))
            // the above directly touches the game instance, however now we want the match handler to touch them only
            println(guiMove?.literal())
            promotion = null
        }
    }

    suspend fun awaitGuiMove(listener: MatchMaker.Listener?): Move? {
        println("Looking for gui move...")
        var i = 0;
        while (guiMove == null && !GuiGame.viewMatch.isTerminated() && listener?.hasTime() ?: true ) {
            // doesn't need to poll super fast
            //delay(core.Config.GUI_TICK_RATE / 1_000_000L)




            delay(25)
            i++
            if (i >= 200)  {
                println("still looking...")
                println("Move: " + guiMove?.literal())
                println("game over?: ${GuiGame.viewMatch.isTerminated()} ")
                println("more time left?: ${listener?.hasTime()}} ")
                i = 0
            }

        /* wait */
        }
        println("Move found")
        val move = guiMove
        guiMove = null // possible to encounter race conditions? Player coroutine + controller thread set this
//        events.add {
//            guiMove = null
//            //GuiGame.clickedSquare = -1
//        } // could be too slow, causing the move to be returned multiple times before beign reset
        return move
    }
    // going to need an entire overhaul, as match data now comes into play
    fun handleUndo() {
        events.add {
            //game.undoMove()

//            if (!history.isEmpty()) {
//                val previous = history.pop()
//                game = previous
//                GuiGame.currentState = GuiGame.States.BOARD_STATE
//                GuiGame.viewBoard(previous.getBoard())
//
//            }
        }
    }



    private fun validMoveCriteria(start: square, end: square): Boolean =
        Squares.allInBounds(start, end)
                && start != end
                && game.getBoard().fetchPiece(start).isNotEmpty()

    //make private
    private fun pollEvents() {
        while (events.isNotEmpty()) {
            events.poll()?.invoke(this)
        }

        if (GuiGame.currentState == GuiGame.States.PROMOTION_PROMPT) {

            if (promotion != null) {
                makeMove(tempFrom, tempTo)
                promotion = null
                tempFrom = -1
                tempTo = -1
                GuiGame.currentState = GuiGame.States.BOARD_STATE
            }
        }
    }



    private fun flushCommands() {
        while (commandQueue.isNotEmpty()) {
            val command = commandQueue.poll()
            try {
                command?.exec()
            } catch (e: Exception) {
                println(e.message)
                for (i in e.stackTrace) {
                    println(i.toString())
                }
            }
        }
    }


    // - - - - - - - - - - - - - - -
    // entry to the program
    fun go(gui: Boolean = true) {
        // testPerft5()
       // benchGenSpeed()
        MatchMaker.initMatchThread()
        if (gui) thread(isDaemon = true) { Application.launch(GuiMenu::class.java) }
        while (true) {
            pollEvents()
            flushCommands()
            Thread.sleep(Config.ENGINE_TICK_RATE)
        }
    }

    fun benchGenSpeed(timeLimit: Long = 1_000_000_000L, position: FenString = FenString(), withGenerator: MoveGenerator = BitBoardMoveGenerator(), printResult: Boolean = true): Int {
        val game = Game()
        val mg = withGenerator
        val oneSecond = 1_000_000_000L
        game.start(position)
        var count = 0
        var now = 0L
        var i = 0L
        val limit = timeLimit
        while (now < limit) {
            val start = System.nanoTime()
            // i++
            mg.generateMoves(game.getBoard(), Color.BLACK)
            val end = System.nanoTime()
            val time = end - start
            count++
            now += time
        }
        if (printResult) {
            println("moves generated: $count times in ${timeLimit/oneSecond.toDouble()} second(s) with ${String.format("%.3f", limit / count.toDouble() )}ns per call. Using ${mg.javaClass.simpleName} ")
        }

        return count
    }

    fun perft(game: ChessGame, depth: Int, trackBranches: Boolean = false): Int {
       // val game = game.clone()
        val maxDepth = depth
        val rootPos = game.toFen()

        return perftRecurse(game, depth, trackBranches, maxDepth, mutableListOf())
    }

    private fun perftRecurse(game: ChessGame, depth: Int, trackBranches: Boolean, maxDepth: Int, trace: MutableList<String>): Int {
        var count = 0
        if (depth <= 0) {
            return 1
        }

        for (move in game.getMoves(game.turn)) {
            val traceStep = "${abs(maxDepth - depth) + 1}. ${move.literal()}"
            try {
                trace.add(traceStep)
                game.playMove(move)
            } catch(e: Exception) {
                println(game.getBoard().textVisual())
                println(game.toFen())
                println("Error in perft at depth $depth: ${e.message}")
                println(e.stackTrace.joinToString("\n"))
                println("trace: ${trace.reversed().joinToString(", ")}")
                break
            }

            val fromThisBranch = perftRecurse(game, depth - 1, trackBranches, maxDepth, trace)
            count += fromThisBranch
            game.undoMove()
            trace.removeAt(trace.indexOf(traceStep))
            if (trackBranches && depth == maxDepth) {
                println("${move.literal()}: $fromThisBranch")
            }
        }

        return count
    }

    suspend fun perftParallel(
        root: ChessGame,
        depth: Int,
        trackBranches: Boolean = false
    ): Long = coroutineScope {

        val moves = root.getMoves(root.turn)
        val results = AtomicLong(0L)

        val jobs = moves.map { move ->
            async(Dispatchers.Default) {
                val gameCopy = root.clone().start(FenString(root.toFen()))
                gameCopy.playMove(move)
                val count = perftRecurseSingleThread(gameCopy, depth - 1)

                if (trackBranches) {
                    println("${move.literal()}: $count")
                }

                results.addAndGet(count.toLong())
            }
        }

        jobs.awaitAll()
        return@coroutineScope results.get()
    }

    private fun perftRecurseSingleThread(
        game: ChessGame,
        depth: Int
    ): Int {
        if (depth == 0) return 1

        var count = 0
        for (move in game.getMoves(game.turn)) {
            game.playMove(move)
            count += perftRecurseSingleThread(game, depth - 1)
            game.undoMove()
        }
        return count
    }
//    fun perft(depth: Int, game: Game) {
//        val game = game.clone()
//       // perd
//
//    }
//
//    fun perft(depth: Int, position: FenString = FenString(), inferenceDepth: Int = -1): Int {
//
//        var count = 0
//        if (depth == 0) {
//            return 1
//        }
//
//        val turn = position.turn
//        val game: ChessGame = Game()
//        game.start(position)
//        val moves = game.getMoves(turn)
//
//        for (move in moves) {
//            val next = game.clone()
//            try {
//                next.playMove(move)
//            } catch (e: IllegalArgumentException) {
//                println(game.getBoard().textVisual())
//                println(game.toFen())
//                break
//            }
//
//            val value = perft(depth - 1, FenString(next.toFen()))
//
//             if (depth == inferenceDepth) {
//                 val fromThisMove = value
//                 println("${move.literal()}: $fromThisMove")
//             }
//
//            count += value
//
//        }
//        return count
//    }


}