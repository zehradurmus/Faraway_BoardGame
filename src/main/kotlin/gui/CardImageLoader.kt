package gui

import tools.aqua.bgw.visual.ImageVisual
import entity.Card

/**
 * Provides access to the src/main/resources/cards/ files that contains all card images.
 * The files are named fileXXX, where XXX is the [Card.id]+1. The regionCard background is named tile000 and
 * the sanctuaryCard background is named tile114.
 */
class CardImageLoader {

    private val visualCache = mutableMapOf<Int, ImageVisual>()
    private val backSideCache = mutableMapOf<String, ImageVisual>()

    /**
     * Returns ImageVisual for [Card.id] 0-112
     */
    fun getCardImage(cardId: Int): ImageVisual {
        if (cardId !in 0..112) {
            throw IllegalArgumentException("ID $cardId does not exist in card deck.")
        }

        return visualCache.getOrPut(cardId) {
            // calculate tileXXX
            val fileName = "tile%03d.jpg".format(cardId + 1)
            ImageVisual("cards/$fileName")
        }
    }

    /**
     * Returns backside image:
     * isSanctuary = false -> tile000.png (Region)
     * isSanctuary = true  -> tile114.png (Sanctuary)
     */
    fun getBackside(isSanctuary: Boolean): ImageVisual {
        val fileName = if (isSanctuary) "tile114.jpg" else "tile000.jpg"
        return backSideCache.getOrPut(fileName) {
            ImageVisual("cards/$fileName")
        }
    }

    /**
     * Helper func to tell apart regionCards and sanctuaryCards.
     */
    fun isSanctuary(cardId: Int): Boolean = cardId in 68..112
}