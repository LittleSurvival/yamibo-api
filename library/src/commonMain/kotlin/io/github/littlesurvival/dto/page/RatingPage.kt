package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ForumSummary
import io.github.littlesurvival.dto.model.PlatformInfo
import io.github.littlesurvival.dto.model.RatingEntry
import io.github.littlesurvival.dto.model.RatingTotal
import io.github.littlesurvival.dto.model.ThreadReference
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RatingPage(
    val viewer: Viewer,
    val platform: PlatformInfo,
    val forum: ForumSummary,
    val thread: ThreadReference,
    val tid: ThreadId,
    val pid: PostId,
    @SerialName("total_rows") val totalRows: Int,
    val totals: List<RatingTotal>,
    @SerialName("ratelog") val ratings: List<RatingEntry>,
)
