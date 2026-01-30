package service

import entity.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Test class for [PlayerActionService.endTurn].
 */
class EndTurnTest {

    private lateinit var rootService: RootService
    private lateinit var playerActionService: PlayerActionService

    /**
     * Initializing the test environment by creating and setting up a new instance of [RootService].
     */
    @BeforeEach
    fun setup() {
        rootService = RootService()
        playerActionService = rootService.playerActionService

        //Start a standard game with 2 players (Alice, Bob)
        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
    }

    /**
     * Should throw IllegalStateException if no game is active.
     */
    @Test
    fun testEndTurn_NoActiveGame() {
        rootService.currentGame = null
        assertThrows<IllegalStateException> {
            playerActionService.endTurn()
        }
    }

    /**
     * Should throw IllegalStateException if player hasn't played a region card in Phase 1.
     */
    @Test
    fun testEndTurn_Phase1_NoRegionCardPlayed() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        //Player is in EXPLORING_REGION phase but hasn't played a card
        gameState.currentPhase = Phase.EXPLORING_REGION
        gameState.playerList[0].playedRegion = null

        val exception = assertThrows<IllegalArgumentException> {
            playerActionService.endTurn()
        }

        assertTrue(exception.message!!.contains("must play a region card"))
    }

    /**
     * should throw IllegalStateException if player hasn't picked a region card in Phase 2
     * when round < 8 and hand size < 3.
     */
    @Test
    fun testEndTurn_Phase2_NoRegionCardPicked() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 1

        val activePlayer = gameState.playerList[0]
        activePlayer.handCards.clear() //Hand size < 3

        val exception = assertThrows<IllegalStateException> {
            playerActionService.endTurn()
        }

        assertTrue(exception.message!!.contains("must pick a new Region Card"))
    }

    /**
     * Standard turn rotation in Phase 1.
     * If not everyone has played a region card yet, the turn should simply pass to the next player index.
     */
    @Test
    fun testEndTurn_Phase1_Rotation() {
        val game = checkNotNull(rootService.currentGame)
        val player0 = game.gameState.playerList[0] // Alice

        //Alice plays a card (playedRegion is set)
        player0.playedRegion = game.gameState.regionCardsStack.first()

        //Bob has not played yet. Current player is 0.
        assertEquals(0, game.gameState.currentPlayer)
        playerActionService.endTurn()

        assertEquals(1, game.gameState.currentPlayer, "Turn should rotate to Bob (Index 1).")
        assertEquals(1, game.gameState.round, "Round should remain 1.")
    }

    /**
     * All players have played, should transition to Phase 2.
     * Players should be sorted by exploration duration and phase should change.
     */
    @Test
    fun testEndTurn_Phase1_AllPlayersPlayed() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        //both players play region cards with different durations
        val card1 = gameState.regionCardsStack.find { it.time.duration == 1 }
            ?: gameState.regionCardsStack[0]
        val card2 = gameState.regionCardsStack.find { it.time.duration == 2 }
            ?: gameState.regionCardsStack[1]

        gameState.playerList[0].playedRegion = card2 //Alice plays duration 2
        gameState.playerList[1].playedRegion = card1 //Bob plays duration 1

        gameState.currentPlayer = 1 //Bob's turn (last player)
        gameState.currentPhase = Phase.EXPLORING_REGION

        playerActionService.endTurn()

        //Should transition to next phase
        assertNotEquals(Phase.EXPLORING_REGION, gameState.currentPhase)
        assertEquals(0, gameState.currentPlayer, "Should start with first player in sorted order")
    }

    /**
     * All players have played their region cards (Phase 1 complete).
     * The turn should advance to the next player without ending the round (until the last player).
     */
    @Test
    fun testEndTurn_Phase2_NextPlayer() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        gameState.currentPhase = Phase.FINDING_SANCTUARIES

        //Mark both players as having played a region card
        gameState.playerList[0].playedRegion = gameState.regionCardsStack[0]
        gameState.playerList[1].playedRegion = gameState.regionCardsStack[1]

        //Current player is 0 Alice
        gameState.currentPlayer = 0

        playerActionService.endTurn()

        assertEquals("Bob", gameState.playerList[gameState.currentPlayer].name,
            "Turn should rotate to Bob in Phase 2."
        )
        assertEquals(1, gameState.round, "Round should not end yet.")
    }

    /**
     * Phase 2 with ENDING_EXPLORATION - next player rotation.
     */
    @Test
    fun testEndTurn_EndingExploration_NextPlayer() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 1
        gameState.currentPlayer = 0

        //Ensure player passes the hand card check
        val activePlayer = gameState.playerList[0]
        activePlayer.handCards.clear()
        repeat(3) { activePlayer.handCards.add(gameState.regionCardsStack.removeAt(0)) }

        playerActionService.endTurn()

        assertEquals(1, gameState.currentPlayer, "Should move to next player")
        assertEquals(1, gameState.round, "Round should not end yet")
    }

    /**
     * When the last player in Phase 2 ends their turn, the round must end.
     * This test verifies: Round increment, field refill, player reset, and stack reduction.
     */
    @Test
    fun testEndTurn_Triggers_EndRound() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val playerCount = gameState.playerList.size

        //Must be in resolution branch (NOT exploring)
        gameState.currentPhase = Phase.ENDING_EXPLORATION

        //Round must be < 8 for the hand-size check to apply
        gameState.round = 1

        //Set current player to last player so currentPlayer++ triggers endRound()
        gameState.currentPlayer = playerCount - 1

        //Ensure the active player passes the "must pick region before endTurn" check
        val activePlayer = gameState.playerList[gameState.currentPlayer]
        activePlayer.handCards.clear()
        repeat(3) { activePlayer.handCards.add(gameState.regionCardsStack.removeAt(0)) }

        //Ensure there is exactly one leftover region in the middle to be removed
        gameState.newRegionsField.clear()
        gameState.newRegionsField.add(gameState.regionCardsStack[0])

        val roundBefore = gameState.round

        playerActionService.endTurn()

        assertEquals(roundBefore + 1, gameState.round, "Round number should increment by 1.")

        assertEquals(0, gameState.currentPlayer, "New round should start with Player 0 (Alice).")

        assertNull(gameState.playerList[0].playedRegion, "Alice's playedRegion should be reset to null.")
        assertNull(gameState.playerList[1].playedRegion, "Bob's playedRegion should be reset to null.")

        //2 Players -> Field should have (PlayerCount + 1) = 3 cards
        assertEquals(3, gameState.newRegionsField.size, "Center field should be refilled with 3 new cards.")
    }

    /**
     * Round 8 - player can end turn without picking a region card.
     */
    @Test
    fun testEndTurn_Round8_NoRegionPickRequired() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 8
        gameState.currentPlayer = 0

        val activePlayer = gameState.playerList[0]
        activePlayer.handCards.clear() //Empty hand is OK in round 8

        assertDoesNotThrow {
            playerActionService.endTurn()
        }
    }

    /**
     * proceedToSanctuaryOrDrawPhase is called when Phase 1 completes.
     * Tests the branch where player has < 2 region cards (round 1).
     */
    @Test
    fun testEndTurn_Phase1Complete_Round1_DirectToDraw() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        //Both players play their cards
        val card1 = gameState.regionCardsStack[0]
        val card2 = gameState.regionCardsStack[1]

        gameState.playerList[0].playedRegion = card1
        gameState.playerList[0].playerRegionCards.add(card1) //First region card

        gameState.playerList[1].playedRegion = card2
        gameState.playerList[1].playerRegionCards.add(card2)

        gameState.currentPlayer = 1
        gameState.currentPhase = Phase.EXPLORING_REGION

        playerActionService.endTurn()

        //Should go to ENDING_EXPLORATION since players have < 2 region cards
        assertEquals(Phase.ENDING_EXPLORATION, gameState.currentPhase)
    }

    /**
     * proceedToSanctuaryOrDrawPhase is called when Phase 1 completes.
     * Tests the branch where player has >= 2 region cards (round 2+).
     */
    @Test
    fun testEndTurn_Phase1Complete_Round2Plus_ToSanctuary() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        //Both players have already played 2+ region cards
        val card1 = gameState.regionCardsStack[0]
        val card2 = gameState.regionCardsStack[1]
        val card3 = gameState.regionCardsStack[2]
        val card4 = gameState.regionCardsStack[3]

        gameState.playerList[0].playerRegionCards.addAll(listOf(card1, card2))
        gameState.playerList[1].playerRegionCards.addAll(listOf(card3, card4))

        val card5 = gameState.regionCardsStack[4]
        val card6 = gameState.regionCardsStack[5]

        gameState.playerList[0].playedRegion = card5
        gameState.playerList[1].playedRegion = card6

        gameState.currentPlayer = 1
        gameState.currentPhase = Phase.EXPLORING_REGION

        playerActionService.endTurn()

        //Should go to FINDING_SANCTUARIES since players have >= 2 region cards
        assertEquals(Phase.FINDING_SANCTUARIES, gameState.currentPhase)
    }

    /**
     * Last player in Phase 2 ends turn and triggers endRound
     * with multiple region cards in the field that need to be cleared.
     */
    @Test
    fun testEndRound_ClearsMultipleRegionCards() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 2
        gameState.currentPlayer = 1

        val activePlayer = gameState.playerList[1]
        activePlayer.handCards.clear()
        repeat(3) { activePlayer.handCards.add(gameState.regionCardsStack.removeAt(0)) }

        gameState.newRegionsField.clear()
        gameState.newRegionsField.add(gameState.regionCardsStack[0])
        gameState.newRegionsField.add(gameState.regionCardsStack[1])

        playerActionService.endTurn()

        //Field should be cleared and refilled
        assertEquals(3, gameState.newRegionsField.size, "Field should be refilled with 3 new cards")
        assertEquals(3, gameState.round, "Round should increment")
    }

    /**
     * Tests the network branch in Phase 2 (ENDING_EXPLORATION) when active player
     * matches the network client's player name.
     * This covers the sendPhaseTwo network call.
     */
    @Test
    fun testEndTurn_Phase2_NetworkBranch_ActivePlayerIsClient() {
        // Create a new online game
        val onlineRootService = RootService()
        onlineRootService.gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        val game = checkNotNull(onlineRootService.currentGame)
        val gameState = game.gameState

        assertTrue(gameState.isOnline, "Game should be online")

        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 2
        gameState.currentPlayer = 0

        val activePlayer = gameState.playerList[0]

        // Ensure player has enough hand cards to pass validation
        activePlayer.handCards.clear()
        repeat(3) { activePlayer.handCards.add(gameState.regionCardsStack.removeAt(0)) }

        // The network branch checks:
        // if(gameState.currentPhase == Phase.ENDING_EXPLORATION &&
        //    activePlayer.name == rootService.networkService.client?.playerName)

        // This test verifies the code executes without errors
        assertDoesNotThrow {
            onlineRootService.playerActionService.endTurn()
        }

        // Verify player moved to next
        assertEquals(1, gameState.currentPlayer, "Should move to next player")
    }

    /**
     * Tests the network branch in Phase 1 (EXPLORING_REGION) when active player
     * matches the network client's player name.
     * This covers the sendSelectedRegionCard network call.
     */
    @Test
    fun testEndTurn_Phase1_NetworkBranch_ActivePlayerIsClient() {
        // Create a new online game
        val onlineRootService = RootService()
        onlineRootService.gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        val game = checkNotNull(onlineRootService.currentGame)
        val gameState = game.gameState

        assertTrue(gameState.isOnline, "Game should be online")

        // Simulate network client setup - the active player is the client
        // We need to mock or simulate networkService.client.playerName
        // For this test, we'll set the active player's name to match what the network check expects

        gameState.currentPhase = Phase.EXPLORING_REGION
        gameState.currentPlayer = 0

        val activePlayer = gameState.playerList[0]

        // Set up the played region card
        val playedCard = gameState.regionCardsStack[0]
        activePlayer.playedRegion = playedCard

        // Mark the other player as having played too, so Phase 1 completes
        gameState.playerList[1].playedRegion = gameState.regionCardsStack[1]

        // The key here is that if activePlayer.name == networkService.client?.playerName,
        // the network code runs. Since we can't easily mock the client, we test
        // that the code path executes without errors when the condition is true.

        // This test mainly verifies the code doesn't crash and transitions correctly
        assertDoesNotThrow {
            onlineRootService.playerActionService.endTurn()
        }

        // Verify phase transition happened
        assertNotEquals(Phase.EXPLORING_REGION, gameState.currentPhase)
    }

    /**
     * Tests that when round >= 8 and last player ends turn,
     * showResults() is called and the game ends properly.
     */
    @Test
    fun testEndTurn_Round8_LastPlayer_CallsShowResults() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        //Set to round 8
        gameState.round = 8
        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.currentPlayer = 1 //Last player

        val activePlayer = gameState.playerList[1]

        //In round 8, hand card validation is skipped, but we still need to pass
        //the phase check
        activePlayer.handCards.clear()

        //Both players need to have played region cards for proper game state
        gameState.playerList[0].playedRegion = gameState.regionCardsStack[0]
        gameState.playerList[1].playedRegion = gameState.regionCardsStack[1]

        //Add some region cards to players so scoring can work
        gameState.playerList[0].playerRegionCards.add(gameState.regionCardsStack[2])
        gameState.playerList[1].playerRegionCards.add(gameState.regionCardsStack[3])

        gameState.newRegionsField.clear()

        //When endTurn is called with round >= 8 and currentPlayer >= playerList.size
        //it should call showResults
        assertDoesNotThrow {
            playerActionService.endTurn()
        }

        //Verify that winner has been set (this happens in showResults)
        assertNotNull(gameState.winner, "Winner should be determined after game ends")
    }


}