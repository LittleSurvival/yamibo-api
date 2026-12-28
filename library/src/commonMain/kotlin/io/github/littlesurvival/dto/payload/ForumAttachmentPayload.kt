package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.FormHash

class ForumAttachmentUploadPayload(val formHash: FormHash, val file: UploadFile) {
    init { require(formHash.value.isNotBlank()) }
}

data class ForumAttachmentDeletePayload(val formHash: FormHash, val aids: List<AttachmentId>) {
    internal val confirmedAids = aids.toList()

    init {
        require(formHash.value.isNotBlank())
        require(confirmedAids.size in 1..100 && confirmedAids.all { it.value > 0 })
    }
}

/**
 * [attachIds] binds unused files at the end of the post. Inline references remain in the message.
 * [metadata] can patch an inline or existing attachment without reattaching it.
 */
data class PostAttachmentChanges(
    val attachIds: List<AttachmentId>? = null,
    val metadata: List<AttachmentMetadata>? = null,
) {
    init {
        require(attachIds != null || metadata != null)
        require(attachIds == null || (attachIds.isNotEmpty() && attachIds.all { it.value > 0 }))
        require(metadata == null || (metadata.isNotEmpty() && metadata.distinctBy { it.aid }.size == metadata.size))
    }
}

/** Null omits a field. Empty text or zero explicitly clears its existing value. */
data class AttachmentMetadata(
    val aid: AttachmentId,
    val description: String? = null,
    val price: Int? = null,
    val readPermission: Int? = null,
) {
    init {
        require(aid.value > 0)
        require(description != null || price != null || readPermission != null)
        require(price == null || price in 0..65535)
        require(readPermission == null || readPermission in 0..255)
    }

    override fun toString(): String = "AttachmentMetadata(aid=$aid)"
}
