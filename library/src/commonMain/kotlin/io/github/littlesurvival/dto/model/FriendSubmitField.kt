package io.github.littlesurvival.dto.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The two actions on Discuz's add-friend form. */
@Serializable
enum class FriendSubmitField {
    @SerialName("addsubmit") Request,
    @SerialName("add2submit") Accept,
}
