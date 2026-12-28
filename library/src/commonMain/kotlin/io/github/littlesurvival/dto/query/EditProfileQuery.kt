package io.github.littlesurvival.dto.query

import io.github.littlesurvival.dto.model.ProfileSection

/** Omit [group] to use all enabled sections of the signed-in member's own profile. */
data class EditProfileQuery(val group: ProfileSection? = null)
