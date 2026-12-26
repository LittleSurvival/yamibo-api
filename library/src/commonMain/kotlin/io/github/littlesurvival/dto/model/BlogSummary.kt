package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.BlogClassId
import io.github.littlesurvival.dto.value.BlogId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
    @SerialName("content_visible") val contentVisible: Boolean? = null,
    @SerialName("is_password_protected") val isPasswordProtected: Boolean? = null,
    @SerialName("replies") val replyCount: Int,
    @SerialName("views") val viewCount: Int,
)

@Serializable
data class BlogClass(@SerialName("classid") val classId: BlogClassId, val name: String)
