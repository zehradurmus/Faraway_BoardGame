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

/**
 * [MainMenuScene] is used  for:
 * selecting how the game should be played and which rule variant should be used.
 *
 * From this scene the user may:
 * start a new Hot-Seat game,
 * start a new online game using BGW-Net,
 * load a previously saved local game,
 * toggle advanced mode,
 * quit the application.
 *
 * According to project requirements:
 * The game supports two distinct modes that must not be mixed: Hot-Seat and Online.
 * The advanced rule variant must be selectable at game start.
 * Saved games and undo/redo are only available for local play (Hot-Seat).
 * Network games must disable saving and undo/redo.
 *
 * This scene does not perform networking or start the game directly; it delegates
 * control through callback functions to the corresponding scenes.
 *
 * @param rootService Access to services, including game creation and loading.
 * @param onHotSeatSelected Callback executed when Hot-Seat mode is chosen.
 * @param onOnlineSelected Callback executed when Online mode is chosen.
 * @param onLoadGame Callback executed when the user attempts to load a previous game.
 * @param onQuit Callback executed when the user quits the application.
 */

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

//    private val titleLabel = Label(
//        width = sceneW,
//        height = 70,
//        posX = 0,
//        posY = 80,
//        text = "FARAWAY",
//        font = Font(size = 40, color = Color.WHITE)
//    ).apply {
//        visual = ColorVisual(0, 0, 0, 150)
//    }

    private val modeButton = Button(
        width = 260,
        height = 60,
        posX = 80,
        posY = 260,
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
        posX = sceneW - 260 - 80,
        posY = 260,
        text = "Advanced: OFF"
    ).apply {
        visual = ColorVisual(200, 200, 200, 230)
        font = Font(size = 20, color = Color.BLACK)
        onMouseClicked = {
            advanced = !advanced
            text = "Advanced: ${if (advanced) "ON" else "OFF"}"
            updateAdvancedVisual()
        }
    }

    private fun updateAdvancedVisual() {
        if (advanced) {
            advancedButton.visual = ColorVisual(240, 240, 200, 255)
            advancedButton.font = Font(size = 20, color = Color.BLACK)
        } else {
            advancedButton.visual = ColorVisual(140, 140, 140, 200)
            advancedButton.font = Font(size = 20, color = Color.DARK_GRAY)
        }
    }

    val continueButton = Button(
        width = 220,
        height = 60,
        posX = centerX - 110,     // mittig
        posY = 360,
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
//            titleLabel,
            modeButton,
            advancedButton,
            continueButton,
            loadGameButton,
            quitButton
        )
        updateAdvancedVisual()
    }
}
