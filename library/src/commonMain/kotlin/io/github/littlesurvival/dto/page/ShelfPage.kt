package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ShelfCategory
import io.github.littlesurvival.dto.model.ShelfCollection
import io.github.littlesurvival.dto.model.ShelfItem
import io.github.littlesurvival.dto.value.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Snapshot and delta pages use opaque cursors. Revisions are decimal strings, not page numbers. */
@Serializable
data class ShelfPage(
    val uid: UserId,
    val epoch: String,
    @SerialName("head_rev") val headRev: String,
    val limits: ShelfLimits,
    val categories: List<ShelfCategory>,
    val collections: List<ShelfCollection>,
    val items: List<ShelfItem>,
    @SerialName("next_page_token") val nextPageToken: String?,
    @SerialName("reset_rev") val resetRev: String? = null,
    @SerialName("next_reset_at_ms") val nextResetAtMs: Long? = null,
)

@Serializable
data class ShelfLimits(
    @SerialName("max_categories") val maxCategories: Int,
    @SerialName("max_category_name_length") val maxCategoryNameLength: Int,
)
