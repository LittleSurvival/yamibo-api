package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.FormHash

/** Supply the unrendered source. Omit [subject] to preserve it, including on replies. */
data class EditPostPayload(
    val formHash: FormHash,
    val message: String,
    val subject: String? = null,
    val attachments: PostAttachmentChanges? = null,
    /** Explicitly remove files from this post. Remove their inline references in [message] too. */
    val removeAids: List<AttachmentId>? = null,
) {
    // A UI selection may change after the user confirms the operation.
    internal val confirmedRemovals = removeAids?.toList()

    init {
        // An explicitly empty poll body is different from a missing message.
        require(formHash.value.isNotBlank())
        if (confirmedRemovals != null) {
            require(confirmedRemovals.size in 1..100 && confirmedRemovals.all { it.value > 0 })
            require(attachments?.attachIds.orEmpty().none { it in confirmedRemovals })
            require(attachments?.metadata.orEmpty().none { it.aid in confirmedRemovals })
        }
    }

    override fun toString(): String = "EditPostPayload(****)"
}

/** Whole-post deletion never accepts editor contents or attachment changes. */
data class DeletePostPayload(val formHash: FormHash) {
    init { require(formHash.value.isNotBlank()) }
}
