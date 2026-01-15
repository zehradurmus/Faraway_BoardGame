package entity

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Biome {
    @SerialName("blue")
    BLUE,

    @SerialName("green")
    GREEN,

    @SerialName("yellow")
    YELLOW,

    @SerialName("red")
    RED,

    @SerialName("none")
    NONE
}