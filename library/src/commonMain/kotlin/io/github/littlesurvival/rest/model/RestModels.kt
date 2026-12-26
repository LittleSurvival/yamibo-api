package io.github.littlesurvival.rest.model

import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/** Public response models preserve native HTML as strings. */
@Serializable
data class RestViewer(
    val uid: UserId,
    val username: String,
    @SerialName("groupid") val groupId: Int,
    @SerialName("is_logged_in") val isLoggedIn: Boolean,
    @SerialName("is_moderator") val isModerator: Boolean = false,
    @SerialName("is_admin") val isAdmin: Boolean = false,
)

@Serializable
data class RestUser(
    val uid: UserId,
    val username: String,
    @SerialName("avatar_url") val avatarUrl: String,
    @SerialName("profile_url") val profileUrl: String = "",
)

/** Discuz-local display text paired with its original Unix timestamp when available. */
@Serializable
data class RestTime(val datetime: String, val timestamp: Long)

@Serializable
data class RestPagination(
    val page: Int,
    // Discuz tag thread and blog lists use per_page.
    @OptIn(ExperimentalSerializationApi::class)
    @SerialName("page_size") @JsonNames("per_page") val pageSize: Int,
    @SerialName("total_pages") val totalPages: Int?,
    val total: Int? = null,
    val returned: Int? = null,
    @SerialName("has_more") val hasMore: Boolean? = null,
)

@Serializable
data class RestForum(val fid: ForumId, val name: String)

@Serializable
data class RestTag(val tagid: TagId, val tagname: String)

@Serializable
data class RestThread(
    val tid: ThreadId,
    val fid: ForumId,
    val subject: String,
    val author: String,
    val authorid: UserId,
    val anonymous: Boolean,
    val replies: Int,
    val views: Int,
    val special: Int,
    @SerialName("payment_required") val paymentRequired: Boolean,
    val tags: List<RestTag>,
    val dateline: String = "",
    val timestamp: Long = 0,
    val lastpost: String = "",
    @SerialName("lastpost_timestamp") val lastpostTimestamp: Long = 0,
)

@Serializable
data class RestPost(
    val pid: PostId,
    val tid: ThreadId,
    val first: Boolean,
    val number: Int,
    val subject: String,
    val author: String,
    val authorid: UserId,
    val anonymous: Boolean,
    val avatar: String,
    val dateline: String,
    val timestamp: Long,
    val message: String,
    @SerialName("content_visible") val contentVisible: Boolean,
    @SerialName("content_state") val contentState: String,
    @SerialName("can_reply") val canReply: Boolean,
    @SerialName("can_comment") val canComment: Boolean,
    @SerialName("can_rate") val canRate: Boolean,
    val tags: List<RestTag>,
    val comments: List<RestPostComment>,
    val attachments: List<RestAttachment>,
    @SerialName("image_ids") val imageIds: List<AttachmentId>,
    @SerialName("attachment_ids") val attachmentIds: List<AttachmentId>,
    @SerialName("rate_summary") val rateSummary: List<io.github.littlesurvival.rest.forum.misc.RatingTotal>,
    val ratelog: List<PostRating>,
    @SerialName("is_stick") val isPinned: Boolean,
)

@Serializable
data class RestPostComment(
    val id: Int,
    val pid: PostId,
    val tid: ThreadId,
    val author: String,
    val authorid: UserId,
    val avatar: String,
    val comment: String,
    val dateline: String,
    val timestamp: Long,
)

@Serializable
data class ViewThreadResponse(
    val viewer: RestViewer,
    val forum: RestForum,
    val thread: RestThread,
    val posts: List<RestPost>,
    val pagination: ThreadPagination,
    val permissions: ThreadPermissions,
    val special: ThreadSpecial?,
)

@Serializable
data class ThreadPagination(
    val page: Int,
    @SerialName("page_size") val pageSize: Int,
    @SerialName("total_posts") val totalPosts: Int,
    @SerialName("total_pages") val totalPages: Int,
    @SerialName("order_type") val orderType: Int,
    val authorid: UserId,
    val viewpid: PostId,
    @SerialName("is_single_post") val isSinglePost: Boolean,
)

@Serializable
data class ThreadPermissions(@SerialName("can_reply_thread") val canReplyThread: Boolean)

@Serializable
data class RestAttachment(
    val aid: AttachmentId,
    val filename: String,
    val filesize: Long,
    val description: String,
    val dateline: String,
    val downloads: Int,
    @SerialName("is_image") val isImage: Boolean,
    @SerialName("can_download") val canDownload: Boolean,
    @SerialName("download_url") val downloadUrl: String,
    @SerialName("source_url") val sourceUrl: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String,
    @SerialName("api_download_url") val apiDownloadUrl: String,
    @SerialName("api_source_url") val apiSourceUrl: String,
    @SerialName("api_thumbnail_url") val apiThumbnailUrl: String,
    val timestamp: Long = 0,
)

@Serializable
data class PostRating(
    val uid: UserId,
    val username: String,
    val avatar: String,
    val reason: String,
    val scores: List<io.github.littlesurvival.rest.forum.misc.RatingTotal>,
)

/** Later pages may expose only type and loaded=false, with no poll data. */
@Serializable
data class ThreadSpecial(val type: String, val loaded: Boolean? = null, val poll: RestPoll? = null)

@Serializable
data class RestPoll(
    val options: List<RestPollOption>,
    val multiple: Boolean,
    @SerialName("max_choices") val maxChoices: Int,
    @SerialName("voters_count") val votersCount: Int,
    @SerialName("results_visible") val resultsVisible: Boolean,
    @SerialName("can_vote") val canVote: Boolean,
    @SerialName("expiration_timestamp") val expirationTimestamp: Long,
)

@Serializable
data class RestPollOption(
    val polloptionid: PollOptionId,
    val polloption: String,
    val votes: Int?,
    val percent: Double?,
    val image: PollImage?,
)

@Serializable
data class PollImage(
    val aid: AttachmentId,
    val filename: String,
    val width: Int,
    val height: Int,
    @SerialName("small_url") val smallUrl: String,
    @SerialName("large_url") val largeUrl: String,
)

@Serializable
data class BlogListResponse(
    val viewer: RestViewer,
    val user: RestUser?,
    val scope: String,
    val order: String,
    val blogs: List<RestBlogSummary>,
    val classes: List<RestBlogClass>,
    val pagination: RestPagination,
)

@Serializable
data class RestBlogSummary(
    val blogid: BlogId,
    val classid: BlogClassId,
    val author: RestUser,
    val subject: String,
    val summary: String,
    val url: String,
    @SerialName("cover_url") val coverUrl: String,
    val dateline: RestTime,
    val privacy: Int,
    @SerialName("is_password_protected") val isPasswordProtected: Boolean,
    val replies: Int,
    val views: Int,
)

@Serializable
data class RestBlogClass(val classid: BlogClassId, val name: String)

@Serializable
data class BlogDetailResponse(
    val viewer: RestViewer,
    val blog: RestBlog,
    val comments: List<RestBlogComment>,
    val permissions: BlogPermissions,
    val pagination: RestPagination,
)

@Serializable
data class RestBlog(
    val blogid: BlogId,
    val author: RestUser,
    val subject: String,
    @SerialName("message_html") val messageHtml: String,
    @SerialName("class") val blogClass: RestBlogClass,
    val dateline: RestTime,
    val privacy: Int,
    val replies: Int,
    val views: Int,
    val url: String,
)

@Serializable
data class RestBlogComment(
    val cid: BlogCommentId,
    val author: RestUser,
    @SerialName("message_html") val messageHtml: String,
    val dateline: RestTime,
)

@Serializable
data class BlogPermissions(
    @SerialName("can_comment") val canComment: Boolean,
    @SerialName("can_edit") val canEdit: Boolean,
    @SerialName("can_favorite") val canFavorite: Boolean,
)
