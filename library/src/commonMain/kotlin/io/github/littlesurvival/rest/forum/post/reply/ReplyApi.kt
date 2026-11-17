package io.github.littlesurvival.rest.forum.post.reply

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.post.PostMutationResponse
import io.github.littlesurvival.rest.forum.post.PostVerification
import io.github.littlesurvival.rest.forum.post.ReplyComposeResponse
import io.github.littlesurvival.rest.forum.post.verification
import io.github.littlesurvival.rest.forum.misc.PostIdentifiers
import io.github.littlesurvival.rest.model.MutationResponse
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** GET compose / POST submit for forum.php?mod=post&action=reply. */
class ReplyApi internal constructor(private val transport: RestTransport) {
    private val route = route("forum", "mod" to "post", "action" to "reply")

    suspend fun get(query: ReplyQuery): YamiboResult<ReplyComposeResponse> =
        transport.get(route, ReplyComposeResponse.serializer(), query.parameters())

    suspend fun post(query: ReplyQuery, request: ReplyRequest): YamiboResult<PostMutationResponse> =
        transport.post(route, PostMutationResponse.serializer(), query.parameters(), Parameters.build {
            append("formhash", request.formHash.value)
            append("message", request.message)
            append("usesig", if (request.useSignature) "1" else "0")
            verification(request.verification)
        })

    /** Discuz's comment=yes branch creates a post comment, not a new floor. */
    suspend fun post(query: PostCommentQuery, request: PostCommentRequest): YamiboResult<MutationResponse<PostIdentifiers>> =
        transport.post(route("forum", "mod" to "post", "action" to "reply", "comment" to "yes"),
            MutationResponse.serializer(PostIdentifiers.serializer()), Parameters.build {
                id("tid", query.threadId.value)
                id("pid", query.postId.value)
            }, Parameters.build {
                append("formhash", request.formHash.value)
                append("commentsubmit", "yes")
                append("message", request.message)
            })
}

data class PostCommentQuery(val threadId: ThreadId, val postId: PostId)
data class PostCommentRequest(val formHash: FormHash, val message: String) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}

/** The server reconstructs quotes and notification metadata from quotePostId. */
data class ReplyQuery(val forumId: ForumId, val threadId: ThreadId, val quotePostId: PostId? = null) {
    init {
        require(forumId.value > 0 && threadId.value > 0)
        require(quotePostId == null || quotePostId.value > 0)
    }

    internal fun parameters() = Parameters.build {
        append("fid", forumId.value.toString())
        append("tid", threadId.value.toString())
        quotePostId?.let { append("repquote", it.value.toString()) }
    }
}

data class ReplyRequest(
    val formHash: FormHash,
    val message: String,
    val useSignature: Boolean = false,
    val verification: PostVerification = PostVerification(),
) {
    init { require(formHash.value.isNotBlank() && message.isNotBlank()) }
}
