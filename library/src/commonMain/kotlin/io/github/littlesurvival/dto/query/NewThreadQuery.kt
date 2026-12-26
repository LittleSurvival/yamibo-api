package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.ForumId

data class NewThreadQuery(val forumId: ForumId, val poll: Boolean = false) {
    init { require(forumId.value > 0) }
}
