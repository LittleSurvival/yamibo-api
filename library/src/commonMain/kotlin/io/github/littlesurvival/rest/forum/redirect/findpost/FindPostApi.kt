package io.github.littlesurvival.rest.forum.redirect.findpost

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId
import io.github.littlesurvival.dto.value.UserId
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.model.ViewThreadResponse
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class FindPostApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: FindPostQuery): YamiboResult<ViewThreadResponse> =
        transport.get(route("forum", "mod" to "redirect", "goto" to "findpost"), ViewThreadResponse.serializer(), Parameters.build {
            id("pid", query.postId.value)
            id("ptid", query.threadId?.value)
            id("fromuid", query.authorId?.value)
            append("ordertype", if (query.reverse) "1" else "0")
        })
}
data class FindPostQuery(val postId: PostId, val threadId: ThreadId? = null, val authorId: UserId? = null, val reverse: Boolean = false)
