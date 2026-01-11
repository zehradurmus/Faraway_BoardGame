package service

import entity.Player
import kotlinx.serialization.Serializable

@Serializable
class BotService(private val rootService: RootService): AbstractRefreshingService(){
    fun onNotifyBot(player: Player,actionType: ActionType){

    }
    private fun stupidBotEvaluate(player: Player,actionType: ActionType){

    }
    private fun smartBotEvaluate(player: Player,actionType: ActionType){

    }
    private fun evaluateNextMove(player: Player,actionType: ActionType){
        val game = rootService.currentGame
        checkNotNull(game)
        if(game.areBotsHard){
            smartBotEvaluate(player, actionType)
        }
        else{
            stupidBotEvaluate(player,actionType)
        }
    }

}