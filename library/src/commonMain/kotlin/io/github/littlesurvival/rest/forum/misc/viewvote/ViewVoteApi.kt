package io.github.littlesurvival.rest.forum.misc.viewvote

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.VotersPage
import io.github.littlesurvival.dto.query.VotersQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ViewVoteApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: VotersQuery): YamiboResult<VotersPage> =
        transport.get(route("forum", "mod" to "misc", "action" to "viewvote"), VotersPage.serializer(), Parameters.build {
            id("tid", query.threadId.value)
            id("polloptionid", query.optionId?.value)
            page(query.page)
        })
}
