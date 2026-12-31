@file:OptIn(ExperimentalVersionOverloading::class)

package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.PermissionFlag
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BlogWriteResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    /** A successful create may have no blog ID. */
    @SerialName("blogid") val blogId: BlogId? = null,
    @SerialName("op") val action: String? = null,
    /** A successful write does not establish whether the site published it. */
    @Serializable(with = PermissionFlag::class) val moderated: Boolean? = null,
    @IntroducedAt("2.0.6") @Serializable(with = PermissionFlag::class)
    @SerialName("is_pinned") val isPinned: Boolean? = null,
) {
    override fun toString(): String = "BlogWriteResponse(blogId=$blogId, moderated=$moderated)"
}
