package service.bot

import entity.GameState
import entity.Phase
import entity.Player
import entity.PlayerType
import service.AbstractRefreshingService

import service.Refreshable
import service.RootService
import kotlin.random.Random

/**
 * Service class that controls and evaluates a bot player behavior.
 *
 * It determines and executes bot actions whenever a bot player becomes active. Depending on the configured difficulty
 * it evaluates the current [GameState] and performs appropriate moves such as playing and selecting cards and picking
 * new Region cards from the center field. The service reacts to game flow changes by refreshing. The bot actions are
 * triggered automatically when required.
 *
 * @property rootService gives access to other services and stores the current game instance.
 */
class BotService(private val rootService: RootService): Refreshable, AbstractRefreshingService() {
    var counter = 0

    private fun stupidBotEvaluate(player: Player){

        val game = checkNotNull(rootService.currentGame).gameState
        val currentBot = game.playerList[game.currentPlayer]
        when(game.currentPhase){
            Phase.EXPLORING_REGION -> botPlaysRegionCard(game,currentBot)
            Phase.ENDING_EXPLORATION -> {
                botPicksSanctuaryCard(game,currentBot)
                botPicksRegionCard(game,currentBot)
            }
            else -> return
        }

    }
    private fun smartBotEvaluate(player: Player){

    }

    override fun refreshAfterEndTurn(){
        val game = checkNotNull(rootService.currentGame).gameState
        val nextPlayer = game.playerList[game.currentPlayer] //game.playerList[(game.currentPlayer + 1 ) % game.playerList.size]
        println("wake up $counter")
        counter++
        if (nextPlayer.type == PlayerType.BOT_EASY) {
            stupidBotEvaluate(nextPlayer)
        } else {
            smartBotEvaluate(nextPlayer)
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
        if(currentBot.handCards[maxFameIndex].quest == null){
            val randomSanctuaryCardIndex = Random.nextInt(0,currentBot.handCards.size)
            rootService.playerActionService.pickRegionCard(currentBot.handCards[randomSanctuaryCardIndex])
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
        if (game.newRegionsField[maxFameIndex].quest == null){
            val randomRegionCardIndex = Random.nextInt(0,game.newRegionsField.size)
            rootService.playerActionService.pickRegionCard(game.newRegionsField[randomRegionCardIndex])
        }
        rootService.playerActionService.pickRegionCard(game.newRegionsField[maxFameIndex])
    }


    private fun botPicksSanctuaryCard(game: GameState, currentBot: Player){
        val randomSanctuaryCardIndex = Random.nextInt(0,currentBot.selectableSanctuaryCards.size)
        rootService.playerActionService.pickSanctuaryCard(currentBot.selectableSanctuaryCards[randomSanctuaryCardIndex])
    }


}