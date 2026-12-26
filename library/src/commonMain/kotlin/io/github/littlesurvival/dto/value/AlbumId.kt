package io.github.littlesurvival.dto.value

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class AlbumId(val value: Int) : Id {
    init { require(value >= 0) }
}

@Serializable
@JvmInline
value class AlbumCategoryId(val value: Int) : Id {
    init { require(value >= 0) }
}

@Serializable
@JvmInline
value class AlbumPictureId(val value: Int) : Id
