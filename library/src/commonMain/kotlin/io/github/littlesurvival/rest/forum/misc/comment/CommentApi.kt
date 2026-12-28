package io.github.littlesurvival.rest.forum.misc.comment

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.PostCommentQuery
import io.github.littlesurvival.dto.response.PostCommentFormResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.questionGrant
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Only tid and pid belong to the GET form. Submit via forum.post.reply.post. */
class CommentApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "misc", "action" to "comment")

    suspend fun get(query: PostCommentQuery): YamiboResult<PostCommentFormResponse> =
        transport.get(endpoint, PostCommentFormResponse.serializer(), Parameters.build {
            id("tid", query.threadId.value)
            id("pid", query.postId.value)
        }) { form ->
            require(form.tid == query.threadId && form.pid == query.postId)
            require(query.forumId == null || form.fid == null || form.fid == query.forumId)
            if (form.canSubmit) form.captcha?.questionGrant() else null
        }
}
