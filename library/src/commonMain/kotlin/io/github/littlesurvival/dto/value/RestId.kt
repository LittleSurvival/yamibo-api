package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** Discuz extended-credit slot, used to encode score<n> form fields. */
@Serializable
@JvmInline
value class CreditId(val value: Int) {
    init { require(value in 1..8) }
}

/** Forum attachment identifier (aid). */
@Serializable
@JvmInline
value class AttachmentId(val value: Int) : Id
