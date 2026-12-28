package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.PostComment
import kotlinx.serialization.Serializable

@Serializable
data class PostCommentPage(
    val view: String,
    val pagination: ListPagination,
    val comments: List<PostComment>,
) {
    init { require(view == "commentmore") }

    override fun toString(): String = "PostCommentPage(pagination=$pagination)"
}
