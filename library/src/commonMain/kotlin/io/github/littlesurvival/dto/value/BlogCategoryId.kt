package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** A site-wide blog category (catid), independent of the author's personal class. */
@Serializable
@JvmInline value class BlogCategoryId(val value: Int) : Id
