package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ComicPagination
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.ThreadId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Candidate catalog inferred from same-board titles. */
@Serializable
data class ComicCatalogPage(
    @SerialName("seed_tid") val seedTid: ThreadId,
    val fid: ForumId,
    val title: String,
    val source: String,
    @SerialName("scan_truncated") val scanTruncated: Boolean,
    @SerialName("ordertype") val orderType: Int,
    val chapters: List<ComicChapter>,
    val pagination: ComicPagination,
)

/** [number] is the 1-based position in the ascending catalog, even in a descending response. */
@Serializable
data class ComicChapter(
    val tid: ThreadId,
    val title: String,
    @SerialName("chapter_number") val chapterNumber: Int?,
    val part: Int,
    val number: Int,
)
