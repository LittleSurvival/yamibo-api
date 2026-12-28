package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@Serializable
@JvmInline value class SmileyCategoryId(val value: Int) : Id

@Serializable
@JvmInline value class SmileyId(val value: Int) : Id
