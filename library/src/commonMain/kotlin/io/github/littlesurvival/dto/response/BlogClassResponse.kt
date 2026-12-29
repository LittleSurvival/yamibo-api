package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.BlogClass
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.BlogClassId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BlogClassListResponse(val viewer: Viewer, val classes: List<BlogClass>) {
    override fun toString(): String = "BlogClassListResponse(****)"
}

@Serializable
data class BlogClassResponse(
    val operation: String,
    @SerialName("classid") val classId: BlogClassId,
    @SerialName("classname") val className: String,
    val dateline: Long,
) {
    override fun toString(): String = "BlogClassResponse(operation=$operation, classId=$classId)"
}

@Serializable
data class DeleteBlogClassResponse(
    val operation: String,
    @SerialName("classid") val classId: BlogClassId,
    @SerialName("unclassified_count") val unclassifiedCount: Int,
)
