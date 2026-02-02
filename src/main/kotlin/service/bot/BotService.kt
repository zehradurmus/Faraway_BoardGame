package service.bot


import entity.Card
import entity.GameState
import entity.Phase
import entity.PlayerType
import entity.QuestType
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
                    botPickSanctuaryCard(gameState)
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

    private fun botPickSanctuaryCard(gameState: GameState) {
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
    // Hard bot
    ////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    private fun hardBotPickRegionCard(gameState: GameState) {
        val roundWeight: Double = 1.0 / gameState.round.toDouble()
        var maxScore: Double = Double.NEGATIVE_INFINITY
        var pickedCard: Card? = null

        for (card: Card in gameState.newRegionsField) {
            val timeScore = evalRegionExploreTime(gameState, card)
            val scarcityScore = evalRegionScarcity(gameState, card)
            val wondersScore = evalWonderPotential(gameState, card)

            val cardScore =
                0.5 * timeScore * roundWeight +
                        0.25 * scarcityScore +
                        0.45 * wondersScore

            if (cardScore > maxScore) {
                maxScore = cardScore
                pickedCard = card
            }
        }

        if (pickedCard == null) {
            println("Hard bot couldn't pick region card")
            botPickRegionCard(gameState); return
        }
        rootService.playerActionService.pickRegionCard(pickedCard)
        rootService.playerActionService.endTurn()
    }

    private fun hardBotPickSanctuaryCard(gameState: GameState) {
        var maxScore: Double = Double.NEGATIVE_INFINITY
        var pickedSanctuaryCard: Card? = null

        val currentBot = gameState.playerList[gameState.currentPlayer]
        if (currentBot.selectableSanctuaryCards.isEmpty()) {
            println("No sanctuaries to collect"); return
        }

        for (card: Card in currentBot.selectableSanctuaryCards) {
            if (!card.sanctuary) continue

            val valueScore = evalSanctuaryValue(gameState, card)
            val difficultyScore = evalSanctuaryDifficulty(gameState, card)

            val totalPoints = valueScore + difficultyScore

            if (totalPoints > maxScore) {
                maxScore = totalPoints
                pickedSanctuaryCard = card
            }
        }

        if (pickedSanctuaryCard == null) {
            println("Hard bot couldn't pick sanctuary card")
            botPickSanctuaryCard(gameState); return
        }
        rootService.playerActionService.pickSanctuaryCard(pickedSanctuaryCard)
    }

    private fun hardBotPlayRegionCard(gameState: GameState) {
//        var maxScore: Double = Double.NEGATIVE_INFINITY
//        var playedCard: Card? = null
//
//        val currentBot = gameState.playerList[gameState.currentPlayer]
//
//        for (card: Card in currentBot.handCards) {
//            if (card.sanctuary) continue
//            val totalPoints = evalPlayRegionCardRequirements(
//                gameState, card, (1.0 / gameState.round.toDouble())
//            )
//
//            if (totalPoints > maxScore) {
//                maxScore = totalPoints
//                playedCard = card
//            }
//        }
//
//        if (!currentBot.handCards.contains(playedCard)) {
//            println("Hard bot hand did not contain this handCard")
//            botPlayRegionCard(gameState); return
//        }
//        if (playedCard == null) {
//            println("Hard bot couldn't play region card")
//            botPlayRegionCard(gameState); return
//        }
//        rootService.playerActionService.playRegionCard(playedCard)
//        rootService.playerActionService.endTurn()

        botPlayRegionCard(gameState)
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
        val currentBot = gameState.playerList[gameState.currentPlayer]

        val duration = card.time.duration.toDouble()
        var score = 6.0 - duration * 0.2   // lower than 12 -> lower score

        val played = currentBot.playerRegionCards
        if (played.isEmpty()) return score

        val prevCard = played.last()
        val prevPlayedCardDuration = prevCard.time.duration
        val bonus = if (duration > prevPlayedCardDuration) 2.0 else 0.0
        score += bonus

        return score
    }

    private fun evalRegionScarcity(gameState: GameState, card: Card): Double {
        val currentBot = gameState.playerList[gameState.currentPlayer]
        val played = currentBot.playerRegionCards

        if (played.isEmpty()) return 0.0
        var score = 0.0

        var matchingRegionQuests = 0

        for (prev in played) {
            val quest = prev.quest ?: continue

            val questTypes = quest.types.contains(QuestType.BIOME_BLUE) ||
                    quest.types.contains(QuestType.BIOME_GREEN) ||
                    quest.types.contains(QuestType.BIOME_RED)

            if (questTypes ||
                quest.types.contains(QuestType.BIOME_YELLOW) ||
                quest.types.contains(QuestType.BIOME_ALL)
            ) {
                matchingRegionQuests++
            }
        }
        if (matchingRegionQuests == 0) return 0.0

        val cardQuest = card.quest
        if (cardQuest != null) {
            val types = cardQuest.types

            if (types.contains(QuestType.BIOME_BLUE)) score += 1.5
            if (types.contains(QuestType.BIOME_GREEN)) score += 1.5
            if (types.contains(QuestType.BIOME_RED)) score += 1.5
            if (types.contains(QuestType.BIOME_YELLOW)) score += 1.5
            if (types.contains(QuestType.BIOME_ALL)) score += 3.5
        }
        score *= (1.0 + matchingRegionQuests * 0.25)

        return score
    }

    private fun evalWonderPotential(gameState: GameState, card: Card): Double {
        val currentBot = gameState.playerList[gameState.currentPlayer]
        val played = currentBot.playerRegionCards

        val wonders = card.wonders
        val wonderCount = wonders.animal + wonders.mineral + wonders.plant

        var score = wonderCount * 1.2

        if (played.isEmpty()) return score

        var heavyQuest: Card? = null
        var heavyQuestRequirementSum = 0

        for (prev in played) {
            val q = prev.quest ?: continue

            val reqSum = q.prerequisites.animal +
                    q.prerequisites.mineral +
                    q.prerequisites.plant
            if (reqSum >= 3) {
                heavyQuest = prev
                heavyQuestRequirementSum = reqSum
                break
            }
        }

        if (heavyQuest == null) return score

        val indexOfQuest = played.indexOf(heavyQuest)
        if (indexOfQuest == -1) return score

        var fulfilledAfterQuest = 0

        for (i in indexOfQuest + 1 until played.size) {
            val c = played[i]
            fulfilledAfterQuest += c.wonders.animal
            fulfilledAfterQuest += c.wonders.mineral
            fulfilledAfterQuest += c.wonders.plant
        }

        if (fulfilledAfterQuest > 0 && wonderCount > 0) {
            val synergyMultiplier = 1.0 + (fulfilledAfterQuest * 0.15)
            val synergyBonus = heavyQuestRequirementSum * 0.4 * synergyMultiplier
            score += synergyBonus
        }

        return score
    }


//    private fun evalOpponentDeficit(gameState: GameState, card: Card): Double {
//        return 0.0
//    }

    private fun evalSanctuaryValue(gameState: GameState, card: Card): Double {
        val currentBot = gameState.playerList[gameState.currentPlayer]
        val played = currentBot.playerRegionCards

        val baseScore = card.quest?.fame?.toDouble() ?: 0.0
        if (played.isEmpty()) return baseScore

        var questScore = 0.0
        var questsProgCount = 0
        val sanctuaryWonders = card.wonders
        val sanctuaryWonderSum =
            sanctuaryWonders.animal + sanctuaryWonders.mineral + sanctuaryWonders.plant

        for (prev in played) {
            val prevQuest = prev.quest ?: continue

            val matchAnimal = minOf(sanctuaryWonders.animal, prevQuest.prerequisites.animal)
            val matchMineral = minOf(sanctuaryWonders.mineral, prevQuest.prerequisites.mineral)
            val matchPlant = minOf(sanctuaryWonders.plant, prevQuest.prerequisites.plant)

            val cardMatchValue = matchAnimal + matchMineral + matchPlant

            if (cardMatchValue > 0) {
                questsProgCount++
                questScore += cardMatchValue * 1.5
            }
        }
        if (questsProgCount >= 2) questScore *= 1.8
        if (sanctuaryWonderSum >= 2) questScore += sanctuaryWonderSum * 0.5

        return baseScore + questScore
    }

    private fun evalSanctuaryDifficulty(gameState: GameState, card: Card): Double {
        val currentBot = gameState.playerList[gameState.currentPlayer]
        val played = currentBot.playerRegionCards

        val questCard = card.quest ?: return 0.0

        var haveAnimal = 0
        var haveMineral = 0
        var havePlant = 0

        for (prev in played) {
            haveAnimal += prev.wonders.animal
            haveMineral += prev.wonders.mineral
            havePlant += prev.wonders.plant
        }

        val reqAnimal = questCard.prerequisites.animal
        val reqMineral = questCard.prerequisites.mineral
        val reqPlant = questCard.prerequisites.plant

        val missingAnimal = maxOf(0, reqAnimal - haveAnimal)
        val missingMineral = maxOf(0, reqMineral - haveMineral)
        val missingPlant = maxOf(0, reqPlant - havePlant)

        val totalMissing = missingAnimal + missingMineral + missingPlant

        return totalMissing * (-1.2)
    }
}

