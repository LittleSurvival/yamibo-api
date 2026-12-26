package io.github.littlesurvival.rest.forum.misc

import io.github.littlesurvival.dto.value.CreditId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.model.RestPagination
import io.github.littlesurvival.rest.model.RestUser
import io.github.littlesurvival.rest.model.RestViewer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class RateQuery(val threadId: ThreadId, val postId: PostId)
data class CreditScore(val creditId: CreditId, val score: Int)
data class RateRequest(
    val formHash: FormHash,
    val scores: List<CreditScore>,
    val reason: String = "",
    val notifyAuthor: Boolean = false,
) {
    init {
        require(formHash.value.isNotBlank() && scores.isNotEmpty())
        require(scores.all { it.score != 0 })
        require(scores.map { it.creditId }.distinct().size == scores.size)
    }
}
data class VotePollQuery(val forumId: ForumId, val threadId: ThreadId)
data class VotePollRequest(val formHash: FormHash, val options: List<PollOptionId>) {
    init {
        require(formHash.value.isNotBlank() && options.isNotEmpty())
        require(options.all { it.value > 0 } && options.distinct().size == options.size)
    }
}
@Serializable
data class PostIdentifiers(val tid: ThreadId, val pid: PostId? = null, val fid: ForumId? = null)

@Serializable
data class RateForm(
    val viewer: RestViewer,
    val tid: ThreadId,
    val pid: PostId,
    val author: RestUser,
    val credits: List<RateCredit>,
    @SerialName("available_scores") val availableScores: List<Int>,
    @SerialName("default_reasons") val defaultReasons: List<String>,
    @SerialName("notice_author_default") val noticeAuthorDefault: Boolean,
    @SerialName("can_submit") val canSubmit: Boolean,
)
@Serializable
data class RateCredit(
    val id: CreditId, val title: String, val unit: String, val minimum: Int, val maximum: Int,
    @SerialName("today_left") val todayLeft: Int, val scores: List<Int>,
)
@Serializable
data class RatingLogResponse(
    val viewer: RestViewer, val tid: ThreadId, val pid: PostId,
    @SerialName("total_rows") val totalRows: Int,
    val totals: List<RatingTotal>, val ratelog: List<RatingEntry>,
)
@Serializable
data class RatingTotal(val extcredits: CreditId, val score: Int, val title: String, val unit: String)
@Serializable
data class RatingEntry(
    val uid: UserId, val username: String, val extcredits: CreditId, val score: Int,
    val title: String, val unit: String, val reason: String, val dateline: String,
)
@Serializable
data class VotersResponse(
    val viewer: RestViewer,
    val tid: ThreadId,
    @SerialName("poll_options") val pollOptions: List<VoterPollOption>,
    @SerialName("selected_polloptionid") val selectedPollOptionId: PollOptionId,
    val pagination: RestPagination,
    val voters: List<RestUser>,
)
@Serializable
data class VoterPollOption(val polloptionid: PollOptionId, val name: String, @SerialName("name_html") val nameHtml: String, val votes: Int)
