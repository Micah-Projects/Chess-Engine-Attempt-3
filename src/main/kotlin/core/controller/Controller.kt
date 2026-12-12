package core.controller


import core.Config
import core.model.matches.ChessMatch
import core.model.matches.Match
import core.model.matches.Timer
import core.players.GuiPlayer
import javafx.application.Application
import kotlinx.coroutines.*
import kotlinx.coroutines.coroutineScope
import model.board.Color
import model.board.Piece
import model.game.ChessGame
import model.game.Game
import model.game.ReadOnlyChessGame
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
import model.ai.agents.Player
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.random.Random
import kotlin.system.exitProcess

fun main() = Controller.go(gui = true)




object Controller {
    var match: ChessMatch = Stubs.emptyMatch
    val game: ReadOnlyChessGame  get() = match.game

    var promotion: Piece.Type? = null
    @Volatile
    var guiMove: Move? = null
    private var tempFrom: Int = -1
    private var tempTo: Int = -1
    private lateinit var matchThread: ControllerThread
    private lateinit var eventThread: ControllerThread

    private var runningJob: Job? = null
    private val matchLauncher = CoroutineScope(SupervisorJob() + Dispatchers.Default)


    // entry to the program
    fun go(gui: Boolean = true) {
        matchThread = ControllerThread()
        eventThread = ControllerThread()

        if (gui) thread(isDaemon = true) { Application.launch(GuiMenu::class.java) }
        matchThread.start()
        eventThread.start()
    }


    // - - - - - - - - - - - - - - - functions to be called from other threads
    //** called from the gui thread
    fun callBack(callBack: (() -> Unit)) {
        eventThread.submit(callBack)
    }

    fun promotionEvent(promotion: Piece.Type) {
        eventThread.submit {
            this.promotion = promotion
            makeMove(tempFrom, tempTo)
        }
    }



    fun resetMetadata() {
        GuiGame.viewMatch(Stubs.emptyMatch)
        //GuiGame.orientation = core.Config.player1data.color
    }

    private fun getMatch(fenString: FenString = FenString(), randomize: Boolean = true, viewFromPlayer: Boolean = true): ChessMatch {

        val coin = Random.nextInt(1 + (if (randomize) 1 else 0))

        val p1_color = Color.from(coin)
        val p2_color = p1_color.enemy

        val t1 = Timer(120L * Config.SECOND_NANOS)
        val t2 = Timer(120L * Config.SECOND_NANOS)

        val p1 = Config.PLAYER_1.call(p1_color, t1)
        val p2 = Config.PLAYER_2.call(p2_color, t2)

        val m = Match(p1, p2, fenString)

        return m
    }

    fun startNewGame(fenString: FenString = FenString(), viewFromPlayer: Boolean = true) {
        eventThread.submit {
            resetMetadata()
            guiMove = null
            match = getMatch(fenString)

            if (viewFromPlayer) {
                if (match.p1 is GuiPlayer) GuiGame.orientation = match.p1.color
                else if (match.p2 is GuiPlayer) GuiGame.orientation = match.p2.color
            }

            GuiGame.currentState = GuiGame.States.BOARD_STATE

            runMatch(match)

            GuiGame.viewMatch(match)
        }
    }

    fun runMatch(match: ChessMatch) {
        val prev = runningJob
       runningJob = matchLauncher.launch {
           prev?.cancelAndJoin()
           match.run()
       }
    }



    fun shutDown() {
        exitProcess(0)
    }

    fun tryMove(from: square, to: square) {
        eventThread.submit {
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
        eventThread.submit {
            GuiGame.moveHighlights = game.getMoves(game.turn).filter { it.from() == square }.map { it.to()}.toSet()
        }
    }

    fun clearHighlights() {
        eventThread.submit {
            GuiGame.moveHighlights = setOf()
        }
    }

    // for move calls coming from gui / user

    // this method is currently doing 3 things.. [bad...]
    // It checks if the move is from a gui player and their turn,
    // gets prompts for a promotion if one isnt available
    // makes the move
    private fun makeMove(from: square, to: square) {
        val game = GuiGame.viewMatch.game
        val p = game.getBoard().fetchPiece(from)
        val p2 = game.getBoard().fetchPiece(to)
        var moveAllowed: Boolean = false

        val pl1 = GuiGame.viewMatch.p1
        val pl2 = GuiGame.viewMatch.p2

        // is the user playing and is it their turn? No? then the move attempt will fail
        if (pl1 is GuiPlayer && p.color == pl1.color && game.turn == p.color) {
            moveAllowed = true
        }
        if (pl2 is GuiPlayer && p.color == pl2.color && game.turn == p.color) {
            moveAllowed = true
        }
        // the section above can be written better


        if (!game.getMoves(p.color).any { it.from() == from && it.to() == to }) { /// maybe move this somewhere else...
            GuiGame.clickedSquare = -1
            return
        }


//        println(game.getMoves(Color.WHITE).count())
//        println(game.getMoves(Color.BLACK).count())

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
           // guiMove = \
            val move = Moves.encode(p, from, to, pro, game.getBoard().fetchPiece(to).isNotEmpty())
            pendingMove.complete(move)
           // commandQueue.add(MakeMove(Moves.encode(p, from, to, pro, game.getBoard().fetchPiece(to).isNotEmpty()), game))
            // the above directly touches the game instance, however now we want the match handler to touch them only
           // println(move.literal())
            promotion = null
        }
    }

    // val pendingMove = AtomicReference<Move>()
    var pendingMove = CompletableDeferred<Move>()

    suspend fun awaitGuiMove(player: Player): Move? {
       // pendingMove.set()
//        while (player.timer.hasTime() && guiMove == null) { /* wait */ }
//        val move = guiMove
//        guiMove = null
        try {
            return pendingMove.await()
        } finally {
            pendingMove = CompletableDeferred()
        }

    }

    // going to need an entire overhaul, as match data now comes into play
    fun handleUndo() {
        eventThread.submit {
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


    // - - - - - - - - - - - - - - -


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