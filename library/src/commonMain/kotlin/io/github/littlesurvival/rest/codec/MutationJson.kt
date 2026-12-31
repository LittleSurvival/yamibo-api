package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.response.BlogCommentResponse
import io.github.littlesurvival.dto.response.BlogWriteResponse
import io.github.littlesurvival.dto.response.DeleteMailboxItemResponse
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
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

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
internal fun <T : Any> KSerializer<T>.mutation(
    vararg resultFields: String,
    mapValues: MutableMap<String, JsonElement>.(JsonObject) -> Unit = {},
) = mapping {
    val identifiers = required("identifiers").phpMap()
    val values = get("values")?.phpMap() ?: JsonObject(emptyMap())
    identifiers.edit {
        putAll(fields("operation", "message_code", "message", *resultFields))
        this@mapping["moderated"]?.let { put("moderated", it) }
        mapValues(values)
    }
}

internal fun JsonElement.phpMap(): JsonObject = when {
    this is JsonObject -> this
    this is JsonArray && isEmpty() -> JsonObject(emptyMap())
    else -> throw SerializationException("Expected Discuz operation fields")
}

/** Only compare fields that name the same object. For replies, values.pmid/cid is a new ID. */
private fun Map<String, JsonElement>.checkEcho(values: JsonObject, key: String) {
    val requested = get(key) ?: return
    val echoed = values[key] ?: return
    require(requested.jsonPrimitive.intOrNull == requireNotNull(echoed.jsonPrimitive.intOrNull))
}

internal val editPostSerializer = EditPostResponse.serializer().mutation { values ->
    checkEcho(values, "fid")
    checkEcho(values, "tid")
    checkEcho(values, "pid")
}
internal val postCommentSerializer = PostCommentResponse.serializer().mutation()
internal val rateSerializer = RateResponse.serializer().mutation()
internal val voteSerializer = VoteResponse.serializer().mutation()
internal val friendSerializer = FriendResponse.serializer().mutation { values ->
    checkEcho(values, "uid")
    checkEcho(values, "gid")
    values["note"]?.let { put("note", it) }
}
internal val blogWriteSerializer = BlogWriteResponse.serializer().mutation { values ->
    checkEcho(values, "blogid")
    values["blogid"]?.let { put("blogid", it) }
    nullIfZero("blogid")
}
// A pin must echo the original target in identifiers and the resulting state in data.
internal val blogPinSerializer = BlogWriteResponse.serializer().mutation("is_pinned") { values ->
    checkEcho(values, "blogid")
}
internal val blogCommentSerializer = BlogCommentResponse.serializer().mutation { values ->
    // On a reply identifiers.cid is the parent, and only values.cid names the new comment.
    if ("op" !in this) remove("cid")?.let { put("replyTo", it) }
    values["cid"]?.let { cid ->
        if ("op" in this) require(get("cid")?.jsonPrimitive?.intOrNull == cid.jsonPrimitive.intOrNull)
        put("cid", cid)
    }
    nullIfZero("cid")
}
internal val favoriteSerializer = FavoriteResponse.serializer().mutation { values ->
    checkEcho(values, "favid")
    values["favid"]?.let { put("favid", it) }
    nullIfZero("favid")
    val type = get("type")
    val id = get("id") ?: values["id"]
    if (type != null && type != JsonPrimitive("all") && id != null) {
        put("target", favoriteTarget(type, id))
    }
}
internal val deleteMailboxItemSerializer = DeleteMailboxItemResponse.serializer().mutation()

internal val sendPrivateMessageSerializer = SendPrivateMessageResponse.serializer().mutation { values ->
    get("pmid")?.let { put("replyTo", it) }
    values["pmid"]?.let { put("messageId", it) }
    values["succeed"]?.let { put("succeed", it) }
    values["users"]?.let { put("users", it) }
    nullIfZero("messageId")
    nullIfZero("replyTo")
}
