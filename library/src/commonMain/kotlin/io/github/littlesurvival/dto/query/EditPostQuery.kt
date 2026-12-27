package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId

data class EditPostQuery(val forumId: ForumId, val threadId: ThreadId, val postId: PostId) {
    init { require(forumId.value > 0 && threadId.value > 0 && postId.value > 0) }
}
