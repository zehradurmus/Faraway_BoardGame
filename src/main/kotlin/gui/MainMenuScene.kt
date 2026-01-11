package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

class MainMenuScene(
    private val rootService: RootService,
    private val onHotSeatSelected: (advanced: Boolean) -> Unit,
    private val onOnlineSelected: (advanced: Boolean) -> Unit,
    private val onLoadGame: () -> Unit,
    private val onQuit: () -> Unit
) : MenuScene(950, 700), Refreshable {

    private val sceneW = 950
    private val centerX get() = sceneW / 2

    private var advanced = false
    private var isOnline = false

    private val titleLabel = Label(
        width = sceneW,
        height = 70,
        posX = 0,
        posY = 80,
        text = "FARAWAY",
        font = Font(size = 40, color = Color.WHITE)
    ).apply {
        visual = ColorVisual(0, 0, 0, 150)
    }

    private val modeButton = Button(
        width = 260,
        height = 60,
        posX = centerX - 130,
        posY = 220,
        text = "Mode: Hot-Seat"
    ).apply {
        visual = ColorVisual(200, 200, 200, 230)
        font = Font(size = 20, color = Color.BLACK)
        onMouseClicked = {
            isOnline = !isOnline
            text = "Mode: ${if (isOnline) "BGW-Net" else "Hot-Seat"}"
        }
    }

    private val advancedButton = Button(
        width = 260,
        height = 60,
        posX = centerX - 130,
        posY = 300,
        text = "Advanced Rules"
    ).apply {
        font = Font(size = 20, color = Color.DARK_GRAY)
        onMouseClicked = {
            advanced = !advanced
            updateAdvancedVisual()
        }
    }

    private fun updateAdvancedVisual() {
        if (advanced) {
            advancedButton.visual = ColorVisual(240, 240, 200, 255) // hell
            advancedButton.font = Font(size = 20, color = Color.BLACK)
        } else {
            advancedButton.visual = ColorVisual(140, 140, 140, 200) // grau
            advancedButton.font = Font(size = 20, color = Color.DARK_GRAY)
        }
    }

    val continueButton = Button(
        width = 220,
        height = 60,
        posX = centerX - 110,
        posY = 400,
        text = "Continue"
    ).apply {
        visual = ColorVisual(80, 200, 120, 230)
        font = Font(size = 20, color = Color.WHITE)
        onMouseClicked = {
            if (isOnline) {
                onOnlineSelected(advanced)
            } else {
                onHotSeatSelected(advanced)
            }
        }
    }

    val loadGameButton = Button(
        width = 200,
        height = 50,
        posX = sceneW - 250,
        posY = 600,
        text = "Load Game"
    ).apply {
        visual = ColorVisual(80, 160, 220, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = { onLoadGame() }
    }

    val quitButton = Button(
        width = 140,
        height = 50,
        posX = 40,
        posY = 600,
        text = "Quit"
    ).apply {
        visual = ColorVisual(221, 80, 80, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = { onQuit() }
    }

    init {
        background = ImageVisual("MainMenuBackground.png")
        addComponents(
            titleLabel,
            modeButton,
            advancedButton,
            continueButton,
            loadGameButton,
            quitButton
        )
        updateAdvancedVisual()
    }
}
