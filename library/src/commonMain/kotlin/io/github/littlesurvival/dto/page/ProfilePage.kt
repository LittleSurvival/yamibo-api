package io.github.littlesurvival.dto.page

import io.github.littlesurvival.dto.model.TimeInfo
import io.github.littlesurvival.dto.model.User
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.CreditId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfilePage(
    val viewer: Viewer,
    val user: User,
    val profile: ProfileDetails,
    val stats: ProfileStats,
    val activity: ProfileActivity,
    val permissions: ProfilePermissions,
    @SerialName("profile_fields") val profileFields: List<ProfileField> = emptyList(),
)

@Serializable
data class ProfileField(
    val id: String,
    val label: String,
    @SerialName("value_html") val valueHtml: String,
    @SerialName("value_text") val valueText: String,
)

@Serializable
data class ProfileDetails(
    @SerialName("custom_title") val customTitle: String,
    @SerialName("signature_html") val signatureHtml: String,
    val credits: Int,
    @SerialName("extcredits") val extendedCredits: List<ProfileCredit>,
    val group: ProfileGroup,
)

@Serializable
data class ProfileCredit(val id: CreditId, val title: String, val unit: String, val value: Int)

@Serializable
data class ProfileGroup(val id: Int, val title: String, @SerialName("admin_group") val adminGroup: String)

@Serializable
data class ProfileStats(val blogs: Int, val friends: Int, val posts: Int, val threads: Int, @SerialName("online_hours") val onlineHours: Int)

@Serializable
data class ProfileActivity(
    val registered: TimeInfo,
    @SerialName("last_activity") val lastActivity: TimeInfo,
    @SerialName("last_post") val lastPost: TimeInfo,
    @SerialName("last_visit") val lastVisit: TimeInfo,
)

@Serializable
data class ProfilePermissions(
    @SerialName("can_send_private_message") val canSendPrivateMessage: Boolean,
    @SerialName("is_friend") val isFriend: Boolean,
    @SerialName("is_self") val isSelf: Boolean,
)
