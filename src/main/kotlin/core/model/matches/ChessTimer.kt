package core.model.matches

interface ChessTimer {

    fun on()

    fun off()

    fun update()

    fun hasTime(): Boolean

    fun outOfTime(): Boolean

    fun nanosRemaining(): Long

    fun bonus(): Long

    fun reset()

}