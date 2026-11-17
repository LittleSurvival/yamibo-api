package io.github.littlesurvival.rest.search.forum

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.SearchId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.model.RestPagination
import io.github.littlesurvival.rest.model.RestThreadSummary
import io.github.littlesurvival.rest.model.RestViewer
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class ForumSearchApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("search", "mod" to "forum")
    suspend fun get(searchId: SearchId, page: Int = 1): YamiboResult<SearchResponse> =
        transport.get(endpoint, SearchResponse.serializer(), Parameters.build { id("searchid", searchId.value); page(page) })

    suspend fun post(request: SearchRequest, page: Int = 1): YamiboResult<SearchResponse> =
        transport.post(endpoint, SearchResponse.serializer(), Parameters.build { page(page) }, Parameters.build {
            append("formhash", request.formHash.value)
            append("srchtxt", request.query)
            id("srhfid", request.forumId?.value)
        })
}
data class SearchRequest(val formHash: FormHash, val query: String, val forumId: ForumId? = null) {
    init { require(formHash.value.isNotBlank() && query.isNotBlank()) }
}
@Serializable
data class SearchResponse(
    val viewer: RestViewer,
    @SerialName("search_id") val searchId: SearchId,
    val query: String,
    @SerialName("forum_id") val forumId: ForumId?,
    val pagination: RestPagination,
    val threads: List<RestThreadSummary>,
)
