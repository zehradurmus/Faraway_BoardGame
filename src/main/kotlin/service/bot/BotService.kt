package service.bot


import entity.Card
import entity.GameState
import entity.Phase
import entity.PlayerType
import entity.QuestType
import entity.Wonders
import service.AbstractRefreshingService
import service.Refreshable
import service.RootService
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.collections.set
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

            if (quest.types.contains(QuestType.BIOME_BLUE) ||
                quest.types.contains(QuestType.BIOME_GREEN) ||
                quest.types.contains(QuestType.BIOME_RED) ||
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


    private fun evalPlayRegionCardRequirements(
        gameState: GameState, card: Card, roundWeight: Double
    ): Double {
        val cardPreq = mutableListOf<Int>() // card prerequisites list
        val wondersList = listOf(card.wonders.animal, card.wonders.mineral, card.wonders.plant) // card wonders list
        if (card.quest != null) {
            cardPreq.add(card.quest.prerequisites.animal)
            cardPreq.add(card.quest.prerequisites.mineral)
            cardPreq.add(card.quest.prerequisites.plant)
        }

        var eval = 0.0// heuristic evaluation
        // card has clue?
        if (card.clue) {
            eval += 0.75 / roundWeight
            eval += evaluationMatchClueQuest(gameState, card, roundWeight)
        }
        // card has at least wonder
        if (wondersList.sum() >= 1) {
            eval += (wondersList.sum() * 1.25) / roundWeight
            eval += evaluationMatchPreq(gameState, card, roundWeight)
            eval += evaluationMatchWonderQuest(gameState, card, roundWeight)
        }
        // night card
        if (card.time.night) {
            eval += 0.5 / roundWeight
            eval += evaluationMatchNightQuest(gameState, card, roundWeight)
        }
        // wonder matches card preq
        if (cardPreq.isNotEmpty()) {
            var i = 0
            cardPreq.forEach { preq ->
                if (preq > 0) {
                    if (wondersList[i++] > 0) eval += 2.0
                }
            }
        }
        eval += evaluationBynumberOfPrequisities(cardPreq, card, roundWeight)
        eval += evaluationMatchRegionQuest(gameState, card, roundWeight)
        return eval
    }

    ///////////////////////////////////////////////////////
    // local  functions
    ///////////////////////////////////////////////////////

    private fun evaluationBynumberOfPrequisities(
        cardPreq: MutableList<Int>,
        card: Card,
        roundWeight: Double
    ): Double {
        var localEval = 0.0
        if (card.quest != null) {
            val preqSum = cardPreq.sum()
            when (preqSum) {
                5 -> {
                    localEval += 3.0 * roundWeight * roundWeight
                }

                4 -> {
                    localEval += 2.0 * roundWeight
                    val commonType = getMostCommonType(card.quest.prerequisites)
                    when (commonType) {
                        4 -> localEval += 0.5
                        3 -> localEval += 0.3
                        2 -> localEval += 0.1
                    }
                }

                3 -> {
                    localEval += 1.2 / roundWeight
                    val commonType = getMostCommonType(card.quest.prerequisites)
                    when (commonType) {
                        3 -> localEval += 0.2
                        2 -> localEval += 0.1
                    }
                }

                2 -> {
                    localEval += 1.4 / roundWeight
                    val commonType = getMostCommonType(card.quest.prerequisites)
                    if (commonType == 2) {
                        localEval += 0.2
                    }
                }

                1 -> localEval += 1.5 / roundWeight
                0 -> localEval += 1.7 / roundWeight
            }
        }
        return localEval

    }

    private fun evaluationMatchClueQuest(gameState: GameState, card: Card, roundWeight: Double): Double {
        val playedRegionCards = gameState.playerList[gameState.currentPlayer].playerRegionCards
        var clueCounter = 0
        var localEval = 0.0
        if (checkNotNull(card.quest).types.contains(QuestType.CLUE))
            playedRegionCards.forEach { card ->
                if (card.clue) {
                    clueCounter++
                }
            }

        when {
            clueCounter >= playedRegionCards.size * 0.75 -> localEval += 1.8 / roundWeight
            clueCounter >= playedRegionCards.size * 0.5 -> localEval += 1.6 / roundWeight
            clueCounter == 0 -> localEval += 0.0
            else -> localEval += 0.8 / roundWeight
        }
        return localEval
    }

    private fun evaluationMatchNightQuest(gameState: GameState, card: Card, roundWeight: Double): Double {
        val playedRegionCards = gameState.playerList[gameState.currentPlayer].playerRegionCards
        var nightCounter = 0
        var localEval = 0.0
        if (checkNotNull(card.quest).types.contains(QuestType.CLUE))
            playedRegionCards.forEach { card ->
                if (card.clue) {
                    nightCounter++
                }
            }

        when {
            nightCounter >= playedRegionCards.size * 0.75 -> localEval += 1.1 / roundWeight
            nightCounter >= playedRegionCards.size * 0.5 -> localEval += 0.7 / roundWeight
            nightCounter == 0 -> localEval += 0.0
            else -> localEval += 0.3 / roundWeight
        }
        return localEval
    }

    private fun evaluationMatchRegionQuest(gameState: GameState, card: Card, roundWeight: Double): Double {
        val playedRegionCards = gameState.playerList[gameState.currentPlayer].playerRegionCards
        var localEval = 0.0
        val mostCommonregionCounter = mostCommonregionCounter(playedRegionCards, card)

        when {
            mostCommonregionCounter >= playedRegionCards.size * 0.75 -> localEval += 1.5 / roundWeight
            mostCommonregionCounter >= playedRegionCards.size * 0.5 -> localEval += 1.3 / roundWeight
            mostCommonregionCounter == 0 -> localEval += 0.0
            else -> localEval += 0.8 / roundWeight
        }
        return localEval
    }

    private fun evaluationMatchWonderQuest(gameState: GameState, card: Card, roundWeight: Double): Double {
        val playedRegionCards = gameState.playerList[gameState.currentPlayer].playerRegionCards
        var localEval = 0.0
        val mostCommonWonderCounter = mostCommonWonderCounter(playedRegionCards, card)

        when {
            mostCommonWonderCounter >= playedRegionCards.size * 0.75 -> localEval += 1.7 / roundWeight
            mostCommonWonderCounter >= playedRegionCards.size * 0.5 -> localEval += 1.5 / roundWeight
            mostCommonWonderCounter == 0 -> localEval += 0.0
            else -> localEval += 0.8 / roundWeight
        }
        return localEval
    }

    private fun evaluationMatchPreq(gameState: GameState, card: Card, roundWeight: Double): Double {
        val playedRegionCards = gameState.playerList[gameState.currentPlayer].playerRegionCards
        var localEval = 0.0
        val mostCommonPreqCounter = mostCommonPreqCounter(playedRegionCards, card)
        when {
            mostCommonPreqCounter >= playedRegionCards.size * 0.75 -> localEval += 2.2 / roundWeight
            mostCommonPreqCounter >= playedRegionCards.size * 0.5 -> localEval += 1.8 / roundWeight
            mostCommonPreqCounter == 0 -> localEval += 0.0
            else -> localEval += 1.5 / roundWeight
        }
        return localEval
    }

    private fun getMostCommonType(preqs: Wonders): Int {
        return listOf(preqs.animal, preqs.mineral, preqs.plant).count {
            it > 0
        }
    }

    private fun mostCommonregionCounter(playedRegionCard: MutableList<Card>, card: Card): Int {
        var blueCounter = 0
        var greenCounter = 0
        var yellowCounter = 0
        var redCounter = 0
        var allBiomeCounter = 0
        val regionMap = mutableMapOf(
            QuestType.BIOME_GREEN to 0,
            QuestType.BIOME_BLUE to 0,
            QuestType.BIOME_YELLOW to 0,
            QuestType.BIOME_RED to 0,
            QuestType.BIOME_ALL to 0
        )

        playedRegionCard.forEach { card ->
            card.quest?.types?.forEach { questType ->
                when (questType) {
                    QuestType.BIOME_YELLOW -> regionMap[QuestType.BIOME_YELLOW] = ++yellowCounter
                    QuestType.BIOME_BLUE -> regionMap[QuestType.BIOME_BLUE] = ++blueCounter
                    QuestType.BIOME_GREEN -> regionMap[QuestType.BIOME_GREEN] = ++greenCounter
                    QuestType.BIOME_RED -> regionMap[QuestType.BIOME_RED] = ++redCounter
                    QuestType.BIOME_ALL -> regionMap[QuestType.BIOME_ALL] = ++allBiomeCounter
                    else -> {}
                }
            }
        }
        val mostCommonRegionCounter = maxOf(yellowCounter, greenCounter, blueCounter, redCounter, allBiomeCounter)
        val mostCommonRegion = regionMap.maxBy { it.value }.key
        if (checkNotNull(card.quest).types.contains(mostCommonRegion)) {
            return mostCommonRegionCounter
        }
        return 0
    }

    private fun mostCommonWonderCounter(playedRegionCard: MutableList<Card>, card: Card): Int {
        var animalCounter = 0
        var plantCounter = 0
        var mineralCounter = 0
        val wondermap = mutableMapOf(
            QuestType.WONDERS_ANIMAL to 0,
            QuestType.WONDERS_MINERAL to 0,
            QuestType.WONDERS_PLANT to 0
        )

        playedRegionCard.forEach { card ->
            card.quest?.types?.forEach { questType ->
                when (questType) {
                    QuestType.WONDERS_PLANT -> wondermap[QuestType.BIOME_YELLOW] = ++plantCounter
                    QuestType.WONDERS_ANIMAL -> wondermap[QuestType.BIOME_BLUE] = ++animalCounter
                    QuestType.WONDERS_MINERAL -> wondermap[QuestType.BIOME_GREEN] = ++mineralCounter
                    else -> {}
                }
            }
        }
        val mostCommonWonderCounter = maxOf(plantCounter, animalCounter, mineralCounter)
        val mostCommonWonder = wondermap.maxBy { it.value }.key
        if (checkNotNull(card.quest).types.contains(mostCommonWonder)) {
            return mostCommonWonderCounter
        }
        return 0
    }

    private fun mostCommonPreqCounter(playedRegionCard: MutableList<Card>, card: Card): Int {
        val listALLPreqCards = mutableListOf(0, 0, 0)
        val listCardPreq = listOf(
            checkNotNull(card.quest).prerequisites.mineral,
            checkNotNull(card.quest).prerequisites.animal,
            checkNotNull(card.quest).prerequisites.plant
        )
        playedRegionCard.forEach { card ->
            listALLPreqCards[0] += checkNotNull(card.quest).prerequisites.mineral
            listALLPreqCards[1] += checkNotNull(card.quest).prerequisites.animal
            listALLPreqCards[2] += checkNotNull(card.quest).prerequisites.plant
        }
        val mostCommonAllPreqCounter = listALLPreqCards.max()
        val mostCommonCardCounter = listCardPreq.max()
        val mostCommonCardIndex = listALLPreqCards.indexOf(mostCommonAllPreqCounter)
        val mostCommonAllPreqIndex = listCardPreq.indexOf(mostCommonCardCounter)
        if (mostCommonAllPreqIndex == mostCommonCardIndex) {
            return mostCommonAllPreqCounter
        }
        return 0
    }


}

