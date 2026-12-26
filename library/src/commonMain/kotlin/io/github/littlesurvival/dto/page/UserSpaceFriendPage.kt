package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserSpaceFriendPage(val viewer: Viewer, val type: String, val pagination: ListPagination, val users: List<Friend>)

@Serializable
data class Friend(
    val user: User,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("is_online") val isOnline: Boolean,
    @SerialName("last_activity") val lastActivity: TimeInfo,
    val description: String,
    @SerialName("can_message") val canMessage: Boolean,
)
