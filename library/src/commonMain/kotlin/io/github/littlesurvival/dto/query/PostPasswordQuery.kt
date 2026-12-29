package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId

data class PostPasswordQuery(val threadId: ThreadId, val postId: PostId) {
    init { require(threadId.value > 0 && postId.value > 0) }
}
