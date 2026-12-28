package io.github.littlesurvival.rest

import io.github.littlesurvival.dto.payload.PostAttachmentChanges
import io.github.littlesurvival.dto.query.ForumAttachmentListQuery
import io.github.littlesurvival.dto.query.ForumAttachmentUploadQuery
import io.ktor.http.Parameters
import io.ktor.http.ParametersBuilder

internal fun ForumAttachmentUploadQuery.parameters() = Parameters.build {
    id("fid", forumId.value)
    id("tid", threadId?.value)
    id("pid", postId?.value)
}

internal fun ForumAttachmentListQuery.parameters() = Parameters.build {
    id("fid", forumId?.value)
    id("pid", postId?.value)
    postTime?.let { append("posttime", it.toString()) }
    aids?.let { append("aids", it.joinToString("|") { aid -> aid.value.toString() }) }
}

/** Send only explicit patches. Reusing a compose response as a patch could reset prices and access. */
internal fun ParametersBuilder.postAttachments(changes: PostAttachmentChanges?) {
    changes?.attachIds?.forEach { id("attach_ids[]", it.value) }
    changes?.metadata?.forEach { fields ->
        val prefix = "attach_meta[${fields.aid.value}]"
        fields.description?.let { append("$prefix[description]", it) }
        fields.price?.let { append("$prefix[price]", it.toString()) }
        fields.readPermission?.let { append("$prefix[readperm]", it.toString()) }
    }
}
