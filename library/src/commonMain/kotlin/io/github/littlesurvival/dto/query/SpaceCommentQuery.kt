package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.model.SpaceCommentTarget
import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId

/** All space comments share the same native cid namespace. */
data class SpaceCommentQuery(val target: SpaceCommentTarget, val replyTo: BlogCommentId? = null) {
    init { require(replyTo == null || replyTo.value > 0) }
}

/** Both the parent blog and the existing comment are required for a form, edit, or deletion. */
data class EditBlogCommentQuery(val blogId: BlogId, val commentId: BlogCommentId) {
    init { require(blogId.value > 0 && commentId.value > 0) }
}
