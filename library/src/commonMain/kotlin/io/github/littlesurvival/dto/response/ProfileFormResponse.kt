package io.github.littlesurvival.dto.response

import io.github.littlesurvival.dto.model.EditableProfileField
import io.github.littlesurvival.dto.model.ProfileEditorGroup
import io.github.littlesurvival.dto.model.ProfileSection
import io.github.littlesurvival.dto.model.ProfileSignature
import io.github.littlesurvival.dto.model.Viewer
import io.github.littlesurvival.dto.value.FormHash
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Private editor data. Null signature or title means the control is unavailable for this request. */
@Serializable
data class ProfileFormResponse(
    val view: String,
    val viewer: Viewer,
    val groups: List<ProfileEditorGroup>,
    val fields: List<EditableProfileField>,
    @SerialName("formhash") val formHash: FormHash,
    /** Discuz converts the stored HTML to editable BBCode and may normalize formatting. */
    @SerialName("signature_raw") val signatureRaw: String? = null,
    val signature: ProfileSignature? = null,
    @SerialName("customstatus") val customStatus: String? = null,
) {
    init {
        require(view == "profile_form" && formHash.value.isNotBlank())
        val sections = groups.map { it.section }.toSet()
        require(sections.isNotEmpty() && sections.size == groups.size)
        require(fields.all { it.group in sections } && fields.distinctBy { it.id }.size == fields.size)
        require(signature == null || signature.group in sections)
    }

    override fun toString(): String = "ProfileFormResponse(****)"
}

/** [pending] lists only this request's new review entries. [updated] includes privacy[field] keys. */
@Serializable
data class ProfileWriteResponse(
    val operation: String,
    @SerialName("message_code") val messageCode: String,
    val message: String,
    val updated: List<String>,
    val pending: List<String>,
    @SerialName("op") val group: ProfileSection? = null,
) {
    init { require(operation == "profile") }

    override fun toString(): String = "ProfileWriteResponse(updated=${updated.size}, pending=${pending.size})"
}
