package io.github.littlesurvival.dto.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

/** Text and single selections are strings, including the literal option "0". */
@Serializable(with = ProfileFieldValueSerializer::class)
sealed interface ProfileFieldValue {
    data class Text(val text: String) : ProfileFieldValue {
        override fun toString(): String = "ProfileFieldValue.Text(****)"
    }

    data class Multiple(val values: List<String>) : ProfileFieldValue {
        override fun toString(): String = "ProfileFieldValue.Multiple(****)"
    }

    /** Each zero component is unset. No local date or time zone conversion applies. */
    data class Date(val year: Int, val month: Int, val day: Int) : ProfileFieldValue {
        override fun toString(): String = "ProfileFieldValue.Date(****)"
    }
}

internal object ProfileFieldValueSerializer : KSerializer<ProfileFieldValue> {
    private val wire = JsonElement.serializer()
    override val descriptor = wire.descriptor

    override fun deserialize(decoder: Decoder): ProfileFieldValue =
        when (val value = decoder.decodeSerializableValue(wire)) {
            is JsonPrimitive -> ProfileFieldValue.Text(value.stringValue())
            is JsonArray -> ProfileFieldValue.Multiple(value.map { it.stringValue() })
            is JsonObject -> ProfileFieldValue.Date(
                value.datePart("birthyear"), value.datePart("birthmonth"), value.datePart("birthday"),
            )
        }

    private fun JsonElement.stringValue(): String =
        (this as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?: throw SerializationException("Expected a profile string")

    private fun JsonObject.datePart(key: String): Int =
        (get(key) as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
            ?: throw SerializationException("Expected a numeric birthday component")

    override fun serialize(encoder: Encoder, value: ProfileFieldValue) {
        val element = when (value) {
            is ProfileFieldValue.Text -> JsonPrimitive(value.text)
            is ProfileFieldValue.Multiple -> JsonArray(value.values.map { JsonPrimitive(it) })
            is ProfileFieldValue.Date -> buildJsonObject {
                put("birthyear", value.year)
                put("birthmonth", value.month)
                put("birthday", value.day)
            }
        }
        encoder.encodeSerializableValue(wire, element)
    }
}
