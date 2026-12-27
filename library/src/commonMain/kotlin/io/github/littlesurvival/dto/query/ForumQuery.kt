package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.model.Poll
import io.github.littlesurvival.dto.page.Trade
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadSortId

data class ForumQuery(
    val forumId: ForumId,
    val page: Int = 1,
    val filter: ForumFilter? = null,
    val order: ForumOrder? = null,
    val typeId: ForumFilterTypeId? = null,
    val sortId: ThreadSortId? = null,
    val archiveId: Int? = null,
    val sinceSeconds: Long? = null,
    val specialType: ForumSpecialType? = null,
    val rewardType: RewardType? = null,
    val digest: Boolean = false,
    val sortAll: Boolean = false,
    val time: String? = null,
    /** Request the App row fields. Set to false to include full board metadata. */
    val compact: Boolean = true,
) {
    init {
        require(forumId.value > 0 && page > 0)
        require(typeId == null || typeId.value >= 0)
        require(sortId == null || sortId.value >= 0)
        require(archiveId == null || archiveId >= 0)
        require(sinceSeconds == null || sinceSeconds >= 0)
    }
}

enum class ForumFilter(internal val value: String) {
    Digest("digest"), Recommend("recommend"), Type("typeid"), Sort("sortid"), Date("dateline"),
    Order("orderby"), Special("specialtype"), Author("author"), Views("view"), Replies("reply"),
    LastPost("lastpost"), Heat("heat"), Hot("hot"), AllSorts("sortall"), Page("page"),
}

enum class ForumOrder(internal val value: String) {
    LastPost("lastpost"), Created("dateline"), Replies("replies"), Views("views"), Recommendations("recommends"), Heat("heats"),
}

enum class ForumSpecialType(internal val value: String) {
    Poll("poll"), Trade("trade"), Reward("reward"), Activity("activity"), Debate("debate"),
}

enum class RewardType(internal val value: String) { Open("1"), Resolved("2") }
