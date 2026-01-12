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
 * [HostScene] used for configuring and entering an online game using the BGW-Net networking module.
 *
 * This scene allows a player to either create a new online room (host mode) or join an existing room
 * by entering a room code. The scene itself does not perform networking logic but delegates the actions
 * through provided callback functions. Upon room creation or successful join, control is forwarded
 * to the [LobbyScene].
 *
 * Features:
 * - Displays whether the game runs in advanced mode.
 * - Allows the user to enter a room code and join as client.
 * - Allows the user to create a new room as host.
 * - Returns to the main menu via a back action (no room created/joined).
 *
 * According to project requirements:
 * - Online mode corresponds to the BGW-Net mode of the game.
 * - Advanced mode configuration is decided at game start and forwarded to subsequent scenes.
 * - Random start order configuration does not occur here, but later in the lobby or hot-seat flow.
 * - Mixed game modes are not supported: networking games remain pure online sessions.
 *
 * @param rootService Provides access to game service logic and refresh events.
 * @param advanced Whether the game is started using the advanced variant (5-hand-card rule).
 * @param onBackToMain Callback invoked when returning to the main menu without joining/creating a room.
 * @param onCreatedRoom Callback invoked when the user creates a room; arguments deliver the generated room code and the advanced flag.
 * @param onJoinedRoom Callback invoked when a user joins an existing room; arguments deliver the entered room code and the advanced flag.
 */

class HostScene(
    private val rootService: RootService,
    private val advanced: Boolean,
    private val onBackToMain: () -> Unit,
    private val onCreatedRoom: (roomCode: String, advanced: Boolean) -> Unit,
    private val onJoinedRoom: (roomCode: String, advanced: Boolean) -> Unit
) : MenuScene(950, 700), Refreshable {

    private val sceneW = 950
    private val centerX get() = sceneW / 2

    private val titleLabel = Label(
        width = sceneW,
        height = 60,
        posX = 0,
        posY = 80,
        text = "BGW-NET-MODE",
        font = Font(size = 32, color = Color.WHITE)
    ).apply {
        visual = ColorVisual(180, 90, 40, 230)
    }

    private val infoLabel = Label(
        width = sceneW,
        height = 30,
        posX = 0,
        posY = 150,
        text = "Advanced: ${if (advanced) "ON" else "OFF"}",
        font = Font(size = 18, color = Color.WHITE)
    )

    private val codeLabel = Label(
        width = 300,
        height = 30,
        posX = centerX - 150,
        posY = 210,
        text = "Enter Room Code:",
        font = Font(size = 20, color = Color.BLACK)
    ).apply {
        visual = ColorVisual(255, 255, 255, 220)
    }

    val codeInput = TextField(
        width = 300,
        height = 40,
        posX = centerX - 150,
        posY = 245,
        text = ""
    ).apply {
        font = Font(size = 20)
        visual = ColorVisual(255, 255, 255, 230)
    }

    val joinButton = Button(
        width = 220,
        height = 50,
        posX = centerX - 110,
        posY = 305,
        text = "Join Room"
    ).apply {
        visual = ColorVisual(80, 200, 120, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = {
            val code = codeInput.text.trim()
            if (code.isNotEmpty()) {
                // später: rootService.networkService.joinRoom(...)
                onJoinedRoom(code, advanced)
            }
        }
    }

    val createButton = Button(
        width = 260,
        height = 55,
        posX = centerX - 130,
        posY = 380,
        text = "Create New Room"
    ).apply {
        visual = ColorVisual(255, 215, 0, 230)
        font = Font(size = 18, color = Color.BLACK)
        onMouseClicked = {
            // später: echten Code vom NetworkService holen
            val roomCode = "XXXX-XXXX"
            onCreatedRoom(roomCode, advanced)
        }
    }

    val backButton = Button(
        width = 140,
        height = 50,
        posX = 40,
        posY = 600,
        text = "Back"
    ).apply {
        visual = ColorVisual(120, 120, 120, 230)
        font = Font(size = 18, color = Color.WHITE)
        onMouseClicked = { onBackToMain() }
    }

    init {
        background = ImageVisual("MainMenuBackground.png")
        addComponents(
            titleLabel,
            infoLabel,
            codeLabel,
            codeInput,
            joinButton,
            createButton,
            backButton
        )
    }
}
