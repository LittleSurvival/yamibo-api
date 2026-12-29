package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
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
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_submit") val canSubmit: Boolean,
    @SerialName("friend_groups") val friendGroups: List<FriendGroup>,
    val limits: FriendLimits,
    @Serializable(with = PermissionFlag::class)
    @SerialName("has_incoming_request") val hasIncomingRequest: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("has_outgoing_request") val hasOutgoingRequest: Boolean? = null,
    @SerialName("submit_field") val submitField: FriendSubmitField? = null,
    @SerialName("formhash") val formHash: FormHash? = null,
) {
    override fun toString(): String = "AddFriendResponse(****)"
}

@Serializable
data class FriendGroup(@SerialName("groupid") val groupId: Int, val name: String) {
    override fun toString(): String = "FriendGroup(groupId=$groupId)"
}

@Serializable
data class FriendLimits(val current: Int, val maximum: Int?)
