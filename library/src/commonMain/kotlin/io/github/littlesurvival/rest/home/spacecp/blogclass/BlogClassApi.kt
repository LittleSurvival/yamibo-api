package io.github.littlesurvival.rest.home.spacecp.blogclass

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.core.flatMapSuccess
import io.github.littlesurvival.dto.payload.BlogClassPayload
import io.github.littlesurvival.dto.payload.DeleteBlogClassPayload
import io.github.littlesurvival.dto.query.BlogClassQuery
import io.github.littlesurvival.dto.response.BlogClassListResponse
import io.github.littlesurvival.dto.response.BlogClassResponse
import io.github.littlesurvival.dto.response.DeleteBlogClassResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.codec.blogClassListSerializer
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.ktor.http.Parameters

/** Manage the logged-in member's classes. Obtain the write token from appsession. */
class BlogClassApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "spacecp", "ac" to "class")

    suspend fun get(): YamiboResult<BlogClassListResponse> =
        transport.get(endpoint, blogClassListSerializer)

    suspend fun add(payload: BlogClassPayload): YamiboResult<BlogClassResponse> =
        save("add", null, payload)

    suspend fun edit(query: BlogClassQuery, payload: BlogClassPayload): YamiboResult<BlogClassResponse> =
        save("edit", query, payload)

    private suspend fun save(action: String, query: BlogClassQuery?, payload: BlogClassPayload): YamiboResult<BlogClassResponse> =
        transport.post(endpoint, BlogClassResponse.serializer(), Parameters.build {
            append("op", action)
            id("classid", query?.classId?.value)
        }, Parameters.build {
            append("formhash", payload.formHash.value)
            append("${action}submit", "true")
            append("classname", payload.className)
        }).flatMapSuccess { result ->
            val validId = if (query == null) result.classId.value in 1..65535 else result.classId == query.classId
            if (result.operation == action && validId) YamiboResult.Success(result)
            else YamiboResult.Failure("Unexpected blog class result")
        }

    /** Move the member's blogs in this class back to unclassified and remove the class. */
    suspend fun delete(query: BlogClassQuery, payload: DeleteBlogClassPayload): YamiboResult<DeleteBlogClassResponse> =
        transport.post(endpoint, DeleteBlogClassResponse.serializer(), Parameters.build {
            append("op", "delete")
            id("classid", query.classId.value)
        }, Parameters.build {
            append("formhash", payload.formHash.value)
            append("deletesubmit", "true")
        }).flatMapSuccess { result ->
            if (result.operation == "delete" && result.classId == query.classId && result.unclassifiedCount >= 0) {
                YamiboResult.Success(result)
            } else {
                YamiboResult.Failure("Unexpected blog class deletion result")
            }
        }
}
