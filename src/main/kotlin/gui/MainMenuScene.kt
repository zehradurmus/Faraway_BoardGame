package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.MenuScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * The main menu scene of the game.
 *
 * @constructor Creates a new Main Menu Scene with the specified rootService.
 *
 * @param rootService The [RootService] that manages the game state.
 */

class MainMenuScene(
    //private val rootService: RootService,
    private val onLocal: () -> Unit,
    private val onHost: () -> Unit,
    private val onLoadGame: () -> Unit,
    private val onExit: () -> Unit
) : MenuScene(1200, 800), Refreshable {


    private val sceneW = 1200
    private val centerX get() = sceneW / 2

    private val buttonWidth = 440
    private val buttonHeight = 54
    private val firstButtonY = 220
    private val spacingY = 62



    private val localButton = createMenuButton("LOCAL", 0) { onLocal() }
    private val hostButton  = createMenuButton("ONLINE", 1) { onHost() }
    private val loadButton  = createMenuButton("LOAD", 2) { onLoadGame() }
    private val exitButton  = createMenuButton("EXIT", 3) { onExit() }

    init {
        background = ImageVisual("MainMenuBackground.png")

        addComponents(
            localButton,
            hostButton,
            loadButton,
            exitButton
        )
    }
    private fun createMenuButton(
        caption: String,
        indexFromTop: Int,
        onClick: () -> Unit
    ) = Button(
        width = buttonWidth,
        height = buttonHeight,
        posX = centerX - buttonWidth / 2,
        posY = (firstButtonY + indexFromTop * spacingY).toDouble(),
        text = caption
    ).apply {
        visual = ColorVisual(230, 120, 40, 200)
        font = Font(size = 22, color = Color(30, 15, 10))
        onMouseClicked = { onClick() }
    }
}
