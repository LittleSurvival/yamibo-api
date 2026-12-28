package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.PollOptionId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Poll(
    val options: List<PollOption>,
    val multiple: Boolean,
    @SerialName("max_choices") val maxChoices: Int,
    @SerialName("voters_count") val votersCount: Int,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("results_visible") val resultsVisible: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_vote") val canVote: Boolean,
    @SerialName("expiration_timestamp") val expirationTimestamp: Long,
    @Serializable(with = PermissionFlag::class)
    @SerialName("has_voted") val hasVoted: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("is_expired") val isExpired: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("overt") val publicVoters: Boolean? = null,
)

@Serializable
data class PollOption(
    @SerialName("polloptionid") val id: PollOptionId,
    @SerialName("polloption") val nameHtml: String,
    val votes: Int?,
    val percent: Double?,
    val image: PollImage?,
    val color: String? = null,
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
