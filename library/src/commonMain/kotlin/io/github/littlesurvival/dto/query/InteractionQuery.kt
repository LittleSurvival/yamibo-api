package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId

data class RateQuery(val threadId: ThreadId, val postId: PostId)

data class VoteQuery(val forumId: ForumId, val threadId: ThreadId)

data class VotersQuery(val threadId: ThreadId, val optionId: PollOptionId? = null, val page: Int = 1)
