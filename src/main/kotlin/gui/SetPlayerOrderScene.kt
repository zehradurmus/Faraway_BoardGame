package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * Szene: Spieler-Namen festlegen und Reihenfolge bestimmen (Hot-Seat).
 * - 2–6 Spieler
 * - Reihenfolge per ↑ / ↓ Buttons
 */
class SetPlayerOrderScene(
    private val rootService: RootService,
    private val advanced: Boolean,
    private val onBackToMain: () -> Unit
) : MenuScene(950, 700), Refreshable {

    private val sceneW = 950
    private val centerX get() = sceneW / 2
    private val maxPlayers = 6

    private data class PlayerRow(
        val field: TextField,
        val upButton: Button,
        val downButton: Button
    )

    private val playerRows = mutableListOf<PlayerRow>()

    private val titleLabel = Label(
        width = sceneW,
        height = 60,
        posX = 0,
        posY = 80,
        text = "Set Players & Order",
        font = Font(size = 30, color = Color.WHITE)
    ).apply {
        visual = ColorVisual(0, 0, 0, 160)
    }

    private val infoLabel = Label(
        width = sceneW,
        height = 30,
        posX = 0,
        posY = 150,
        text = "2–6 Spieler • Reihenfolge über ↑ / ↓ ändern • Advanced: ${if (advanced) "ON" else "OFF"}",
        font = Font(size = 18, color = Color.WHITE)
    )

    /** Buttons, die in updateButtonsState() benutzt werden → müssen VOR init existieren */
    private val addPlayerButton = Button(
        width = 150,
        height = 40,
        posX = centerX - 240,
        posY = 480,
        text = "+ Player"
    ).apply {
        visual = ColorVisual(220, 220, 220, 230)
        font = Font(size = 18, color = Color.BLACK)
        // onMouseClicked wird im init-Block gesetzt, wenn playerRows existiert
    }

    private val removePlayerButton = Button(
        width = 150,
        height = 40,
        posX = centerX + 90,
        posY = 480,
        text = "- Player"
    ).apply {
        visual = ColorVisual(220, 220, 220, 230)
        font = Font(size = 18, color = Color.BLACK)
    }

    private val startButton = Button(
        width = 220,
        height = 50,
        posX = sceneW - 260,
        posY = 600,
        text = "Start Game"
    ).apply {
        visual = ColorVisual(80, 200, 120, 230)
        font = Font(size = 20, color = Color.WHITE)
        isDisabled = true
        onMouseClicked = {
            val names = playerRows
                .map { it.field.text.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()

            rootService.gameService.startGame(
                isOnline = false,
                advanced = advanced,
                random = false,
                playerNames = names
            )
        }
    }

    private val backButton = Button(
        width = 150,
        height = 45,
        posX = sceneW - 260,
        posY = 540,
        text = "Back"
    ).apply {
        visual = ColorVisual(120, 120, 120, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = { onBackToMain() }
    }

    /** Hilfsfunktion für eine neue Player-Zeile (ohne Positionierung) */
    private fun createRow(defaultName: String): PlayerRow {
        val field = TextField(
            width = 380,
            height = 35,
            posX = 0,
            posY = 0,
            text = defaultName
        ).apply {
            font = Font(size = 18)
            visual = ColorVisual(255, 255, 255, 230)
        }

        val upButton = Button(
            width = 40,
            height = 35,
            posX = 0,
            posY = 0,
            text = "↑"
        ).apply {
            font = Font(size = 20, color = Color.WHITE)
            visual = ColorVisual(100, 100, 220, 230)
        }

        val downButton = Button(
            width = 40,
            height = 35,
            posX = 0,
            posY = 0,
            text = "↓"
        ).apply {
            font = Font(size = 20, color = Color.WHITE)
            visual = ColorVisual(100, 100, 220, 230)
        }

        val row = PlayerRow(field, upButton, downButton)

        upButton.onMouseClicked = { moveRowUp(row) }
        downButton.onMouseClicked = { moveRowDown(row) }

        // Komponenten zur Scene hinzufügen
        addComponents(field, upButton, downButton)

        return row
    }

    private fun moveRowUp(row: PlayerRow) {
        val index = playerRows.indexOf(row)
        if (index > 0) {
            playerRows[index] = playerRows[index - 1]
            playerRows[index - 1] = row
            layoutRows()
        }
    }

    private fun moveRowDown(row: PlayerRow) {
        val index = playerRows.indexOf(row)
        if (index >= 0 && index < playerRows.size - 1) {
            playerRows[index] = playerRows[index + 1]
            playerRows[index + 1] = row
            layoutRows()
        }
    }

    /** Positioniert die Zeilen-UI entsprechend der Reihenfolge in playerRows */
    private fun layoutRows() {
        var y = 210
        val step = 45

        for (row in playerRows) {
            row.field.posX = centerX - 220.0
            row.field.posY = y.toDouble()
            row.upButton.posX = centerX + 180.0
            row.upButton.posY = y.toDouble()
            row.downButton.posX = centerX + 230.0
            row.downButton.posY = y.toDouble()
            y += step
        }

        updateButtonsState()
    }

    private fun updateButtonsState() {
        val nonEmptyNames = playerRows
            .map { it.field.text.trim() }
            .filter { it.isNotEmpty() }

        startButton.isDisabled = nonEmptyNames.size !in 2..6
        addPlayerButton.isDisabled = playerRows.size >= maxPlayers
        removePlayerButton.isDisabled = playerRows.size <= 2
    }

    init {
        background = ImageVisual("MainMenuBackground.png")

        // statische Komponenten zuerst hinzufügen
        addComponents(
            titleLabel,
            infoLabel,
            addPlayerButton,
            removePlayerButton,
            startButton,
            backButton
        )

        // Verhalten der Add/Remove Buttons, jetzt wo playerRows existiert
        addPlayerButton.onMouseClicked = {
            if (playerRows.size < maxPlayers) {
                val newRow = createRow("Player ${playerRows.size + 1}")
                playerRows += newRow
                layoutRows()
            }
        }

        removePlayerButton.onMouseClicked = {
            if (playerRows.size > 2) {
                val last = playerRows.removeLast()
                removeComponents(last.field, last.upButton, last.downButton)
                layoutRows()
            }
        }

        // Zwei Standard-Spieler
        playerRows += createRow("Player 1")
        playerRows += createRow("Player 2")
        layoutRows()  // ruft updateButtonsState auf, aber jetzt sind die Buttons sicher initialisiert
    }
}
