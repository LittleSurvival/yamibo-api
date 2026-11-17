package io.github.littlesurvival.rest.misc.tag

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.BlogId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.TagId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.model.RestPagination
import io.github.littlesurvival.rest.model.RestViewer
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class TagApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: TagQuery): YamiboResult<TagResponse> =
        transport.get(route("misc", "mod" to "tag"), TagResponse.serializer(), Parameters.build {
            id("id", query.tagId.value)
            query.type?.let { append("type", it.value) }
            page(query.page)
        })
}
enum class TagContentType(internal val value: String) { Threads("thread"), Blogs("blog") }
data class TagQuery(val tagId: TagId, val type: TagContentType? = null, val page: Int = 1)
@Serializable
data class TagResponse(val viewer: RestViewer, val tag: TagInfo, val pagination: RestPagination?, val content: TagContent)
@Serializable
data class TagInfo(val tagid: TagId, val tagname: String, val status: Int, val url: String)
@Serializable
data class TagContent(val threads: List<TagThread>, val blogs: List<TagBlog>)
@Serializable
data class TagThread(
    val tid: ThreadId, val fid: ForumId, val subject: String, val author: String, val authorid: UserId,
    val replies: Int, val views: Int, val dateline: String, val lastpost: String, val url: String,
)
@Serializable
data class TagBlog(
    val blogid: BlogId, val uid: UserId, val username: String, val subject: String,
    val message: String, val dateline: String, val url: String,
    @SerialName("content_visible") val contentVisible: Boolean,
)
