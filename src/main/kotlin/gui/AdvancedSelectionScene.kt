package gui

import entity.Card
import entity.PlayerType
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.container.LinearLayout
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.layoutviews.GridPane
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.Orientation
import tools.aqua.bgw.components.uicomponents.UIComponent
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.CompoundVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * The advancedSelectionScene class is a BoardGameScene that displays the 5 region cards which the player can
 * choose 3 cards from. It is shown when the game is started in advanced mode and will not be used when starting in
 * normal mode.
 * In a local game the players will choose 3 cards out of 5 for their starting hand after the given
 * starting order.
 * In an online game all players will choose simultan. Players will see a waiting screen until all
 * players confirmed their chosen cards and declare themselves ready.
 * When all players are finished with choosing their cards, the GameScene will start.
 *
 * @constructor Creates a new advanced selection Scene with the specified rootService.
 *
 * @param rootService The [RootService] that manages the game state.
 */

class AdvancedSelectionScene (private val rootService: RootService) :
    BoardGameScene(1920, 1080 ), Refreshable {

    private val cardImageLoader = CardImageLoader()

    /**
     * helper to convert #color to (r,g,b)
     */
    private fun hexToVisual(hexString: String): ColorVisual {
        val cleanHex = hexString.removePrefix("#")

        val r = cleanHex.take(2).toInt(16)
        val g = cleanHex.substring(2, 4).toInt(16)
        val b = cleanHex.substring(4, 6).toInt(16)

        if (cleanHex.length == 8) {
            val a = cleanHex.substring(6, 8).toInt(16)
            return ColorVisual(r, g, b, a)
        }

        return ColorVisual(r, g, b)
    }

    /**
     * helper lists to give player 3 cards
     */
    private val selectedCards = mutableListOf<Card>()

    /**
     * player's 3 hand cards
     */
    private val playersPickedHand = LinearLayout<CardView>(
        posX = 640,
        posY = 860,
        width = 640,
        height = 200,
        spacing = 20,
        visual = ColorVisual.TRANSPARENT
    )

    /**
     * grid to display label and region cards in
     */
    // select 3 of 5 regions headline label
    val select3of5HeadlineColor = hexToVisual("#ecefec")
    private val select3of5Label = Label(
        width = 500,
        height = 100,
        text = "DUE TO ADVANCED MODE YOU CAN PICK 3 OF THESE 5 CARDS FOR YOUR HAND:",
        font = Font(size = 30, color = Color.BLACK,family =  "JetBrains Mono ExtraBold",
            fontWeight = Font.FontWeight.BOLD),
        isWrapText = true,
        visual = select3of5HeadlineColor,
        alignment = Alignment.CENTER
    )

    // linear layout for region cards
    private val select3of5Layout = LinearLayout<CardView>(
        width = 1600,
        height = 300,
        spacing = 30,
        alignment = Alignment.CENTER,
        visual = CompoundVisual(ColorVisual.TRANSPARENT),
        orientation = Orientation.HORIZONTAL,
    )

    // spacer
    private val spacer = Label(
        width = 10,
        height = 50,
        visual = ColorVisual.TRANSPARENT
    )

    // name label
    val nameLabelColor = hexToVisual("#ecefec")
    private val nameLabel = Label(
        width = 300,
        height = 100,
        text = "",
        font = Font(size = 30, color = Color.BLACK,family =  "JetBrains Mono ExtraBold",
            fontWeight = Font.FontWeight.BOLD),
        visual = nameLabelColor,
        alignment = Alignment.CENTER
    )

    // select 3 of 5 Pane
    private val select3of5Pane = GridPane<ComponentView>(
        posX = 160,
        posY = 100,
        columns = 1,
        rows = 4,
        spacing = 40,
        layoutFromCenter = false
    ).apply {
        visual = ColorVisual(Color(0,0,0,200))
    }

    /**
     * READY BUTTON
     */
    val readyColor = hexToVisual("#078d4c")
    private val readyButton : Button = Button(
        posX = 1660,
        posY = 990,
        height = 80,
        width = 250,
        text = "READY",
        font = Font(size = 30, color = Color.BLACK, family =  "JetBrains Mono ExtraBold",
            fontWeight = Font.FontWeight.BOLD),
        visual = readyColor
    ).apply {
        isVisible = false
        onMouseClicked = {
            this.isDisabled = true
            val game = rootService.currentGame
            checkNotNull(game)

            val myself = if (game.gameState.isOnline) {
                val localName = rootService.networkService.client?.playerName
                game.gameState.playerList.find { it.name == localName }
                    ?: game.gameState.playerList[game.gameState.currentPlayer]
            } else {
                game.gameState.playerList[game.gameState.currentPlayer]
            }

            val realCard1 = myself.advancedHandCards.find { it.id == selectedCards[0].id }
            checkNotNull(realCard1)
            val realCard2 = myself.advancedHandCards.find { it.id == selectedCards[1].id }
            checkNotNull(realCard2)
            val realCard3 = myself.advancedHandCards.find { it.id == selectedCards[2].id }
            checkNotNull(realCard3)


            rootService.playerActionService.pickAdvancedHandCards(
                myself,
                realCard1,
                realCard2,
                realCard3
            )
        }
    }

    /**
     * WAIT FOR OTHER PLAYERS PANE
     */
    private val waitingPane = Pane<UIComponent>(
        posX = 0,
        posY = 0,
        width = 1920,
        height = 1080,
        visual = ColorVisual(0,0,0,200)
    ).apply {
        isVisible = false
    }

    // label in waitingPane
    val waitingLabelColor = hexToVisual("#ecefec")
    private val waitingLabel = Label(
        posX = 460,
        posY = 490,
        width = 1000,
        height = 100,
        text = "Waiting for other players...",
        font = Font(size = 50, color = Color.BLACK,family =  "JetBrains Mono ExtraBold",
            fontWeight = Font.FontWeight.BOLD),
        alignment = Alignment.CENTER,
        visual = waitingLabelColor
    )


    /**
     * PANE TO CONFIRM FOR NEXT PLAYER
     */
    // This pane is used to overlay the game scene with information or prompts for switching the player
    private val switchPlayerPane = Pane<UIComponent>(
        posX = 0,
        posY = 0,
        width = 1920,
        height = 1080,
        visual = ImageVisual("GameSceneBackground.png")
    ).apply {
        isVisible = false
    }

    // label in switchPlayerPane
    val nextTurnLabelColor = hexToVisual("#ecefec")
    private val nextTurnLabel = Label(
        posX = 460,
        posY = 340,
        width = 1000,
        height = 100,
        text = "Confirm for Player X:",
        font = Font(size = 50, color = Color.BLACK,family =  "JetBrains Mono ExtraBold",
            fontWeight = Font.FontWeight.BOLD),
        alignment = Alignment.CENTER,
        visual = nextTurnLabelColor
    )

    // button to confirm next player
    val nextPlayerButtonColor = hexToVisual("#078d4c")
    private val nextPlayerButton = Button(
        posX = 760,
        posY = 640,
        width = 400,
        height = 100,
        text = "CONFIRM",
        font = Font(size = 50, color = Color.BLACK,family =  "JetBrains Mono ExtraBold",
            fontWeight = Font.FontWeight.BOLD),
        visual = nextPlayerButtonColor
    ).apply {
        onMouseClicked = {
            switchPlayerPane.isVisible = false
            select3of5Pane.isVisible = true
            playersPickedHand.isVisible = true
            updateSelectionScene()
        }
    }

    /**
     * INITIALIZE SCENE WITH ALL COMPONENTS
     */
    init {
        background = ImageVisual("GameSceneBackground.png")

        switchPlayerPane.addAll(nextTurnLabel, nextPlayerButton)
        waitingPane.addAll(waitingLabel)

        select3of5Pane[0,0] = spacer
        select3of5Pane[0,1] = nameLabel
        select3of5Pane[0,2] = select3of5Label
        select3of5Pane[0,3] = select3of5Layout

        addComponents(
            playersPickedHand,
            select3of5Pane,
            readyButton,
            waitingPane,
            switchPlayerPane
        )
    }

    /**
     * function to update the cards shown in scene
     */
    private fun updateSelectionScene() {
        val game = rootService.currentGame ?: return

        val myself = if (game.gameState.isOnline) {
            val localName = rootService.networkService.client?.playerName
            game.gameState.playerList.find { it.name == localName }
                ?: game.gameState.playerList[game.gameState.currentPlayer]
        } else {
            game.gameState.playerList[game.gameState.currentPlayer]
        }

        playersPickedHand.clear()
        select3of5Layout.clear()

        if (myself.type != PlayerType.PLAYER) {
            nameLabel.text = "Bot ${myself.name} is selecting his hand:"

            readyButton.isVisible = false
            select3of5Pane.isVisible = false

            return
        }

        val playerIcon = if (myself.isBot) {
            if (game.areBotsHard) {
                "🦾" // hard bot
            } else {
                "🤖" // easy bot
            }
        } else {
            "👤" // human
        }

        nameLabel.text = "$playerIcon ${myself.name}"

        myself.advancedHandCards.forEach { card ->
            val cardView = CardView(
                height = 200,
                width = 200,
                front = cardImageLoader.getCardImage(card.id),
                back = cardImageLoader.getBackside(cardImageLoader.isSanctuary(card.id))
            )
            cardView.showFront()

            if (selectedCards.contains(card)) {
                // card that was already selected will be shown in playersPickedHand
                // hover effect
                var isHovered = false
                cardView.onMouseEntered = {
                    if (!isHovered) {
                        cardView.posY -= 20
                        isHovered = true
                    }
                }
                cardView.onMouseExited = {
                    if (isHovered) {
                        cardView.posY += 20
                        isHovered = false
                    }
                }
                // click on card removes it from picked hand
                cardView.onMouseClicked = {
                    selectedCards.remove(card)
                    updateSelectionScene()
                }

                playersPickedHand.add(cardView)
            } else {
                // card not chosen will be shown in select3of5Layout
                // hover effect
                var isHovered = false
                cardView.onMouseEntered = {
                    if (!isHovered) {
                        cardView.posY -= 20
                        isHovered = true
                    }
                }
                cardView.onMouseExited = {
                    if (isHovered) {
                        cardView.posY += 20
                        isHovered = false
                    }
                }
                // click will add it to picked hand
                cardView.onMouseClicked = {
                    if (selectedCards.size < 3) {
                        selectedCards.add(card)
                        updateSelectionScene()
                    }
                }

                select3of5Layout.add(cardView)
            }
        }

        readyButton.isVisible = (selectedCards.size == 3)
    }

    override fun refreshAfterAdvancedCardSelected() {
        val game = rootService.currentGame ?: return

        // have all players picked their cards
        val allPlayersReady = game.gameState.playerList.all { it.handCards.size == 3 }

        if (!allPlayersReady) {
            selectedCards.clear()

            readyButton.isVisible = false
            readyButton.isDisabled = false
            waitingPane.isVisible = false

            if (!game.gameState.isOnline) {
                val nextPlayer = game.gameState.playerList[game.gameState.currentPlayer]

                // hide overlays for bots
                if (nextPlayer.type == PlayerType.PLAYER) {
                    nextTurnLabel.text = "Confirm for ${nextPlayer.name}:"
                    switchPlayerPane.isVisible = true

                    select3of5Pane.isVisible = false
                    playersPickedHand.isVisible = false
                } else {
                    switchPlayerPane.isVisible = false
                    select3of5Pane.isVisible = false
                }
            } else {
                waitingPane.isVisible = true
                select3of5Pane.isVisible = false
                playersPickedHand.isVisible = false
            }

            updateSelectionScene()
        }
    }

    override fun refreshAfterStartGame() {
        select3of5Pane.isVisible = true
        playersPickedHand.isVisible = true
        updateSelectionScene()
    }

}