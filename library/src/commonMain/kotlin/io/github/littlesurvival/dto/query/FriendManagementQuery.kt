package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.UserId

data class FriendRequestQuery(val page: Int = 1) {
    init { require(page > 0) }
}

/** One applicant, current friend, or blocked member. No batch operations. */
data class FriendTargetQuery(val userId: UserId) {
    init { require(userId.value in 1..16_777_215) }
}
