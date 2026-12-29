package io.github.littlesurvival.rest.search.forum

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.SearchPage
import io.github.littlesurvival.dto.payload.SearchPayload
import io.github.littlesurvival.dto.query.PageQuery
import io.github.littlesurvival.dto.query.SearchQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.rest.signedForm
import io.ktor.http.Parameters

class ForumSearchApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("search", "mod" to "forum")
    suspend fun get(query: SearchQuery): YamiboResult<SearchPage> =
        transport.get(endpoint, SearchPage.serializer(), Parameters.build {
            id("searchid", query.searchId.value)
            page(query.page)
        })

    suspend fun post(payload: SearchPayload, query: PageQuery = PageQuery()): YamiboResult<SearchPage> =
        transport.post(endpoint, SearchPage.serializer(), Parameters.build { page(query.page) }, payload.searchForm())
}

internal fun SearchPayload.searchForm() = signedForm(formHash) {
    append("srchtxt", query)
    id("srhfid", forumId?.value)
}
