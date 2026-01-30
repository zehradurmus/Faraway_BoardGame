package service.network

import edu.udo.cs.sopra.ntf.*
import entity.Card
import entity.Phase
import entity.PlayerType
import service.AbstractRefreshingService
import service.RootService

/**
 * Service class that implements the logic necessary for network games. Handles the incoming messages from
 * [FarawayNetworkClient] and connects it to the other services. Also sends messages to other players during online
 * games.
 */
class NetworkService(private val rootService: RootService) : AbstractRefreshingService() {


    /** Network client*/
    var client: FarawayNetworkClient? = null
        private set

    /**
     * Current state of local player in an online game
     */
    var connectionState: ConnectionState = ConnectionState.DISCONNECTED
        private set

    // true if starting hand has been picked by local player
    private var pickedStartingHand: Boolean = false

    // amount of receives starting hand messages
    private var receivedStartingHandMessages = 0

    /** List of all cards */
    val allAdvancedStartingHandCards = mutableListOf<Card>()
    private val selectedStartingHandCards = mutableListOf<Card>()

    private val allCards: List<Card> = rootService.gameService.loadAllCards()

    /**
     * [PlayerType] of the local player during an online game
     */
    var myLocalPlayerType: PlayerType = PlayerType.PLAYER

    var onPlayerListUpdated: ((List<String>) -> Unit)? = null

    /**
     * Connects to server and creates a game as host
     *
     * @param secret secret "password" to connect to the server
     * @param name player name
     * @param sessionID sets sessionID
     *
     * @throws IllegalStateException if connecting to the server fails
     */
    fun hostGame(secret: String, name: String, sessionID: String?){
        if(!connect(secret, name)){
            error("Error while connecting to the server")
        }
        updateConnectionState(ConnectionState.CONNECTED)
        if(sessionID.isNullOrBlank()){
            client?.createGame(GAME_ID, "Hi")
        }
        else{
            client?.createGame(GAME_ID, sessionID, "Hi")
        }
        updateConnectionState(ConnectionState.WAITING_FOR_HOST_CONFIRMATION)

    }

    /**
     * Joins game as guest player.
     *
     * @param secret secret "password" to connect to the server
     * @param name player name
     * @param sessionID sessionID set by host
     *
     * @throws IllegalStateException if connecting to the server fails
     */
    fun joinGame(secret: String, name: String, sessionID: String){
        if(!connect(secret, name)){
            error("Error while connecting to the server")
        }
        updateConnectionState(ConnectionState.CONNECTED)
        client?.joinGame(sessionID, "Hi")
        updateConnectionState(ConnectionState.WAITING_FOR_JOIN_CONFIRMATION)
    }

    /**
     *  Starts a new game as a host. Sends [InitMessage] to other players to set up their game.
     *
     *  @param playerNames names of all the players that joined the game
     *  @param playerTypes player types of all the players (always human except local player)
     *  @param isAdvanced true if game mode is advanced
     *  @param isRandom true if random order (always false, randomisation happens in gui)
     *
     *  @throws IllegalStateException if game is null
     *
     */
    fun startNewHostedGame(playerNames: MutableList<String>, playerTypes:
    MutableList<PlayerType>, isAdvanced: Boolean = false, isRandom: Boolean = false){
        check(connectionState == ConnectionState.WAITING_FOR_GUESTS)

        rootService.gameService.startGame(true,
            isAdvanced,
            isRandom,
            playerNames,
            playerTypes,
            false,
            null,
            null)
        val game = rootService.currentGame
        checkNotNull(game)
        println(game.gameState.regionCardsStack.size)
        if(!isAdvanced) {
            val message = InitMessage(
                game.gameState.playerList.map { player ->
                    player.name to player.handCards.map { it.id }
                },
                game.gameState.regionCardsStack.map { card -> card.id },
                game.gameState.sanctuaryCardsStack.map { card -> card.id },
                isAdvanced = isAdvanced
            )
            client?.sendGameActionMessage(message)
        }
        else {
            val message = InitMessage(
                game.gameState.playerList.map { player ->
                    player.name to player.advancedHandCards.map { it.id }
                },
                game.gameState.regionCardsStack.map { card -> card.id },
                game.gameState.sanctuaryCardsStack.map { card -> card.id },
                isAdvanced = isAdvanced
            )
            client?.sendGameActionMessage(message)
        }

        repeat(game.gameState.playerList.size + 1) {
            game.gameState.newRegionsField.add(
                game.gameState.regionCardsStack.removeAt(0)
            )
        }
        if(!isAdvanced){
            if(game.gameState.playerList[0].name == playerNames[0]) {
                updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
            }
            else {
                updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            }
        }
        else {
            updateConnectionState(ConnectionState.SELECT_ADVANCED_MODE_CARDS)
        }
        onAllRefreshables { refreshAfterStartGame() }
    }

    /**
     * Starts a new game as guest with the received [InitMessage] from the host.
     *
     * @param message [InitMessage] received by host
     * @param playerName player name
     * @param playerType [playerType] of local player
     *
     * @throws IllegalStateException if game is not active
     */
    fun startNewJoinedGame(message: InitMessage, playerName: String, playerType: PlayerType){
        val playerNames = message.players.map { it.first }.toMutableList()

        // set type of local player to assigned type & set all other players to human because we do not care of the type
        val playerTypes = playerNames.map { name ->
            if (name == playerName) {
                this.myLocalPlayerType
            } else {
                PlayerType.PLAYER
            }
        }.toMutableList()

        val handCards = message.players.map { it.second }
        rootService.gameService.startGame(
            true, message.isAdvanced, false, playerNames, playerTypes, true,
            message.drawStack, message.sanctuaryStack)
        val game = rootService.currentGame
        checkNotNull(game)
        if (!message.isAdvanced){
            for (i in 0..<game.gameState.playerList.size) {
                println("adding cards to player"+ i)
                game.gameState.playerList[i].handCards.add(allCards[handCards[i][0]])
                game.gameState.playerList[i].handCards.add(allCards[handCards[i][1]])
                game.gameState.playerList[i].handCards.add(allCards[handCards[i][2]])
            }
            if(game.gameState.playerList[game.gameState.currentPlayer].name == playerName){
                updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
            } else {
                updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            }
        }
        else {
            for(i in 0..<game.gameState.playerList.size) {
                game.gameState.playerList[i].advancedHandCards.add(allCards[handCards[i][0]])
                game.gameState.playerList[i].advancedHandCards.add(allCards[handCards[i][1]])
                game.gameState.playerList[i].advancedHandCards.add(allCards[handCards[i][2]])
                game.gameState.playerList[i].advancedHandCards.add(allCards[handCards[i][3]])
                game.gameState.playerList[i].advancedHandCards.add(allCards[handCards[i][4]])
            }
            updateConnectionState(ConnectionState.SELECT_ADVANCED_MODE_CARDS)
        }
        repeat(game.gameState.playerList.size + 1) {
            game.gameState.newRegionsField.add(
                game.gameState.regionCardsStack.removeAt(0)
            )
        }
        onAllRefreshables { refreshAfterStartGame() }
    }

    /**
     * Connects to the server.
     * @param secret secret "password" to connect to the server
     * @param name player name
     *
     * @throws IllegalStateException if [connectionState] is not [ConnectionState.DISCONNECTED]
     * @throws IllegalArgumentException if secret is empty
     * @throws IllegalArgumentException if name is empty
     */
    private fun connect(secret: String, name: String): Boolean{
        check(connectionState == ConnectionState.DISCONNECTED && client == null){}

        require(secret.isNotBlank()) {}
        require(name.isNotBlank()) {}

        val newClient = FarawayNetworkClient(
            playerName = name,
            host = SERVER_ADDRESS,
            secret = secret,
            networkService = this)
        if (newClient.connect()) {
            this.client = newClient
            return true
        }
        else{
            return false
        }
    }

    /**
     * disconnects from server
     */
    fun disconnect() {
        client?.apply {
            if (sessionId != null){
                leaveGame("Ciao")
            }
            if (isOpen){
                disconnect()
            }
        }
        client = null
        connectionState = ConnectionState.DISCONNECTED
    }

    /**
     * updates the [connectionState]
     */
    fun updateConnectionState(newState: ConnectionState){
        this.connectionState = newState
    }

    /**
     * sends the selected region card to all other players
     *
     * @param card selected card
     *
     * @throws IllegalStateException if [connectionState] is not [ConnectionState.PLAYING_SELECT_REGION_CARD]
     */
    fun sendSelectedRegionCard(card: Card){
        check(connectionState == ConnectionState.PLAYING_SELECT_REGION_CARD){"Wrong connection state"}
        val message = SelectedRegionCardMessage(card.id)
        client?.sendGameActionMessage(message)

    }

    /**
     * Handles an incoming [SelectedRegionCardMessage] of an online opponent and copies the turn locally.
     *
     * @param [message] [SelectedRegionCardMessage] sent by opponent
     *
     * @throws IllegalStateException if game is not active
     */
    fun receiveSelectedRegionCard(message: SelectedRegionCardMessage){
        require(connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT){}
        val selectedRegionCard = allCards.find{ card -> card.id == message.selectedCard  }
        checkNotNull(selectedRegionCard)
        rootService.playerActionService.playRegionCard(selectedRegionCard)
        rootService.playerActionService.endTurn()
        val game = rootService.currentGame
        checkNotNull(game)
        if(game.gameState.playerList[game.gameState.currentPlayer].name == client?.playerName &&
            game.gameState.currentPhase == Phase.EXPLORING_REGION){
            updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        }
    }

    /**
     * Sends a [PhaseTwoMessage] to all other players.
     *
     * @param sanctuaryCard picked sanctuary card or null if none have been played
     * @param card picked region card from middle, null if last round
     */
    fun sendPhaseTwo(sanctuaryCard: Card?, card: Card?){
        require(connectionState == ConnectionState.PLAYING_PHASE_TWO)
        val message = PhaseTwoMessage(sanctuaryCard?.id, card?.id)
        client?.sendGameActionMessage(message)
    }

    /**
     * Handles a received [PhaseTwoMessage] sent by other online player and replicates turn locally.
     *
     * @param message received [PhaseTwoMessage]
     *
     * @throws IllegalStateException if [connectionState] is not [ConnectionState.PLAYING_WAITING_FOR_OPPONENT]
     */
    fun receivePhaseTwo(message: PhaseTwoMessage){
        check(connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
        if(message.selectedSanctuaryCard != null) {
            val sanctuaryCard = allCards.find{ card -> card.id == message.selectedSanctuaryCard}
            checkNotNull(sanctuaryCard)
            rootService.playerActionService.pickSanctuaryCard(sanctuaryCard, false)
        }
        else {
            rootService.playerActionService.skipSanctuarySelection()
        }
        if(message.selectedRegionCard != null){
            val regionCard = allCards.find{ card -> card.id == message.selectedRegionCard }
            checkNotNull(regionCard)
            rootService.playerActionService.pickRegionCard(regionCard)
            rootService.playerActionService.endTurn()
        }
        if(message.selectedRegionCard == null){
            rootService.playerActionService.endTurn()
        }

    }

    /**
     * Sends [SelectedStartingHandMessage] to all other online players with the ids of all picked cards
     *
     * @param selectedCards list of picked cards
     *
     * @throws IllegalStateException if game is not active
     */
    fun sendStartingHand(selectedCards: List<Card>){
        val game = rootService.currentGame
        checkNotNull(game)
        selectedCards.forEach { card ->
            selectedStartingHandCards.add(card)
        }
        val message = SelectedStartingHandMessage(selectedCards.map { card -> card.id })
        client?.sendGameActionMessage(message)
        pickedStartingHand = true
        if(receivedStartingHandMessages == game.gameState.playerList.size-1){
            allAdvancedStartingHandCards.removeAll(selectedStartingHandCards)
            game.gameState.regionCardsStack.addAll(allAdvancedStartingHandCards)
            if(game.gameState.playerList[0].name == client?.playerName){
                updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
            } else {
                updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            }
        }
    }

    /**
     * Handles a [SelectedStartingHandMessage] received by another online player and sets up their hand cards
     *
     * @param message received [SelectedStartingHandMessage]
     * @param sender sender of the message
     *
     * @throws IllegalStateException if game is not active
     * @throws IllegalStateException if the sender isnt part of the game
     */
    fun receiveStartingHand(message: SelectedStartingHandMessage, sender: String){
        val game = rootService.currentGame
        checkNotNull(game)
        val player = game.gameState.playerList.find { it.name == sender }
        checkNotNull(player)
        receivedStartingHandMessages++
        val allCards = rootService.gameService.loadAllCards()
        println(message.selectedCards.size)
        for(id in message.selectedCards){
            allCards.find { it.id == id }?.let {
                player.handCards.add(it)
                selectedStartingHandCards.add(it)
            }

        }
        if(receivedStartingHandMessages == game.gameState.playerList.size-1 && pickedStartingHand){
            onAllRefreshables { refreshAfterAdvancedSelectionFinished() }
            allAdvancedStartingHandCards.removeAll(selectedStartingHandCards)
            game.gameState.regionCardsStack.addAll(allAdvancedStartingHandCards)
            if(game.gameState.playerList[0].name == client?.playerName){
                updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
            } else {
                updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            }
        }

    }
    /**
     * static server address and game id for the bgw server
     */
    companion object {
        const val SERVER_ADDRESS = "sopra.cs.tu-dortmund.de:80/bgw-net/connect"

        const val GAME_ID = "FarAway"
    }

}