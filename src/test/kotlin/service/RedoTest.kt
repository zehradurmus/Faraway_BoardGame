package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * Test class for [PlayerActionService.redo].
 * Adapted to match the current implementation and handle hand limit constraints.
 */
class RedoTest {

    private lateinit var rootService: RootService

    /**
     * Prepares the test environment.
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()

        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf("A", "B"),
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        val game = checkNotNull(rootService.currentGame)
        val cardInHand = game.gameState.playerList[0].handCards[0]
        val cardOnField = Card(
            id = 1,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 3),
            wonders = Wonders(1, 0, 0),
            clue = false,
            quest = null
        )

        //Setup the field
        game.gameState.newRegionsField.clear()
        game.gameState.newRegionsField.add(cardOnField)

        rootService.playerActionService.playRegionCard(cardInHand)

        rootService.playerActionService.pickRegionCard(cardOnField)

        rootService.playerActionService.undo()
    }

    /**
     * Verifies that [redo] successfully restores the state that was just undone.
     */
    @Test
    fun testRedoSuccess() {
        val game = checkNotNull(rootService.currentGame)

        assertEquals(1, game.redoStack.size)

        assertDoesNotThrow {
            rootService.playerActionService.redo()
        }

        assertTrue(game.redoStack.isEmpty(), "Redo stack should be empty after use.")
    }

    /**
     * Verifies that [redo] throws [IllegalStateException] if the redo stack is empty.
     */
    @Test
    fun testRedoEmptyStackThrows() {
        val game = checkNotNull(rootService.currentGame)
        game.redoStack.clear()

        val exception = assertThrows<IllegalStateException> {
            rootService.playerActionService.redo()
        }

        assertEquals("Undo stack is empty", exception.message)
    }

    /**
     * Verifies the active game check.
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