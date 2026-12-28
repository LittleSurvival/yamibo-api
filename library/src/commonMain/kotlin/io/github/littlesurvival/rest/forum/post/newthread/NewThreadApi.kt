package io.github.littlesurvival.rest.forum.post.newthread

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.NewThreadPayload
import io.github.littlesurvival.dto.query.NewThreadQuery
import io.github.littlesurvival.dto.response.NewThreadComposeResponse
import io.github.littlesurvival.dto.response.NewThreadResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.newThreadSerializer
import io.github.littlesurvival.rest.postAttachments
import io.github.littlesurvival.rest.postFormatting
import io.github.littlesurvival.rest.questionGrant
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.github.littlesurvival.rest.verification
import io.ktor.http.Parameters

class NewThreadApi internal constructor(private val transport: RestTransport) {
    private val route = route("forum", "mod" to "post", "action" to "newthread")

    suspend fun get(query: NewThreadQuery): YamiboResult<NewThreadComposeResponse> =
        transport.get(route, NewThreadComposeResponse.serializer(), query.parameters()) { it.captcha.questionGrant() }

    suspend fun post(query: NewThreadQuery, payload: NewThreadPayload): YamiboResult<NewThreadResponse> {
        require(query.poll == (payload.poll != null)) { "The compose mode and poll payload must match" }
        return transport.post(route, newThreadSerializer, query.parameters(), signedForm(payload.formHash) {
            append("subject", payload.subject)
            append("message", payload.message)
            append("usesig", if (payload.useSignature) "1" else "0")
            payload.typeId?.let { append("typeid", it.value.toString()) }
            payload.readPermission?.let { append("readperm", it.toString()) }
            payload.tags?.let { append("tags", it) }
            payload.allowNoticeAuthor?.let { append("allownoticeauthor", if (it) "1" else "0") }
            payload.saveDraft?.let { append("save", if (it) "1" else "0") }
            payload.isAnonymous?.let { append("isanonymous", if (it) "1" else "0") }
            payload.hiddenReplies?.let { append("hiddenreplies", if (it) "1" else "0") }
            payload.reverseOrder?.let { append("ordertype", if (it) "1" else "0") }
            payload.price?.let { append("price", it.toString()) }
            payload.threadSort?.let { sort ->
                append("sortid", sort.sortId.value.toString())
                sort.fields.forEach { append("typeoption[${it.identifier}]", it.value) }
            }
            postFormatting(payload.bbCodeOff, payload.smileyOff, payload.parseUrlOff)
            postAttachments(payload.attachments)
            verification(payload.verification)
            payload.poll?.let { poll ->
                poll.options.forEach { append("polloption[]", it) }
                append("maxchoices", poll.maxChoices.toString())
                append("expiration", poll.expirationDays.toString())
                append("visibilitypoll", if (poll.resultsAfterVoting) "1" else "0")
                append("overt", if (poll.publicVoters) "1" else "0")
            }
        }).flatMapSuccess { result ->
            if (payload.saveDraft == true && !result.confirmsDraft(query)) {
                YamiboResult.Failure("Private draft not confirmed. Check the thread status before resubmitting.")
            } else {
                YamiboResult.Success(result)
            }
        }
    }

    private fun NewThreadResponse.confirmsDraft(query: NewThreadQuery): Boolean =
        draft == true && !moderated && operation == "post_newthread" && messageCode == "post_newthread_succeed" &&
            forumId == query.forumId && (threadId?.value ?: 0) > 0 && (postId?.value ?: 0) > 0

    private fun NewThreadQuery.parameters() = Parameters.build {
        append("fid", forumId.value.toString())
        append("special", if (poll) "1" else "0")
    }
}
