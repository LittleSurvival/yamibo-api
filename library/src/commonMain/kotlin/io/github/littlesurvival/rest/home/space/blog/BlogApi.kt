package io.github.littlesurvival.rest.home.space.blog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.model.BlogDetailResponse
import io.github.littlesurvival.rest.model.BlogListResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Query overloads select the response type at compile time, even though both use space/blog. */
class BlogApi internal constructor(private val transport: RestTransport) {
    private val route = route("home", "mod" to "space", "do" to "blog")

    suspend fun get(query: BlogListQuery = BlogListQuery()): YamiboResult<BlogListResponse> =
        transport.get(route, BlogListResponse.serializer(), Parameters.build {
            append("view", query.view.value)
            append("order", query.order.value)
            append("page", query.page.toString())
            query.userId?.let { append("uid", it.value.toString()) }
            query.classId?.let { append("classid", it.value.toString()) }
        })

    suspend fun get(query: BlogDetailQuery): YamiboResult<BlogDetailResponse> =
        transport.get(route, BlogDetailResponse.serializer(), Parameters.build {
            append("id", query.blogId.value.toString())
            append("page", query.page.toString())
            query.userId?.let { append("uid", it.value.toString()) }
        })
}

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
