package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId

/** The server reconstructs quotes and notification metadata from quotePostId. */
data class ReplyQuery(val forumId: ForumId, val threadId: ThreadId, val quotePostId: PostId? = null) {
    init {
        require(forumId.value > 0 && threadId.value > 0)
        require(quotePostId == null || quotePostId.value > 0)
    }
}

data class PostCommentQuery(val threadId: ThreadId, val postId: PostId, val forumId: ForumId? = null)
