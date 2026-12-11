
import model.matches.MatchMaker
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.*
import org.junit.jupiter.api.Assertions.*

class MatchMakerListenerTest {

    @Test
    fun testmethods() {
        val listener: MatchMaker.Listener = MatchMaker.MoveListener(0)
        assertTrue(listener.getTime() == 0L)
        assertTrue(listener.hasTime() == false)
        assertTrue(listener.popMove() == null)



    }





}