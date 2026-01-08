package entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Biome {
    @SerialName("blue") BLUE,
    @SerialName("green") GREEN,
    @SerialName("red") RED,
    @SerialName("yellow") YELLOW,
    @SerialName("none") NONE
}
