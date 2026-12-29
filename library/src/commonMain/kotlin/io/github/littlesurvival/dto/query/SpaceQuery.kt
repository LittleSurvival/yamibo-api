package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.AnnouncementId
import io.github.littlesurvival.dto.value.ConversationId
import io.github.littlesurvival.dto.value.PrivateMessageId
import io.github.littlesurvival.dto.value.UserId

data class ProfileQuery(val userId: UserId? = null)

data class SpaceThreadQuery(
    val userId: UserId? = null,
    val type: SpaceThreadType = SpaceThreadType.Thread,
    val page: Int = 1,
)

enum class SpaceThreadType(internal val value: String) { Thread("thread"), Reply("reply") }

data class FriendQuery(val view: FriendView = FriendView.Friends, val page: Int = 1)

enum class FriendView(internal val value: String) {
    Friends("me"), Online("online"), Visitors("visitor"), Visited("trace"), Blacklist("blacklist")
}

data class AddFriendQuery(val userId: UserId) {
    init { require(userId.value in 1..16_777_215) }
}

/** Leave page absent to let Discuz select the current conversation page. */
data class PrivateMessageQuery(val userId: UserId, val page: Int? = null)

/** Omit page for the latest group history. Reading the latest nonempty page marks it read. */
data class GroupMessageQuery(val plid: ConversationId, val page: Int? = null)

data class AnnouncementListQuery(val page: Int = 1)

/** Opening an announcement marks this delivery as read. */
data class AnnouncementQuery(val announcementId: AnnouncementId)

data class SendPrivateMessageQuery(val userId: UserId, val replyTo: PrivateMessageId? = null)
