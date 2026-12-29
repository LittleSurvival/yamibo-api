package io.github.littlesurvival.rest.forum.ajax.attachlist

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.query.ForumAttachmentListQuery
import io.github.littlesurvival.dto.response.ForumAttachmentListResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.parameters
import io.github.littlesurvival.rest.route

class AttachListApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("forum", "mod" to "ajax", "action" to "attachlist")

    suspend fun get(query: ForumAttachmentListQuery = ForumAttachmentListQuery()): YamiboResult<ForumAttachmentListResponse> =
        transport.get(endpoint, ForumAttachmentListResponse.serializer(), query.parameters())
}
