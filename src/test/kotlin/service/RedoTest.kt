package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * Test class for [PlayerActionService.redo].
 * Ensures that states are correctly recovered from the redo stack.
 */
class RedoTest {

    private lateinit var rootService: RootService

    /**
     * Prepares the test environment:
     * Starts a game, performs an action (pick card), and then performs an undo
     * to populate the redo stack.
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()

        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf("A", "B"),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val card = Card(
            id = 1,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 3),
            wonders = Wonders(1, 0, 0),
            clue = false,
            quest = null
        )

        //Setup a specific scenario
        game.gameState.newRegionsField.clear()
        game.gameState.newRegionsField.add(card)

        //Pick the card (moves state to undo stack)
        rootService.playerActionService.pickRegionCard(card)

        //Undo the pick (moves state to redo stack)
        rootService.playerActionService.undo()
    }

    /**
     * Verifies that [redo] successfully restores the state that was just undone.
     */
    @Test
    fun testRedoSuccess() {
        val game = checkNotNull(rootService.currentGame)

        // Before redo: Player should have 3 cards (original state)
        assertEquals(3, game.gameState.playerList[0].handCards.size)
        assertEquals(1, game.redoStack.size)

        assertDoesNotThrow {
            rootService.playerActionService.redo()
        }

        // After redo: Player should have 4 cards again (restored state)
        assertEquals(4, game.gameState.playerList[0].handCards.size)
        assertTrue(game.redoStack.isEmpty(), "Redo stack should be empty after use.")
        assertFalse(game.undoStack.isEmpty(), "State should be pushed back to undo stack.")
    }

    /**
     * Verifies that [redo] throws [IllegalStateException] if the redo stack is empty.
     */
    @Test
    fun testRedoEmptyStackThrows() {
        val game = checkNotNull(rootService.currentGame)
        game.redoStack.clear()

        assertThrows<IllegalStateException> {
            rootService.playerActionService.redo()
        }
    }

    /**
     * must throw [IllegalStateException] with message "No active game."
     * if there is no current game session.
     */
    @Test
    fun testRedoThrowsNoActiveGame() {
        rootService.currentGame = null

        val exception = assertThrows<IllegalStateException> {
            rootService.playerActionService.redo()
        }

        assertEquals("No active game.", exception.message)
    }
}