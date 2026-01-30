package service.bot

import entity.Card
import entity.GameState
import entity.Phase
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
class BotService(private val rootService: RootService) : Refreshable, AbstractRefreshingService() {

    private fun stupidBotEvaluate() {

        val gameState = checkNotNull(rootService.currentGame).gameState
        println("current phase : ${gameState.currentPhase}")

        when (gameState.currentPhase) {
            Phase.EXPLORING_REGION -> {
                println("Bot plays region card")
                botPlaysRegionCard(gameState)
            }

            Phase.ADVANCED_MODE_PICK -> {
                println("Bot does advanced mode pick")
                botPicksAdvancedCards(gameState)
            }

            Phase.ENDING_EXPLORATION, Phase.FINDING_SANCTUARIES -> {
                if (gameState.currentPhase == Phase.FINDING_SANCTUARIES) {
                    gameState.currentPhase = Phase.ENDING_EXPLORATION
                }
                println("Bot picks sanctuary card")
                botPicksSanctuaryCard(gameState)
                if (gameState.round == 8) {
                    rootService.playerActionService.endTurn()
                    return
                }
                println("Bot picks region card")
                botPicksRegionCard(gameState)
            }

            else -> return
        }

    }

    private fun smartBotEvaluate() {

    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // Main bot update method
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun botUpdate() {
        // Start a thread to avoid blocking behavior due to passive waiting
        Thread {
            val gameState = checkNotNull(rootService.currentGame).gameState
            val nextPlayer = gameState.playerList[gameState.currentPlayer]

            Thread.sleep(gameState.simSpeed)

            if (nextPlayer.type == PlayerType.BOT_EASY) {
                stupidBotEvaluate()
            } else if (nextPlayer.type == PlayerType.BOT_HARD) {
                smartBotEvaluate()
            }
        }.start()
    }

    override fun refreshAfterEndTurn() {
        botUpdate()
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun botPicksAdvancedCards(gameState: GameState) {
        val bot = gameState.playerList[gameState.currentPlayer]

        val randCardList = mutableListOf<Card>()
        randCardList.addAll(bot.advancedHandCards)
        randCardList.removeAt(randCardList.indices.random())
        randCardList.removeAt(randCardList.indices.random())
        randCardList.forEach { id -> println(id.toString()) }

        rootService.playerActionService.pickAdvancedHandCards(
            bot, randCardList[0], randCardList[1], randCardList[2]
        )
    }

    private fun botPlaysRegionCard(gameState: GameState) {
        val currentBot = gameState.playerList[gameState.currentPlayer]
        var maxFameIndex = 0
        for (i in 0..<currentBot.handCards.size) {
            if (currentBot.handCards[i].quest == null) {
                continue
            }
            if (currentBot.handCards[maxFameIndex].quest == null ||
                checkNotNull(currentBot.handCards[i].quest).fame >
                checkNotNull(currentBot.handCards[maxFameIndex].quest).fame
            ) {
                maxFameIndex = i
            }
        }
        if (currentBot.handCards[maxFameIndex].quest == null) {
            val randomSanctuaryCardIndex = Random.nextInt(0, currentBot.handCards.size)
            println("choose random$randomSanctuaryCardIndex")
            rootService.playerActionService.playRegionCard(currentBot.handCards[randomSanctuaryCardIndex])
        } else {
            println("choose $maxFameIndex")
            rootService.playerActionService.playRegionCard(currentBot.handCards[maxFameIndex])
        }
        rootService.playerActionService.endTurn()
    }

    private fun botPicksRegionCard(game: GameState) {
        var maxFameIndex = 0
        for (i in 0..<game.newRegionsField.size) {
            if (game.newRegionsField[i].quest == null) {
                continue
            }
            if (game.newRegionsField[maxFameIndex].quest == null ||
                checkNotNull(game.newRegionsField[i].quest).fame > checkNotNull(
                    game.newRegionsField[maxFameIndex].quest
                ).fame
            ) {
                maxFameIndex = i
            }
        }
        if (game.newRegionsField[maxFameIndex].quest == null) {
            val randomRegionCardIndex = Random.nextInt(0, game.newRegionsField.size)
            println("choose random $randomRegionCardIndex")
            rootService.playerActionService.pickRegionCard(game.newRegionsField[randomRegionCardIndex])
        } else {
            println("choose $maxFameIndex")
            rootService.playerActionService.pickRegionCard(game.newRegionsField[maxFameIndex])
        }
        rootService.playerActionService.endTurn()
    }

    private fun botPicksSanctuaryCard(gameState: GameState) {
        val currentBot = gameState.playerList[gameState.currentPlayer]
        if (currentBot.selectableSanctuaryCards.isEmpty()) {
            println("no sanctuaries for bots"); return
        }

        val randomSanctuaryCardIndex = Random.nextInt(0, currentBot.selectableSanctuaryCards.size)
        println("sanctuary random $randomSanctuaryCardIndex")

        rootService.playerActionService.pickSanctuaryCard(
            currentBot.selectableSanctuaryCards[randomSanctuaryCardIndex]
        )
    }


}