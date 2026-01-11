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
    private val resourcePath = "src/main/resources"

    @BeforeEach
    fun setUp() {
        rootService = RootService()
        gameService = GameService(rootService)
        // Ensure the directory exists for testing
        File(resourcePath).mkdirs()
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
}