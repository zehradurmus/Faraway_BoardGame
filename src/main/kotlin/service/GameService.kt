package service
import entity.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

@Serializable
class GameService(private val rootService: RootService) : AbstractRefreshingService() {


    val allCards = loadAllCards()

    val regionCardsStack = createRegionCardsStack(allCards)
    val sanctuaryCardsStack = createSanctuaryCardsStack(allCards)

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
     * @param gameVariant The variant of the game. (true for advanced mode with 5 starting cards, false for basic mode with 3 starting cards)
     * @param gameMode The mode of the game. (true for network mode using BGW net, false for hot-seat mode for local play)
     * @param players The list of players participating in the game. (human or bot with difficulty level)
     * @param loadedGameState A previously saved game state that the player can continue to play. If it exists,
     * other parameters need to be ignored and the saved game needs to be recalled.
     *
     * @return Faraway Returns an initialized Faraway game state ready for the first round or the previously saved  one.
     *
     * @throws IllegalArgumentException if the number of players are invalid.
     *
     * Preconditions:
     *  - player list should contain at least 2 and at most 6 player objects.
     *  - if loadedGameState is null, player list must not be empty
     * Postconditons:
     *  - returned a Faraway objects with round set to 1 or the corresponding round in the saved game.
     *  - each player has a correct number of hand cards
     *  - region and sanctuary decks are both shuffled and initialized.
     *  - the table is initialized correctly.
     *  - current player is set to the first player.
     */
    //   fun startGame(gameVariant: boolean, gameMode: boolean, players: List<Player>, loadedGameState: Faraway? = null): Faraway {
    //     return null // replace with valid code
    // }

    /**
     * Adds a player to the game. Initializes a new player with their name and type (human or bot). For bot players,
     * the difficulty level is determined by the Bot object's isHard property (true for smart bot,
     * false for random bot). Human players have isBot set to null. The player starts with empty
     * cards and zero points.
     *
     * @param isBot The bot configuration if this is a bot player or null for human players
     * @param playerName The name of the player
     *
     * @return Player returns a player object that can be added to the game.
     *
     * @throws IllegalArgumentException if the player name is empty or share the same name with a previously added player.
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
    //  fun addPlayer(isBot: Bot?, playerName: String): Player {
    //    return null // replace with valid code
    // }

    /**
     * Calculates the points of all the players and prepares the results for the display on the UI.
     * This method is called at the end of the game to perform final scoring. It calculates the players'
     * region cards from right to left, checking the requirements using the collected symbols and determines the winner.
     *
     * @param gameState the final Faraway game state after the last round (8) is completed.
     *
     * @return Faraway The updated game state with final scores calculated for all players
     *
     * @throws IllegalStateException if the game is not in round 8 and has not ended yet.
     *
     * Preconditions:
     *  - round must be equal to 8.
     *  - players must have played 8 region cards.
     * Postconditions:
     *  - each player in the returned Faraway state has their points updated with final calculated score
     *  - the winner can be determined from the updated player points
     */
    // fun showResults(gameState: Faraway) : Faraway {
    //    return null // replace with valid code
    // }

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
        val path = "src/main/resources"
        val dir = File(path)
        val jsonFormat = Json.encodeToString(game)
        val file = File("${path}/${fileName}")
        if(checkNotNull(dir.listFiles()).size>=5 && !file.exists()){
            throw IllegalArgumentException("user can save up to 5 files")
        }
        if(file.exists()){
            println("SAVING AN EXISTING FILE")
            file.writeText(jsonFormat) }
        else{
            println("SAVING A NEW FILE")
            file.createNewFile()
            file.writeText(jsonFormat)
        }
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
        val path = "src/main/resources"
        val file = File("${path}/${fileName}")
        if(!file.exists()){
            throw IllegalArgumentException("file does not exist")
        }
        val savedGame = Json.decodeFromString<Faraway>(file.readText())
        rootService.currentGame = savedGame
    }


    fun loadAllCards(): List<Card> {
        val inputStream = Thread.currentThread()
            .contextClassLoader
            .getResourceAsStream("faraway_cards.json")

        val jsonText = requireNotNull(inputStream) {
            "faraway_cards.json not found in resources"
        }.bufferedReader().use { it.readText() }

        return Json.decodeFromString(jsonText)
    }


    fun createRegionCardsStack(allCards: List<Card>): MutableList<Card> {
        return allCards
            .filter { !it.sanctuary }
            .shuffled()
            .toMutableList()
    }

    fun createSanctuaryCardsStack(allCards: List<Card>): MutableList<Card> {
        return allCards
            .filter { it.sanctuary }
            .shuffled()
            .toMutableList()
    }

}
