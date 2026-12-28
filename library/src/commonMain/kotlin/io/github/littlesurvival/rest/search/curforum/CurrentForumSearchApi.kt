package io.github.littlesurvival.rest.search.curforum

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.page.SearchPage
import io.github.littlesurvival.dto.payload.SearchPayload
import io.github.littlesurvival.dto.query.PageQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.search.forum.searchForm
import io.ktor.http.Parameters

/** Start a scoped search. Subsequent pages use search.forum.get with the returned search ID. */
class CurrentForumSearchApi internal constructor(private val transport: RestTransport) {
    suspend fun post(payload: SearchPayload, query: PageQuery = PageQuery()): YamiboResult<SearchPage> {
        val forum = requireNotNull(payload.forumId) { "A current-forum search requires a forum ID" }
        return transport.post(route("search", "mod" to "curforum"), SearchPage.serializer(),
            Parameters.build { page(query.page) }, payload.searchForm()).flatMapSuccess { result ->
            if (result.forumId == forum) YamiboResult.Success(result)
            else YamiboResult.Failure("Unexpected forum in search result")
        }
    }
}
