package io.github.littlesurvival.rest.forum.ajax.getpost

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.EditPostQuery
import io.github.littlesurvival.dto.response.EditablePostResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route

/** Only the original author can retrieve the source, even when a moderator can edit. */
class GetPostApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: EditPostQuery): YamiboResult<EditablePostResponse> =
        transport.get(route("forum", "mod" to "ajax", "action" to "getpost"),
            EditablePostResponse.serializer(), query.parameters())
}
