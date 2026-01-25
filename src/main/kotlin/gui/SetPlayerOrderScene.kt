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

class SetPlayerOrderScene(
    private val rootService: RootService,
    private val onBackToMain: () -> Unit
) : MenuScene(1200, 800), Refreshable {

    private val sceneW = 1200
    private val centerX get() = sceneW / 2
    private val maxPlayers = 6

    private var advanced: Boolean = false

    private var hardBots: Boolean = false

    private data class PlayerRow(
        val typeButton: Button,
        val field: TextField,
        val upButton: Button,
        val downButton: Button,
        val isBot: () -> Boolean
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
        text = "2–6 players • reorder via ↑ / ↓",
        font = Font(size = 18, color = Color.WHITE)
    )

    /** Start-Button: mittig etwas weiter unten. */
    private val startButton = Button(
        width = 200,
        height = 48,
        posX = centerX - 100,
        posY = 520.0,
        text = "Start"
    ).apply {
        visual = ColorVisual(230, 120, 40)
        font = Font(size = 20, color = Color(30, 15, 10))
        isDisabled = true
        onMouseClicked = {
            val names = playerRows
                .map { it.field.text.trim() }
                .filter { it.isNotEmpty() }.toMutableList()

            rootService.gameService.startGame(
                isOnline = false,
                advanced = advanced,
                random = false,
                playerNames = names,
                onlineNotHost = false,
                hostedGameDrawStack = null,
                hostedGameSanctuaryStack = null
            )
        }
    }

    private val advancedButton = Button(
        width = 150,
        height = 40,
        posX = centerX + 120,
        posY = 524.0,
        text = "Advanced: OFF"
    ).apply {
        visual = ColorVisual(240, 240, 240)
        font = Font(size = 16, color = Color(40, 40, 40))
        onMouseClicked = {
            advanced = !advanced
            updateAdvancedVisual()
        }
    }

    private fun updateAdvancedVisual() {
        advancedButton.text = "Advanced: " + if (advanced) "ON" else "OFF"
        advancedButton.visual = if (advanced) {
            ColorVisual(150, 90, 200)
        } else {
            ColorVisual(240, 240, 240)
        }
    }

    private val hardBotsButton = Button(
        width = 150,
        height = 40,
        posX = centerX - 270,
        posY = 524.0,
        text = "hard Bots: OFF"
    ).apply {
        visual = ColorVisual(240, 240, 240)
        font = Font(size = 16, color = Color(40, 40, 40))
        onMouseClicked = {
             hardBots = !hardBots
            updateHardBotsVisual()
        }
    }

    private fun updateHardBotsVisual() {
        hardBotsButton.text = "hard Bots: " + if (hardBots) "ON" else "OFF"
        hardBotsButton.visual = if (hardBots) {
            ColorVisual(150, 90, 200)
        } else {
            ColorVisual(240, 240, 240)
        }
    }

    private val addPlayerButton = Button(
        width = 150,
        height = 40,
        posX = centerX - 260,
        posY = 470.0,
        text = "+ Player"
    ).apply {
        visual = ColorVisual(220, 220, 220, 230)
        font = Font(size = 18, color = Color.BLACK)
    }

    private val removePlayerButton = Button(
        width = 150,
        height = 40,
        posX = centerX + 110,
        posY = 470.0,
        text = "- Player"
    ).apply {
        visual = ColorVisual(220, 220, 220, 230)
        font = Font(size = 18, color = Color.BLACK)
    }

    private val randomizeButton = Button(
        width = 220,
        height = 40,
        posX = centerX - 110,
        posY = 470.0,
        text = "Randomize Order"
    ).apply {
        visual = ColorVisual(200, 200, 255, 220)
        font = Font(size = 18, color = Color.BLACK)
        onMouseClicked = {
            shufflePlayers()
        }
    }

    private fun shufflePlayers() {
        playerRows.shuffle()
        layoutRows()
    }

    private val backButton = Button(
        width = 150,
        height = 45,
        posX = sceneW - 260,
        posY = 630.0,
        text = "Back"
    ).apply {
        visual = ColorVisual(120, 120, 120, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = { onBackToMain() }
    }

    private fun createRow(defaultName: String): PlayerRow {
        // standard: human
        var isBot = false
        val typeButton = Button(
            width = 100,
            height = 35,
            posX = 0,
            posY = 0,
            text = "👤Human",
            font = Font(size = 18, color = Color.WHITE),
            visual = ColorVisual(50, 150, 50)
        ).apply {
            onMouseClicked = {
                isBot = !isBot

                if (isBot) {
                    text = "🤖Bot"
                    visual = ColorVisual(100, 100, 100)
                } else {
                    text = "👤Human"
                    visual = ColorVisual(50, 150, 50)
                }
            }
        }

        val field = TextField(
            width = 380,
            height = 35,
            posX = 0,
            posY = 0,
            text = defaultName
        ).apply {
            font = Font(size = 18)
            visual = ColorVisual(255, 255, 255, 230)
            this.onKeyPressed = { updateButtonsState() }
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

        val row = PlayerRow(typeButton, field, upButton, downButton, isBot = { isBot })

        upButton.onMouseClicked = { moveRowUp(row) }
        downButton.onMouseClicked = { moveRowDown(row) }

        addComponents(typeButton, field, upButton, downButton)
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

    private fun layoutRows() {
        var y = 220
        val step = 45

        for (row in playerRows) {
            row.typeButton.posX = centerX - 220.0 - 100.0 - 10.0
            row.typeButton.posY = y.toDouble()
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

        addComponents(
            titleLabel,
            infoLabel,
            addPlayerButton,
            removePlayerButton,
            randomizeButton,
            startButton,
            advancedButton,
            backButton,
            hardBotsButton
        )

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

        playerRows += createRow("Player 1")
        playerRows += createRow("Player 2")
        layoutRows()
        updateAdvancedVisual()
    }
}
