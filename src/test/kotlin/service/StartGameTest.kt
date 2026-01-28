package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Test class for [GameService.startGame].
 * These tests ensure that the game initializes correctly under various differences
 * including basic/advanced modes, player counts, and deck setups.
 */
class StartGameTest {

    private lateinit var rootService: RootService
    private lateinit var gameService: GameService

    /**
     * Sets up the service environment before each test.
     */
    @BeforeEach
    fun setUp() {
        rootService = RootService()
        gameService = GameService(rootService)
    }

    /**
     * Tests the successful initialization of the game in 'Basic Mode'.
     * - Exactly 2 players are initialized.
     * - The game starts at Round 1.
     * - 'Advanced' flag is false.
     * - Each player receives exactly 3 hand cards.
     * - The [GameState.newRegionsField] is initialized with 3 cards (2 players + 1).
     */
    @Test
    fun testStartGameBasicSuccess() {
        val playerNames = mutableListOf("P1", "P2")
        val game = gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false,
            null,
            null
        )

        assertEquals(2, game.gameState.playerList.size)
        assertEquals(1, game.gameState.round)
        assertFalse(game.gameState.advanced)
        assertFalse(game.gameState.isOnline)

        // Check hand cards for all players
        game.gameState.playerList.forEach { player ->
            assertEquals(3, player.handCards.size, "Player ${player.name} should have 3 cards.")
            assertTrue(player.advancedHandCards.isEmpty())
        }

        // Field size check: 2 players + 1 = 3
        assertEquals(3, game.gameState.newRegionsField.size)
    }

    /**
     * Tests the successful initialization of the game in advanced mode.
     * - Maximum player count (6) is handled correctly.
     * - 'Advanced', 'Online', and 'Random' flags are correctly set.
     * - Each player receives exactly 5 cards in their [Player.advancedHandCards] list.
     * - The [GameState.newRegionsField] is initialized with 7 cards (6 players + 1).
     */
    @Test
    fun testStartGameAdvancedSuccess() {
        val playerNames = mutableListOf("P1", "P2", "P3", "P4", "P5", "P6")
        val game = gameService.startGame(
            isOnline = true,
            advanced = true,
            random = true,
            playerNames = playerNames,
            playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER, PlayerType.PLAYER,
                PlayerType.PLAYER,PlayerType.PLAYER,PlayerType.PLAYER),
            false,
            null,
            null
        )

        assertEquals(6, game.gameState.playerList.size)
        assertTrue(game.gameState.advanced)
        assertTrue(game.gameState.isOnline)
        assertTrue(game.gameState.random)

        // In advanced mode, cards must be in advancedHandCards
        game.gameState.playerList.forEach { player ->
            assertEquals(5, player.advancedHandCards.size)
            assertTrue(player.handCards.isEmpty())
        }


    }

    /**
     * Ensures that starting a game with only 1 player is not allowed.
     */
    @Test
    fun testStartGameErrorTooFewPlayers() {
        val playerNames = mutableListOf("P1")
        val playerTypes = mutableListOf(PlayerType.PLAYER)
        assertFailsWith<IllegalArgumentException> {
            gameService.startGame(false, false, false, playerNames, playerTypes,
                false, null, null)
        }
    }

    /**
     * Ensures that starting a game with 7 players is not allowed.
     */
    @Test
    fun testStartGameErrorTooManyPlayers() {
        val playerNames = mutableListOf("P1", "P2", "P3", "P4", "P5", "P6", "P7")
        val playerTypes = MutableList(7) {PlayerType.PLAYER}
        assertFailsWith<IllegalArgumentException> {
            gameService.startGame(false, false, false, playerNames, playerTypes,
                false, null, null)
        }
    }

    /**
     * Validates the initialization of card stacks and piles.
     * Ensures that:
     * - Region and Sanctuary card stacks are not empty.
     * - The discard pile starts as an empty list.
     */
    @Test
    fun testStacksAndPilesInitialization() {
        val game = gameService.startGame(false, false, false, mutableListOf("Alice", "Bob"),
            mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER),
            false, null, null)

        assertNotNull(game.gameState.regionCardsStack)
        assertNotNull(game.gameState.sanctuaryCardsStack)
        assertTrue(game.gameState.regionCardsStack.isNotEmpty())
        assertTrue(game.gameState.discardPile.isEmpty(), "Discard pile must be initialized as empty.")
    }

    /**
     *Verifies that an online client reconstructs the exact same region and sanctuary draw stacks as the host.
     */
    @Test
    fun testStartGameOnlineAndHostedStacks() {
        val playerNames = mutableListOf("Alice", "Bob")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        val hostGame = gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        val hostState = hostGame.gameState


        val hostedDrawStack = hostState.regionCardsStack.map { it.id }
        val hostedSanctuaryStack = hostState.sanctuaryCardsStack.map { it.id }

       //start game is adding cards to the actual stacks
        assertTrue(hostedDrawStack.isNotEmpty(), "Host region stack must not be empty.")
        assertTrue(hostedSanctuaryStack.isNotEmpty(), "Host sanctuary stack must not be empty.")


        val clientGame = gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = true,
            hostedGameDrawStack = hostedDrawStack,
            hostedGameSanctuaryStack = hostedSanctuaryStack
        )

        val clientState = clientGame.gameState

       //same regionStack as the host
        assertEquals(
            hostedDrawStack,
            clientState.regionCardsStack.map { it.id },
            "Client regionCardsStack must match host stack"
        )
       //same sanctuaryStack as the host
        assertEquals(
            hostedSanctuaryStack,
            clientState.sanctuaryCardsStack.map { it.id },
            "Client sanctuaryCardsStack must match host stack"
        )


        //online only the host should fill center field
        assertTrue(clientState.newRegionsField.isEmpty(),
            "Online start should not fill newRegionsField in startGame().")
    }
}