package io.github.littlesurvival.rest.home.misc.inputpwd

import io.github.littlesurvival.core.YamiboResult
import io.github.littlesurvival.dto.payload.BlogPasswordPayload
import io.github.littlesurvival.dto.response.BlogPasswordResponse
import io.github.littlesurvival.rest.RestTransport
import io.github.littlesurvival.rest.id
import io.github.littlesurvival.rest.route
import io.github.littlesurvival.waf.DiscuzGrant
import io.ktor.http.Parameters

class BlogPasswordApi internal constructor(private val transport: RestTransport) {
    private val endpoint = route("home", "mod" to "misc", "ac" to "inputpwd")

    /** Grants access to one blog entry in this login. Re-read via home.space.blog.get. */
    suspend fun post(payload: BlogPasswordPayload): YamiboResult<BlogPasswordResponse> =
        transport.post(endpoint, BlogPasswordResponse.serializer(), Parameters.Empty, Parameters.build {
            append("formhash", payload.formHash.value)
            append("pwdsubmit", "1")
            id("blogid", payload.blogId.value)
            append("viewpwd", payload.password)
        }) { result ->
            require(result.operation == "inputpwd" && result.unlocked && result.blogId == payload.blogId)
            DiscuzGrant.blog(payload.blogId.value)
        }
}
