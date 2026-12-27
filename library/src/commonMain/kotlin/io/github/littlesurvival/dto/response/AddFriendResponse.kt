package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AddFriendResponse(
    val viewer: Viewer,
    val target: User,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("can_submit") val canSubmit: Boolean,
    @SerialName("friend_groups") val friendGroups: List<FriendGroup>,
    val limits: FriendLimits,
    @SerialName("has_incoming_request") val hasIncomingRequest: Boolean? = null,
    @SerialName("has_outgoing_request") val hasOutgoingRequest: Boolean? = null,
    @SerialName("submit_field") val submitField: FriendSubmitField? = null,
    @SerialName("formhash") val formHash: FormHash? = null,
)

@Serializable
data class FriendGroup(@SerialName("groupid") val groupId: Int, val name: String)

@Serializable
data class FriendLimits(val current: Int, val maximum: Int?)
