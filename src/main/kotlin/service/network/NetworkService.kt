package service.network

import edu.udo.cs.sopra.ntf.*
import entity.Card
import entity.Phase
import entity.PlayerType
import service.AbstractRefreshingService
import service.RootService

class NetworkService(private val rootService: RootService) : AbstractRefreshingService() {

    companion object {
        const val SERVER_ADDRESS = "sopra.cs.tu-dortmund.de:80/bgw-net/connect"

        const val GAME_ID = "FarAway"
    }
    var client: FarawayNetworkClient? = null
        private set

    var connectionState: ConnectionState = ConnectionState.DISCONNECTED
        private set
    var pickedStartingHand: Boolean = false

    var receivedStartingHandMessages = 0

    var turnCounter: Int = 0

    val allAdvancedStartingHandCards = mutableListOf<Card>()
    val selectedStartingHandCards = mutableListOf<Card>()

    val allCards: List<Card> = rootService.gameService.loadAllCards()

    var myLocalPlayerType: PlayerType = PlayerType.PLAYER

    var onPlayerListUpdated: ((List<String>) -> Unit)? = null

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

    fun joinGame(secret: String, name: String, sessionID: String){
        if(!connect(secret, name)){
            error("Error while connecting to the server")
        }
        updateConnectionState(ConnectionState.CONNECTED)
        client?.joinGame(sessionID, "Hi")
        updateConnectionState(ConnectionState.WAITING_FOR_JOIN_CONFIRMATION)
    }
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

    private fun connect(secret: String, name: String): Boolean{
        require(connectionState == ConnectionState.DISCONNECTED && client == null){}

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


    fun updateConnectionState(newState: ConnectionState){
        this.connectionState = newState
    }
    fun sendSelectedRegionCard(card: Card){
        require(connectionState == ConnectionState.PLAYING_SELECT_REGION_CARD){} //missing check if its actually phase1
        val message = SelectedRegionCardMessage(card.id)
        client?.sendGameActionMessage(message)
        turnCounter++

    }
    fun receiveSelectedRegionCard(message: SelectedRegionCardMessage, sender: String){
        require(connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT){}//missing check if its actually phase1
        val selectedRegionCard = allCards.find{ card -> card.id == message.selectedCard  }
        checkNotNull(selectedRegionCard)
        rootService.playerActionService.playRegionCard(selectedRegionCard, false)
        rootService.playerActionService.endTurn()
        val game = rootService.currentGame
        checkNotNull(game)
        if(game.gameState.playerList[game.gameState.currentPlayer].name == client?.playerName &&
            game.gameState.currentPhase == Phase.EXPLORING_REGION){
            updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        }
        turnCounter++
    }

    fun sendPhaseTwo(sanctuaryCard: Card?, card: Card?){
        require(connectionState == ConnectionState.PLAYING_PHASE_TWO) //missing check if its actually phase2
        val message = PhaseTwoMessage(sanctuaryCard?.id, card?.id)
        client?.sendGameActionMessage(message)
        turnCounter++

    }

    fun receivePhaseTwo(message: PhaseTwoMessage, sender: String){
        require(connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
        if(message.selectedRegionCard != null){
            val regionCard = allCards.find{ card -> card.id == message.selectedRegionCard }
            checkNotNull(regionCard)
            rootService.playerActionService.pickRegionCard(regionCard)
            rootService.playerActionService.endTurn()
        }
        if(message.selectedSanctuaryCard != null) {
            val sanctuaryCard = allCards.find{ card -> card.id == message.selectedSanctuaryCard}
            checkNotNull(sanctuaryCard)
            rootService.playerActionService.pickSanctuaryCard(sanctuaryCard, false)
            } else {
                rootService.playerActionService.skipSanctuarySelection()
        }
        if(message.selectedSanctuaryCard == null && message.selectedRegionCard == null){
            rootService.playerActionService.endTurn()
        }

        turnCounter++
    }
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
        turnCounter++



    }

    fun receiveStartingHand(message: SelectedStartingHandMessage, sender: String){
        val game = rootService.currentGame
        checkNotNull(game)
        val player = game.gameState.playerList.find { it.name == sender }
        checkNotNull(player)
        receivedStartingHandMessages++
        val allCards = rootService.gameService.loadAllCards()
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
        turnCounter++

    }

}