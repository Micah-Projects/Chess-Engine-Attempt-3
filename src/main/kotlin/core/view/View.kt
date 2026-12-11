package core.view


import model.game.ReadOnlyChessGame
import model.matches.MatchMaker

interface View {

    fun viewMatch(match: MatchMaker.Match)
}