package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.value.AttachmentId
import io.github.littlesurvival.dto.value.ForumId
import io.github.littlesurvival.dto.value.PostId
import io.github.littlesurvival.dto.value.ThreadId

/**
 * Read an attachment, optionally as one inclusive byte range. [postId] selects the in-memory
 * password grant for that floor and is never sent as a parameter. [maxBytes] bounds this read.
 */
data class ForumAttachmentQuery(
    val attachmentId: AttachmentId,
    val maxBytes: Int,
    val postId: PostId? = null,
    val noThumb: Boolean? = null,
    val noUpdate: Boolean? = null,
    val range: LongRange? = null,
) {
    init {
        require(attachmentId.value > 0 && maxBytes > 0)
        require(postId == null || postId.value > 0)
        require(range == null || (range.first >= 0 && !range.isEmpty() && range.last - range.first < maxBytes))
    }
}

/** Session-bound image preview. Use 0x0 for the original image. */
data class ForumImageQuery(
    val attachmentId: AttachmentId,
    val maxBytes: Int,
    val postId: PostId? = null,
    val width: Int = 300,
    val height: Int = 300,
    val type: ForumImageType? = null,
    val noCache: Boolean? = null,
) {
    init {
        require(attachmentId.value > 0 && maxBytes > 0)
        require(postId == null || postId.value > 0)
    }
}

/** A new thread needs only [forumId]. A reply adds [threadId], an edit also adds [postId]. */
data class ForumAttachmentUploadQuery(
    val forumId: ForumId,
    val threadId: ThreadId? = null,
    val postId: PostId? = null,
) {
    init {
        require(forumId.value > 0)
        require(threadId == null || threadId.value > 0)
        require(postId == null || (postId.value > 0 && threadId != null))
    }
}

/** Optional filters for unused files. [postId] also requests the author's files on that post. */
data class ForumAttachmentListQuery(
    val forumId: ForumId? = null,
    val postId: PostId? = null,
    val postTime: Long? = null,
    val aids: List<AttachmentId>? = null,
) {
    init {
        require(forumId == null || forumId.value > 0)
        require(postId == null || postId.value > 0)
        require(postTime == null || postTime >= 0)
        require(aids == null || (aids.size in 1..100 && aids.all { it.value > 0 }))
    }
}

/** Supply [postId] when deleting a bound attachment. Standalone deletion leaves the post text intact. */
data class ForumAttachmentDeleteQuery(val forumId: ForumId? = null, val postId: PostId? = null) {
    init {
        require(forumId == null || forumId.value > 0)
        require(postId == null || postId.value > 0)
    }
}
