package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ForumSummary
import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.Poll
import io.github.littlesurvival.dto.model.Post
import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.Tags
import io.github.littlesurvival.dto.model.ThreadPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.ThreadSortId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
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
) {
    /** Bound to this live page and session. A saved or copied page never carries the credential. */
    @Transient
    var postAppendForm: PostAppendForm? = null
        internal set

    override fun toString() = "ThreadPage(tid=${thread.tid}, page=${pagination.page}, posts=${posts.size})"
}

/** Blank, page-wide form. Only a floor with canAppend == true is eligible. */
class PostAppendForm internal constructor(val formHash: FormHash, val submit: Int, val message: String) {
    override fun toString() = "PostAppendForm(****)"
}

@Serializable
data class ThreadPermissions(
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_reply_thread") val canReplyThread: Boolean,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_recommend") val canRecommend: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("can_set_replynotice") val canSetReplyNotice: Boolean? = null,
)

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
    /** Signed weight. The add and subtract counts below refer to people, not points. */
    val recommends: Int? = null,
    @SerialName("recommend_add") val recommendAdd: Int? = null,
    @SerialName("recommend_sub") val recommendSub: Int? = null,
    /** The owner's preference. Null means it was not disclosed. */
    @Serializable(with = PermissionFlag::class)
    @SerialName("replynotice") val replyNotice: Boolean? = null,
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
    @SerialName("costprice") val originalPrice: Double? = null,
    @SerialName("costcredit") val originalCredit: Int? = null,
    val quality: Int? = null,
    val locus: String? = null,
    val transport: Int? = null,
    @SerialName("ordinaryfee") val ordinaryFee: Int? = null,
    @SerialName("expressfee") val expressFee: Int? = null,
    @SerialName("emsfee") val emsFee: Int? = null,
    @SerialName("itemtype") val itemType: Int? = null,
    /** Native days left, or -1 when expired. This is not a Unix timestamp. */
    @SerialName("expiration") val expirationDays: Int? = null,
    @SerialName("expirationhour") val expirationHours: Int? = null,
    val closed: Int? = null,
    @SerialName("displayorder") val displayOrder: Int? = null,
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
    val cost: Int? = null,
    @SerialName("starttimefrom") val startTime: String? = null,
    @SerialName("starttimeto") val endTime: String? = null,
    @SerialName("expiration") val applicationDeadline: String? = null,
    val gender: Int? = null,
    @SerialName("number") val participantLimit: Int? = null,
    @SerialName("applynumber") val approvedCount: Int? = null,
    val credit: Int? = null,
    @SerialName("credit_type") val creditType: String? = null,
    @SerialName("width") val imageWidth: Int? = null,
)

@Serializable
data class ThreadDebate(
    val tid: ThreadId? = null,
    @SerialName("affirmpoint") val affirmative: String? = null,
    @SerialName("negapoint") val negative: String? = null,
    @SerialName("affirmvotes") val affirmativeVotes: Int? = null,
    @SerialName("negavotes") val negativeVotes: Int? = null,
    /** The viewer's vote (0 none, 1 affirmative, 2 negative), independent of filters and replies. */
    @SerialName("my_stand") val myStand: Int? = null,
    @SerialName("uid") val userId: UserId? = null,
    @SerialName("starttime") val startTime: String? = null,
    @SerialName("endtime") val endTime: String? = null,
    @SerialName("dbendtime") val endTimestamp: Long? = null,
    /** Native days, hours, minutes and seconds, present only while the debate is open. */
    @SerialName("remaintime") val remainingTime: List<Int>? = null,
    val umpire: String? = null,
    @SerialName("umpirepoint") val umpirePointHtml: String? = null,
    val winner: Int? = null,
    @SerialName("bestdebater") val bestDebater: String? = null,
    @SerialName("bestdebateruid") val bestDebaterId: UserId? = null,
    @SerialName("bestdebaterstand") val bestDebaterStand: Int? = null,
    @SerialName("bestdebatervoters") val bestDebaterVoters: Int? = null,
    @SerialName("bestdebaterreplies") val bestDebaterReplies: Int? = null,
    @SerialName("affirmvoteswidth") val affirmativeVotesWidth: Int? = null,
    @SerialName("negavoteswidth") val negativeVotesWidth: Int? = null,
    @SerialName("affirm_members") val affirmativeMembers: List<User>? = null,
    @SerialName("negative_members") val negativeMembers: List<User>? = null,
)
