package io.github.littlesurvival.dto.model

import io.github.littlesurvival.dto.value.ProfileFieldId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ProfileSection(internal val value: String) {
    @SerialName("base") Base("base"),
    @SerialName("contact") Contact("contact"),
    @SerialName("edu") Education("edu"),
    @SerialName("work") Work("work"),
    @SerialName("info") Info("info"),
}

enum class ProfilePrivacy(val value: Int) { Public(0), Friends(1), Private(3) }

@Serializable
enum class ProfileFieldType {
    @SerialName("text") Text,
    @SerialName("textarea") TextArea,
    @SerialName("radio") Radio,
    @SerialName("select") Select,
    @SerialName("list") List,
    @SerialName("checkbox") Checkbox,
    @SerialName("date") Date,
}

@Serializable
data class ProfileEditorGroup(@SerialName("op") val section: ProfileSection, val title: String)

/** [value] is always the published value. Pending replacements are never exposed by this form. */
@Serializable
data class EditableProfileField(
    val id: ProfileFieldId,
    val group: ProfileSection,
    val label: String,
    val type: ProfileFieldType,
    val value: ProfileFieldValue,
    val choices: List<String>,
    val size: Int,
    @SerialName("privacy") val privacyCode: Int? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("readonly") val readOnly: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("needverify") val needsVerification: Boolean? = null,
    @Serializable(with = PermissionFlag::class) val required: Boolean? = null,
    @Serializable(with = PermissionFlag::class) val pending: Boolean? = null,
    @Serializable(with = PermissionFlag::class) val invisible: Boolean? = null,
) {
    val privacy: ProfilePrivacy? get() = ProfilePrivacy.entries.firstOrNull { it.value == privacyCode }

    init {
        require((id == ProfileFieldId.Birthday) == (type == ProfileFieldType.Date))
        require(when (type) {
            ProfileFieldType.Date -> value is ProfileFieldValue.Date
            ProfileFieldType.List, ProfileFieldType.Checkbox -> value is ProfileFieldValue.Multiple
            else -> value is ProfileFieldValue.Text
        })
    }

    override fun toString(): String = "EditableProfileField(id=$id, type=$type)"
}

@Serializable
data class ProfileSignature(
    val group: ProfileSection,
    @SerialName("max_size") val maxSize: Int,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allow_bbcode") val allowBbCode: Boolean? = null,
    @Serializable(with = PermissionFlag::class)
    @SerialName("allow_imgcode") val allowImageCode: Boolean? = null,
)
