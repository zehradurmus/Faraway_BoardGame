package service

import entity.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Test class for [PlayerActionService.endTurn].
 * Covers Phase 1 rotation, Phase 2 rotation, and the full [PlayerActionService.endRound] logic.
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

        // Start a standard game with 2 players (Alice, Bob)
        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Alice", "Bob"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )
    }

    /**
     * Test 1: Should throw IllegalStateException if no game is active.
     */
    @Test
    fun testEndTurn_NoActiveGame() {
        rootService.currentGame = null
        assertThrows<IllegalStateException> {
            playerActionService.endTurn()
        }
    }

    /**
     * Test 2: Standard turn rotation in Phase 1.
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

        //Action
        playerActionService.endTurn()

        assertEquals(1, game.gameState.currentPlayer, "Turn should rotate to Bob (Index 1).")
        assertEquals(1, game.gameState.round, "Round should remain 1.")
    }

    /**
     * Test 3: Player rotation within Phase 2.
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
     * When the last player in Phase 2 ends their turn, the round must end.
     * This test verifies: Round increment, field refill, player reset, and stack reduction.
     */
    @Test
    fun testEndTurn_Triggers_EndRound() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val playerCount = gameState.playerList.size

        // Must be in resolution branch (NOT exploring)
        gameState.currentPhase = Phase.ENDING_EXPLORATION

        // Round must be < 8 for the hand-size check to apply (your code checks this)
        gameState.round = 1

        // Set current player to last player so currentPlayer++ triggers endRound()
        gameState.currentPlayer = playerCount - 1

        // Ensure the active player passes the "must pick region before endTurn" check
        val activePlayer = gameState.playerList[gameState.currentPlayer]
        activePlayer.handCards.clear()
        repeat(3) { activePlayer.handCards.add(gameState.regionCardsStack.removeAt(0)) }

        // Ensure there is exactly one leftover region in the middle to be removed
        gameState.newRegionsField.clear()
        gameState.newRegionsField.add(gameState.regionCardsStack[0])

        val roundBefore = gameState.round


        playerActionService.endTurn()

        //Check round increment
        assertEquals(roundBefore + 1, gameState.round, "Round number should increment by 1.")

        //Check player reset
        assertEquals(0, gameState.currentPlayer, "New round should start with Player 0 (Alice).")

        //Check player flags reset
        assertNull(gameState.playerList[0].playedRegion, "Alice's playedRegion should be reset to null.")
        assertNull(gameState.playerList[1].playedRegion, "Bob's playedRegion should be reset to null.")

        //Check center field refill
        // 2 Players -> Field should have (PlayerCount + 1) = 3 cards
        assertEquals(3, gameState.newRegionsField.size, "Center field should be refilled with 3 new cards.")

    }
}