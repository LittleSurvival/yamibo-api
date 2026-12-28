package io.github.littlesurvival.rest.home.spacecp.friend

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.model.FriendSubmitField
import io.github.littlesurvival.dto.page.FriendRequestPage
import io.github.littlesurvival.dto.payload.AddFriendPayload
import io.github.littlesurvival.dto.payload.BlockUserPayload
import io.github.littlesurvival.dto.payload.ChangeFriendGroupPayload
import io.github.littlesurvival.dto.payload.EditFriendNotePayload
import io.github.littlesurvival.dto.payload.FriendActionPayload
import io.github.littlesurvival.dto.query.AddFriendQuery
import io.github.littlesurvival.dto.query.FriendRequestQuery
import io.github.littlesurvival.dto.query.FriendTargetQuery
import io.github.littlesurvival.dto.response.AddFriendResponse
import io.github.littlesurvival.dto.response.FriendResponse
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.friendRequestPageSerializer
import io.github.littlesurvival.rest.codec.friendSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

/** The native friend form, incoming applications and single-member management actions. */
class AddFriendApi internal constructor(private val transport: RestTransport) {
    private fun action(op: String) = route("home", "mod" to "spacecp", "ac" to "friend", "op" to op)

    suspend fun get(query: AddFriendQuery): YamiboResult<AddFriendResponse> =
        transport.get(action("add"), AddFriendResponse.serializer(), query.userId.parameters()).flatMapSuccess { form ->
            if (form.viewer.isMember && form.target.uid == query.userId) {
                YamiboResult.Success(form)
            } else {
                YamiboResult.Failure("Unexpected friend form viewer or target")
            }
        }

    suspend fun get(query: FriendRequestQuery): YamiboResult<FriendRequestPage> =
        transport.get(action("request"), friendRequestPageSerializer, Parameters.build { page(query.page) })
            .flatMapSuccess { requests ->
                if (requests.viewer.isMember) YamiboResult.Success(requests)
                else YamiboResult.Failure("Unexpected guest friend requests")
            }

    /** Request and acceptance use separate buttons. An existing request never changes the chosen action. */
    suspend fun post(query: AddFriendQuery, payload: AddFriendPayload): YamiboResult<FriendResponse> {
        val accept = payload.submitField == FriendSubmitField.Accept
        val form = payload.formHash.submit(if (accept) "add2submit" else "addsubmit") {
            append("gid", payload.groupId.toString())
            if (!accept) append("note", payload.note)
        }
        return transport.post(action("add"), friendSerializer, query.userId.parameters(), form)
            .checked("add_friend", query.userId, if (accept) "friends_add" else "request_has_been_sent", payload.groupId)
    }

    /** Reject only the incoming request. A stale request cannot remove an existing friendship. */
    suspend fun decline(query: FriendTargetQuery, payload: FriendActionPayload): YamiboResult<FriendResponse> =
        transport.post(action("ignore"), friendSerializer, query.userId.parameters(),
            payload.formHash.submit("friendsubmit") { append("relation", "request") })
            .checked("decline_friend_request", query.userId)

    /** End the friendship in both directions. */
    suspend fun remove(query: FriendTargetQuery, payload: FriendActionPayload): YamiboResult<FriendResponse> =
        transport.post(action("ignore"), friendSerializer, query.userId.parameters(),
            payload.formHash.submit("friendsubmit") { append("relation", "friend") })
            .checked("remove_friend", query.userId)

    suspend fun changeGroup(query: FriendTargetQuery, payload: ChangeFriendGroupPayload): YamiboResult<FriendResponse> =
        transport.post(action("changegroup"), friendSerializer, query.userId.parameters(),
            payload.formHash.submit("changegroupsubmit") { append("group", payload.groupId.toString()) })
            .checked("change_friend_group", query.userId, groupId = payload.groupId)

    suspend fun editNote(query: FriendTargetQuery, payload: EditFriendNotePayload): YamiboResult<FriendResponse> =
        transport.post(action("editnote"), friendSerializer, query.userId.parameters(),
            payload.formHash.submit("editnotesubmit") { append("note", payload.note) })
            .checked("edit_friend_note", query.userId)

    /** Discuz resolves the exact username and removes any mutual friendship when blocking. */
    suspend fun block(payload: BlockUserPayload): YamiboResult<FriendResponse> =
        transport.post(action("blacklist"), friendSerializer, Parameters.Empty,
            payload.formHash.submit("blacklistsubmit") { append("username", payload.username) })
            .checked("block_user")

    /** Unblock by UID, including a deleted member. This does not restore a prior friendship. */
    suspend fun unblock(query: FriendTargetQuery, payload: FriendActionPayload): YamiboResult<FriendResponse> =
        transport.post(action("blacklist"), friendSerializer, Parameters.build {
            append("subop", "delete")
            id("uid", query.userId.value)
        }, payload.formHash.submit("blacklistsubmit")).checked("unblock_user", query.userId)

    private fun UserId.parameters() = Parameters.build { id("uid", value) }

    private fun FormHash.submit(button: String, fields: ParametersBuilder.() -> Unit = {}) = Parameters.build {
        append("formhash", value)
        append(button, "true")
        fields()
    }

    private fun YamiboResult<FriendResponse>.checked(
        operation: String,
        userId: UserId? = null,
        code: String = "do_success",
        groupId: Int? = null,
    ): YamiboResult<FriendResponse> = flatMapSuccess { result ->
        // Older add responses may omit gid. An explicit group change always requires its acknowledgement.
        val groupMatches = groupId == null || result.groupId == groupId || (operation == "add_friend" && result.groupId == null)
        if (result.operation == operation && result.messageCode == code && result.userId.value in 1..16_777_215 &&
            (userId == null || result.userId == userId) && groupMatches) {
            YamiboResult.Success(result)
        } else {
            YamiboResult.Failure("Unexpected friend operation result. Refresh the current relationship.")
        }
    }
}
