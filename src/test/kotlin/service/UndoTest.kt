package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * This class tests the behavior of [RootService.playerActionService.undo] to ensure
 * that undo operations correctly restore the previous game state.
 */
class UndoTest {

    private lateinit var rootService: RootService

    /**
     * Sets up a new game with two players and a single card in the new regions field.
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()

        rootService.gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Asya", "Veronika"),
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        player.handCards.clear()
        player.selectableSanctuaryCards.clear()
        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 1

        val card = Card(
            id = 1,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 3),
            wonders = Wonders(1, 0, 0),
            clue = false,
            quest = null
        )
        gameState.newRegionsField.clear()
        gameState.newRegionsField.add(card)

        rootService.playerActionService.pickRegionCard(card)

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
    }

    /**
     * Tests that undo restores the previous game state correctly.
     *
     * Verifies that the player's hand cards and new regions field are reverted,
     * and that the redo stack contains the undo action.
     */
    @Test
    fun testUndoRestoresPreviousState() {
        val game = checkNotNull(rootService.currentGame)

        assertDoesNotThrow {
            rootService.playerActionService.undo()
        }

        val restoredState = game.gameState
        val player = restoredState.playerList[restoredState.currentPlayer]

        assertEquals(0, player.handCards.size)
        assertEquals(1, restoredState.newRegionsField.size)
        assertEquals(1, game.redoStack.size)
    }

    /**
     * Tests that calling undo when the undo stack is empty throws an exception.
     */
    @Test
    fun testUndoEmptyStackThrows() {
        val game = checkNotNull(rootService.currentGame)
        game.undoStack.clear()

        assertThrows<IllegalStateException> {
            rootService.playerActionService.undo()
        }
    }

    /**
     * Tests that calling undo when there is no active game throws an exception.
     */
    @Test
    fun testUndoNoGame() {
        rootService.currentGame = null

        assertThrows<IllegalStateException> {
            rootService.playerActionService.undo()
        }
    }
}
