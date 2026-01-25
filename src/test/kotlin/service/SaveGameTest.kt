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
        if (!testDir.exists()) {
            testDir.mkdirs()
        }
    }


    /**
     * Verifies that [IllegalStateException] is thrown when attempting to save
     * while no game is active.
     */
    @Test
    fun testSaveGameNoActiveGame() {
        rootService.currentGame = null
        assertFailsWith<IllegalStateException> {
            gameService.saveGame("test_fail")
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

        val fileName = "test_game"
        gameService.saveGame(fileName)

        val savedFile = File(resourcePath, "$fileName.json")

        assertTrue(savedFile.exists(), "The save file should be physically created.")
        assertTrue(savedFile.length() > 0, "The save file content should not be empty.")

        // Clean up to keep the resources folder clean for other tests
        savedFile.delete()
    }

    /**
     * Verifies that the [GameService.saveGame] method correctly implements its current
     * logic of clearing the save directory before creating a new file.
     */
    @Test
    fun testSaveGameDeletesExistingFiles() {
        rootService.currentGame = Faraway(GameState(0, 1, false, 1, false, false))

        //Create 3 dummy files
        val file1 = File(resourcePath, "old_1.json").apply { writeText("{}") }
        val file2 = File(resourcePath, "old_2.json").apply { writeText("{}") }

        //Save a new game
        gameService.saveGame("new_save")

        assertFalse(file1.exists(), "Old file 1 should have been deleted by the service.")
        assertFalse(file2.exists(), "Old file 2 should have been deleted by the service.")
        assertTrue(File(resourcePath, "new_save.json").exists(), "Only the new file should exist.")
    }
}