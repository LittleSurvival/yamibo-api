package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** Discuz extended-credit slot, used to encode score<n> form fields. */
@Serializable
@JvmInline
value class CreditId(val value: Int) {
    init { require(value in 1..8) }
}

/** Attachment IDs use the server's unsigned 32-bit range. */
@Serializable
@JvmInline
value class AttachmentId(val value: Long) : Id
