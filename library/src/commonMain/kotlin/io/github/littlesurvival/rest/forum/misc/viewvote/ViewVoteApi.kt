package io.github.littlesurvival.rest.forum.misc.viewvote

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.PollOptionId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.forum.misc.VotersResponse
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.page
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ViewVoteApi internal constructor(private val transport: RestTransport) {
    suspend fun get(threadId: ThreadId, optionId: PollOptionId? = null, page: Int = 1): YamiboResult<VotersResponse> =
        transport.get(route("forum", "mod" to "misc", "action" to "viewvote"), VotersResponse.serializer(), Parameters.build {
            id("tid", threadId.value)
            id("polloptionid", optionId?.value)
            page(page)
        })
}
