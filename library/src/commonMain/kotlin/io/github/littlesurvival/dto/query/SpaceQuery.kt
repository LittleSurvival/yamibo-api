package io.github.littlesurvival.dto.query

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

enum class FriendView(internal val value: String) { Friends("me"), Online("online"), Visitors("visitor"), Visited("trace") }

data class AddFriendQuery(val userId: UserId)

/** Leave page absent to let Discuz select the current conversation page. */
data class PrivateMessageQuery(val userId: UserId, val page: Int? = null)

data class SendPrivateMessageQuery(val userId: UserId, val replyTo: PrivateMessageId? = null)
