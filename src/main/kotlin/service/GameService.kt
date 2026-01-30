package service
import entity.*
import entity.Card
import kotlinx.serialization.json.Json

import java.io.File

import kotlinx.serialization.encodeToString

/**
 *Service class that creates, loads, saves and evaluates a Faraway Game.
 *
 * It creates a fresh [Faraway] instance via [startGame] and loads cards data from resources to build shuffled Region
 * and Sanctuary draw stacks. Games are stored and loaded via [saveGame] and [loadGame] and the scores and results are
 * computed via [showResults] and [calculatePlayerScore].
 *
 * @property rootService gives access to other services and stores the current game instance.
 */
class GameService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     * Initializes and starts a new Faraway game or loads an existing saved one.
     * This method handles these processes:
     * Loading a saved game or creating a new one.
     * Setting up the game variant.
     * Initializing the game mode.
     * Distributing the region cards to players and setting up the table.
     * Initializing player states and starting order.
     * Preparing the piles for region and sanctuary cards.
     *
     * @param advanced The variant of the game. (true for advanced mode with 5 starting cards, false for basic mode
     * with 3 starting cards)
     * @param isOnline The mode of the game. (true for network mode using BGW net, false for hot-seat mode for local
     * play)
     * @param random Gives if the game should Start in a random order
     * @param playerNames The list of players participating in the game. (human or bot with difficulty level)
     *
     * @return Faraway Returns an initialized Faraway game state ready for the first round or the previously saved one.
     *
     * @throws IllegalArgumentException if the number of players are invalid.
     *
     * Preconditions:
     *  - player list should contain at least 2 and at most 6 player objects.
     *  - if loadedGameState is null, player list must not be empty
     * Post conditions:
     *  - returned a Faraway objects with round set to 1 or the corresponding round in the saved game.
     *  - each player has a correct number of hand cards
     *  - region and sanctuary decks are both shuffled and initialized.
     *  - the table is initialized correctly.
     *  - current player is set to the first player.
     */
    fun startGame(isOnline: Boolean, advanced: Boolean, random: Boolean,
        playerNames: MutableList<String>, playerTypes: MutableList<PlayerType>,
        onlineNotHost: Boolean = false, hostedGameDrawStack: List<Int>?,
        hostedGameSanctuaryStack: List<Int>?): Faraway {

        require(playerNames.size in 2..6) { "Player count must be between 2 and 6." }

        val gameState = GameState(currentPlayer = 0, round = 1, isOnline = isOnline,
            simSpeed = 1000, random = random, advanced = advanced)

        val game = Faraway(gameState)

        createStartingDecks(onlineNotHost,isOnline,hostedGameDrawStack,hostedGameSanctuaryStack,game)

        gameState.newRegionsField = mutableListOf()

        val playerList = mutableListOf<Player>()

        // Add players, now with types
        if (playerNames.size != playerTypes.size) {
            throw IllegalArgumentException("Mismatched names and types list sizes")
        }
        for (i in 0 until playerNames.size) {
            addPlayer(playerList, playerNames[i], playerTypes[i])
        }
        gameState.playerList = playerList
        gameState.currentPlayer = 0

        if (!advanced && !onlineNotHost) {
            repeat(3) {
                for (player in gameState.playerList) {
                    player.handCards.add(gameState.regionCardsStack.removeAt(0))}
            }
        } else if(advanced && !onlineNotHost){
            repeat(5) {
                for (player in gameState.playerList) {
                    player.advancedHandCards.add(gameState.regionCardsStack.removeAt(0))
                    rootService.networkService.allAdvancedStartingHandCards.add(player.advancedHandCards.last())}
            }
        }
        if(!isOnline){
            repeat(gameState.playerList.size + 1) {
                gameState.newRegionsField.add(
                    gameState.regionCardsStack.removeAt(0)
                )
            }
        }
        // Set game phase
        gameState.currentPhase = if (advanced) Phase.ADVANCED_MODE_PICK else Phase.EXPLORING_REGION

        rootService.currentGame = game
        if(!isOnline) onAllRefreshables { refreshAfterStartGame() }

        if(gameState.playerList[gameState.currentPlayer].type == PlayerType.BOT_EASY ||
            gameState.playerList[gameState.currentPlayer].type == PlayerType.BOT_HARD){
            rootService.botService.refreshAfterEndTurn()
        }
        return game
    }

    /**
     * Adds a player to the game. Initializes a new player with their name and type (human or bot). For bot players,
     * the difficulty level is determined by the Bot object's isHard property (true for smart bot,
     * false for random bot). Human players have isBot set to null. The player starts with empty
     * cards and zero points.
     *
     * @param playerName The name of the player
     *
     * @return Player returns a player object that can be added to the game.
     *
     * @throws IllegalArgumentException if the player name is empty or share the same name with a previously added
     * player.
     * @throws IllegalArgumentException of the player type is invalid.
     *
     * Preconditions:
     *  - playerName must not be empty
     *  - playerName must be unique from others
     * Postconditions:
     *  - player has the corresponding name.
     *  - player is initialized with 0 points.
     *  - player's collected cards are initialized as empty lists.
     *  - if the player is a not a bot, isBot is set to null.
     */
    private fun addPlayer(
        players: MutableList<Player>,
        playerName: String,
        playerType: PlayerType,
    ): MutableList<Player> {

        val player = Player(
            name = playerName,
            type = playerType,
            isHost = false,
            isBot = false,
            playedRegion = null
        )

        players.add(player)
        return players
    }

    /**
     * Calculates the final scores for all players at the end of the game.
     *
     * @param gameState The final state of the game, which must be in the last round.
     * @return A list of [Pair] objects containing the player's name and their total score.
     * @throws IllegalStateException If the method is called before the game reaches round 8.
     */
    fun showResults(gameState: GameState): List<Pair<String, Int>> {
        //Ensuring the game has reached the last round
        check(gameState.round == 8) { "Game must be in round 8 to show results" }

        val results = gameState.playerList.map { player ->
            val totalScore = calculatePlayerScore(player)
            player.name to totalScore
        }

        //determine the winner with a helper method
        val winner = determineWinner(results,gameState)
        //  Winner Name im GameState speichern
        gameState.winner = winner.first
        println("The winner is ${winner.first} with ${winner.second} points!")
        return results //everybody's scores are returned for UI
    }

    /**
     * Calculates the total score for an individual player.
     *
     * 1. Initialize a pool with all symbols from the player's Sanctuary cards.
     * 2. Iterate through region cards in reverse order.
     * 3. For each region card, add its symbols to the pool and check if the card's quest prerequisites are met.
     * 4. If met, calculate points based on the visible region cards.
     * 5. Finally, calculate scores for Sanctuary cards.
     *
     * the score for each card is stored in [Player.cardsScore] at the corresponding index.
     *
     * @param player The player whose score is being calculated.
     * @return The total score of the player as an [Int]
     */
     fun calculatePlayerScore(player: Player): Int {
        //Clear and initialize the cardsScore list
        player.cardsScore.clear()
        repeat(9) { player.cardsScore.add(0) } //0-7 for region, last index for sanctuary

        var totalScore = 0
        var cardIndex = 0

        //the collected symbols from sanctuary cards are collected in a pool
        var mineral  = player.playerSanctuaryCards.sumOf { it.wonders.mineral }
        var animal = player.playerSanctuaryCards.sumOf { it.wonders.animal }
        var plant = player.playerSanctuaryCards.sumOf { it.wonders.plant }

        //the revealed cards are added to a list to ensure tracking
        val visibleCards = mutableListOf<Card>()
        visibleCards.addAll(player.playerSanctuaryCards)

        //process region card from right to left
        player.playerRegionCards.reversed().forEach { card ->
            visibleCards.add(card) //add the corresponding card to the revealed list
            //add the symbols on the visible card to the collected symbols
            mineral += card.wonders.mineral
            animal += card.wonders.animal
            plant += card.wonders.plant

            var cardScore = 0

            //not every card has a quest so this block will not work for cards with no quests, it will only calculate
            // the ones with quests.
            card.quest?.let { quest ->
                //identify cards with no prerequisites
                val hasNoRequirements = quest.prerequisites.mineral == 0 && quest.prerequisites.animal == 0
                        && quest.prerequisites.plant == 0

                //if the collected symbols satisfy the prerequisites or there are no prerequisites at all, update
                // the score
                val checkPrerequisites = (mineral >= quest.prerequisites.mineral &&
                        animal >= quest.prerequisites.animal &&
                        plant >= quest.prerequisites.plant)
                if (hasNoRequirements || checkPrerequisites) {
                    cardScore = calculateFameByQuestType(quest, visibleCards)
                }
            }
            player.cardsScore[cardIndex] = cardScore
            totalScore += cardScore
            cardIndex++

        }

        // Calculate total score for all sanctuary cards (index 8)
        var sanctuaryTotalScore = 0

        player.playerSanctuaryCards.reversed().forEach { sCard ->

            sCard.quest?.let { quest ->
                val cardScore = calculateFameByQuestType(quest, visibleCards)
                sanctuaryTotalScore += cardScore
            }

        }
            player.cardsScore[8] = sanctuaryTotalScore
            totalScore += sanctuaryTotalScore

        return totalScore
    }

    /**
     * Calculates the fame points for the quests based on the visible cards of the player.
     *
     * @param quest The quest containing the fame score.
     * @param currentlyVisible The list of cards (Sanctuary + Region cards processed so far) used for calculations.
     * @return The total fame earned from this specific quest.
     */
    private fun calculateFameByQuestType(quest: Quest, currentlyVisible: List<Card>): Int {
        //if there is no specific quest, just add fame value.
        if (quest.types.isEmpty()) return quest.fame

        var fameSum = 0

        //for each quest type a different score needs to be added. For example if the quest includes night, the number
        //of the night cards which are currently visible will be counted and multiplied with the fame score.
        quest.types.forEach { type ->
            fameSum += when (type) {
                QuestType.NIGHT -> currentlyVisible.count { it.time.night } * quest.fame
                QuestType.CLUE -> currentlyVisible.count { it.clue } * quest.fame
                QuestType.BIOME_BLUE -> currentlyVisible.count { it.biome == Biome.BLUE } * quest.fame
                QuestType.BIOME_GREEN -> currentlyVisible.count { it.biome == Biome.GREEN } * quest.fame
                QuestType.BIOME_RED -> currentlyVisible.count { it.biome == Biome.RED } * quest.fame
                QuestType.BIOME_YELLOW -> currentlyVisible.count { it.biome == Biome.YELLOW } * quest.fame
                QuestType.WONDERS_MINERAL -> currentlyVisible.sumOf { it.wonders.mineral } * quest.fame
                QuestType.WONDERS_ANIMAL -> currentlyVisible.sumOf { it.wonders.animal } * quest.fame
                QuestType.WONDERS_PLANT -> currentlyVisible.sumOf { it.wonders.plant } * quest.fame
                QuestType.BIOME_ALL -> if (checkBiomeAll(currentlyVisible)) quest.fame else 0
            }
        }
        return fameSum
    }
    /**
     * Checks if the provided list of cards contains at least one of each main biome (Blue, Green, Red, Yellow).
     *
     * @param checkAllBiomes The list of cards to check.
     * @return True if all four primary biomes are present, false otherwise.
     */
    private fun checkBiomeAll(checkAllBiomes: List<Card>): Boolean {
        val playerBiomes = mutableSetOf<Biome>() //create a set of biomes to eliminate duplicates

        for (card in checkAllBiomes) { //add every biome of the player's cards to the set
            playerBiomes.add(card.biome)
        }
        //the set needs to include all 4 biomes.
        val requiredBiomes = setOf(Biome.BLUE, Biome.GREEN, Biome.RED, Biome.YELLOW)
        //check if the player has all required biomes in their acquired biomes.
        return playerBiomes.containsAll(requiredBiomes)
    }
    /**
     * Determines the winner of the game based on the highest fame score.
     * If there is a tie, the player with the lowest total exploration
     * time is declared the winner.
     *
     * @param results The calculated scores for each player
     * @param gameState The current state of the game, used to retrieve player data.
     * @return A [Pair] containing the winning player's name and their total fame score.
     * @throws IllegalStateException if the results list is empty.
     */
    private fun determineWinner(results: List<Pair<String,Int>>, gameState: GameState): Pair<String, Int> {
        //pinpoint the maximum scores (it.second refers to Int (score of the player)
        val maxScore = results.maxOf { it.second }
        //filter the maximum scores in the case of multiplicity
        val topPlayers = results.filter { it.second == maxScore }

        //if there is only one max score, return it as such.
        if (topPlayers.size == 1) return topPlayers.first()

        //if there is indeed more than 1 max score, return the one with the min. exploration time using a helper method
        return topPlayers.minBy { calculateTotalTime(it.first, gameState) }
    }

    /**
     * Calculates the total exploration time for a specific player to resolve ties.
     *
     * @param playerName The name of the player to look up.
     * @param gameState The current game state containing the player list.
     * @return The time for the player's region cards.
     */
    private fun calculateTotalTime(playerName: String, gameState: GameState): Int {
        //find the first player that matches the corresponding name delivered by the previous method
        val player = gameState.playerList.first { it.name == playerName }

        //calculate the exploration time of the region cards
        return player.playerRegionCards.sumOf { it.id }
    }




    /**
     * Saves the current [GameState] of the game, if it exists.
     *
     * @throws IllegalArgumentException if there is no active game to save
     */
    // I should change docs
    fun saveGame(fileName: String) {
        val game = rootService.currentGame
        checkNotNull(game){
            throw IllegalStateException("no active game exists")
        }
        val path = "src/main/resources/saves"
        val dir = File(path)
        val existingFiles = dir.listFiles()
        existingFiles?.forEach { file ->
            file.deleteRecursively()
        }

        val jsonFormat = Json.encodeToString(game)
        val file = File("${path}/${fileName}.json")
        file.writeText(jsonFormat)

    }

    /**
     * Attempts to read [GameState] data from a given file path.
     * Loads the [GameState].
     *
     * @throws IllegalArgumentException if no valid path is given
     * @throws java.util.IllegalFormatException if the file at the given path has the wrong format
     */

    // I should change docs
    fun loadGame(fileName: String) {
        val path = "src/main/resources/saves"
        val file = File("${path}/${fileName}")
        if(!file.exists()){
            throw IllegalArgumentException("file does not exist")
        }
        val savedGame = Json.decodeFromString<Faraway>(file.readText())

        rootService.currentGame = savedGame
        onAllRefreshables { refreshAfterLoadGame() }
    }

    /**
     * Loads all card definitions from the JSON source file.
     *
     * @return list of all [Card] objects defined in the resource file.
     *
     * @throws IllegalArgumentException if the card resource file can't be found.
     */
    fun loadAllCards(): List<Card> {
        val inputStream = Thread.currentThread()
            .contextClassLoader
            .getResourceAsStream("faraway_cards_v2.json")

        val jsonText = requireNotNull(inputStream) {
            "faraway_cards.json not found in resources"
        }.bufferedReader().use { it.readText() }

        return Json.decodeFromString(jsonText)
    }

    /**
     * Creates and shuffles the draw stack for Region cards.
     *
     * @param allCards the complete list of cards loaded from the resources
     * @return a shuffled mutable list of only Region cards.
     */
    fun createRegionCardsStack(allCards: List<Card>): MutableList<Card> {
        return allCards
            .filter { !it.sanctuary }
            .shuffled()
            .toMutableList()
    }

    /**
     * Creates and shuffles the draw stack for Sanctuary cards.
     *
     * @param allCards the complete list of cards loaded from the resources
     * @return a shuffled mutable list of only Region cards.
     */
    fun createSanctuaryCardsStack(allCards: List<Card>): MutableList<Card> {
        return allCards
            .filter { it.sanctuary }
            .shuffled()
            .toMutableList()
    }
    private fun createStartingDecks(onlineNotHost: Boolean,
                                    isOnline: Boolean,
                                    hostedGameDrawStack: List<Int>?,
                                    hostedGameSanctuaryStack: List<Int>?,
                                    game: Faraway) {
        val gameState = game.gameState
        val allCards = loadAllCards()
        if(!onlineNotHost || !isOnline) {
            gameState.regionCardsStack = createRegionCardsStack(allCards)
            gameState.sanctuaryCardsStack = createSanctuaryCardsStack(allCards)
        } else {
            checkNotNull(hostedGameSanctuaryStack)
            checkNotNull(hostedGameDrawStack)
            hostedGameDrawStack.forEach { id ->
                val card = findCardById(id, allCards)
                game.gameState.regionCardsStack.add(card)
            }
            hostedGameSanctuaryStack.forEach { id ->
                val card = findCardById(id, allCards)
                game.gameState.sanctuaryCardsStack.add(card)
            }
        }
    }

    private fun findCardById(id: Int, allCards: List<Card>): Card =
        allCards.find { it.id == id }
            ?: error("Card with ID $id doesn't exist")


}