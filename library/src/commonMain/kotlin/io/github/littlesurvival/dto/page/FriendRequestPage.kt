package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.response.FriendGroup
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Incoming requests only. The groups belong to the viewer and are used when accepting. */
@Serializable
data class FriendRequestPage(
    val view: String,
    val viewer: Viewer,
    val pagination: ListPagination,
    val requests: List<FriendRequest>,
    @SerialName("friend_groups") val friendGroups: List<FriendGroup>,
) {
    init { require(view == "friend_requests") }

    /** Present on a fresh request list. Obtain a fresh form before acting on a saved page. */
    @Transient
    var formHash: FormHash? = null
        internal set

    override fun toString(): String = "FriendRequestPage(****)"
}

@Serializable
data class FriendRequest(
    val user: User,
    val note: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
) {
    override fun toString(): String = "FriendRequest(****)"
}
