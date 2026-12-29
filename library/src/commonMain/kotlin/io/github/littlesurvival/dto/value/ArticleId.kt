package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** Portal article identifier, separate from a forum attachment even though both use aid. */
@Serializable
@JvmInline
value class ArticleId(val value: Int) : Id
