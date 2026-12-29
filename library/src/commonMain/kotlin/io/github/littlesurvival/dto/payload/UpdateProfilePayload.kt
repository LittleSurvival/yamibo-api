package io.github.littlesurvival.dto.payload

import io.github.littlesurvival.dto.model.ProfilePrivacy
import io.github.littlesurvival.dto.value.FormHash
import io.github.littlesurvival.dto.value.ProfileFieldId

/** Submit only the controls the user changed. An unchanged published value can conflict with a pending edit. */
class UpdateProfilePayload(
    val formHash: FormHash,
    fields: List<ProfileFieldChange> = emptyList(),
    val birthday: ProfileBirthdayChange? = null,
    privacy: List<ProfilePrivacyChange> = emptyList(),
    /** Editable BBCode. An empty string explicitly removes this member's signature. */
    val signature: String? = null,
    val customStatus: String? = null,
) {
    val fields = fields.toList()
    val privacy = privacy.toList()

    init {
        require(formHash.value.isNotBlank())
        require(this.fields.isNotEmpty() || birthday != null || this.privacy.isNotEmpty() ||
            signature != null || customStatus != null)
        require(this.fields.distinctBy { it.id }.size == this.fields.size)
        require(this.privacy.distinctBy { it.id }.size == this.privacy.size)
        signature?.let(::validateProfileText)
        customStatus?.let(::validateProfileText)
    }

    override fun toString(): String = "UpdateProfilePayload(****)"
}

sealed class ProfileFieldChange(val id: ProfileFieldId) {
    init { require(id != ProfileFieldId.Birthday) }

    /** Text, textarea, radio or select. Empty text clears a field if allowed by the server. */
    class Text(id: ProfileFieldId, val value: String) : ProfileFieldChange(id) {
        init {
            validateProfileText(value)
            if (id == ProfileFieldId.Gender) require(value == "0" || value == "1" || value == "2")
        }
    }

    /** List or checkbox. An empty selection clears this field, unlike omitting the change. */
    class Multiple(id: ProfileFieldId, values: List<String>) : ProfileFieldChange(id) {
        val values = values.toList()

        init {
            require(id != ProfileFieldId.Gender)
            require(this.values.distinct().size == this.values.size)
            this.values.forEach {
                require(it.isNotEmpty())
                validateProfileText(it)
            }
        }
    }

    override fun toString(): String = "ProfileFieldChange(id=$id)"
}

/** Null preserves a component, zero explicitly unsets it. Only the server can merge pending date changes. */
class ProfileBirthdayChange(val year: Int? = null, val month: Int? = null, val day: Int? = null) {
    init {
        require(year != null || month != null || day != null)
        require(year == null || year in 0..9999)
        require(month == null || month in 0..12)
        require(day == null || day in 0..31)
        if (month != null && day != null) {
            val limit = when (month) {
                0 -> 0
                2 -> if (year == null || year % 400 == 0 || (year % 4 == 0 && year % 100 != 0)) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }
            require(if (month == 0) day == 0 else day in 1..limit)
        }
    }

    override fun toString(): String = "ProfileBirthdayChange(****)"
}

data class ProfilePrivacyChange(val id: ProfileFieldId, val privacy: ProfilePrivacy)

private fun validateProfileText(value: String) {
    require(value.isEmpty() || value.isNotBlank()) { "Use an empty string to clear a field" }
    require('\u0000' !in value && value.encodeToByteArray().size <= 65535)
}
