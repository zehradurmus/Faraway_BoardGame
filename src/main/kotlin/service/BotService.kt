package service

import entity.Player
import kotlinx.serialization.Serializable

@Serializable
class BotService(private val rootService: RootService): AbstractRefreshingService(){
    fun onNotifyBot(player: Player,actionType: ActionType){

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

}