package gui

import service.Refreshable
import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/** Scene shown to a client after joining a room while waiting for the host to start the game. */
class WaitingForHostScene(
    private val roomCode: String,
    private val onLeaveToMain: () -> Unit
) : MenuScene(1200, 800), Refreshable {

    private val sceneW = 1200
    private val centerX get() = sceneW / 2

    private val titleLabel = Label(
        width = sceneW,
        height = 60,
        posX = 0,
        posY = 80,
        text = "ONLINE – JOINED ROOM",
        font = Font(size = 30, color = Color.WHITE)
    ).apply {
        visual = ColorVisual(0, 0, 0, 160)
    }

    private val roomCodeLabel = Label(
        width = 420,
        height = 40,
        posX = centerX - 210,
        posY = 190,
        text = "Room Code: $roomCode",
        font = Font(size = 22, color = Color(40, 40, 40))
    ).apply {
        visual = ColorVisual(255, 255, 255, 220)
    }

    private val waitingLabel = Label(
        width = 440,
        height = 60,
        posX = centerX - 220,
        posY = 260,
        text = "WAITING FOR HOST",
        font = Font(size = 24, color = Color(30, 15, 10))
    ).apply {
        visual = ColorVisual(230, 120, 40)
    }

    private val exitButton = Button(
        width = 180,
        height = 44,
        posX = sceneW - 220,
        posY = 630,
        text = "EXIT"
    ).apply {
        visual = ColorVisual(200, 200, 200)
        font = Font(size = 18, color = Color.BLACK)
        onMouseClicked = { onLeaveToMain() }
    }

    init {
        background = ImageVisual("MainMenuBackground.png")
        addComponents(
            titleLabel,
            roomCodeLabel,
            waitingLabel,
            exitButton
        )
    }
}
