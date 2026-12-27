package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ForumSummary
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.Poll
import io.github.littlesurvival.dto.model.Post
import io.github.littlesurvival.dto.model.Tags
import io.github.littlesurvival.dto.model.ThreadPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.ThreadSortId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class ThreadPage(
    val viewer: Viewer,
    val forum: ForumSummary,
    val thread: ThreadInfo,
    val posts: List<Post>,
    val pagination: ThreadPagination,
    val permissions: ThreadPermissions,
    val special: ThreadSpecial?,
    @SerialName("threadsort") val threadSort: ThreadSort?,
    val platform: PlatformInfo,
    /** Present on findpost results only. */
    @SerialName("located_pid") val locatedPostId: PostId? = null,
    @SerialName("located_page") val locatedPage: Int? = null,
)

@Serializable
data class ThreadPermissions(@SerialName("can_reply_thread") val canReplyThread: Boolean)

@Serializable
data class ThreadInfo(
    val tid: ThreadId,
    val fid: ForumId,
    @SerialName("subject") val title: String,
    val author: User,
    val timeCreate: TimeInfo,
    val lastUpdate: TimeInfo,
    @SerialName("replies") val replyCount: Int,
    @SerialName("views") val viewCount: Int,
    @SerialName("comments") val commentCount: Int,
    @SerialName("all_replies") val allReplies: Int,
    @SerialName("typeid") val typeId: ForumFilterTypeId,
    @SerialName("threadtype_name") val threadTypeName: String,
    @SerialName("sortid") val sortId: ThreadSortId,
    @SerialName("threadsort_name") val threadSortName: String,
    val special: Int,
    @SerialName("displayorder") val displayOrder: Int,
    @SerialName("is_stick") val isPinned: Boolean,
    val closed: Int,
    val digest: Int,
    val price: Int,
    @SerialName("is_paid") val isPaid: Boolean,
    @SerialName("payment_required") val paymentRequired: Boolean,
    @SerialName("readperm") val readPermission: Int,
    val tags: Tags,
)

@Serializable
data class ThreadSort(val name: String, val options: List<ThreadSortOption>)

@Serializable
data class ThreadSortOption(
    @SerialName("optionid") val id: Int,
    val title: String,
    /** Custom Discuz classification fields may contain HTML, a number or a nested option list. */
    val value: JsonElement,
    val unit: String,
    val type: String,
)

/** Later pages can carry only a type and loaded=false. */
@Serializable
data class ThreadSpecial(
    val type: String,
    val loaded: Boolean? = null,
    val poll: Poll? = null,
    val reward: ThreadReward? = null,
    val trade: List<Trade>? = null,
    val activity: ThreadActivity? = null,
    val debate: ThreadDebate? = null,
    val plugin: ThreadPlugin? = null,
)

@Serializable
data class ThreadPlugin(val identifier: String)

@Serializable
data class ThreadReward(val price: Int, @SerialName("bestpost") val bestPost: RewardPost?)

@Serializable
data class RewardPost(
    val pid: PostId,
    val tid: ThreadId? = null,
    val author: User,
    @SerialName("subject") val title: String? = null,
    @SerialName("message") val contentHtml: String? = null,
    val timeCreate: TimeInfo? = null,
)

@Serializable
data class Trade(
    val tid: ThreadId? = null,
    val pid: PostId? = null,
    val aid: AttachmentId? = null,
    @SerialName("sellerid") val sellerId: UserId? = null,
    @SerialName("subject") val title: String? = null,
    val price: Double? = null,
    val credit: Int? = null,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String,
)

@Serializable
data class ThreadActivity(
    val tid: ThreadId? = null,
    val place: String? = null,
    @SerialName("class") val category: String? = null,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String,
    @SerialName("all_apply_num") val applicationCount: Int,
    val closed: Boolean,
    val applied: Boolean,
    val verified: Int,
)

@Serializable
data class ThreadDebate(
    val tid: ThreadId? = null,
    @SerialName("affirmpoint") val affirmative: String? = null,
    @SerialName("negapoint") val negative: String? = null,
    @SerialName("affirmvotes") val affirmativeVotes: Int? = null,
    @SerialName("negavotes") val negativeVotes: Int? = null,
)
