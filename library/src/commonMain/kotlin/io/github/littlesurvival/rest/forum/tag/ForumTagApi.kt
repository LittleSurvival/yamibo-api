package io.github.littlesurvival.rest.forum.tag

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.SetThreadTagsPayload
import io.github.littlesurvival.dto.query.ThreadTagsQuery
import io.github.littlesurvival.dto.response.SetThreadTagsResponse
import io.github.littlesurvival.dto.response.ThreadTagsResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class ForumTagApi internal constructor(private val transport: RestTransport) {
    /** Read-only management state. Use a form hash from the same signed-in session for replacement. */
    suspend fun get(query: ThreadTagsQuery): YamiboResult<ThreadTagsResponse> =
        transport.get(route("forum", "mod" to "tag", "op" to "manage"),
            ThreadTagsResponse.serializer(), query.parameters()).flatMapSuccess { form ->
            if (form.threadId == query.threadId) YamiboResult.Success(form)
            else YamiboResult.Failure("Unexpected thread tag target")
        }

    suspend fun post(query: ThreadTagsQuery, payload: SetThreadTagsPayload): YamiboResult<SetThreadTagsResponse> =
        transport.post(route("forum", "mod" to "tag", "op" to "set"),
            SetThreadTagsResponse.serializer(), query.parameters(), Parameters.build {
                append("formhash", payload.formHash.value)
                append("tags", payload.field)
        }).flatMapSuccess { result ->
            if (result.threadId != query.threadId || payload.tags.isEmpty() != result.tags.isEmpty()) {
                YamiboResult.Failure("Unexpected saved tags. Refresh the thread before any further update.")
            } else YamiboResult.Success(result)
        }

    private fun ThreadTagsQuery.parameters() = Parameters.build { id("tid", threadId.value) }
}
