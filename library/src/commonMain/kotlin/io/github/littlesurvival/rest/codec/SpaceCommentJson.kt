package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.response.SpaceCommentResponse
import kotlinx.serialization.json.JsonObject

/** A reply's query cid identifies the quoted source. Only values.cid identifies the new row. */
internal val spaceCommentSerializer = SpaceCommentResponse.serializer().mutation { values ->
    require("op" !in this)
    val type = requireNotNull(remove("idtype"))
    val id = requireNotNull(remove("id"))
    put("target", JsonObject(mapOf("type" to type, "id" to id)))
    remove("cid")?.let { put("replyTo", it) }
    values["cid"]?.let { put("cid", it) }
    nullIfZero("cid")
}
