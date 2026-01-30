package service.network

import edu.udo.cs.sopra.ntf.InitMessage
import edu.udo.cs.sopra.ntf.PhaseTwoMessage
import edu.udo.cs.sopra.ntf.SelectedRegionCardMessage
import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import entity.PlayerType
import tools.aqua.bgw.core.BoardGameApplication
import tools.aqua.bgw.net.client.BoardGameClient
import tools.aqua.bgw.net.common.annotations.GameActionReceiver
import tools.aqua.bgw.net.common.notification.PlayerJoinedNotification
import tools.aqua.bgw.net.common.response.CreateGameResponse
import tools.aqua.bgw.net.common.response.CreateGameResponseStatus
import tools.aqua.bgw.net.common.response.JoinGameResponse
import tools.aqua.bgw.net.common.response.JoinGameResponseStatus


/**
 * [BoardGameClient] implementation for network communication
 * @param playerName the entered name upon joining a game
 * @param host host of the game
 * @param secret the secret "password" used to connect to the server
 * @property networkService the [networkService] to handle incoming and outgoing messages
 */
class FarawayNetworkClient(
    playerName: String,
    host: String,
    secret: String,
    var networkService: NetworkService,
): BoardGameClient(playerName, host, secret) {
    /** identifier for the game session */
    var sessionId: String? = null

    /** all players that joined the game; updated on game start*/
    var allPlayerNames: MutableList<String> = mutableListOf(playerName)


    /**
     * Handles a [CreateGameResponse] sent by the server. Will set the Connection state to WAITING_FOR_GUESTS on
     * success. If the creation of a game fails it will disconnect and throw an error with the
     * [CreateGameResponseStatus]
     */
    override fun onCreateGameResponse(response: CreateGameResponse) {
        BoardGameApplication.runOnGUIThread {
            check(networkService.connectionState == ConnectionState.WAITING_FOR_HOST_CONFIRMATION) {}
            when(response.status){
                CreateGameResponseStatus.SUCCESS ->{
                    networkService.updateConnectionState(ConnectionState.WAITING_FOR_GUESTS)
                    sessionId = response.sessionID
                }
                else ->{
                    disconnect()
                    error(response.status)
                }
            }
        }

    }

    /**
     * Handles a [JoinGameResponse] sent by the server. If successful will set the [ConnectionState] to
     * WAITING_FOR_INIT and is ready to start a new game. If not will disconnect and throw an error with
     * the [JoinGameResponseStatus]
     *
     */
    override fun onJoinGameResponse(response: JoinGameResponse) {
        BoardGameApplication.runOnGUIThread {
            check(networkService.connectionState == ConnectionState.WAITING_FOR_JOIN_CONFIRMATION){}
            when (response.status) {
                JoinGameResponseStatus.SUCCESS -> {
                    sessionId = response.sessionID
                    networkService.updateConnectionState(ConnectionState.WAITING_FOR_INIT)
                }
                else ->{
                    disconnect()
                    error(response.status)
                }

            }
        }

    }

    /**
     * Handles a [PlayerJoinedNotification]. Will add the sender to [allPlayerNames]
     */

    override fun onPlayerJoined(notification: PlayerJoinedNotification) {
        BoardGameApplication.runOnGUIThread {
            check(networkService.connectionState == ConnectionState.WAITING_FOR_GUESTS ||
                    networkService.connectionState == ConnectionState.WAITING_FOR_INIT)
            allPlayerNames.add(notification.sender)
            networkService.onPlayerListUpdated?.invoke(allPlayerNames)
        }

    }

    /**
     * Handles [InitMessage] sent by the server. Starts a new game with the given parameters.
     */
    @Suppress("UNUSED_PARAMETER", "unused")
    @GameActionReceiver
    fun onInitReceived(message: InitMessage, sender: String){
        BoardGameApplication.runOnGUIThread {
            networkService.startNewJoinedGame(
                message = message, playerName, PlayerType.PLAYER
                )
            allPlayerNames = message.players.map { it.first }.toMutableList()
        }
    }

    /**
     * Handles [SelectedStartingHandMessage] sent by the server.
     */
    @GameActionReceiver
    fun onSelectedStartingHandMessageReceived(message: SelectedStartingHandMessage, sender: String){
        BoardGameApplication.runOnGUIThread {
            check(networkService.connectionState == ConnectionState.SELECT_ADVANCED_MODE_CARDS){
            }
            networkService.receiveStartingHand(message, sender)
        }

    }

    /**
     * Handles [PhaseTwoMessage] sent by the server.
     */
    @Suppress("UNUSED_PARAMETER", "unused")
    @GameActionReceiver
    fun onPhase2MessageReceived(message: PhaseTwoMessage, sender: String){
        BoardGameApplication.runOnGUIThread {
            println("phase 2 message received")
            check(networkService.connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            networkService.receivePhaseTwo(message)
        }

    }

    /**
     * Handles [SelectedRegionCardMessage] sent by the server.
     */
    @Suppress("UNUSED_PARAMETER", "unused")
    @GameActionReceiver
    fun onSelectedRegionCardMessageReceived(message: SelectedRegionCardMessage, sender: String) {
        BoardGameApplication.runOnGUIThread {
            println("phase 1 message received")
            check(networkService.connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            networkService.receiveSelectedRegionCard(message)
        }
    }
}