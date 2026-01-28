package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.visual.ImageVisual
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.core.Color
/**
 * Result screen that displays each player's score after the game ends.
 * Shows points per region card, sanctuary total, and the final total score.
 */
class ResultMenuScene(
    private val rootService: RootService
) : BoardGameScene(1920, 1080), Refreshable {

    /**
     * 10 Zeilen × 6 Spalten
     * Zeilen 1–8: Scores pro gespielter Region-Karte
     * zeile 9: sanctuary karten score
     * Zeile 10: Total Score
     */
    private val scoreMatrix: List<List<Label>> = List(10) { row ->
        List(6) { col ->
            Label(
                posX = 420 + col * 250,
                posY = 10 + row * 112,
                width = 130,
                height = 50,
                text = ""
            ).apply {
                font = Font(
                    size = 28,
                    color = Color.BLACK,
                    fontWeight = Font.FontWeight.BOLD
                )
            }
        }
    }

    init {
        background = ImageVisual("ResultTable.png")
        addComponents(*scoreMatrix.flatten().toTypedArray())
    }

    /**
     * Displays the result table after game end.
     */
    override fun refreshAfterGameEnd() {
        val game = rootService.currentGame ?: return
        val players = game.gameState.playerList

        players.forEachIndexed { col, player ->

            //  Testwert
            val totalScore = rootService.gameService.calculatePlayerScore(player)

            // Zeilen 0 bis 7: region-Karten-Scores und zeile 8: sanctuary-Karten-Scores
            for (row in 0 until 9) {
                scoreMatrix[row][col].text = player.cardsScore[row].toString()
            }

            // Zeile 8: Total Score
            scoreMatrix[9][col].text = totalScore.toString()
        }
    }
}
