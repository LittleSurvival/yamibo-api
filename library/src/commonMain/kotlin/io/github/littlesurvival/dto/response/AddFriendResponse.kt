package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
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
)

@Serializable
data class FriendGroup(@SerialName("groupid") val groupId: Int, val name: String)

@Serializable
data class FriendLimits(val current: Int, val maximum: Int?)
