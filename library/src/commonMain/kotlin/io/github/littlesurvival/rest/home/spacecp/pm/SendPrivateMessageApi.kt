package io.github.littlesurvival.rest.home.spacecp.pm

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.DeleteAnnouncementPayload
import io.github.littlesurvival.dto.payload.DeleteConversationPayload
import io.github.littlesurvival.dto.payload.DeleteMailboxItemPayload
import io.github.littlesurvival.dto.payload.DeletePrivateMessagePayload
import io.github.littlesurvival.dto.payload.SendPrivateMessagePayload
import io.github.littlesurvival.dto.query.SendPrivateMessageQuery
import io.github.littlesurvival.dto.response.DeleteMailboxItemResponse
import io.github.littlesurvival.dto.response.SendPrivateMessageResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.deleteMailboxItemSerializer
import io.github.littlesurvival.rest.codec.sendPrivateMessageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class SendPrivateMessageApi internal constructor(private val transport: RestTransport) {
    suspend fun post(query: SendPrivateMessageQuery, payload: SendPrivateMessagePayload): YamiboResult<SendPrivateMessageResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "pm", "op" to "send"),
            sendPrivateMessageSerializer, Parameters.build {
                id("touid", query.userId.value)
                id("pmid", query.replyTo?.value)
            }, Parameters.build {
                append("formhash", payload.formHash.value)
                append("pmsubmit", "true")
                append("message", payload.message)
                append("touid", query.userId.value.toString())
                append("topmuid", query.userId.value.toString())
            }).flatMapSuccess { result ->
                // An echoed pmid refers to the original message. The newly assigned ID is independent.
                val sent = result.messageCode == "do_success" || result.messageCode == "message_send_result"
                if (result.operation == "send_private_message" && sent && result.userId == query.userId &&
                    (result.targetUserId == null || result.targetUserId == query.userId) && result.replyTo == query.replyTo) {
                    YamiboResult.Success(result)
                } else {
                    YamiboResult.Failure("Unexpected message receipt. Refresh the conversation before sending again.")
                }
            }

    suspend fun delete(payload: DeleteMailboxItemPayload): YamiboResult<DeleteMailboxItemResponse> =
        transport.post(route("home", "mod" to "spacecp", "ac" to "pm", "op" to "delete"),
            deleteMailboxItemSerializer, Parameters.Empty, Parameters.build {
                append("formhash", payload.formHash.value)
                append("deletesubmit", "1")
                when (payload) {
                    is DeletePrivateMessagePayload -> {
                        id("plid", payload.plid.value)
                        id("deletepm_pmid[]", payload.messageId.value)
                    }
                    is DeleteConversationPayload -> {
                        id("plid", payload.plid.value)
                        id("deletepm_deluid[]", payload.userId.value)
                    }
                    is DeleteAnnouncementPayload -> id("deletepm_gpmid[]", payload.announcementId.value)
                }
            }).flatMapSuccess { result ->
                if (result.operation == "delete_private_message" && result.messageCode == "delete_pm_success" &&
                    result.matches(payload)) {
                    YamiboResult.Success(result)
                } else {
                    YamiboResult.Failure("Unexpected mailbox removal result")
                }
            }

    private fun DeleteMailboxItemResponse.matches(payload: DeleteMailboxItemPayload): Boolean = when (payload) {
        is DeletePrivateMessagePayload ->
            plid == payload.plid && messageId == payload.messageId && userId == null && announcementId == null
        is DeleteConversationPayload ->
            plid == payload.plid && userId == payload.userId && messageId == null && announcementId == null
        is DeleteAnnouncementPayload ->
            announcementId == payload.announcementId && plid == null && messageId == null && userId == null
    }
}
