package core

import model.ai.agents.Player
import model.board.Color
import model.utils.FenString
import kotlin.random.Random
import kotlin.reflect.KClass
import kotlin.reflect.full.primaryConstructor

const val DEBUG = false
object Config {
    const val MAGIC_KEYS_FILE_PATH = "src/main/kotlin/model/utils/MagicKeys.txt"
    const val MAX_MATCHES = 100

    const val SECOND_NANOS = 1_000_000_000
    const val SECOND_MILLIS = 1_000L

    const val ENGINE_TPS: Int = 30
    const val GUI_TPS: Int = 40

    const val ENGINE_TICK_RATE: Long = SECOND_MILLIS / ENGINE_TPS
    const val GUI_TICK_RATE = SECOND_NANOS / GUI_TPS

    const val DELAY_TIME_NANOS = 0//1 * SECOND_NANOS
    const val DELAY_TIME_MILLIS = 1 * SECOND_MILLIS

    data class PlayerContext(val color: Color, val time: Long, val player: Player)

    data class Dual(val p1: PlayerContext, val p2: PlayerContext, val ranomizeColors: Boolean, val tc: Long, val tc2: Long)

    /**
     * if [randomizeColors] is set to false, player 1 will always be white, and player 2 will always be black
     * if it is desired that player 1 is black, swap the order in which the players are inputted to the function
     * Similarly, for the time control, [tc], both players will receive tc if only tc is specified. if tc2 is specified,
     * player 2 gets that time control
     */
    fun <T : Player, U : Player> getDual(player1: KClass<T>, player2: KClass<U>, randomizeColors: Boolean = true, tc: Long = 300L * SECOND_NANOS, tc2: Long = tc): Dual {
        val roll = if (randomizeColors) Random.nextInt(2) else 0
        val p1 = PlayerContext(Color.from(roll), tc, player1.primaryConstructor!!.call())
        val p2 = PlayerContext(Color.from(1 - roll), tc2, player2.primaryConstructor!!.call())
        return Dual(p1, p2, randomizeColors, tc, tc2)
    }

    fun remakeDual() {
        dual = getDual(dual.p1.player::class, dual.p2.player::class, randomizeColors = dual.ranomizeColors, tc = dual.tc, tc2 = dual.tc2)
    }

    lateinit var dual: Dual
    lateinit var defaultFen: FenString
    val player1data: PlayerContext get() = dual.p1
    val player2data: PlayerContext get() = dual.p2
}