package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** A Discuz space share (sid). */
@Serializable
@JvmInline value class ShareId(val value: Int) : Id
