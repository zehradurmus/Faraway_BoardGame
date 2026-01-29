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
 *
 */
class FarawayNetworkClient(
    playerName: String,
    host: String,
    secret: String,
    var networkService: NetworkService,
): BoardGameClient(playerName, host, secret) {
    var sessionId: String? = null
    var allPlayerNames: MutableList<String> = mutableListOf(playerName)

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

    override fun onPlayerJoined(notification: PlayerJoinedNotification) {
        BoardGameApplication.runOnGUIThread {
            check(networkService.connectionState == ConnectionState.WAITING_FOR_GUESTS ||
                    networkService.connectionState == ConnectionState.WAITING_FOR_INIT)
            allPlayerNames.add(notification.sender)
            networkService.onPlayerListUpdated?.invoke(allPlayerNames)
        }

    }
    @GameActionReceiver
    fun onInitReceived(message: InitMessage, sender: String){
        BoardGameApplication.runOnGUIThread {
            networkService.startNewJoinedGame(
                message = message, playerName, PlayerType.PLAYER
                )
            allPlayerNames = message.players.map { it.first }.toMutableList()
        }
    }
    @GameActionReceiver
    fun onSelectedStartingHandMessageReceived(message: SelectedStartingHandMessage, sender: String){
        BoardGameApplication.runOnGUIThread {
            check(networkService.connectionState == ConnectionState.SELECT_ADVANCED_MODE_CARDS){
            }
            networkService.receiveStartingHand(message, sender)
        }

    }
    @GameActionReceiver
    fun onPhase2MessageReceived(message: PhaseTwoMessage, sender: String){
        BoardGameApplication.runOnGUIThread {
            println("phase 2 message received")
            check(networkService.connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            networkService.receivePhaseTwo(message, sender)
        }

    }
    @GameActionReceiver
    fun onSelectedRegionCardMessageReceived(message: SelectedRegionCardMessage, sender: String) {
        BoardGameApplication.runOnGUIThread {
            println("phase 1 message received")
            check(networkService.connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            networkService.receiveSelectedRegionCard(message, sender)
        }
    }
}