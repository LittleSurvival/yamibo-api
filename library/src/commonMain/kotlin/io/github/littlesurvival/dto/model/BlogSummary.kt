package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class BlogSummary(
    @SerialName("blogid") val blogId: BlogId,
    @SerialName("classid") val classId: BlogClassId,
    val author: User,
    @SerialName("subject") val title: String,
    @SerialName("summary") val description: String,
    val url: String,
    @SerialName("cover_url") val coverUrl: String,
    @SerialName("dateline") val timeCreate: TimeInfo,
    val privacy: Int? = null,
    @SerialName("class_name") val className: String? = null,
    val hot: Int? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("content_visible") val contentVisible: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("is_password_protected") val isPasswordProtected: Boolean? = null,
    @SerialName("replies") val replyCount: Int,
    @SerialName("views") val viewCount: Int,
) {
    override fun toString(): String = "BlogSummary(blogId=$blogId)"
}

/** List and detail use name. Editor and class-management rows use classname. */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BlogClass(
    @SerialName("classid") val classId: BlogClassId,
    @JsonNames("classname") val name: String,
    val dateline: Long? = null,
) {
    override fun toString(): String = "BlogClass(classId=$classId)"
}
