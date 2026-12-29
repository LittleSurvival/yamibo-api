package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.FavoriteTarget
import io.github.littlesurvival.dto.value.FavoriteId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FavoriteResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("favid") val favoriteId: FavoriteId? = null,
    val target: FavoriteTarget? = null,
    /** The edit response identifies its action separately from operation=favorite. */
    val op: String? = null,
)
