package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.Alignment
/** Scene that displays the winner after game end and provides a button to open the result table. */
class WinnerScene(
    private val rootService: RootService,
    private val onShowResults: () -> Unit
) : BoardGameScene(1920, 1080), Refreshable {

    /** Winner headline */
    private val winnerTitle = Label(
        posX = 660,
        posY = 200,
        width = 600,
        height = 100,
        text = "WINNER",
        alignment = Alignment.CENTER
    ).apply {
        font = Font(
            size = 60,
            fontWeight = Font.FontWeight.BOLD,
            color = Color.BLACK
        )
        visual = ColorVisual(230, 230, 230)
    }

    /** Winner name */
    private val winnerNameLabel = Label(
        posX = 660,
        posY = 330,
        width = 600,
        height = 120,
        text = "",
        alignment = Alignment.CENTER
    ).apply {
        font = Font(
            size = 48,
            fontWeight = Font.FontWeight.BOLD,
            color = Color.BLACK
        )
        visual = ColorVisual(255, 215, 0)
    }

    /** Show results button */
    private val resultsButton = Button(
        posX = 760,
        posY = 520,
        width = 400,
        height = 100,
        text = "RESULTS"
    ).apply {
        font = Font(
            size = 36,
            fontWeight = Font.FontWeight.BOLD,
            color = Color.BLACK
        )
        visual = ColorVisual(120, 200, 120)

        onMouseClicked = {
            onShowResults()
        }
    }

    init {
        background = ImageVisual("GameSceneBackground.png")
        addComponents(winnerTitle, winnerNameLabel, resultsButton)
    }

    /**
     * Displays the winner name stored in GameState.
     */
    override fun refreshAfterGameEnd() {
        val game = rootService.currentGame ?: return
        winnerNameLabel.text = game.gameState.winner
    }
}
