package io.github.littlesurvival.rest.codec

import io.github.littlesurvival.dto.page.PostCommentPage
import io.github.littlesurvival.dto.query.PostCommentListQuery
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** commentmore includes the post id and a nested dateline, with the thread id only in the query. */
internal fun postCommentPageSerializer(query: PostCommentListQuery) = PostCommentPage.serializer().mapping {
    require(required("pagination").jsonObject.required("page").jsonPrimitive.intOrNull == query.page)
    edit {
        rows("comments") {
            require(required("pid").jsonPrimitive.intOrNull == query.postId.value)
            require("tid" !in this || required("tid").jsonPrimitive.intOrNull == query.threadId.value)
            edit {
                put("tid", JsonPrimitive(query.threadId.value))
                put("timeCreate", required("dateline"))
            }
        }
    }
}
