package service.network

/**
 * Different connection states for the different game states during an online game
 */
enum class ConnectionState {

    DISCONNECTED,

    CONNECTED,

    WAITING_FOR_HOST_CONFIRMATION,

    WAITING_FOR_JOIN_CONFIRMATION,

    WAITING_FOR_GUESTS,

    WAITING_FOR_INIT,

    SELECT_ADVANCED_MODE_CARDS,

    PLAYING_SELECT_REGION_CARD,

    PLAYING_WAITING_FOR_OPPONENT,

    PLAYING_PHASE_TWO
}