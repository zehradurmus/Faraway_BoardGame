package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * This class tests the function
 * [RootService.playerActionService.skipSanctuarySelection].
 *
 * The tests cover correct phase, clearing selectable cards,
 * wrong phase behavior and the case where no active game exists.
 */
class SkipSanctuarySelectionTest {

    private lateinit var rootService: RootService

    /**
     * Sets up a new game in the FINDING_SANCTUARIES phase
     * with selectable sanctuary cards for the current player.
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

        gameState.currentPhase = Phase.FINDING_SANCTUARIES

        player.selectableSanctuaryCards.clear()
        player.selectableSanctuaryCards.add(
            Card(
                id = 1,
                sanctuary = true,
                biome = Biome.GREEN,
                time = Time(false, 1),
                wonders = Wonders(0, 0, 0),
                clue = false,
                quest = null
            )
        )
    }

    /**
     * Tests that skipping sanctuary selection correctly changes the game phase
     * and clears the selectable sanctuary cards.
     */
    @Test
    fun testSkipSanctuarySelectionValid() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        rootService.playerActionService.skipSanctuarySelection()

        assertEquals(Phase.ENDING_EXPLORATION, gameState.currentPhase)
        assertTrue(player.selectableSanctuaryCards.isEmpty())
    }

    /**
     * Tests that calling the method in a wrong phase
     * does not change the game state.
     */
    @Test
    fun testSkipSanctuarySelectionWrongPhase() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        gameState.currentPhase = Phase.EXPLORING_REGION

        val initialPhase = gameState.currentPhase
        val initialSelectableCards = player.selectableSanctuaryCards.toList()

        rootService.playerActionService.skipSanctuarySelection()

        assertEquals(initialPhase, gameState.currentPhase)
        assertEquals(initialSelectableCards, player.selectableSanctuaryCards)
    }

    /**
     * Tests that calling the method when no active game exists
     * does not throw an exception.
     */
    @Test
    fun testSkipSanctuarySelectionNoGame() {
        rootService.currentGame = null

        assertDoesNotThrow {
            rootService.playerActionService.skipSanctuarySelection()
        }
    }
}
