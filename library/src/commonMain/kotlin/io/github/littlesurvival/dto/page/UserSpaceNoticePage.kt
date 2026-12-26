package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.ListPagination
import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.NoticeId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserSpaceNoticePage(val viewer: Viewer, val pagination: ListPagination, val notices: List<Notice>)

@Serializable
data class Notice(
    @SerialName("notice_id") val noticeId: NoticeId,
    val type: String,
    val category: String,
    val author: User,
    @SerialName("dateline") val timeCreate: TimeInfo,
    @SerialName("is_new") val isNew: Boolean,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("content_text") val contentText: String,
)
