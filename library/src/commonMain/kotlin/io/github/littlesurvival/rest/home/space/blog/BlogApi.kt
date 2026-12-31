package io.github.littlesurvival.rest.home.space.blog

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.page.BlogPage
import io.github.littlesurvival.dto.page.UserSpaceBlogPage
import io.github.littlesurvival.dto.query.BlogDetailQuery
import io.github.littlesurvival.dto.query.BlogListQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Query overloads select the response type at compile time, even though both use space/blog. */
class BlogApi internal constructor(private val transport: RestTransport) {
    private val route = route("home", "mod" to "space", "do" to "blog")

    suspend fun get(query: BlogListQuery = BlogListQuery()): YamiboResult<UserSpaceBlogPage> =
        transport.get(route, UserSpaceBlogPage.serializer(), Parameters.build {
            append("view", query.view.value)
            append("order", query.order.value)
            append("page", query.page.toString())
            query.userId?.let { append("uid", it.value.toString()) }
            query.classId?.let { append("classid", it.value.toString()) }
            query.categoryId?.let { append("catid", it.value.toString()) }
        }).flatMapSuccess { page ->
            // Older servers may silently return the unfiltered directory.
            val category = query.categoryId
            if (category != null && category.value > 0 &&
                (page.scope != "all" || page.categories == null || page.blogs.any { it.categoryId != category })
            ) {
                YamiboResult.Failure("Blog category filter was not confirmed")
            } else {
                YamiboResult.Success(page)
            }
        }

    suspend fun get(query: BlogDetailQuery): YamiboResult<BlogPage> =
        transport.get(route, BlogPage.serializer(), Parameters.build {
            append("id", query.blogId.value.toString())
            append("page", query.page.toString())
            query.userId?.let { append("uid", it.value.toString()) }
        }).flatMapSuccess { page ->
            when {
                page.blog.blogId != query.blogId -> YamiboResult.Failure("Unexpected blog target")
                page.blog.messageRaw != null && (!page.viewer.isMember || !page.permissions.canEdit) ->
                    YamiboResult.Failure("Unexpected blog source")
                page.comments.any { it.contentVisible == false && (it.contentHtml.isNotEmpty() || it.contentText.isNotEmpty()) } ->
                    YamiboResult.Failure("Unexpected hidden comment content")
                else -> YamiboResult.Success(page)
            }
        }
}
