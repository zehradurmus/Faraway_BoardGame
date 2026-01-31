package service.bot

import entity.Card
import entity.GameState
import entity.Phase
import entity.PlayerType
import entity.Wonders
import service.AbstractRefreshingService

import service.Refreshable
import service.RootService
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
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
    var notFullfilledPreq = Wonders(0, 0, 0)

    private val botExecutor: ExecutorService = Executors.newSingleThreadExecutor()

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
        val gameState = checkNotNull(rootService.currentGame).gameState
        println("current phase : ${gameState.currentPhase}")
        if (gameState.round <= 3) {
            earlyGame(gameState, rootService)
        } else if (gameState.round <= 6) {
            midGame(gameState, rootService)
        } else {
            endGame(gameState, rootService)
        }

    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // Main bot update method
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Updates the bot
     */
    fun updateBot() {
        botExecutor.submit {
            val gameState = checkNotNull(rootService.currentGame).gameState
            val nextPlayer = gameState.playerList[gameState.currentPlayer]

            Thread.sleep(gameState.simSpeed)

            when (nextPlayer.type) {
                PlayerType.BOT_EASY -> stupidBotEvaluate()
                PlayerType.BOT_HARD -> smartBotEvaluate()
                else -> {}
            }
        }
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

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    private fun endGame(game: GameState, rootService: RootService) {

    }

    private fun midGame(game: GameState, rootService: RootService) {

    }

    private fun earlyGame(game: GameState, rootService: RootService) {
        var index: Int? = null
        val currentBot = game.playerList[game.currentPlayer]
        when (game.currentPhase) {
            Phase.EXPLORING_REGION -> {
                println("Bot plays region card")
                index = evalPlayRegionCardEarlyGame(game)
            }

            Phase.ENDING_EXPLORATION, Phase.FINDING_SANCTUARIES -> {
                if (game.currentPhase == Phase.FINDING_SANCTUARIES) {
                    game.currentPhase = Phase.ENDING_EXPLORATION
                }
                println("Bot picks sanctuary card")
                index = evalPickSanctuaryCardEarlyGame(game)

                if (game.round == 8) {
                    rootService.playerActionService.endTurn()
                    return
                }
                println("Bot picks region card")
                index = evalPickRegionCardEarlyGame(game)

            }

            else -> return
        }


    }

    private fun evalPickRegionCardEarlyGame(game: GameState): Int {
        return 0
    }

    private fun evalPickSanctuaryCardEarlyGame(game: GameState): Int {
        return 0
    }

    private fun evalPlayRegionCardEarlyGame(game: GameState): Int {
        val cardsScore = mutableListOf<Int>()
        var preqSum: Int?
        var index: Int?
        val currentBot = game.playerList[game.currentPlayer]
        when (game.round) {
            1 -> {
                currentBot.handCards.forEach { card ->
                    val cardPreq = mutableListOf<Int>()
                    val wondersList = listOf<Int>(card.wonders.animal, card.wonders.mineral, card.wonders.plant)
                    if (card.quest != null) {
                        cardPreq.add(card.quest.prerequisites.animal)
                        cardPreq.add(card.quest.prerequisites.mineral)
                        cardPreq.add(card.quest.prerequisites.plant)

                    }

                    var eval = 0
                    if (card.clue) {
                        eval += 3
                    }
                    if (wondersList.sum() >= 1) {
                        eval += 5
                    }
                    if (cardPreq.isNotEmpty()) {
                        var i = 0
                        cardPreq.forEach { preq ->
                            if (preq > 0) {
                                if (wondersList[i++] > 0) {
                                    eval += 8
                                }
                            }
                        }
                    }

                    if (card.quest != null) {
                        preqSum = cardPreq.sum()
                        when (preqSum) {
                            5 -> {
                                eval += 25
                            }

                            4 -> {
                                eval += 10
                                val commonType = getCommon(card.quest.prerequisites)
                                when (commonType) {
                                    3 -> eval += 6
                                    2 -> eval += 2
                                }
                            }

                            3 -> {
                                val commonType = getCommon(card.quest.prerequisites)
                                when (commonType) {
                                    3 -> eval += 2
                                    2 -> eval += 1
                                }
                            }

                            2 -> {
                                eval += 4
                                val commonType = getCommon(card.quest.prerequisites)
                                if (commonType == 2) {
                                    eval++
                                }
                            }

                            1 -> eval += 6
                            0 -> eval += 9
                        }
                    }
                    cardsScore.add(eval)
                }
                index = cardsScore.indexOf(cardsScore.max())

                notFullfilledPreq = checkNotNull(currentBot.handCards[index].quest).prerequisites
                return index
            }
            2 -> {
                currentBot.handCards.forEach { card ->
                    val wondersList = listOf<Int>(card.wonders.animal, card.wonders.mineral, card.wonders.plant)
                    val cardPreq = mutableListOf<Int>()
                    if (card.quest != null) {
                        cardPreq.add(card.quest.prerequisites.animal)
                        cardPreq.add(card.quest.prerequisites.mineral)
                        cardPreq.add(card.quest.prerequisites.plant)

                    }
                    var eval = 0
                    if (card.clue) {
                        eval += 4
                    }
                    if (wondersList.sum() >= 1) {
                        eval += 5
                    }

                    if (currentBot.playerRegionCards.last().time.duration < card.time.duration) {
                        eval += 5
                    }

                    if (cardPreq.isNotEmpty()) {
                        var i = 0
                        cardPreq.forEach { preq ->
                            if (preq > 0) {
                                if (wondersList[i++] > 0) {
                                    eval += 8
                                }
                            }
                        }
                    }


                    if (card.quest != null) {
                        preqSum = cardPreq.sum()
                        when (preqSum) {
                            5 -> {
                                eval += 15
                            }

                            4 -> {
                                eval += 10
                                val commonType = getCommon(card.quest.prerequisites)
                                when (commonType) {
                                    3 -> eval += 6
                                    2 -> eval += 2
                                }
                            }

                            3 -> {
                                val commonType = getCommon(card.quest.prerequisites)
                                when (commonType) {
                                    3 -> eval += 2
                                    2 -> eval += 1
                                }
                            }

                            2 -> {
                                eval += 3
                                val commonType = getCommon(card.quest.prerequisites)
                                if (commonType == 2) {
                                    eval++
                                }
                            }

                            1 -> eval += 5
                            0 -> eval += 6
                        }
                    }
                    cardsScore.add(eval)
                }
                index = cardsScore.indexOf(cardsScore.max())

                notFullfilledPreq = checkNotNull(currentBot.handCards[index].quest).prerequisites
                return index
            }
            else -> {
                return 0
            }
        }
    }

    private fun getCommon(wonders: Wonders): Int {
        return listOf(wonders.animal, wonders.mineral, wonders.plant).count {
            it > 0
        }
    }


}

