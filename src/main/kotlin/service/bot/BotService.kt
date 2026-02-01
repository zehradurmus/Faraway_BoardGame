package service.bot

import entity.Card
import entity.GameState
import entity.Phase
import entity.PlayerType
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

    private val botExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // Main bot update method
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Updates the bot
     */
    fun updateBot() {
        botExecutor.submit {
            val gameState = checkNotNull(rootService.currentGame).gameState
            val player = gameState.playerList[gameState.currentPlayer]

            Thread.sleep(gameState.simSpeed)

            doBotAction(player.type)
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun doBotAction(playerType: PlayerType) {
        val gameState = checkNotNull(rootService.currentGame).gameState

        if (playerType == PlayerType.PLAYER) return

        when (gameState.currentPhase) {
            Phase.EXPLORING_REGION -> {
                println("Bot plays region card")
                if (playerType == PlayerType.BOT_HARD) {
                    hardBotPlayRegionCard(gameState)
                } else {
                    botPlayRegionCard(gameState)
                }
            }

            Phase.ADVANCED_MODE_PICK -> {
                println("Bot does advanced mode pick")
                if (playerType == PlayerType.BOT_HARD) {
                    hardBotPickAdvancedCards(gameState)
                } else {
                    botPickAdvancedCards(gameState)
                }
            }

            Phase.ENDING_EXPLORATION, Phase.FINDING_SANCTUARIES -> {
                if (gameState.currentPhase == Phase.FINDING_SANCTUARIES) {
                    gameState.currentPhase = Phase.ENDING_EXPLORATION
                }
                println("Bot picks sanctuary card")
                if (playerType == PlayerType.BOT_HARD) {
                    hardBotPickSanctuaryCard(gameState)
                } else {
                    botPicksSanctuaryCard(gameState)
                }
                if (gameState.round == 8) {
                    rootService.playerActionService.endTurn()
                    return
                }
                println("Bot picks region card")
                if (playerType == PlayerType.BOT_HARD) {
                    hardBotPickRegionCard(gameState)
                } else {
                    botPickRegionCard(gameState)
                }
            }

            else -> {}
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // Hard bot
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun hardBotPickRegionCard(gameState: GameState) {
        val roundWeight: Double = 1.0 / gameState.round.toDouble()
        var maxScore: Double = -9999.0
        var pickedCard: Card? = null

        for (card: Card in gameState.newRegionsField) {
            val timeScore = evalRegionExploreTime(gameState, card)
            val scarcityScore = evalRegionScarcity(gameState, card)
            val sanctuaryScore = evalRegionSanctuaryPotential(gameState, card)
            val opponentScore = evalOpponentDeficit(gameState, card)

            val cardScore =
                0.5 * timeScore * roundWeight +
                        0.25 * scarcityScore +
                        0.45 * sanctuaryScore +
                        0.1 * opponentScore

            if (cardScore > maxScore) {
                maxScore = cardScore
                pickedCard = card
            }
        }

        checkNotNull(pickedCard)
        rootService.playerActionService.pickRegionCard(pickedCard)
    }

    private fun hardBotPickSanctuaryCard(gameState: GameState) {
        var maxScore: Double = -9999.0
        var pickedSanctuaryCard: Card? = null

        val currentBot = gameState.playerList[gameState.currentPlayer]
        if (currentBot.selectableSanctuaryCards.isEmpty()) {
            println("No sanctuaries to collect"); return
        }

        for (card: Card in currentBot.selectableSanctuaryCards) {
            val valueScore = evalSanctuaryValue(gameState, card)
            val difficultyScore = evalSanctuaryDifficulty(gameState, card)
            val regionScore = evalSanctuaryRegionBonus(gameState, card)

            val totalPoints = valueScore + difficultyScore + regionScore

            if (totalPoints > maxScore) {
                maxScore = totalPoints
                pickedSanctuaryCard = card
            }
        }

        checkNotNull(pickedSanctuaryCard)
        rootService.playerActionService.pickSanctuaryCard(pickedSanctuaryCard)
    }

    private fun hardBotPlayRegionCard(gameState: GameState) {
        var maxScore: Double = -9999.0
        var playedCard: Card? = null

        val currentBot = gameState.playerList[gameState.currentPlayer]

        for (card: Card in currentBot.handCards) {
            val totalPoints = evalPlayRegionCardRequirements(
                gameState, card, (1.0 / gameState.round.toDouble())
            )

            if (totalPoints > maxScore) {
                maxScore = totalPoints
                playedCard = card
            }
        }

        checkNotNull(playedCard)
        rootService.playerActionService.playRegionCard(playedCard)
        rootService.playerActionService.endTurn()
    }

    /**
     * Struct of cards and its corresponding value for the advanced cards selection
     */
    data class ValueCard(
        val card: Card,
        val value: Double
    )

    private fun hardBotPickAdvancedCards(gameState: GameState) {
        val currentBot = gameState.playerList[gameState.currentPlayer]

        if (currentBot.advancedHandCards.isEmpty())
            throw IllegalArgumentException("Bot ${gameState.currentPlayer} has no advanced cards")

        val valueCardList = mutableListOf<(ValueCard)>()

        for ((i: Int, card: Card) in currentBot.advancedHandCards.withIndex()) {
            val timeScore = evalRegionExploreTime(gameState, card)
            valueCardList.add(ValueCard(card, timeScore))
        }
        valueCardList.sortedByDescending { it.value }

        rootService.playerActionService.pickAdvancedHandCards(
            currentBot,
            valueCardList[0].card,
            valueCardList[1].card,
            valueCardList[2].card
        )
    }

    // Point calculation methods

    private fun evalRegionExploreTime(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalRegionScarcity(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalRegionSanctuaryPotential(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalOpponentDeficit(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalSanctuaryValue(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalSanctuaryDifficulty(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalSanctuaryRegionBonus(gameState: GameState, card: Card): Double {
        return 0.0
    }

    private fun evalPlayRegionCardRequirements(
        gameState: GameState, card: Card, roundWeight: Double
    ): Double {
        return 0.0
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // Easy bot
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun botPickAdvancedCards(gameState: GameState) {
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

    private fun botPlayRegionCard(gameState: GameState) {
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

    private fun botPickRegionCard(game: GameState) {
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

