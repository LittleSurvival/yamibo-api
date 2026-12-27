package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.response.BlogCommentResponse
import io.github.littlesurvival.dto.response.BlogWriteResponse
import io.github.littlesurvival.dto.response.EditPostResponse
import io.github.littlesurvival.dto.response.FavoriteResponse
import io.github.littlesurvival.dto.response.FriendResponse
import io.github.littlesurvival.dto.response.NewThreadResponse
import io.github.littlesurvival.dto.response.PostCommentResponse
import io.github.littlesurvival.dto.response.RateResponse
import io.github.littlesurvival.dto.response.ReplyResponse
import io.github.littlesurvival.dto.response.SendPrivateMessageResponse
import io.github.littlesurvival.dto.response.VoteResponse
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal val replySerializer = ReplyResponse.serializer().mapping {
    edit { nullIfZero("pid") }
}

internal val newThreadSerializer = NewThreadResponse.serializer().mapping {
    edit {
        nullIfZero("pid")
        nullIfZero("tid")
    }
}

/** Discuz echoes query identifiers separately from values produced by the operation. */
private fun <T : Any> KSerializer<T>.mutation(
    mapValues: MutableMap<String, JsonElement>.(JsonObject) -> Unit = {},
) = mapping {
    val identifiers = required("identifiers").phpMap()
    val values = get("values")?.phpMap() ?: JsonObject(emptyMap())
    identifiers.edit {
        putAll(fields("operation", "message_code", "message"))
        mapValues(values)
    }
}

private fun JsonElement.phpMap(): JsonObject = when {
    this is JsonObject -> this
    this is JsonArray && isEmpty() -> JsonObject(emptyMap())
    else -> throw SerializationException("Expected Discuz operation fields")
}

internal val editPostSerializer = EditPostResponse.serializer().mutation()
internal val postCommentSerializer = PostCommentResponse.serializer().mutation()
internal val rateSerializer = RateResponse.serializer().mutation()
internal val voteSerializer = VoteResponse.serializer().mutation()
internal val friendSerializer = FriendResponse.serializer().mutation()
internal val blogWriteSerializer = BlogWriteResponse.serializer().mutation { values ->
    values["blogid"]?.let { put("blogid", it) }
    nullIfZero("blogid")
}
internal val blogCommentSerializer = BlogCommentResponse.serializer().mutation { values ->
    values["cid"]?.let { put("cid", it) }
    nullIfZero("cid")
}
internal val favoriteSerializer = FavoriteResponse.serializer().mutation { values ->
    values["favid"]?.let { put("favid", it) }
    nullIfZero("favid")
    val type = get("type")
    val id = get("id") ?: values["id"]
    if (type != null && type != JsonPrimitive("all") && id != null) {
        put("target", favoriteTarget(type, id))
    }
}
internal val sendPrivateMessageSerializer = SendPrivateMessageResponse.serializer().mutation { values ->
    get("pmid")?.let { put("replyTo", it) }
    values["pmid"]?.let { put("messageId", it) }
    values["succeed"]?.let { put("succeed", it) }
    values["users"]?.let { put("users", it) }
    nullIfZero("messageId")
    nullIfZero("replyTo")
}
