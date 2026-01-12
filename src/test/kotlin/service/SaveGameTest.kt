package service

import entity.*
import java.io.File
import kotlin.test.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Tests for the [GameService.saveGame] functionality.
 */
class SaveGameTest {

    private lateinit var rootService: RootService
    private lateinit var gameService: GameService
    private val resourcePath = "src/main/resources/saves"

    /**
     * Initializes the service and cleans the save directory before each test.
     */
    @BeforeEach
    fun setUp() {
        rootService = RootService()
        gameService = GameService(rootService)

        val testDir = File(resourcePath)
        if (testDir.exists()) {
            testDir.deleteRecursively() // Clear old saves to prevent limit errors.
        }
        testDir.mkdirs()
    }


    /**
     * Verifies that [IllegalStateException] is thrown when attempting to save
     * while no game is active.
     */
    @Test
    fun testSaveGameNoActiveGame() {
        rootService.currentGame = null
        assertFailsWith<IllegalStateException> {
            gameService.saveGame("test_save_fail.json")
        }
    }

    /**
     * Verifies that a game is successfully saved to a JSON file and the file is not empty.
     */
    @Test
    fun testSaveGameSuccess() {
        val gameState = GameState(0, 1, false, 1, false, false)
        val game = Faraway(gameState)
        rootService.currentGame = game

        val fileName = "test_game_success.json"
        gameService.saveGame(fileName)

        val savedFile = File(resourcePath, fileName)

        assertTrue(savedFile.exists(), "The save file should be physically created.")
        assertTrue(savedFile.length() > 0, "The save file content should not be empty.")

        // Clean up to keep the resources folder clean for other tests
        savedFile.delete()
    }

    /**
     * Verifies that an [IllegalArgumentException] is thrown when exceeding the 5-file limit.
     */
    @Test
    fun testSaveGameLimitReached() {
        rootService.currentGame = Faraway(GameState(0, 1, false, 1, false, false))

        // Create 5 dummy files
        for (i in 1..5) {
            File(resourcePath, "save_$i.json").writeText("{}")
        }

        // Attempting to create the 6th file should fail
        assertFailsWith<IllegalArgumentException> {
            gameService.saveGame("save_6.json")
        }
    }
}