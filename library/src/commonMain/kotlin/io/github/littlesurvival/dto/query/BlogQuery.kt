package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogCommentId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.UserId

enum class BlogView(internal val value: String) { Mine("me"), Friends("we"), All("all") }

enum class BlogOrder(internal val value: String) { Latest("dateline"), Hot("hot") }

data class BlogListQuery(
    val userId: UserId? = null,
    val view: BlogView = BlogView.Mine,
    val order: BlogOrder = BlogOrder.Latest,
    val classId: BlogClassId? = null,
    val page: Int = 1,
) {
    init {
        require(page > 0)
        require(userId == null || userId.value > 0)
        require(classId == null || classId.value >= 0)
        require(view == BlogView.Mine || (userId == null && (classId == null || classId.value == 0))) {
            "User and class filters require view=me"
        }
    }
}

data class BlogDetailQuery(val blogId: BlogId, val userId: UserId? = null, val page: Int = 1) {
    init {
        require(blogId.value > 0 && page > 0)
        require(userId == null || userId.value > 0)
    }
}

data class BlogCommentQuery(val blogId: BlogId, val replyTo: BlogCommentId? = null) {
    init { require(blogId.value > 0 && (replyTo == null || replyTo.value > 0)) }
}

data class EditBlogQuery(val blogId: BlogId) { init { require(blogId.value > 0) } }

data class DeleteBlogQuery(val blogId: BlogId) { init { require(blogId.value > 0) } }
