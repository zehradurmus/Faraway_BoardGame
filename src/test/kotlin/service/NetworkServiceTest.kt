package service

import entity.PlayerType
import service.network.ConnectionState
import kotlin.test.*

/**
 * Class that contains test to assure the functionality of [NetworkService]. Connects to players to the BGW-Server and
 * sent messages.
 */
class NetworkServiceTest {

    private lateinit var rootServiceHost: RootService
    private lateinit var rootServiceGuest: RootService

    private val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)





    /**
     * Initializes both connections to the server and creates 2 games
     */
    private fun initConnection() {
        rootServiceHost = RootService()
        rootServiceGuest = RootService()

        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "Host", null)
        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUESTS)
        val sessionID = rootServiceHost.networkService.client?.sessionId
        assertNotNull(sessionID)

        rootServiceGuest.networkService.joinGame(NETWORK_SECRET,"Guest", sessionID)
        rootServiceGuest.waitForState(ConnectionState.WAITING_FOR_INIT)

    }

    /**
     * tests if hosting and joining was successful
     */
    @Test
    fun testHostAndJoin(){
        initConnection()
        assertEquals(rootServiceHost.networkService.connectionState, ConnectionState.WAITING_FOR_GUESTS)
        assertEquals(rootServiceGuest.networkService.connectionState, ConnectionState.WAITING_FOR_INIT)
    }

    /**
     * test if after starting the game, both games are in the same state and correct Connection state
     */
    @Test
    fun testStartHostedGame() {
        initConnection()
        val players = rootServiceHost.networkService.client?.allPlayerNames
        checkNotNull(players)

        rootServiceHost.networkService.startNewHostedGame(players,playerTypes,false, isRandom = false)
        rootServiceHost.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        rootServiceGuest.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
        assertEquals(rootServiceHost.networkService.connectionState, ConnectionState.PLAYING_SELECT_REGION_CARD)
        assertEquals(rootServiceGuest.networkService.connectionState, ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
    }

    /**
     * test if a whole round can be played and the state is correct in both games
     */
    @Test
    fun testPlayFullRound() {
        initConnection()
        val players = rootServiceHost.networkService.client?.allPlayerNames
        checkNotNull(players)

        rootServiceHost.networkService.startNewHostedGame(players,playerTypes,false,isRandom = false)
        rootServiceHost.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        rootServiceGuest.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)

        assertNotNull(rootServiceGuest.currentGame)
        assertNotNull(rootServiceHost.currentGame)
        val game = rootServiceHost.currentGame
        val game2 = rootServiceGuest.currentGame

        checkNotNull(game)
        checkNotNull(game2)
        val id1 = game.gameState.playerList[0].handCards[0].id
        val id2 = game.gameState.playerList[1].handCards[0].id
        rootServiceHost.playerActionService.playRegionCard(game.gameState.playerList[0].handCards[0])
        rootServiceHost.playerActionService.endTurn()
        rootServiceHost.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
        rootServiceGuest.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        assertTrue(game.gameState.playerList[0].handCards.size == 2)
        assertTrue(game.gameState.playerList[1].handCards.size == 3)
        rootServiceGuest.playerActionService.playRegionCard(game2.gameState.playerList[1].handCards[0])
        rootServiceGuest.playerActionService.endTurn()

        if(id1 < id2){
            rootServiceHost.waitForState(ConnectionState.PLAYING_PHASE_TWO)
            rootServiceGuest.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            rootServiceHost.playerActionService.pickRegionCard(game.gameState.newRegionsField[0])
            rootServiceHost.playerActionService.endTurn()
            rootServiceHost.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            rootServiceGuest.waitForState(ConnectionState.PLAYING_PHASE_TWO)
            rootServiceGuest.playerActionService.pickRegionCard(game2.gameState.newRegionsField[1])
            rootServiceGuest.playerActionService.endTurn()
            rootServiceHost.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)

        }else {
            rootServiceGuest.waitForState(ConnectionState.PLAYING_PHASE_TWO)
            rootServiceHost.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            rootServiceGuest.playerActionService.pickRegionCard(game2.gameState.newRegionsField[0])
            rootServiceGuest.playerActionService.endTurn()
            rootServiceGuest.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
            rootServiceHost.waitForState(ConnectionState.PLAYING_PHASE_TWO)
            rootServiceHost.playerActionService.pickRegionCard(game.gameState.newRegionsField[1])
            rootServiceHost.playerActionService.endTurn()
            rootServiceGuest.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        }
        assertTrue(game.gameState.playerList[0].handCards.size == 3)
        assertTrue(game.gameState.playerList[1].handCards.size == 3)
        assertTrue(game.gameState.playerList[0].playerRegionCards.size == 1)
        assertTrue(game.gameState.playerList[0].playerRegionCards.size == 1)
        assertTrue(game.gameState.round == 2)




    }

    /**
     * tests if picking cards in advanced mode works correctly
     */
    @Test
    fun advancedModeTest(){
        initConnection()

        val players = rootServiceHost.networkService.client?.allPlayerNames
        checkNotNull(players)

        rootServiceHost.networkService.startNewHostedGame(players,playerTypes,true,isRandom = false)
        val game = rootServiceHost.currentGame
        checkNotNull(game)

        rootServiceGuest.waitForState(ConnectionState.SELECT_ADVANCED_MODE_CARDS)
        rootServiceHost.waitForState(ConnectionState.SELECT_ADVANCED_MODE_CARDS)

        val guestGame = rootServiceGuest.currentGame
        checkNotNull(guestGame)
        assertTrue(guestGame.gameState.playerList[0].advancedHandCards.size == 5)
        assertTrue(guestGame.gameState.playerList[1].advancedHandCards.size == 5)
        val advCardsHost = game.gameState.playerList[0].advancedHandCards
        val advCardsGuest = guestGame.gameState.playerList[1].advancedHandCards

        println(game.gameState.playerList[0].name)
        println(game.gameState.playerList[1].name)
        rootServiceHost.playerActionService.pickAdvancedHandCards(game.gameState.playerList[0],
            advCardsHost[0],advCardsHost[1],advCardsHost[2])
        Thread.sleep(1000)

        rootServiceGuest.playerActionService.pickAdvancedHandCards(guestGame.gameState.playerList[1],
            advCardsGuest[0],advCardsGuest[1],advCardsGuest[2])
        rootServiceGuest.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT)
        rootServiceHost.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)


        assertTrue(guestGame.gameState.playerList[0].handCards.size == 3)
        assertTrue(game.gameState.playerList[0].handCards.size == 3)
        assertTrue(game.gameState.playerList[1].handCards.size == 3)
        assertTrue(guestGame.gameState.playerList[1].handCards.size == 3)



    }


    private fun RootService.waitForState(state: ConnectionState, timeout: Int = 5000) {
        var timePassed = 0
        while (timePassed < timeout) {
            if (networkService.connectionState == state)
                return
            else {
                Thread.sleep(100)
                timePassed += 100
            }
        }
        error("Did not arrive at state $state after waiting $timeout ms")
    }
    /**
     * constant object for [NETWORK_SECRET] as SoFarAway
     */
    companion object {
        const val NETWORK_SECRET = "SoFarAway"
    }

}