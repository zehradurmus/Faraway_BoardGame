package entity

class GameState(var currentPlayer:Player, var round: Int, val isOnline: Boolean, val simSpeed: Int) {
    var regionCardsStack: MutableList<Card> = mutableListOf()
    var discardPile: MutableList<Card> = mutableListOf()
    var sanctuaryCardsStack: MutableList<Card> = mutableListOf()
    var newRegionsField: MutableList<Card> = mutableListOf()
    var playerList : MutableList<Player> = mutableListOf()
}