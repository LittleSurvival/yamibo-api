package io.github.littlesurvival.rest.forum.post.reply

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.PostCommentPayload
import io.github.littlesurvival.dto.payload.ReplyPayload
import io.github.littlesurvival.dto.query.PostCommentQuery
import io.github.littlesurvival.dto.query.ReplyQuery
import io.github.littlesurvival.dto.response.PostCommentResponse
import io.github.littlesurvival.dto.response.ReplyComposeResponse
import io.github.littlesurvival.dto.response.ReplyResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.postCommentSerializer
import io.github.littlesurvival.rest.codec.replySerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.postAttachments
import io.github.littlesurvival.rest.postFormatting
import io.github.littlesurvival.rest.questionGrant
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.github.littlesurvival.rest.verification
import io.ktor.http.Parameters

/** GET compose / POST submit for forum.php?mod=post&action=reply. */
class ReplyApi internal constructor(private val transport: RestTransport) {
    private val route = route("forum", "mod" to "post", "action" to "reply")

    suspend fun get(query: ReplyQuery): YamiboResult<ReplyComposeResponse> =
        transport.get(route, ReplyComposeResponse.serializer(), query.parameters()) { it.captcha.questionGrant() }

    suspend fun post(query: ReplyQuery, payload: ReplyPayload): YamiboResult<ReplyResponse> =
        transport.post(route, replySerializer, query.parameters(), signedForm(payload.formHash) {
            append("message", payload.message)
            append("usesig", if (payload.useSignature) "1" else "0")
            payload.isAnonymous?.let { append("isanonymous", if (it) "1" else "0") }
            postFormatting(payload.bbCodeOff, payload.smileyOff, payload.parseUrlOff)
            postAttachments(payload.attachments)
            verification(payload.verification)
        })

    /** Discuz's comment=yes branch creates a post comment, not a new floor. */
    suspend fun post(query: PostCommentQuery, payload: PostCommentPayload): YamiboResult<PostCommentResponse> =
        transport.post(route("forum", "mod" to "post", "action" to "reply", "comment" to "yes"),
            postCommentSerializer, Parameters.build {
                id("fid", query.forumId?.value)
                id("tid", query.threadId.value)
                id("pid", query.postId.value)
            }, signedForm(payload.formHash) {
                append("commentsubmit", "yes")
                append("message", payload.message)
                verification(payload.verification)
            })
}
