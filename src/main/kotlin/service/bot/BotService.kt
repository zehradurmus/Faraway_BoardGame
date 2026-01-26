package service.bot

import entity.GameState
import entity.Phase
import entity.Player
import entity.PlayerType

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
class BotService(private val rootService: RootService): Refreshable {
    var turn = 1
    var phase = 1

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
        val nextPlayer = game.playerList[game.currentPlayer] //game.playerList[(game.currentPlayer + 1 ) % game.playerList.size]

        if(turn > game.playerList.size){
            turn = 1
            phase++
        }
        turn++
        if(phase>3){
            phase = 1
        }
        when(phase){
            1 -> game.currentPhase = Phase.EXPLORING_REGION
            2 -> game.currentPhase = Phase.FINDING_SANCTUARIES
            3 -> game.currentPhase = Phase.ENDING_EXPLORATION
            else -> game.currentPhase = Phase.NONE
        }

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