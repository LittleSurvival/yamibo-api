package io.github.littlesurvival.rest.home.spacecp.friend

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.model.RestUser
import io.github.littlesurvival.rest.model.RestViewer
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class AddFriendApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "friend", "op" to "add")
    suspend fun get(userId: UserId): YamiboResult<AddFriendForm> =
        transport.get(endpoint, AddFriendForm.serializer(), Parameters.build { id("uid", userId.value) })

    suspend fun post(userId: UserId, request: AddFriendRequest): YamiboResult<MutationResponse<FriendIdentifiers>> =
        transport.post(endpoint, MutationResponse.serializer(FriendIdentifiers.serializer()),
            Parameters.build { id("uid", userId.value) }, Parameters.build {
                append("formhash", request.formHash.value)
                append("addsubmit", "true")
                append("gid", request.groupId.toString())
                append("note", request.note)
            })
}

data class AddFriendRequest(val formHash: FormHash, val note: String = "", val groupId: Int = 0) {
    init { require(formHash.value.isNotBlank() && groupId >= 0) }
}
@Serializable
data class FriendIdentifiers(val uid: UserId, val gid: Int? = null)
@Serializable
data class AddFriendForm(
    val viewer: RestViewer,
    val target: RestUser,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("can_submit") val canSubmit: Boolean,
    @SerialName("friend_groups") val friendGroups: List<FriendGroup>,
    val limits: FriendLimits,
)
@Serializable
data class FriendGroup(val groupid: Int, val name: String)
@Serializable
data class FriendLimits(val current: Int, val maximum: Int?)
