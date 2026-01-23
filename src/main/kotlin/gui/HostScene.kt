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


class HostScene(
    private val rootService: RootService,
    private val onBackToMain: () -> Unit,
    private val onJoinGame: (playerName: String, sessionId: String) -> Unit
) : MenuScene(1280, 720), Refreshable {

    private val sceneW = 1280
    private val centerX get() = sceneW / 2

    private val buttonWidth = 440
    private val buttonHeight = 54
    private val firstRowY = 390
    private val spacingY = 62

    private fun createOrangeLabel(text: String, indexFromTop: Int) =
        Label(
            width = buttonWidth,
            height = buttonHeight,
            posX = centerX - buttonWidth / 2,
            posY = (firstRowY + indexFromTop * spacingY).toDouble(),
            text = text
        ).apply {
            visual = ColorVisual(230, 120, 40)
            font = Font(size = 22, color = Color(30, 15, 10))
        }

    private fun createOverlayTextField(indexFromTop: Int) =
        TextField(
            width = buttonWidth - 40,
            height = buttonHeight - 18,
            posX = centerX - buttonWidth / 2 + 20,
            posY = (firstRowY + indexFromTop * spacingY + 9).toDouble(),
            text = ""
        ).apply {
            font = Font(size = 20)
            visual = ColorVisual(255, 255, 255, 230)
        }

    private val nameLabel = createOrangeLabel("NAME", 0)
    private val nameField = createOverlayTextField(0)

    private val sessionLabel = createOrangeLabel("SESSION ID", 1)
    private val sessionField = createOverlayTextField(1)

    private val joinButton = Button(
        width = buttonWidth,
        height = buttonHeight,
        posX = centerX - buttonWidth / 2,
        posY = (firstRowY + 2 * spacingY).toDouble(),
        text = "JOIN GAME"
    ).apply {
        visual = ColorVisual(230, 120, 40)
        font = Font(size = 22, color = Color(30, 15, 10))
        onMouseClicked = {
            val name = nameField.text.trim()
            val session = sessionField.text.trim()
            if (name.isNotEmpty() && session.isNotEmpty()) {
                onJoinGame(name, session)
            }
        }
    }

    private val exitButton = Button(
        width = buttonWidth,
        height = buttonHeight,
        posX = centerX - buttonWidth / 2,
        posY = (firstRowY + 3 * spacingY).toDouble(),
        text = "EXIT"
    ).apply {
        visual = ColorVisual(230, 120, 40)
        font = Font(size = 22, color = Color(30, 15, 10))
        onMouseClicked = { onBackToMain() }
    }

    init {
        background = ImageVisual("MainMenuBackground.png")

        addComponents(
            nameLabel,
            sessionLabel,
            nameField,
            sessionField,
            joinButton,
            exitButton
        )
    }
}
