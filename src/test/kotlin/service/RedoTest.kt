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
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        //Ensure the player has room in their hand
        while (player.handCards.size >= 3) {
            player.handCards.removeAt(0)
        }

        gameState.currentPhase = Phase.ENDING_EXPLORATION

        val cardFromField = gameState.newRegionsField[0]

        rootService.playerActionService.pickRegionCard(cardFromField)

        rootService.playerActionService.undo()

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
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