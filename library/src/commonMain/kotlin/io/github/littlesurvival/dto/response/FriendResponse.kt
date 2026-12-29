package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FriendResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    @SerialName("uid") val userId: UserId,
    @SerialName("gid") val groupId: Int? = null,
    /** The saved note after native filtering. An explicit clear returns an empty string. */
    val note: String? = null,
) {
    override fun toString(): String = "FriendResponse(****)"
}
