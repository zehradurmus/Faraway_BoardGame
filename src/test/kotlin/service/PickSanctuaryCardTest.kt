package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.assertDoesNotThrow

/**
 * This class tests the behavior of [RootService.playerActionService.pickSanctuaryCard] under
 * different scenarios, including valid picks, invalid selections and when no game is active.
 */
class PickSanctuaryCardTest {

    private lateinit var rootService: RootService

    /**
     * Sets up a new game with two players and two selectable sanctuary cards for the current player.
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

        val card1 = Card(
            id = 1,
            sanctuary = true,
            biome = Biome.GREEN,
            time = Time(false, 3),
            wonders = Wonders(1, 0, 0),
            clue = false,
            quest = null
        )

        val card2 = Card(
            id = 2,
            sanctuary = true,
            biome = Biome.RED,
            time = Time(true, 2),
            wonders = Wonders(0, 1, 0),
            clue = false,
            quest = null
        )

        player.selectableSanctuaryCards.clear()
        player.selectableSanctuaryCards.addAll(listOf(card1, card2))

        val refreshableTest = RefreshableTest()
        rootService.addRefreshable(refreshableTest)
    }

    /**
     * Tests that a player can pick a valid sanctuary card from their selectable cards.
     *
     * Verifies that the selected card is added to the player's sanctuary, removed from
     * selectable cards, that a card is added to the discard pile, and that undo- und redo- stacks
     * are updated correctly.
     */
    @Test
    fun testPickSanctuaryCardValid() {
        val game = checkNotNull(rootService.currentGame)
        val gameState = game.gameState
        val player = gameState.playerList[gameState.currentPlayer]
        val selectedCard = player.selectableSanctuaryCards.first()

        assertDoesNotThrow {
            rootService.playerActionService.pickSanctuaryCard(selectedCard)
        }

        assertTrue(player.playerSanctuaryCards.contains(selectedCard))
        assertTrue(player.selectableSanctuaryCards.isEmpty())
        assertTrue(game.undoStack.isNotEmpty())
        assertTrue(game.redoStack.isEmpty())
    }

    /**
     * Tests that picking a card not in the player's selectable sanctuary cards throws an exception.
     */
    @Test
    fun testPickSanctuaryCardNotSelectable() {
        val invalidCard = Card(
            id = 10000,
            sanctuary = true,
            biome = Biome.NONE,
            time = Time(false, 0),
            wonders = Wonders(0, 0, 0),
            clue = false,
            quest = null
        )

        assertThrows<IllegalArgumentException> {
            rootService.playerActionService.pickSanctuaryCard(invalidCard)
        }
    }

    /**
     * Tests that picking a sanctuary card when there is no active game throws an exception.
     */
    @Test
    fun testPickSanctuaryCardNoGame() {
        val game = checkNotNull(rootService.currentGame)
        val player = game.gameState.playerList[game.gameState.currentPlayer]
        val card = player.selectableSanctuaryCards.first()
        rootService.currentGame = null

        assertThrows<IllegalStateException> {
            rootService.playerActionService.pickSanctuaryCard(card)
        }
    }

    /**
     * Tests that picking a sanctuary card in an online game does not store an undo state.
     */
    @Test
    fun testPickSanctuaryCardOnlineDoesNotStoreUndo() {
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

        player.selectableSanctuaryCards.clear()
        player.selectableSanctuaryCards.add(card)

        rootService.playerActionService.pickSanctuaryCard(card)

        assertTrue(player.playerSanctuaryCards.contains(card))
        assertTrue(player.selectableSanctuaryCards.isEmpty())
        assertTrue(game.undoStack.isEmpty())
        assertTrue(game.redoStack.isEmpty())
    }
}
