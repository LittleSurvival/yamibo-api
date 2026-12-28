package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.response.FriendGroup
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class UserSpaceFriendPage(
    val viewer: Viewer,
    val type: String,
    val pagination: ListPagination,
    val users: List<Friend>,
    /** Only the owner's friend list includes the available groups. */
    @SerialName("friend_groups") val friendGroups: List<FriendGroup>? = null,
) {
    /** Available only on a live management page. Never retained in a snapshot. */
    @Transient
    var formHash: FormHash? = null
        internal set

    override fun toString(): String = "UserSpaceFriendPage(****)"
}

@Serializable
data class Friend(
    val user: User,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("is_online") val isOnline: Boolean,
    @SerialName("last_activity") val lastActivity: TimeInfo,
    val description: String,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_message") val canMessage: Boolean,
    /** Zero is the default group. Other views and older servers omit this field. */
    @SerialName("gid") val groupId: Int? = null,
) {
    override fun toString(): String = "Friend(****)"
}
