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

    private fun stupidBotEvaluate(player: Player){

        val game = checkNotNull(rootService.currentGame).gameState
        val currentBot = game.playerList[game.currentPlayer]
        println("current phase : ${game.currentPhase}")
        when(game.currentPhase){
            Phase.EXPLORING_REGION -> {
                println("botPlaysRegionCard")
                botPlaysRegionCard(game,currentBot)
            }

            Phase.ENDING_EXPLORATION,Phase.FINDING_SANCTUARIES -> {
                if (game.currentPhase == Phase.FINDING_SANCTUARIES){
                    game.currentPhase =  Phase.ENDING_EXPLORATION
                }
                println("botPicksSanctuaryCard")
                botPicksSanctuaryCard(game,currentBot)
                if(game.round == 8){
                    rootService.playerActionService.endTurn()
                    return
                }
                println("botPicksRegionCard")
                botPicksRegionCard(game,currentBot)
            }

            else -> return
        }

    }
    //private fun smartBotEvaluate(player: Player)

    // TODO:
    // update after undo and redo
    // advanced mode compatibility (select cards from advanced mode popup)

    override fun refreshAfterEndTurn(){
        // Start a thread to avoid blocking behavior due to passive waiting
        Thread {
            val game = checkNotNull(rootService.currentGame).gameState
            val nextPlayer = game.playerList[game.currentPlayer]

            Thread.sleep(game.simSpeed)

            if (nextPlayer.type == PlayerType.BOT_EASY) {
                stupidBotEvaluate(nextPlayer)
            } else {
                // smartBotEvaluate(nextPlayer)
            }
        }.start()
    }

    private fun botPlaysRegionCard(game: GameState, currentBot: Player){
        var maxFameIndex = 0
        for (i in 0..currentBot.handCards.size - 1){
            if (currentBot.handCards[i].quest == null){
                continue
            }
            if(currentBot.handCards[maxFameIndex].quest==null ||
                checkNotNull(currentBot.handCards[i].quest).fame>
                checkNotNull(currentBot.handCards[maxFameIndex].quest).fame){
                maxFameIndex = i
            }
        }
        if(currentBot.handCards[maxFameIndex].quest == null){
            val randomSanctuaryCardIndex = Random.nextInt(0,currentBot.handCards.size)
            println("choose random$randomSanctuaryCardIndex")
            rootService.playerActionService.
            playRegionCard(currentBot.handCards[randomSanctuaryCardIndex])
            return
        }
        println("choose $maxFameIndex")
        rootService.playerActionService.playRegionCard(currentBot.handCards[maxFameIndex])
        rootService.playerActionService.endTurn()
    }


    private fun botPicksRegionCard(game: GameState, currentBot: Player){

        var maxFameIndex = 0
        for (i in 0..game.newRegionsField.size - 1){
            if (game.newRegionsField[i].quest == null){
                continue
            }
            if(game.newRegionsField[maxFameIndex].
                quest==null ||checkNotNull(game.newRegionsField[i].quest).
                fame>checkNotNull(game.newRegionsField[maxFameIndex].quest).fame){
                maxFameIndex = i
            }
        }
        if (game.newRegionsField[maxFameIndex].quest == null){
            val randomRegionCardIndex = Random.nextInt(0,game.newRegionsField.size)
            println("choose random $randomRegionCardIndex")
            rootService.playerActionService.pickRegionCard(game.newRegionsField[randomRegionCardIndex])
            return
        }
        println("choose $maxFameIndex")
        rootService.playerActionService.pickRegionCard(game.newRegionsField[maxFameIndex])
        rootService.playerActionService.endTurn()
    }


    private fun botPicksSanctuaryCard(game: GameState, currentBot: Player){
        if (currentBot.selectableSanctuaryCards.isEmpty()){
            println("no sanctuaries for bots")
            return
        }
        val randomSanctuaryCardIndex = Random.nextInt(0,currentBot.selectableSanctuaryCards.size)
        println("sanctuary random $randomSanctuaryCardIndex")
        rootService.playerActionService.pickSanctuaryCard(currentBot.selectableSanctuaryCards[randomSanctuaryCardIndex])
    }


}