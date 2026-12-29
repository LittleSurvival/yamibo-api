package io.github.littlesurvival.rest.forum.misc.commentmore

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.PostCommentPage
import io.github.littlesurvival.dto.query.PostCommentListQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.postCommentPageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class CommentMoreApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "misc", "action" to "commentmore")

    suspend fun get(query: PostCommentListQuery): YamiboResult<PostCommentPage> =
        transport.get(endpoint, postCommentPageSerializer(query), Parameters.build {
            id("tid", query.threadId.value)
            id("pid", query.postId.value)
            page(query.page)
        })
}
