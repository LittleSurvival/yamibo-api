package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.CreditId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RateBlock(
    @SerialName("rate") val score: Int?,
    @SerialName("rate_times") val times: Int?,
    @SerialName("rate_user_count") val userCount: Int?,
    @SerialName("rate_user_count_exact") val userCountExact: Boolean,
    @SerialName("rate_summary") val totals: List<RatingTotal>,
    @SerialName("ratelog") val rates: List<PostRating>,
    @SerialName("ratelog_more") val hasMore: Boolean,
    @SerialName("ratelog_endpoint") val endpoint: String,
)

@Serializable
data class RatingTotal(
    @SerialName("extcredits") val creditId: CreditId,
    val score: Int,
    val title: String,
    val unit: String,
    @SerialName("score_text") val scoreText: String? = null,
)

@Serializable
data class PostRating(val user: User, val reason: String, val scores: List<RatingTotal>)

@Serializable
data class RatingEntry(
    val user: User,
    val credit: RatingTotal,
    val reason: String,
    val timeCreate: TimeInfo,
)
