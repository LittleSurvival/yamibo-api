package io.github.littlesurvival.rest.forum.forumdisplay

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.ForumFilterTypeId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.model.ForumDisplayResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ForumDisplayApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: ForumDisplayQuery): YamiboResult<ForumDisplayResponse> =
        transport.get(route("forum", "mod" to "forumdisplay"), ForumDisplayResponse.serializer(), Parameters.build {
            id("fid", query.forumId.value)
            page(query.page)
            query.filter?.let { append("filter", it.value) }
            query.order?.let { append("orderby", it.value) }
            query.typeId?.let { require(it.value >= 0); append("typeid", it.value.toString()) }
        })
}

data class ForumDisplayQuery(
    val forumId: ForumId,
    val page: Int = 1,
    val filter: ForumFilter? = null,
    val order: ForumOrder? = null,
    val typeId: ForumFilterTypeId? = null,
)
enum class ForumFilter(internal val value: String) {
    Digest("digest"), Recommend("recommend"), Type("typeid"), Sort("sortid"), Date("dateline"),
    Order("orderby"), Special("specialtype"), Author("author"), Views("view"), Replies("reply"),
    LastPost("lastpost"), Heat("heat"), Hot("hot"), AllSorts("sortall"), Page("page"),
}
enum class ForumOrder(internal val value: String) {
    LastPost("lastpost"), Created("dateline"), Replies("replies"), Views("views"), Recommendations("recommends"), Heat("heats"),
}
