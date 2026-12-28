package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.RequiredPermissionFlag
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.CreditId
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RateFormResponse(
    val viewer: Viewer,
    val tid: ThreadId,
    val pid: PostId,
    val author: User,
    val credits: List<RateCredit>,
    @SerialName("available_scores") val availableScores: List<Int>,
    @SerialName("default_reasons") val defaultReasons: List<String>,
    @SerialName("notice_author_default") val noticeAuthorDefault: Boolean,
    @Serializable(with = RequiredPermissionFlag::class)
    @SerialName("can_submit") val canSubmit: Boolean,
    @SerialName("reason_required") val reasonRequired: Boolean? = null,
    @SerialName("notice_author_required") val noticeAuthorRequired: Boolean? = null,
    @SerialName("formhash") val formHash: FormHash? = null,
)

@Serializable
data class RateCredit(
    val id: CreditId,
    val title: String,
    val unit: String,
    val minimum: Int,
    val maximum: Int,
    @SerialName("today_left") val todayLeft: Int,
    val scores: List<Int>,
)
