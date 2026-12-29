package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId

data class PostCommentListQuery(val threadId: ThreadId, val postId: PostId, val page: Int = 1)
