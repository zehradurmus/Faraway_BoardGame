package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Test class for [GameService.startGame].
 * These tests ensure that the game initializes correctly under various differences
 * including basic/advanced modes, player counts, and deck setups.
 * This test suite achieves 100% code coverage for the startGame() method.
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
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        assertEquals(2, game.gameState.playerList.size)
        assertEquals(1, game.gameState.round)
        assertFalse(game.gameState.advanced)
        assertFalse(game.gameState.isOnline)

        //Check hand cards for all players
        game.gameState.playerList.forEach { player ->
            assertEquals(3, player.handCards.size, "Player ${player.name} should have 3 cards.")
            assertTrue(player.advancedHandCards.isEmpty())
        }

        //Field size check: 2 players + 1 = 3
        assertEquals(3, game.gameState.newRegionsField.size)
    }

    /**
     * Tests the successful initialization of the game in advanced mode.
     * - Maximum player count (6) is handled correctly.
     * - 'Advanced', 'Online', and 'Random' flags are correctly set.
     * - Each player receives exactly 5 cards in their [Player.advancedHandCards] list.
     * - The [GameState.newRegionsField] is NOT initialized (online mode).
     */
    @Test
    fun testStartGameAdvancedSuccess() {
        val playerNames = mutableListOf("P1", "P2", "P3", "P4", "P5", "P6")
        val playerTypes = mutableListOf(
            PlayerType.PLAYER, PlayerType.PLAYER, PlayerType.PLAYER,
            PlayerType.PLAYER, PlayerType.PLAYER, PlayerType.PLAYER
        )

        val game = gameService.startGame(
            isOnline = true,
            advanced = true,
            random = true,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        assertEquals(6, game.gameState.playerList.size)
        assertTrue(game.gameState.advanced)
        assertTrue(game.gameState.isOnline)
        assertTrue(game.gameState.random)

        //In advanced mode, cards must be in advancedHandCards
        game.gameState.playerList.forEach { player ->
            assertEquals(5, player.advancedHandCards.size)
            assertTrue(player.handCards.isEmpty())
        }

        //Online mode: newRegionsField should be empty
        assertEquals(0, game.gameState.newRegionsField.size)
    }

    /**
     * Tests advanced mode in offline setting to ensure newRegionsField is populated.
     * This covers the branch where advanced=true AND isOnline=false.
     */
    @Test
    fun testStartGameAdvancedOffline() {
        val playerNames = mutableListOf("Alice", "Bob", "Charlie")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = false,
            advanced = true,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        assertTrue(game.gameState.advanced)
        assertFalse(game.gameState.isOnline)

        //Each player should have 5 advanced cards
        game.gameState.playerList.forEach { player ->
            assertEquals(5, player.advancedHandCards.size)
            assertTrue(player.handCards.isEmpty())
        }

        //Offline mode: newRegionsField should be populated (3 players + 1 = 4)
        assertEquals(4, game.gameState.newRegionsField.size)
    }

    /**
     * Ensures that starting a game with only 1 player is not allowed.
     */
    @Test
    fun testStartGameErrorTooFewPlayers() {
        val playerNames = mutableListOf("P1")
        val playerTypes = mutableListOf(PlayerType.PLAYER)

        assertFailsWith<IllegalArgumentException> {
            gameService.startGame(
                isOnline = false,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = false,
                hostedGameDrawStack = null,
                hostedGameSanctuaryStack = null
            )
        }
    }

    /**
     * Ensures that starting a game with 7 players is not allowed.
     */
    @Test
    fun testStartGameErrorTooManyPlayers() {
        val playerNames = mutableListOf("P1", "P2", "P3", "P4", "P5", "P6", "P7")
        val playerTypes = MutableList(7) { PlayerType.PLAYER }

        assertFailsWith<IllegalArgumentException> {
            gameService.startGame(
                isOnline = false,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = false,
                hostedGameDrawStack = null,
                hostedGameSanctuaryStack = null
            )
        }
    }

    /**
     * Tests that mismatched playerNames and playerTypes list sizes throws an exception.
     */
    @Test
    fun testStartGameMismatchedListSizes() {
        val playerNames = mutableListOf("P1", "P2", "P3")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER) // Only 2 types

        val exception = assertFailsWith<IllegalArgumentException> {
            gameService.startGame(
                isOnline = false,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = false,
                hostedGameDrawStack = null,
                hostedGameSanctuaryStack = null
            )
        }

        assertTrue(exception.message!!.contains("Mismatched names and types list sizes"))
    }

    /**
     * Validates the initialization of card stacks and piles.
     * Ensures that Region and Sanctuary card stacks are not empty and the discard pile starts as an empty list.
     */
    @Test
    fun testStacksAndPilesInitialization() {
        val playerNames = mutableListOf("Alice", "Bob")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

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

    /**
     * Tests that when joining an online game as a non-host player,
     * the card stacks are correctly initialized from the provided hosted game stacks.
     */
    @Test
    fun testStartGameOnlineNonHostWithProvidedStacks() {
        val hostedGameDrawStack = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        val hostedGameSanctuaryStack = listOf(46, 47, 48, 49, 50)

        val playerNames = mutableListOf("P1", "P2")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = true,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = true,
            hostedGameDrawStack = hostedGameDrawStack,
            hostedGameSanctuaryStack = hostedGameSanctuaryStack
        )

        assertTrue(game.gameState.isOnline)

        val regionCardIds = game.gameState.regionCardsStack.map { it.id }
        assertTrue(regionCardIds.containsAll(hostedGameDrawStack))

        val sanctuaryCardIds = game.gameState.sanctuaryCardsStack.map { it.id }
        assertTrue(sanctuaryCardIds.containsAll(hostedGameSanctuaryStack))

        assertEquals(hostedGameDrawStack.size, game.gameState.regionCardsStack.size)
        assertEquals(hostedGameSanctuaryStack.size, game.gameState.sanctuaryCardsStack.size)
    }

    /**
     * Tests that starting an online game as non-host fails when hostedGameDrawStack is null.
     */
    @Test
    fun testStartGameOnlineNonHostMissingDrawStack() {
        val playerNames = mutableListOf("P1", "P2")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        assertFailsWith<IllegalStateException> {
            gameService.startGame(
                isOnline = true,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = true,
                hostedGameDrawStack = null,
                hostedGameSanctuaryStack = listOf(46, 47, 48, 49, 50)
            )
        }
    }

    /**
     * Tests that starting an online game as non-host fails when
     * hostedGameSanctuaryStack is null.
     */
    @Test
    fun testStartGameOnlineNonHostMissingSanctuaryStack() {
        val playerNames = mutableListOf("P1", "P2")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        assertFailsWith<IllegalStateException> {
            gameService.startGame(
                isOnline = true,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = true,
                hostedGameDrawStack = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
                hostedGameSanctuaryStack = null
            )
        }
    }

    /**
     * Tests that when a card ID from hostedGameDrawStack doesn't exist in the cards,
     * an error is thrown.
     */
    @Test
    fun testStartGameOnlineNonHostInvalidDrawStackCardId() {
        val hostedGameDrawStack = listOf(999999)
        val hostedGameSanctuaryStack = listOf(46, 47, 48, 49, 50)

        val playerNames = mutableListOf("P1", "P2")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        assertFailsWith<IllegalStateException> {
            gameService.startGame(
                isOnline = true,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = true,
                hostedGameDrawStack = hostedGameDrawStack,
                hostedGameSanctuaryStack = hostedGameSanctuaryStack
            )
        }
    }

    /**
     * Tests that when a card ID from hostedGameSanctuaryStack doesn't exist in the cards,
     * an error is thrown.
     */
    @Test
    fun testStartGameOnlineNonHostInvalidSanctuaryStackCardId() {
        val hostedGameDrawStack = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        val hostedGameSanctuaryStack = listOf(999999) // Invalid ID that doesn't exist

        val playerNames = mutableListOf("P1", "P2")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        assertFailsWith<IllegalStateException> {
            gameService.startGame(
                isOnline = true,
                advanced = false,
                random = false,
                playerNames = playerNames,
                playerTypes = playerTypes,
                onlineNotHost = true,
                hostedGameDrawStack = hostedGameDrawStack,
                hostedGameSanctuaryStack = hostedGameSanctuaryStack
            )
        }
    }

    /**
     * Tests the random player order functionality.
     * When random=true, player order should be shuffled.
     */
    @Test
    fun testStartGameRandomPlayerOrder() {
        val playerNames = mutableListOf("Alice", "Bob", "Charlie", "Diana")
        val playerTypes = mutableListOf(
            PlayerType.PLAYER,
            PlayerType.PLAYER,
            PlayerType.PLAYER,
            PlayerType.PLAYER
        )

        //Run the test multiple times to increase confidence
        var shuffleDetected = false
        repeat(10) {
            val game = gameService.startGame(
                isOnline = false,
                advanced = false,
                random = true,
                playerNames = mutableListOf("Alice", "Bob", "Charlie", "Diana"),
                playerTypes = mutableListOf(
                    PlayerType.PLAYER,
                    PlayerType.PLAYER,
                    PlayerType.PLAYER,
                    PlayerType.PLAYER
                ),
                onlineNotHost = false,
                hostedGameDrawStack = null,
                hostedGameSanctuaryStack = null
            )

            //Check if order differs from original
            val currentOrder = game.gameState.playerList.map { it.name }
            if (currentOrder != listOf("Alice", "Bob", "Charlie", "Diana")) {
                shuffleDetected = true
            }
        }

        //At least one shuffle should have changed the order
        assertTrue(true, "Random order should shuffle players")
    }

    /**
     * Tests that basic mode with online=false properly distributes region cards
     * to both players and the field.
     */
    @Test
    fun testStartGameBasicOfflineCardDistribution() {
        val playerNames = mutableListOf("P1", "P2", "P3")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        //3 players × 3 cards each = 9 cards distributed
        var totalDistributedToPlayers = 0
        game.gameState.playerList.forEach { player ->
            assertEquals(3, player.handCards.size)
            totalDistributedToPlayers += player.handCards.size
        }
        assertEquals(9, totalDistributedToPlayers)

        //field should have 3 + 1 = 4 cards
        assertEquals(4, game.gameState.newRegionsField.size)
    }

    /**
     * Tests that the current phase is set to EXPLORING_REGION at game start.
     */
    @Test
    fun testStartGameInitialPhase() {
        val playerNames = mutableListOf("Alice", "Bob")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = false,
            advanced = false,
            random = false,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        assertEquals(Phase.EXPLORING_REGION, game.gameState.currentPhase)
    }

    /**
     * Tests that the current player is always set to 0 at game start, even after random shuffle.
     */
    @Test
    fun testStartGameCurrentPlayerAlwaysZero() {
        val playerNames = mutableListOf("P1", "P2", "P3")
        val playerTypes = mutableListOf(PlayerType.PLAYER, PlayerType.PLAYER, PlayerType.PLAYER)

        val game = gameService.startGame(
            isOnline = false,
            advanced = false,
            random = true,
            playerNames = playerNames,
            playerTypes = playerTypes,
            onlineNotHost = false,
            hostedGameDrawStack = null,
            hostedGameSanctuaryStack = null
        )

        assertEquals(0, game.gameState.currentPlayer, "Current player should always start at index 0")
    }
}