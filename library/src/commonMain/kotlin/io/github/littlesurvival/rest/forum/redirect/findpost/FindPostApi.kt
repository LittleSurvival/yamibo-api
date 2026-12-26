package io.github.littlesurvival.rest.forum.redirect.findpost

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.page.ThreadPage
import io.github.littlesurvival.dto.query.FindPostQuery
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.threadPageSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

class FindPostApi internal constructor(private val transport: RestTransport) {
    suspend fun get(query: FindPostQuery): YamiboResult<ThreadPage> =
        transport.get(route("forum", "mod" to "redirect", "goto" to "findpost"), threadPageSerializer, Parameters.build {
            id("pid", query.postId.value)
            id("ptid", query.threadId?.value)
            id("fromuid", query.authorId?.value)
            append("ordertype", if (query.reverse) "1" else "0")
        })
}
