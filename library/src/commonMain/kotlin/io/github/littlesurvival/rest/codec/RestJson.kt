package io.github.littlesurvival.rest.codec

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Transform flat Discuz records at the wire boundary. DTO serializers remain usable for app storage. */
internal fun <T : Any> KSerializer<T>.mapping(
    transform: JsonObject.() -> JsonObject,
): KSerializer<T> = object : JsonTransformingSerializer<T>(this) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        (element as? JsonObject ?: throw SerializationException("Expected a REST object")).transform()
}

/** Attach live credentials after decoding, outside the DTO's storage and copy formats. */
internal fun <T : Any> KSerializer<T>.withSessionFields(
    attach: T.(JsonObject) -> Unit,
): KSerializer<T> = object : KSerializer<T> by this {
    override fun deserialize(decoder: Decoder): T {
        require(decoder is JsonDecoder)
        val document = decoder.decodeJsonElement().jsonObject
        return decoder.json.decodeFromJsonElement(this@withSessionFields, document).apply { attach(document) }
    }
}

internal fun JsonObject.required(key: String): JsonElement =
    get(key) ?: throw SerializationException("Missing REST field: $key")

internal fun JsonObject.edit(block: MutableMap<String, JsonElement>.() -> Unit): JsonObject =
    JsonObject(toMutableMap().apply(block))

internal fun MutableMap<String, JsonElement>.record(key: String, transform: JsonObject.() -> JsonObject) {
    val value = get(key) ?: return
    if (value != JsonNull) put(key, value.jsonObject.transform())
}

internal fun MutableMap<String, JsonElement>.rows(key: String, transform: JsonObject.() -> JsonObject) {
    val value = get(key) ?: return
    put(key, JsonArray(value.jsonArray.map { it.jsonObject.transform() }))
}

internal fun JsonObject.user(
    id: String = "authorid",
    name: String = "author",
    avatar: String = "avatar",
    profile: String = "author_url",
): JsonObject = buildJsonObject {
    put("uid", required(id))
    put("username", required(name))
    this@user[avatar]?.let { put("avatar_url", it) }
    this@user[profile]?.let { put("profile_url", it) }
    this@user["anonymous"]?.let { put("anonymous", it) }
}

internal fun JsonObject.time(text: String = "dateline", epoch: String = "timestamp"): JsonObject =
    buildJsonObject {
        put("datetime", required(text))
        this@time[epoch]?.let { put("timestamp", it) }
    }

internal fun MutableMap<String, JsonElement>.nullIfZero(key: String) {
    if (get(key)?.jsonPrimitive?.intOrNull == 0) put(key, JsonNull)
}

internal fun JsonObject.fields(vararg keys: String): JsonObject = buildJsonObject {
    for (key in keys) put(key, this@fields.required(key))
}
