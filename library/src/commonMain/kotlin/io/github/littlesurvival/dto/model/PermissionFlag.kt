package io.github.littlesurvival.dto.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** A missing or malformed capability is unknown. Only the JSON literal true grants it. */
internal object PermissionFlag : KSerializer<Boolean?> {
    private val delegate = Boolean.serializer().nullable
    override val descriptor = delegate.descriptor

    override fun deserialize(decoder: Decoder): Boolean? {
        if (decoder !is JsonDecoder) return delegate.deserialize(decoder)
        val value = decoder.decodeJsonElement() as? JsonPrimitive ?: return null
        return if (value.isString) null else value.booleanOrNull
    }

    override fun serialize(encoder: Encoder, value: Boolean?) = delegate.serialize(encoder, value)
}

/** Preserve existing non-null API properties while refusing coerced permissions. */
internal object RequiredPermissionFlag : KSerializer<Boolean> {
    override val descriptor = Boolean.serializer().descriptor

    override fun deserialize(decoder: Decoder): Boolean =
        PermissionFlag.deserialize(decoder) ?: throw SerializationException("Expected a boolean permission")

    override fun serialize(encoder: Encoder, value: Boolean) = encoder.encodeBoolean(value)
}
