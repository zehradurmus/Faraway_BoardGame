package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertDoesNotThrow
import service.network.ConnectionState

/**
 * This class tests the function of [RootService.playerActionService.pickRegionCard] under
 * various scenarios, including valid picks, invalid cards no active game, and last round restrictions.
 */
class PickRegionCardTest {

    private lateinit var rootService: RootService

    /**
     * Sets up a new game with two players and two cards in the new regions field.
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

        val card1 = Card(
            id = 1,
            sanctuary = false,
            biome = Biome.GREEN,
            time = Time(false, 3),
            wonders = Wonders(1, 0, 0),
            clue = false,
            quest = null
        )

        val card2 = Card(
            id = 2,
            sanctuary = false,
            biome = Biome.RED,
            time = Time(true, 2),
            wonders = Wonders(0, 1, 0),
            clue = false,
            quest = null
        )

        gameState.newRegionsField.clear()
        gameState.newRegionsField.addAll(listOf(card1, card2))

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
    }

    /**
     * Tests that a player can pick a valid region card from the new regions field.
     *
     * Verifies that the selected card is added to the player's hand, removed from the field
     * and that undo- und redo- stacks are updated correctly.
     */
    @Test
    fun testPickRegionCardValid() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val selectedCard = gameState.newRegionsField.first()

        player.handCards.clear()
        player.selectableSanctuaryCards.clear()
        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 1

        gameState.currentPhase = Phase.ENDING_EXPLORATION
        player.selectableSanctuaryCards.clear()

        assertDoesNotThrow {
            rootService.playerActionService.pickRegionCard(selectedCard)
        }

        assertTrue(player.handCards.contains(selectedCard))
        assertFalse(gameState.newRegionsField.contains(selectedCard))
        assertTrue(game.undoStack.isNotEmpty())
        assertTrue(game.redoStack.isEmpty())
    }

    /**
     * Tests that picking a card not present in the new regions field throws an exception.
     */
    @Test
    fun testPickRegionCardNotInField() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]

        player.handCards.clear()
        player.selectableSanctuaryCards.clear()
        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 1

        val invalidCard = Card(
            id = 999,
            sanctuary = false,
            biome = Biome.NONE,
            time = Time(false, 0),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        assertThrows<IllegalArgumentException> {
            rootService.playerActionService.pickRegionCard(invalidCard)
        }
    }

    /**
     * Tests that picking a card when there is no active game throws an exception.
     */
    @Test
    fun testPickRegionCardNoGame() {
        val game = checkNotNull(rootService.currentGame)
        val selectedCard = game.gameState.newRegionsField.first()

        rootService.currentGame = null

        assertThrows<IllegalStateException> {
            rootService.playerActionService.pickRegionCard(selectedCard)
        }
    }

    /**
     * Tests that picking a card during the last round of the game is not allowed.
     */
    @Test
    fun testPickRegionCardLastRound() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val selectedCard = gameState.newRegionsField.first()
        val player = gameState.playerList[gameState.currentPlayer]

        player.handCards.clear()
        player.selectableSanctuaryCards.clear()
        gameState.currentPhase = Phase.ENDING_EXPLORATION
        gameState.round = 8

        assertThrows<IllegalStateException> {
            rootService.playerActionService.pickRegionCard(selectedCard)
        }
    }

    /**
     * Tests that picking a region card in an online game does not store an undo state.
     */
    @Test
    fun testPickRegionCardOnlineDoesNotStoreUndo() {
        rootService.gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = mutableListOf("Vanessa", "Stefan"),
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
        rootService.networkService.updateConnectionState(ConnectionState.PLAYING_PHASE_TWO)

        game.undoStack.clear()
        game.redoStack.clear()

        val card = Card(
            id = 50,
            sanctuary = false,
            biome = Biome.BLUE,
            time = Time(false, 2),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        gameState.newRegionsField.clear()
        gameState.newRegionsField.add(card)

        rootService.playerActionService.pickRegionCard(card)

        assertTrue(player.handCards.contains(card))
        assertFalse(gameState.newRegionsField.contains(card))
        assertTrue(game.undoStack.isEmpty())
        assertTrue(game.redoStack.isEmpty())
    }
}
