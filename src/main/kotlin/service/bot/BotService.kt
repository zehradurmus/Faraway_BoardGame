package service.bot

import entity.GameState
import entity.Phase
import entity.Player

import kotlinx.serialization.Serializable
import service.Refreshable
import service.RootService
import kotlin.random.Random

@Serializable
class BotService(private val rootService: RootService): Refreshable {
    fun onNotifyBot(player: Player){

    }
    private fun stupidBotEvaluate(player: Player){

        val game = checkNotNull(rootService.currentGame).gameState
        val currentBot = game.playerList[game.currentPlayer]
        when(game.currentPhase){
            Phase.EXPLORING_REGION -> botPlaysRegionCard(game,currentBot)
            Phase.ENDING_EXPLORATION -> {
                botPicksRegionCard(game,currentBot)
                botPicksSanctuaryCard(game,currentBot)
            }
            else -> return
        }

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

    private fun botPlaysRegionCard(game: GameState, currentBot: Player){
        var maxFameIndex = 0
        for (i in 0..currentBot.handCards.size){
            if (currentBot.handCards[i].quest == null){
                continue
            }
            if(checkNotNull(currentBot.handCards[i].quest).fame>checkNotNull(currentBot.handCards[maxFameIndex].quest).fame){
                maxFameIndex = i
            }
        }
        rootService.playerActionService.pickRegionCard(currentBot.handCards[maxFameIndex])
    }


    private fun botPicksRegionCard(game: GameState, currentBot: Player){
        var maxFameIndex = 0
        for (i in 0..game.newRegionsField.size){
            if (game.newRegionsField[i].quest == null){
                continue
            }
            if(checkNotNull(game.newRegionsField[i].quest).fame>checkNotNull(game.newRegionsField[maxFameIndex].quest).fame){
                maxFameIndex = i
            }
        }
        rootService.playerActionService.pickRegionCard(game.newRegionsField[maxFameIndex])
    }


    private fun botPicksSanctuaryCard(game: GameState, currentBot: Player){
        val randomSanctuaryCardIndex = Random.nextInt(0,game.newRegionsField.size)
        rootService.playerActionService.pickSanctuaryCard(game.newRegionsField[randomSanctuaryCardIndex])
    }


}