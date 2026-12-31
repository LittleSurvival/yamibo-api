@file:OptIn(ExperimentalVersionOverloading::class)

package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.BlogCategorySummary
import io.github.littlesurvival.dto.model.BlogClass
import io.github.littlesurvival.dto.model.BlogSummary
import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import kotlinx.serialization.Serializable

@Serializable
data class UserSpaceBlogPage(
    val viewer: Viewer,
    val user: User?,
    val scope: String,
    val order: String,
    val blogs: List<BlogSummary>,
    val classes: List<BlogClass>,
    val pagination: ListPagination,
    /** Older servers omit the directory. Only the public list populates it. */
    @IntroducedAt("2.0.6") val categories: List<BlogCategorySummary>? = null,
)
