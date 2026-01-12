package service

import entity.Player
import kotlinx.serialization.Serializable

@Serializable
class BotService(private val rootService: RootService): Refreshable{
    fun onNotifyBot(player: Player){

    }
    private fun stupidBotEvaluate(player: Player){
        
    }
    private fun smartBotEvaluate(player: Player){

    }
    private fun evaluateNextMove(player: Player){
        val game = rootService.currentGame
        checkNotNull(game)
        if(game.areBotsHard){
            smartBotEvaluate(player)
        }
        else{
            stupidBotEvaluate(player)
        }
    }

    override fun refreshAfterEndTurn(){
        val game = checkNotNull(rootService.currentGame).gameState
        val nextPlayer = game.playerList[(game.currentPlayer + 1 ) % game.playerList.size]
        if(nextPlayer.isBot){
            onNotifyBot(nextPlayer)
        }
    }


}