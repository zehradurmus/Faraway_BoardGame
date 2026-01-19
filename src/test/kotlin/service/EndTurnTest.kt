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

        //Mark both players as having played a region card
        gameState.playerList.forEach {
            it.playedRegion = gameState.regionCardsStack.first()
        }

        //Current player is 0 (Alice)
        gameState.currentPlayer = 0

        //Action
        playerActionService.endTurn()

        assertEquals(1, gameState.currentPlayer, "Turn should rotate to Bob in Phase 2.")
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

        //Simulate that everyone has played a region card
        gameState.playerList.forEach { it.playedRegion = gameState.regionCardsStack[0] }

        //Set current player to the last player (Bob, index 1)
        gameState.currentPlayer = 1

        //Manipulate the center field to ensure it gets cleared and refilled properly
        gameState.newRegionsField.clear()
        gameState.newRegionsField.add(gameState.regionCardsStack[0]) // Add an old card
        val stackSizeBefore = gameState.regionCardsStack.size

        //Capture Undo stack size (Offline mode)
        val undoSizeBefore = game.undoStack.size

        playerActionService.endTurn()

        //Check round increment
        assertEquals(2, gameState.round, "Round number should increment to 2.")

        //Check player reset
        assertEquals(0, gameState.currentPlayer, "New round should start with Player 0 (Alice).")

        //Check player flags reset
        assertNull(gameState.playerList[0].playedRegion, "Alice's playedRegion should be reset to null.")
        assertNull(gameState.playerList[1].playedRegion, "Bob's playedRegion should be reset to null.")

        //Check center field refill
        // 2 Players -> Field should have (PlayerCount + 1) = 3 cards
        assertEquals(3, gameState.newRegionsField.size, "Center field should be refilled with 3 new cards.")

        //Check deck
        assertEquals(stackSizeBefore - 3, gameState.regionCardsStack.size, "Deck size should decrease by the number of refilled cards.")

        //Check undo stack
        assertTrue(game.undoStack.size > undoSizeBefore, "A new state should be saved to the Undo Stack before ending the round.")
    }

    /**
     * Exception handling in EndRound.
     * Should throw IllegalStateException if there are not enough cards in the deck to refill the field.
     */
    @Test
    fun testEndRound_NotEnoughCards() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        //Empty the deck
        gameState.regionCardsStack.clear()

        //Setup state to trigger EndRound (Last player ending turn in Phase 2)
        gameState.playerList.forEach {
            it.playedRegion = Card(1, false, Biome.GREEN, Time(false,1), Wonders(0,0,0), false, null)
        }
        gameState.currentPlayer = 1 // Last player

        assertThrows<IllegalStateException> {
            playerActionService.endTurn()
        }
    }

    /**
     * Triggering Sanctuary Card Selection.
     * When endTurn is called, if the logic dictates (next player or sorted player),
     * it should check if the player qualifies for a Sanctuary card (duration > previous).
     */
    @Test
    fun testEndTurn_SelectsSanctuaryCards() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState

        // Bob needs to be the next player to act.
        val bob = gameState.playerList[1]

        // 1. Previous card (Duration: 1)
        val bCard1 = Card(201, false, Biome.BLUE, Time(false, 1), Wonders(0,0,0), false, null)
        // 2. Current card (Duration: 5) -> 5 > 1, so Sanctuary should be triggered
        val bCard2 = Card(202, false, Biome.BLUE, Time(false, 5), Wonders(0,0,0), false, null)

        bob.playerRegionCards.add(bCard1)
        bob.playerRegionCards.add(bCard2)
        bob.playedRegion = bCard2

        //Also ensure Alice is set up so Phase 1 logic is skipped/handled
        gameState.playerList[0].playedRegion = bCard1

        //Current player is Alice (0). Alice ends turn -> Bob (1) becomes current.
        gameState.currentPlayer = 0

        //Ensure Sanctuary stack is not empty
        assertTrue(gameState.sanctuaryCardsStack.isNotEmpty())

        //lice ends turn. Logic moves to Bob. Bob's sanctuary condition is checked.
        playerActionService.endTurn()

        //Bob's selectableSanctuaryCards should be populated
        assertTrue(bob.selectableSanctuaryCards.isNotEmpty(), "Bob should have selectable sanctuary cards available.")
        //Since there are no clues, he gets 1 card.
        assertEquals(1, bob.selectableSanctuaryCards.size)
    }
}