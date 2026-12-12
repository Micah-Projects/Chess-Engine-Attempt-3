package core.view


import core.model.matches.ChessMatch



interface View {

    fun viewMatch(match: ChessMatch)
}